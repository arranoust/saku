import React, { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { onAuthStateChanged, signInWithPopup, signOut, type User } from 'firebase/auth';
import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  limit,
  onSnapshot,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  writeBatch,
  deleteField,
} from 'firebase/firestore';
import { auth, db, googleProvider, testConnection } from '../firebase/config';
import { handleFirestoreError, OperationType } from '../firebase/errors';
import {
  advanceDate,
  generateSafeId,
  getCurrentMonthKey,
  getTodayIso,
} from '../constants/finance';
import { buildSampleData, createEmptyState, DEFAULT_PREFERENCES } from '../data/sampleData';
import { applyMaterialYouTheme } from '../theme/materialYou';
import type {
  Budget,
  Debt,
  FinanceState,
  RecurringBill,
  SavingsGoal,
  Transaction,
  UserPreferences,
  Wallet,
} from '../types/finance';

const LOCAL_STORAGE_KEY = 'saku_finance_local_v1';
const THEME_STORAGE_KEY = 'saku_material_you_theme_v1';

interface ToastMessage {
  id: number;
  text: string;
  tone: 'info' | 'success' | 'error';
}

interface FinanceContextValue {
  user: User | null;
  authReady: boolean;
  dataLoading: boolean;
  syncMode: 'cloud' | 'local';
  state: FinanceState;
  selectedMonth: string;
  setSelectedMonth: (monthKey: string) => void;
  masked: boolean;
  toggleMasked: () => void;
  walletBalances: Record<string, number>;
  totalBalance: number;
  hasLocalMigrationData: boolean;
  toast: ToastMessage | null;
  showToast: (text: string, tone?: 'info' | 'success' | 'error') => void;
  dismissToast: () => void;
  signInGoogle: () => Promise<void>;
  signOutUser: () => Promise<void>;
  migrateLocalToCloud: () => Promise<void>;
  updatePreferences: (patch: Partial<UserPreferences>) => Promise<void>;
  addWallet: (wallet: Omit<Wallet, 'id' | 'ownerId' | 'createdAt' | 'updatedAt'>) => Promise<Wallet | null>;
  updateWallet: (id: string, patch: Partial<Omit<Wallet, 'id' | 'ownerId'>>) => Promise<void>;
  deleteWallet: (id: string) => Promise<void>;
  addTransaction: (tx: Omit<Transaction, 'id' | 'ownerId' | 'createdAt' | 'updatedAt'>) => Promise<void>;
  updateTransaction: (id: string, patch: Partial<Omit<Transaction, 'id' | 'ownerId'>>) => Promise<void>;
  deleteTransaction: (id: string) => Promise<void>;
  upsertBudget: (category: string, monthKey: string, limitAmount: number) => Promise<void>;
  deleteBudget: (id: string) => Promise<void>;
  addGoal: (goal: Omit<SavingsGoal, 'id' | 'ownerId' | 'createdAt' | 'updatedAt'>) => Promise<void>;
  updateGoal: (id: string, patch: Partial<Omit<SavingsGoal, 'id' | 'ownerId'>>) => Promise<void>;
  depositGoal: (id: string, addAmount: number) => Promise<void>;
  deleteGoal: (id: string) => Promise<void>;
  addDebt: (debt: Omit<Debt, 'id' | 'ownerId' | 'createdAt' | 'updatedAt' | 'status'>) => Promise<void>;
  payDebt: (id: string, payAmount: number) => Promise<void>;
  deleteDebt: (id: string) => Promise<void>;
  addRecurring: (bill: Omit<RecurringBill, 'id' | 'ownerId' | 'createdAt' | 'updatedAt'>) => Promise<void>;
  payRecurring: (id: string) => Promise<void>;
  deleteRecurring: (id: string) => Promise<void>;
  loadSampleData: () => Promise<void>;
  clearLocalData: () => void;
  importJsonData: (rawJson: string) => Promise<boolean>;
}

const FinanceContext = createContext<FinanceContextValue | null>(null);

function sanitizeStr(value: string | undefined, maxLen: number): string {
  return (value ?? '').trim().slice(0, maxLen);
}

function sanitizeHex(hex: string | undefined, fallback = '#2E6A4F'): string {
  return hex && /^#[0-9a-fA-F]{6}$/.test(hex) ? hex.toUpperCase() : fallback;
}

function sanitizeIsoDate(date: string | undefined, fallback = getTodayIso()): string {
  return date && /^\d{4}-\d{2}-\d{2}$/.test(date) ? date : fallback;
}

function sanitizeMonthKey(key: string | undefined, fallback = getCurrentMonthKey()): string {
  return key && /^\d{4}-\d{2}$/.test(key) ? key : fallback;
}

function sanitizeTags(tags: string[] | undefined): string[] {
  if (!Array.isArray(tags)) return [];
  return tags
    .map((t) => String(t).trim().slice(0, 24))
    .filter(Boolean)
    .slice(0, 8);
}

function readLocalState(): FinanceState {
  try {
    const raw = localStorage.getItem(LOCAL_STORAGE_KEY);
    if (!raw) return createEmptyState();
    const parsed = JSON.parse(raw) as Partial<FinanceState>;
    return {
      preferences: { ...DEFAULT_PREFERENCES, ...(parsed.preferences ?? {}) },
      wallets: Array.isArray(parsed.wallets) ? parsed.wallets : [],
      transactions: Array.isArray(parsed.transactions) ? parsed.transactions : [],
      budgets: Array.isArray(parsed.budgets) ? parsed.budgets : [],
      goals: Array.isArray(parsed.goals) ? parsed.goals : [],
      debts: Array.isArray(parsed.debts) ? parsed.debts : [],
      recurring: Array.isArray(parsed.recurring) ? parsed.recurring : [],
    };
  } catch {
    return createEmptyState();
  }
}

function writeLocalState(next: FinanceState): void {
  try {
    localStorage.setItem(LOCAL_STORAGE_KEY, JSON.stringify(next));
  } catch {
    // Storage quota full or unavailable
  }
}

function readSavedTheme(): Partial<UserPreferences> {
  try {
    const raw = localStorage.getItem(THEME_STORAGE_KEY);
    if (!raw) return {};
    return JSON.parse(raw) as Partial<UserPreferences>;
  } catch {
    return {};
  }
}

function saveThemeLocally(prefs: Pick<UserPreferences, 'seedColor' | 'themeMode' | 'cornerStyle'>): void {
  try {
    localStorage.setItem(THEME_STORAGE_KEY, JSON.stringify(prefs));
  } catch {
    // Ignore
  }
}

export function FinanceProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [authReady, setAuthReady] = useState(false);
  const [dataLoading, setDataLoading] = useState(false);
  const [localState, setLocalState] = useState<FinanceState>(() => {
    const loaded = readLocalState();
    const savedTheme = readSavedTheme();
    return {
      ...loaded,
      preferences: { ...loaded.preferences, ...savedTheme },
    };
  });
  const [cloudState, setCloudState] = useState<FinanceState>(createEmptyState);
  const [selectedMonth, setSelectedMonth] = useState<string>(getCurrentMonthKey);
  const [masked, setMasked] = useState(false);
  const [toast, setToast] = useState<ToastMessage | null>(null);
  const toastTimer = useRef<number | null>(null);

  const syncMode: 'cloud' | 'local' = user ? 'cloud' : 'local';
  const activeState = syncMode === 'cloud' ? cloudState : localState;

  const showToast = useCallback((text: string, tone: 'info' | 'success' | 'error' = 'info') => {
    if (toastTimer.current) window.clearTimeout(toastTimer.current);
    setToast({ id: Date.now(), text, tone });
    toastTimer.current = window.setTimeout(() => setToast(null), 3200);
  }, []);

  const dismissToast = useCallback(() => {
    if (toastTimer.current) window.clearTimeout(toastTimer.current);
    setToast(null);
  }, []);

  const toggleMasked = useCallback(() => setMasked((prev) => !prev), []);

  // Boot Firebase connection test & Auth listener
  useEffect(() => {
    testConnection();
    const unsub = onAuthStateChanged(auth, (nextUser) => {
      setUser(nextUser);
      setAuthReady(true);
    });
    return unsub;
  }, []);

  // Apply Material You dynamic colors & respond to system color scheme changes
  useEffect(() => {
    const { seedColor, themeMode, cornerStyle } = activeState.preferences;
    applyMaterialYouTheme(seedColor, themeMode, cornerStyle);
    saveThemeLocally({ seedColor, themeMode, cornerStyle });

    if (themeMode !== 'system' || !window.matchMedia) return;
    const mq = window.matchMedia('(prefers-color-scheme: dark)');
    const handler = () => applyMaterialYouTheme(seedColor, themeMode, cornerStyle);
    mq.addEventListener('change', handler);
    return () => mq.removeEventListener('change', handler);
  }, [
    activeState.preferences.seedColor,
    activeState.preferences.themeMode,
    activeState.preferences.cornerStyle,
  ]);

  // Persist local state when in local mode
  useEffect(() => {
    writeLocalState(localState);
  }, [localState]);

  // Subscribe to Firestore when authenticated
  const uid = user?.uid;
  useEffect(() => {
    if (!authReady || !uid) {
      setCloudState(createEmptyState());
      setDataLoading(false);
      return;
    }

    let cancelled = false;
    setDataLoading(true);
    const savedTheme = readSavedTheme();

    // Ensure user profile doc exists (single getDoc check on login)
    const userRef = doc(db, 'users', uid);
    (async () => {
      try {
        const snap = await getDoc(userRef);
        if (cancelled) return;
        if (!snap.exists()) {
          const initPrefs: UserPreferences = {
            displayName: sanitizeStr(user?.displayName ?? 'Pengguna Saku', 80) || 'Pengguna Saku',
            ...(user?.email ? { email: sanitizeStr(user.email, 160) } : {}),
            ...(user?.photoURL ? { photoURL: sanitizeStr(user.photoURL, 500) } : {}),
            currency: 'IDR',
            seedColor: sanitizeHex(savedTheme.seedColor, '#2E6A4F'),
            themeMode: savedTheme.themeMode ?? 'system',
            cornerStyle: savedTheme.cornerStyle ?? 'standard',
          };
          await setDoc(userRef, {
            ownerId: uid,
            ...initPrefs,
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp(),
          });
          setCloudState((prev) => ({ ...prev, preferences: initPrefs }));
        } else {
          const d = snap.data();
          setCloudState((prev) => ({
            ...prev,
            preferences: {
              displayName: d.displayName ?? 'Pengguna Saku',
              email: d.email,
              photoURL: d.photoURL,
              currency: d.currency ?? 'IDR',
              seedColor: sanitizeHex(d.seedColor, '#2E6A4F'),
              themeMode: d.themeMode ?? 'system',
              cornerStyle: d.cornerStyle ?? 'standard',
            },
          }));
        }
      } catch (err) {
        handleFirestoreError(err, OperationType.GET, `users/${uid}`);
      } finally {
        if (!cancelled) setDataLoading(false);
      }
    })();

    const unsubs: (() => void)[] = [];

    const listenCollection = <T extends { id: string }>(
      subName: 'wallets' | 'transactions' | 'budgets' | 'goals' | 'debts' | 'recurring',
      maxDocs: number,
      setter: (items: T[]) => void,
    ) => {
      const path = `users/${uid}/${subName}`;
      const q = query(collection(db, path), where('ownerId', '==', uid), limit(maxDocs));
      const u = onSnapshot(
        q,
        (snapshot) => {
          const rows = snapshot.docs.map((docSnap) => {
            const raw = docSnap.data();
            return {
              ...raw,
              id: docSnap.id,
              createdAt: undefined,
              updatedAt: undefined,
            } as unknown as T;
          });
          setter(rows);
        },
        (error) => {
          handleFirestoreError(error, OperationType.LIST, path);
        },
      );
      unsubs.push(u);
    };

    listenCollection<Wallet>('wallets', 50, (wallets) =>
      setCloudState((prev) => ({ ...prev, wallets })),
    );
    listenCollection<Transaction>('transactions', 250, (transactions) => {
      const sorted = [...transactions].sort((a, b) => b.date.localeCompare(a.date));
      setCloudState((prev) => ({ ...prev, transactions: sorted }));
    });
    listenCollection<Budget>('budgets', 100, (budgets) =>
      setCloudState((prev) => ({ ...prev, budgets })),
    );
    listenCollection<SavingsGoal>('goals', 50, (goals) =>
      setCloudState((prev) => ({ ...prev, goals })),
    );
    listenCollection<Debt>('debts', 80, (debts) =>
      setCloudState((prev) => ({ ...prev, debts })),
    );
    listenCollection<RecurringBill>('recurring', 50, (recurring) =>
      setCloudState((prev) => ({ ...prev, recurring })),
    );

    return () => {
      cancelled = true;
      unsubs.forEach((fn) => fn());
    };
  }, [authReady, uid]);

  const walletBalances = useMemo(() => {
    const map: Record<string, number> = {};
    for (const w of activeState.wallets) {
      map[w.id] = Number(w.initialBalance) || 0;
    }
    for (const tx of activeState.transactions) {
      const amt = Number(tx.amount) || 0;
      if (tx.type === 'income') {
        map[tx.walletId] = (map[tx.walletId] ?? 0) + amt;
      } else if (tx.type === 'expense') {
        map[tx.walletId] = (map[tx.walletId] ?? 0) - amt;
      } else if (tx.type === 'transfer') {
        map[tx.walletId] = (map[tx.walletId] ?? 0) - amt;
        if (tx.toWalletId) {
          map[tx.toWalletId] = (map[tx.toWalletId] ?? 0) + amt;
        }
      }
    }
    return map;
  }, [activeState.wallets, activeState.transactions]);

  const totalBalance = useMemo(
    () => Object.values(walletBalances).reduce((sum, v) => sum + v, 0),
    [walletBalances],
  );

  const hasLocalMigrationData = useMemo(
    () =>
      Boolean(user) &&
      cloudState.wallets.length === 0 &&
      cloudState.transactions.length === 0 &&
      (localState.wallets.length > 0 || localState.transactions.length > 0),
    [user, cloudState.wallets.length, cloudState.transactions.length, localState.wallets.length, localState.transactions.length],
  );

  const signInGoogle = useCallback(async () => {
    try {
      await signInWithPopup(auth, googleProvider);
      showToast('Berhasil masuk. Data Anda kini tersinkronisasi ke cloud.', 'success');
    } catch (error) {
      const msg = error instanceof Error ? error.message : 'Gagal masuk dengan Google.';
      if (!msg.includes('popup-closed-by-user')) {
        showToast('Gagal masuk dengan Google. Silakan coba lagi.', 'error');
      }
    }
  }, [showToast]);

  const signOutUser = useCallback(async () => {
    try {
      await signOut(auth);
      showToast('Berhasil keluar. Beralih ke mode penyimpanan lokal.', 'info');
    } catch {
      showToast('Gagal keluar dari akun.', 'error');
    }
  }, [showToast]);

  const updatePreferences = useCallback(
    async (patch: Partial<UserPreferences>) => {
      const merged: UserPreferences = {
        ...activeState.preferences,
        ...patch,
        displayName: sanitizeStr(patch.displayName ?? activeState.preferences.displayName, 80) || 'Pengguna Saku',
        seedColor: sanitizeHex(patch.seedColor ?? activeState.preferences.seedColor),
      };
      if (!user) {
        setLocalState((prev) => ({ ...prev, preferences: merged }));
        return;
      }
      const path = `users/${user.uid}`;
      setCloudState((prev) => ({ ...prev, preferences: merged }));
      try {
        const updatePayload: Record<string, unknown> = {
          displayName: merged.displayName,
          currency: merged.currency,
          seedColor: merged.seedColor,
          themeMode: merged.themeMode,
          cornerStyle: merged.cornerStyle,
          updatedAt: serverTimestamp(),
        };
        if (merged.photoURL) updatePayload.photoURL = sanitizeStr(merged.photoURL, 500);
        await updateDoc(doc(db, path), updatePayload);
      } catch (err) {
        handleFirestoreError(err, OperationType.UPDATE, path);
      }
    },
    [activeState.preferences, user],
  );

  const addWallet = useCallback(
    async (wallet: Omit<Wallet, 'id' | 'ownerId' | 'createdAt' | 'updatedAt'>): Promise<Wallet | null> => {
      const id = generateSafeId('wal');
      const ownerId = user?.uid ?? 'local';
      const cleanName = sanitizeStr(wallet.name, 50);
      if (!cleanName) return null;
      const cleanNote = sanitizeStr(wallet.note, 160);
      const record: Wallet = {
        id,
        ownerId,
        name: cleanName,
        type: wallet.type,
        initialBalance: Number.isFinite(wallet.initialBalance) ? wallet.initialBalance : 0,
        color: sanitizeHex(wallet.color),
        ...(cleanNote ? { note: cleanNote } : {}),
      };

      if (!user) {
        setLocalState((prev) => ({ ...prev, wallets: [...prev.wallets, record] }));
        showToast(`Dompet "${record.name}" ditambahkan.`, 'success');
        return record;
      }

      const path = `users/${user.uid}/wallets/${id}`;
      try {
        const payload: Record<string, unknown> = {
          ownerId: user.uid,
          name: record.name,
          type: record.type,
          initialBalance: record.initialBalance,
          color: record.color,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        };
        if (record.note) payload.note = record.note;
        await setDoc(doc(db, path), payload);
        showToast(`Dompet "${record.name}" ditambahkan.`, 'success');
        return record;
      } catch (err) {
        handleFirestoreError(err, OperationType.CREATE, path);
      }
    },
    [user, showToast],
  );

  const updateWallet = useCallback(
    async (id: string, patch: Partial<Omit<Wallet, 'id' | 'ownerId'>>) => {
      if (!user) {
        setLocalState((prev) => ({
          ...prev,
          wallets: prev.wallets.map((w) => (w.id === id ? { ...w, ...patch } : w)),
        }));
        showToast('Dompet diperbarui.', 'success');
        return;
      }
      const existing = cloudState.wallets.find((w) => w.id === id);
      if (!existing) return;
      const path = `users/${user.uid}/wallets/${id}`;
      try {
        const cleanNote = patch.note !== undefined ? sanitizeStr(patch.note, 160) : existing.note;
        const payload: Record<string, unknown> = {
          name: sanitizeStr(patch.name ?? existing.name, 50) || existing.name,
          type: patch.type ?? existing.type,
          initialBalance: patch.initialBalance ?? existing.initialBalance,
          color: sanitizeHex(patch.color ?? existing.color),
          updatedAt: serverTimestamp(),
        };
        if (cleanNote) payload.note = cleanNote;
        else if (patch.note !== undefined) payload.note = deleteField();
        await updateDoc(doc(db, path), payload);
        showToast('Dompet diperbarui.', 'success');
      } catch (err) {
        handleFirestoreError(err, OperationType.UPDATE, path);
      }
    },
    [user, cloudState.wallets, showToast],
  );

  const deleteWallet = useCallback(
    async (id: string) => {
      if (!user) {
        setLocalState((prev) => ({
          ...prev,
          wallets: prev.wallets.filter((w) => w.id !== id),
          transactions: prev.transactions.filter((t) => t.walletId !== id && t.toWalletId !== id),
        }));
        showToast('Dompet dihapus.', 'info');
        return;
      }
      const path = `users/${user.uid}/wallets/${id}`;
      try {
        await deleteDoc(doc(db, path));
        showToast('Dompet dihapus.', 'info');
      } catch (err) {
        handleFirestoreError(err, OperationType.DELETE, path);
      }
    },
    [user, showToast],
  );

  const addTransaction = useCallback(
    async (tx: Omit<Transaction, 'id' | 'ownerId' | 'createdAt' | 'updatedAt'>) => {
      const id = generateSafeId('tx');
      const ownerId = user?.uid ?? 'local';
      const amount = Math.max(0.01, Number(tx.amount) || 0);
      const title = sanitizeStr(tx.title, 100) || tx.category;
      const category = sanitizeStr(tx.category, 40) || 'Lainnya';
      const note = sanitizeStr(tx.note, 240);
      const date = sanitizeIsoDate(tx.date);
      const tags = sanitizeTags(tx.tags);

      const record: Transaction = {
        id,
        ownerId,
        type: tx.type,
        amount,
        category: tx.type === 'transfer' ? 'Transfer' : category,
        title,
        ...(note ? { note } : {}),
        date,
        walletId: tx.walletId,
        ...(tx.type === 'transfer' && tx.toWalletId ? { toWalletId: tx.toWalletId } : {}),
        ...(tags.length > 0 ? { tags } : {}),
      };

      if (!user) {
        setLocalState((prev) => ({
          ...prev,
          transactions: [record, ...prev.transactions].sort((a, b) => b.date.localeCompare(a.date)),
        }));
        showToast('Transaksi tercatat.', 'success');
        return;
      }

      const path = `users/${user.uid}/transactions/${id}`;
      try {
        const payload: Record<string, unknown> = {
          ownerId: user.uid,
          type: record.type,
          amount: record.amount,
          category: record.category,
          title: record.title,
          date: record.date,
          walletId: record.walletId,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        };
        if (record.note) payload.note = record.note;
        if (record.type === 'transfer' && record.toWalletId) payload.toWalletId = record.toWalletId;
        if (record.tags && record.tags.length > 0) payload.tags = record.tags;
        await setDoc(doc(db, path), payload);
        showToast('Transaksi tercatat.', 'success');
      } catch (err) {
        handleFirestoreError(err, OperationType.CREATE, path);
      }
    },
    [user, showToast],
  );

  const updateTransaction = useCallback(
    async (id: string, patch: Partial<Omit<Transaction, 'id' | 'ownerId'>>) => {
      if (!user) {
        setLocalState((prev) => ({
          ...prev,
          transactions: prev.transactions
            .map((t) => {
              if (t.id !== id) return t;
              const nextType = patch.type ?? t.type;
              const merged: Transaction = { ...t, ...patch, type: nextType };
              if (nextType !== 'transfer') delete merged.toWalletId;
              return merged;
            })
            .sort((a, b) => b.date.localeCompare(a.date)),
        }));
        showToast('Transaksi diperbarui.', 'success');
        return;
      }
      const existing = cloudState.transactions.find((t) => t.id === id);
      if (!existing) return;
      const path = `users/${user.uid}/transactions/${id}`;
      try {
        const nextType = patch.type ?? existing.type;
        const nextNote = patch.note !== undefined ? sanitizeStr(patch.note, 240) : existing.note;
        const nextTags = patch.tags !== undefined ? sanitizeTags(patch.tags) : existing.tags;
        const payload: Record<string, unknown> = {
          type: nextType,
          amount: Math.max(0.01, Number(patch.amount ?? existing.amount) || 0.01),
          category: nextType === 'transfer' ? 'Transfer' : sanitizeStr(patch.category ?? existing.category, 40) || 'Lainnya',
          title: sanitizeStr(patch.title ?? existing.title, 100) || existing.title,
          date: sanitizeIsoDate(patch.date ?? existing.date),
          walletId: patch.walletId ?? existing.walletId,
          updatedAt: serverTimestamp(),
        };
        if (nextNote) payload.note = nextNote;
        else if (patch.note !== undefined) payload.note = deleteField();

        if (nextType === 'transfer') {
          payload.toWalletId = patch.toWalletId ?? existing.toWalletId;
        } else if (existing.toWalletId) {
          payload.toWalletId = deleteField();
        }

        if (nextTags && nextTags.length > 0) payload.tags = nextTags;
        else if (patch.tags !== undefined && existing.tags) payload.tags = deleteField();

        await updateDoc(doc(db, path), payload);
        showToast('Transaksi diperbarui.', 'success');
      } catch (err) {
        handleFirestoreError(err, OperationType.UPDATE, path);
      }
    },
    [user, cloudState.transactions, showToast],
  );

  const deleteTransaction = useCallback(
    async (id: string) => {
      if (!user) {
        setLocalState((prev) => ({
          ...prev,
          transactions: prev.transactions.filter((t) => t.id !== id),
        }));
        showToast('Transaksi dihapus.', 'info');
        return;
      }
      const path = `users/${user.uid}/transactions/${id}`;
      try {
        await deleteDoc(doc(db, path));
        showToast('Transaksi dihapus.', 'info');
      } catch (err) {
        handleFirestoreError(err, OperationType.DELETE, path);
      }
    },
    [user, showToast],
  );

  const upsertBudget = useCallback(
    async (category: string, monthKey: string, limitAmount: number) => {
      const cleanCat = sanitizeStr(category, 40);
      const cleanMonth = sanitizeMonthKey(monthKey);
      const cleanLimit = Math.max(1, Number(limitAmount) || 0);
      const existing = activeState.budgets.find(
        (b) => b.category === cleanCat && b.monthKey === cleanMonth,
      );

      if (!user) {
        if (existing) {
          setLocalState((prev) => ({
            ...prev,
            budgets: prev.budgets.map((b) =>
              b.id === existing.id ? { ...b, limit: cleanLimit } : b,
            ),
          }));
        } else {
          setLocalState((prev) => ({
            ...prev,
            budgets: [
              ...prev.budgets,
              { id: generateSafeId('bdg'), ownerId: 'local', category: cleanCat, monthKey: cleanMonth, limit: cleanLimit },
            ],
          }));
        }
        showToast(`Anggaran ${cleanCat} disimpan.`, 'success');
        return;
      }

      if (existing) {
        const path = `users/${user.uid}/budgets/${existing.id}`;
        try {
          await updateDoc(doc(db, path), {
            category: cleanCat,
            monthKey: cleanMonth,
            limit: cleanLimit,
            updatedAt: serverTimestamp(),
          });
          showToast(`Anggaran ${cleanCat} diperbarui.`, 'success');
        } catch (err) {
          handleFirestoreError(err, OperationType.UPDATE, path);
        }
      } else {
        const id = generateSafeId('bdg');
        const path = `users/${user.uid}/budgets/${id}`;
        try {
          await setDoc(doc(db, path), {
            ownerId: user.uid,
            category: cleanCat,
            monthKey: cleanMonth,
            limit: cleanLimit,
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp(),
          });
          showToast(`Anggaran ${cleanCat} dibuat.`, 'success');
        } catch (err) {
          handleFirestoreError(err, OperationType.CREATE, path);
        }
      }
    },
    [activeState.budgets, user, showToast],
  );

  const deleteBudget = useCallback(
    async (id: string) => {
      if (!user) {
        setLocalState((prev) => ({ ...prev, budgets: prev.budgets.filter((b) => b.id !== id) }));
        showToast('Anggaran dihapus.', 'info');
        return;
      }
      const path = `users/${user.uid}/budgets/${id}`;
      try {
        await deleteDoc(doc(db, path));
        showToast('Anggaran dihapus.', 'info');
      } catch (err) {
        handleFirestoreError(err, OperationType.DELETE, path);
      }
    },
    [user, showToast],
  );

  const addGoal = useCallback(
    async (goal: Omit<SavingsGoal, 'id' | 'ownerId' | 'createdAt' | 'updatedAt'>) => {
      const id = generateSafeId('goal');
      const ownerId = user?.uid ?? 'local';
      const cleanName = sanitizeStr(goal.name, 60);
      if (!cleanName) return;
      const targetAmount = Math.max(1, Number(goal.targetAmount) || 0);
      const currentAmount = Math.max(0, Number(goal.currentAmount) || 0);
      const color = sanitizeHex(goal.color);
      const deadline = goal.deadline && /^\d{4}-\d{2}-\d{2}$/.test(goal.deadline) ? goal.deadline : undefined;

      const record: SavingsGoal = {
        id,
        ownerId,
        name: cleanName,
        targetAmount,
        currentAmount,
        ...(deadline ? { deadline } : {}),
        color,
      };

      if (!user) {
        setLocalState((prev) => ({ ...prev, goals: [...prev.goals, record] }));
        showToast(`Target "${cleanName}" ditambahkan.`, 'success');
        return;
      }
      const path = `users/${user.uid}/goals/${id}`;
      try {
        const payload: Record<string, unknown> = {
          ownerId: user.uid,
          name: record.name,
          targetAmount: record.targetAmount,
          currentAmount: record.currentAmount,
          color: record.color,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        };
        if (record.deadline) payload.deadline = record.deadline;
        await setDoc(doc(db, path), payload);
        showToast(`Target "${cleanName}" ditambahkan.`, 'success');
      } catch (err) {
        handleFirestoreError(err, OperationType.CREATE, path);
      }
    },
    [user, showToast],
  );

  const updateGoal = useCallback(
    async (id: string, patch: Partial<Omit<SavingsGoal, 'id' | 'ownerId'>>) => {
      if (!user) {
        setLocalState((prev) => ({
          ...prev,
          goals: prev.goals.map((g) => (g.id === id ? { ...g, ...patch } : g)),
        }));
        showToast('Target tabungan diperbarui.', 'success');
        return;
      }
      const existing = cloudState.goals.find((g) => g.id === id);
      if (!existing) return;
      const path = `users/${user.uid}/goals/${id}`;
      try {
        const nextDeadline = patch.deadline !== undefined
          ? (/^\d{4}-\d{2}-\d{2}$/.test(patch.deadline) ? patch.deadline : '')
          : existing.deadline;
        const payload: Record<string, unknown> = {
          name: sanitizeStr(patch.name ?? existing.name, 60) || existing.name,
          targetAmount: Math.max(1, Number(patch.targetAmount ?? existing.targetAmount) || 1),
          currentAmount: Math.max(0, Number(patch.currentAmount ?? existing.currentAmount) || 0),
          color: sanitizeHex(patch.color ?? existing.color),
          updatedAt: serverTimestamp(),
        };
        if (nextDeadline) payload.deadline = nextDeadline;
        else if (patch.deadline !== undefined) payload.deadline = deleteField();
        await updateDoc(doc(db, path), payload);
        showToast('Target tabungan diperbarui.', 'success');
      } catch (err) {
        handleFirestoreError(err, OperationType.UPDATE, path);
      }
    },
    [user, cloudState.goals, showToast],
  );

  const depositGoal = useCallback(
    async (id: string, addAmount: number) => {
      const target = activeState.goals.find((g) => g.id === id);
      if (!target || addAmount <= 0) return;
      const nextAmount = Math.max(0, target.currentAmount + addAmount);
      if (!user) {
        setLocalState((prev) => ({
          ...prev,
          goals: prev.goals.map((g) => (g.id === id ? { ...g, currentAmount: nextAmount } : g)),
        }));
        showToast('Setoran tabungan berhasil dicatat.', 'success');
        return;
      }
      const path = `users/${user.uid}/goals/${id}`;
      try {
        await updateDoc(doc(db, path), {
          currentAmount: nextAmount,
          updatedAt: serverTimestamp(),
        });
        showToast('Setoran tabungan berhasil dicatat.', 'success');
      } catch (err) {
        handleFirestoreError(err, OperationType.UPDATE, path);
      }
    },
    [activeState.goals, user, showToast],
  );

  const deleteGoal = useCallback(
    async (id: string) => {
      if (!user) {
        setLocalState((prev) => ({ ...prev, goals: prev.goals.filter((g) => g.id !== id) }));
        showToast('Target tabungan dihapus.', 'info');
        return;
      }
      const path = `users/${user.uid}/goals/${id}`;
      try {
        await deleteDoc(doc(db, path));
        showToast('Target tabungan dihapus.', 'info');
      } catch (err) {
        handleFirestoreError(err, OperationType.DELETE, path);
      }
    },
    [user, showToast],
  );

  const addDebt = useCallback(
    async (debt: Omit<Debt, 'id' | 'ownerId' | 'createdAt' | 'updatedAt' | 'status'>) => {
      const id = generateSafeId('debt');
      const ownerId = user?.uid ?? 'local';
      const person = sanitizeStr(debt.person, 60);
      if (!person) return;
      const amount = Math.max(1, Number(debt.amount) || 0);
      const paidAmount = Math.min(amount, Math.max(0, Number(debt.paidAmount) || 0));
      const status = paidAmount >= amount ? 'settled' : 'open';
      const dueDate = debt.dueDate && /^\d{4}-\d{2}-\d{2}$/.test(debt.dueDate) ? debt.dueDate : undefined;
      const note = sanitizeStr(debt.note, 160);

      const record: Debt = {
        id,
        ownerId,
        kind: debt.kind,
        person,
        amount,
        paidAmount,
        ...(dueDate ? { dueDate } : {}),
        ...(note ? { note } : {}),
        status,
      };

      if (!user) {
        setLocalState((prev) => ({ ...prev, debts: [...prev.debts, record] }));
        showToast(`Catatan ${debt.kind === 'payable' ? 'hutang' : 'piutang'} disimpan.`, 'success');
        return;
      }
      const path = `users/${user.uid}/debts/${id}`;
      try {
        const payload: Record<string, unknown> = {
          ownerId: user.uid,
          kind: record.kind,
          person: record.person,
          amount: record.amount,
          paidAmount: record.paidAmount,
          status: record.status,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        };
        if (record.dueDate) payload.dueDate = record.dueDate;
        if (record.note) payload.note = record.note;
        await setDoc(doc(db, path), payload);
        showToast(`Catatan ${debt.kind === 'payable' ? 'hutang' : 'piutang'} disimpan.`, 'success');
      } catch (err) {
        handleFirestoreError(err, OperationType.CREATE, path);
      }
    },
    [user, showToast],
  );

  const payDebt = useCallback(
    async (id: string, payAmount: number) => {
      const target = activeState.debts.find((d) => d.id === id);
      if (!target || target.status === 'settled' || payAmount <= 0) return;
      const nextPaid = Math.min(target.amount, target.paidAmount + payAmount);
      const nextStatus = nextPaid >= target.amount ? 'settled' : 'open';

      if (!user) {
        setLocalState((prev) => ({
          ...prev,
          debts: prev.debts.map((d) =>
            d.id === id ? { ...d, paidAmount: nextPaid, status: nextStatus } : d,
          ),
        }));
        showToast(nextStatus === 'settled' ? 'Lunas! Catatan ditutup.' : 'Pembayaran dicatat.', 'success');
        return;
      }
      const path = `users/${user.uid}/debts/${id}`;
      try {
        await updateDoc(doc(db, path), {
          paidAmount: nextPaid,
          status: nextStatus,
          updatedAt: serverTimestamp(),
        });
        showToast(nextStatus === 'settled' ? 'Lunas! Catatan ditutup.' : 'Pembayaran dicatat.', 'success');
      } catch (err) {
        handleFirestoreError(err, OperationType.UPDATE, path);
      }
    },
    [activeState.debts, user, showToast],
  );

  const deleteDebt = useCallback(
    async (id: string) => {
      if (!user) {
        setLocalState((prev) => ({ ...prev, debts: prev.debts.filter((d) => d.id !== id) }));
        showToast('Catatan dihapus.', 'info');
        return;
      }
      const path = `users/${user.uid}/debts/${id}`;
      try {
        await deleteDoc(doc(db, path));
        showToast('Catatan dihapus.', 'info');
      } catch (err) {
        handleFirestoreError(err, OperationType.DELETE, path);
      }
    },
    [user, showToast],
  );

  const addRecurring = useCallback(
    async (bill: Omit<RecurringBill, 'id' | 'ownerId' | 'createdAt' | 'updatedAt'>) => {
      const id = generateSafeId('rec');
      const ownerId = user?.uid ?? 'local';
      const title = sanitizeStr(bill.title, 80);
      if (!title) return;
      const record: RecurringBill = {
        id,
        ownerId,
        title,
        type: bill.type,
        amount: Math.max(1, Number(bill.amount) || 0),
        category: sanitizeStr(bill.category, 40) || 'Tagihan',
        walletId: bill.walletId,
        frequency: bill.frequency,
        nextDate: sanitizeIsoDate(bill.nextDate),
      };

      if (!user) {
        setLocalState((prev) => ({ ...prev, recurring: [...prev.recurring, record] }));
        showToast(`Tagihan rutin "${title}" ditambahkan.`, 'success');
        return;
      }
      const path = `users/${user.uid}/recurring/${id}`;
      try {
        await setDoc(doc(db, path), {
          ownerId: user.uid,
          title: record.title,
          type: record.type,
          amount: record.amount,
          category: record.category,
          walletId: record.walletId,
          frequency: record.frequency,
          nextDate: record.nextDate,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
        showToast(`Tagihan rutin "${title}" ditambahkan.`, 'success');
      } catch (err) {
        handleFirestoreError(err, OperationType.CREATE, path);
      }
    },
    [user, showToast],
  );

  const payRecurring = useCallback(
    async (id: string) => {
      const bill = activeState.recurring.find((r) => r.id === id);
      if (!bill) return;
      await addTransaction({
        type: bill.type,
        amount: bill.amount,
        category: bill.category,
        title: bill.title,
        note: `Pembayaran rutin (${bill.frequency})`,
        date: getTodayIso(),
        walletId: bill.walletId,
        tags: ['rutin'],
      });

      const nextDate = advanceDate(bill.nextDate, bill.frequency);
      if (!user) {
        setLocalState((prev) => ({
          ...prev,
          recurring: prev.recurring.map((r) => (r.id === id ? { ...r, nextDate } : r)),
        }));
        return;
      }
      const path = `users/${user.uid}/recurring/${id}`;
      try {
        await updateDoc(doc(db, path), {
          nextDate,
          updatedAt: serverTimestamp(),
        });
      } catch (err) {
        handleFirestoreError(err, OperationType.UPDATE, path);
      }
    },
    [activeState.recurring, addTransaction, user],
  );

  const deleteRecurring = useCallback(
    async (id: string) => {
      if (!user) {
        setLocalState((prev) => ({ ...prev, recurring: prev.recurring.filter((r) => r.id !== id) }));
        showToast('Tagihan rutin dihapus.', 'info');
        return;
      }
      const path = `users/${user.uid}/recurring/${id}`;
      try {
        await deleteDoc(doc(db, path));
        showToast('Tagihan rutin dihapus.', 'info');
      } catch (err) {
        handleFirestoreError(err, OperationType.DELETE, path);
      }
    },
    [user, showToast],
  );

  const loadSampleData = useCallback(async () => {
    const ownerId = user?.uid ?? 'local';
    const sample = buildSampleData(ownerId);
    if (!user) {
      setLocalState((prev) => ({
        ...prev,
        ...sample,
      }));
      showToast('Data contoh berhasil dimuat.', 'success');
      return;
    }

    try {
      const batch = writeBatch(db);
      for (const w of sample.wallets) {
        batch.set(doc(db, `users/${user.uid}/wallets/${w.id}`), {
          ownerId: user.uid,
          name: w.name,
          type: w.type,
          initialBalance: w.initialBalance,
          color: w.color,
          ...(w.note ? { note: w.note } : {}),
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      }
      for (const tx of sample.transactions) {
        batch.set(doc(db, `users/${user.uid}/transactions/${tx.id}`), {
          ownerId: user.uid,
          type: tx.type,
          amount: tx.amount,
          category: tx.category,
          title: tx.title,
          ...(tx.note ? { note: tx.note } : {}),
          date: tx.date,
          walletId: tx.walletId,
          ...(tx.tags?.length ? { tags: tx.tags } : {}),
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      }
      for (const b of sample.budgets) {
        batch.set(doc(db, `users/${user.uid}/budgets/${b.id}`), {
          ownerId: user.uid,
          category: b.category,
          monthKey: b.monthKey,
          limit: b.limit,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      }
      for (const g of sample.goals) {
        batch.set(doc(db, `users/${user.uid}/goals/${g.id}`), {
          ownerId: user.uid,
          name: g.name,
          targetAmount: g.targetAmount,
          currentAmount: g.currentAmount,
          ...(g.deadline ? { deadline: g.deadline } : {}),
          color: g.color,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      }
      for (const r of sample.recurring) {
        batch.set(doc(db, `users/${user.uid}/recurring/${r.id}`), {
          ownerId: user.uid,
          title: r.title,
          type: r.type,
          amount: r.amount,
          category: r.category,
          walletId: r.walletId,
          frequency: r.frequency,
          nextDate: r.nextDate,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      }
      await batch.commit();
      showToast('Data contoh berhasil disimpan ke akun Anda.', 'success');
    } catch (err) {
      handleFirestoreError(err, OperationType.WRITE, `users/${user.uid}`);
    }
  }, [user, showToast]);

  const migrateLocalToCloud = useCallback(async () => {
    if (!user) return;
    try {
      const batch = writeBatch(db);
      for (const w of localState.wallets.slice(0, 20)) {
        batch.set(doc(db, `users/${user.uid}/wallets/${w.id}`), {
          ownerId: user.uid,
          name: sanitizeStr(w.name, 50),
          type: w.type,
          initialBalance: Number(w.initialBalance) || 0,
          color: sanitizeHex(w.color),
          ...(w.note ? { note: sanitizeStr(w.note, 160) } : {}),
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      }
      for (const tx of localState.transactions.slice(0, 150)) {
        batch.set(doc(db, `users/${user.uid}/transactions/${tx.id}`), {
          ownerId: user.uid,
          type: tx.type,
          amount: Math.max(0.01, Number(tx.amount) || 0.01),
          category: sanitizeStr(tx.category, 40) || 'Lainnya',
          title: sanitizeStr(tx.title, 100) || tx.category,
          ...(tx.note ? { note: sanitizeStr(tx.note, 240) } : {}),
          date: sanitizeIsoDate(tx.date),
          walletId: tx.walletId,
          ...(tx.type === 'transfer' && tx.toWalletId ? { toWalletId: tx.toWalletId } : {}),
          ...(tx.tags?.length ? { tags: sanitizeTags(tx.tags) } : {}),
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      }
      for (const b of localState.budgets.slice(0, 40)) {
        batch.set(doc(db, `users/${user.uid}/budgets/${b.id}`), {
          ownerId: user.uid,
          category: sanitizeStr(b.category, 40),
          monthKey: sanitizeMonthKey(b.monthKey),
          limit: Math.max(1, Number(b.limit) || 1),
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      }
      for (const g of localState.goals.slice(0, 20)) {
        batch.set(doc(db, `users/${user.uid}/goals/${g.id}`), {
          ownerId: user.uid,
          name: sanitizeStr(g.name, 60),
          targetAmount: Math.max(1, Number(g.targetAmount) || 1),
          currentAmount: Math.max(0, Number(g.currentAmount) || 0),
          ...(g.deadline ? { deadline: sanitizeIsoDate(g.deadline) } : {}),
          color: sanitizeHex(g.color),
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      }
      await batch.commit();
      setLocalState(createEmptyState());
      showToast('Data lokal berhasil dipindahkan ke cloud!', 'success');
    } catch (err) {
      handleFirestoreError(err, OperationType.WRITE, `users/${user.uid}`);
    }
  }, [user, localState, showToast]);

  const clearLocalData = useCallback(() => {
    setLocalState((prev) => ({
      ...createEmptyState(),
      preferences: prev.preferences,
    }));
    showToast('Data lokal dibersihkan.', 'info');
  }, [showToast]);

  const importJsonData = useCallback(
    async (rawJson: string): Promise<boolean> => {
      try {
        const parsed = JSON.parse(rawJson) as Partial<FinanceState>;
        if (!Array.isArray(parsed.wallets) || !Array.isArray(parsed.transactions)) {
          showToast('Format cadangan JSON tidak valid.', 'error');
          return false;
        }
        if (!user) {
          setLocalState((prev) => ({
            preferences: { ...prev.preferences, ...(parsed.preferences ?? {}) },
            wallets: parsed.wallets ?? [],
            transactions: parsed.transactions ?? [],
            budgets: Array.isArray(parsed.budgets) ? parsed.budgets : [],
            goals: Array.isArray(parsed.goals) ? parsed.goals : [],
            debts: Array.isArray(parsed.debts) ? parsed.debts : [],
            recurring: Array.isArray(parsed.recurring) ? parsed.recurring : [],
          }));
          showToast('Data cadangan berhasil dipulihkan.', 'success');
          return true;
        }
        const batch = writeBatch(db);
        for (const w of (parsed.wallets ?? []).slice(0, 20)) {
          batch.set(doc(db, `users/${user.uid}/wallets/${generateSafeId('wal')}`), {
            ownerId: user.uid,
            name: sanitizeStr(w.name, 50) || 'Dompet',
            type: w.type,
            initialBalance: Number(w.initialBalance) || 0,
            color: sanitizeHex(w.color),
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp(),
          });
        }
        await batch.commit();
        showToast('Dompet dari cadangan berhasil diimpor. Untuk impor penuh gunakan mode lokal.', 'success');
        return true;
      } catch {
        showToast('Gagal membaca file JSON.', 'error');
        return false;
      }
    },
    [user, showToast],
  );

  const value: FinanceContextValue = {
    user,
    authReady,
    dataLoading,
    syncMode,
    state: activeState,
    selectedMonth,
    setSelectedMonth,
    masked,
    toggleMasked,
    walletBalances,
    totalBalance,
    hasLocalMigrationData,
    toast,
    showToast,
    dismissToast,
    signInGoogle,
    signOutUser,
    migrateLocalToCloud,
    updatePreferences,
    addWallet,
    updateWallet,
    deleteWallet,
    addTransaction,
    updateTransaction,
    deleteTransaction,
    upsertBudget,
    deleteBudget,
    addGoal,
    updateGoal,
    depositGoal,
    deleteGoal,
    addDebt,
    payDebt,
    deleteDebt,
    addRecurring,
    payRecurring,
    deleteRecurring,
    loadSampleData,
    clearLocalData,
    importJsonData,
  };

  return <FinanceContext.Provider value={value}>{children}</FinanceContext.Provider>;
}

export function useFinance(): FinanceContextValue {
  const ctx = useContext(FinanceContext);
  if (!ctx) throw new Error('useFinance must be used inside FinanceProvider');
  return ctx;
}
