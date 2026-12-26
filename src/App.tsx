import { useState } from 'react';
import {
  CalendarClock,
  Cloud,
  LayoutDashboard,
  ListOrdered,
  LogIn,
  Moon,
  Plus,
  Settings,
  Sun,
  Wallet as WalletIcon,
  X,
} from 'lucide-react';
import { ErrorBoundary } from './components/ErrorBoundary';
import { OverviewView } from './components/OverviewView';
import { PlanningView } from './components/PlanningView';
import { SettingsView } from './components/SettingsView';
import { TransactionModal } from './components/TransactionModal';
import { TransactionsView } from './components/TransactionsView';
import { WalletsView } from './components/WalletsView';
import { FinanceProvider, useFinance } from './context/FinanceContext';
import { resolveIsDark } from './theme/materialYou';
import type { AppTab, Transaction, TransactionType } from './types/finance';

const NAV_ITEMS: { id: AppTab; label: string; icon: typeof LayoutDashboard }[] = [
  { id: 'overview', label: 'Ringkasan', icon: LayoutDashboard },
  { id: 'transactions', label: 'Transaksi', icon: ListOrdered },
  { id: 'wallets', label: 'Dompet', icon: WalletIcon },
  { id: 'planning', label: 'Rencana', icon: CalendarClock },
  { id: 'settings', label: 'Pengaturan', icon: Settings },
];

function SakuShell() {
  const {
    user,
    syncMode,
    dataLoading,
    state,
    toast,
    dismissToast,
    signInGoogle,
    updatePreferences,
  } = useFinance();

  const [tab, setTab] = useState<AppTab>('overview');
  const [modalOpen, setModalOpen] = useState(false);
  const [defaultTxType, setDefaultTxType] = useState<TransactionType>('expense');
  const [editingTx, setEditingTx] = useState<Transaction | null>(null);

  const isDark = resolveIsDark(state.preferences.themeMode);

  const openNewTx = (type: TransactionType = 'expense') => {
    setEditingTx(null);
    setDefaultTxType(type);
    setModalOpen(true);
  };

  const openEditTx = (tx: Transaction) => {
    setEditingTx(tx);
    setDefaultTxType(tx.type);
    setModalOpen(true);
  };

  const toggleThemeQuick = () => {
    updatePreferences({ themeMode: isDark ? 'light' : 'dark' });
  };

  return (
    <div className="min-h-screen flex bg-[var(--md-sys-color-surface)] text-[var(--md-sys-color-on-surface)]">
      {/* Desktop M3 Navigation Rail / Sidebar */}
      <aside className="no-print hidden md:flex md:flex-col md:w-64 lg:w-68 shrink-0 bg-[var(--md-sys-color-surface-container-low)] border-r border-[var(--md-sys-color-outline-variant)]/40 sticky top-0 h-screen p-4 justify-between">
        <div className="space-y-6">
          <div className="px-3 pt-1 flex items-center justify-between">
            <span className="text-xl font-bold tracking-tight text-[var(--md-sys-color-on-surface)] whitespace-nowrap">
              Saku
            </span>
            <button
              type="button"
              onClick={toggleThemeQuick}
              aria-label="Ubah mode terang atau gelap"
              title="Ubah tema"
              className="w-9 h-9 flex items-center justify-center md-shape-md hover:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface-variant)] cursor-pointer"
            >
              {isDark ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
            </button>
          </div>

          {/* M3 Extended FAB */}
          <button
            type="button"
            onClick={() => openNewTx('expense')}
            className="w-full flex items-center justify-center gap-2.5 px-5 py-3.5 text-sm font-semibold md-shape-lg bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer whitespace-nowrap"
          >
            <Plus className="w-5 h-5" />
            Catat Transaksi
          </button>

          {/* Navigation Links */}
          <nav className="space-y-1" aria-label="Navigasi utama">
            {NAV_ITEMS.map(({ id, label, icon: Icon }) => {
              const active = tab === id;
              return (
                <button
                  key={id}
                  type="button"
                  onClick={() => setTab(id)}
                  className={`w-full flex items-center gap-3 px-4 py-3 text-sm font-medium rounded-full transition-colors cursor-pointer whitespace-nowrap ${
                    active
                      ? 'bg-[var(--md-sys-color-secondary-container)] text-[var(--md-sys-color-on-secondary-container)] font-semibold'
                      : 'text-[var(--md-sys-color-on-surface-variant)] hover:bg-[var(--md-sys-color-surface-container)] hover:text-[var(--md-sys-color-on-surface)]'
                  }`}
                >
                  <Icon className="w-5 h-5 shrink-0" />
                  <span>{label}</span>
                </button>
              );
            })}
          </nav>
        </div>

        {/* Account / Sync Footer */}
        <div className="pt-4 border-t border-[var(--md-sys-color-outline-variant)]/40">
          {user ? (
            <button
              type="button"
              onClick={() => setTab('settings')}
              className="w-full flex items-center gap-3 px-3 py-2.5 md-shape-md hover:bg-[var(--md-sys-color-surface-container)] text-left cursor-pointer"
            >
              {user.photoURL ? (
                <img
                  src={user.photoURL}
                  alt={user.displayName ?? 'Akun'}
                  referrerPolicy="no-referrer"
                  className="w-8 h-8 rounded-full object-cover shrink-0"
                />
              ) : (
                <span className="w-8 h-8 rounded-full bg-[var(--md-sys-color-primary-container)] text-[var(--md-sys-color-on-primary-container)] flex items-center justify-center text-xs font-bold shrink-0">
                  {(user.displayName ?? 'S')[0].toUpperCase()}
                </span>
              )}
              <div className="min-w-0">
                <p className="text-xs font-semibold text-[var(--md-sys-color-on-surface)] truncate">
                  {user.displayName ?? 'Akun Google'}
                </p>
                <p className="text-[11px] text-[var(--md-sys-color-on-surface-variant)] truncate">
                  Tersinkronisasi cloud
                </p>
              </div>
            </button>
          ) : (
            <button
              type="button"
              onClick={signInGoogle}
              className="w-full flex items-center justify-center gap-2 px-4 py-2.5 text-xs font-medium md-shape-md bg-[var(--md-sys-color-surface-container)] hover:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] cursor-pointer whitespace-nowrap"
            >
              <LogIn className="w-4 h-4" />
              Masuk Cloud Google
            </button>
          )}
        </div>
      </aside>

      {/* Main Content Area */}
      <div className="flex-1 min-w-0 flex flex-col">
        {/* Mobile Compact Top App Bar (52px) */}
        <header className="no-print md:hidden sticky top-0 z-30 h-[52px] px-4 flex items-center justify-between gap-4 bg-[var(--md-sys-color-surface)]/95 backdrop-blur-md border-b border-[var(--md-sys-color-outline-variant)]/40">
          <span className="text-lg font-bold tracking-tight text-[var(--md-sys-color-on-surface)] whitespace-nowrap shrink-0">
            Saku
          </span>
          <div className="flex items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={toggleThemeQuick}
              aria-label="Ubah tema"
              className="w-10 h-10 flex items-center justify-center md-shape-sm text-[var(--md-sys-color-on-surface-variant)] cursor-pointer"
            >
              {isDark ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
            </button>
            <button
              type="button"
              onClick={() => (user ? setTab('settings') : signInGoogle())}
              aria-label={user ? 'Pengaturan akun' : 'Masuk Google'}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium md-shape-sm bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)] whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Cloud className="w-3.5 h-3.5" />
              {syncMode === 'cloud' ? 'Cloud' : 'Lokal'}
            </button>
          </div>
        </header>

        {/* Scrollable Main Viewport */}
        <main className="flex-1 w-full max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 py-5 sm:py-8 pb-24 md:pb-10">
          {dataLoading ? (
            <div className="space-y-5 animate-pulse">
              <div className="h-10 w-56 bg-[var(--md-sys-color-surface-container)] md-shape-md" />
              <div className="h-44 w-full bg-[var(--md-sys-color-surface-container)] md-shape-xl" />
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
                <div className="h-64 bg-[var(--md-sys-color-surface-container)] md-shape-lg" />
                <div className="h-64 bg-[var(--md-sys-color-surface-container)] md-shape-lg" />
              </div>
            </div>
          ) : tab === 'overview' ? (
            <OverviewView
              onOpenNewTx={openNewTx}
              onEditTx={openEditTx}
              onNavigate={setTab}
            />
          ) : tab === 'transactions' ? (
            <TransactionsView onOpenNewTx={openNewTx} onEditTx={openEditTx} />
          ) : tab === 'wallets' ? (
            <WalletsView />
          ) : tab === 'planning' ? (
            <PlanningView />
          ) : (
            <SettingsView />
          )}
        </main>
      </div>

      {/* Mobile Floating Action Button (Quick Add) */}
      {(tab === 'overview' || tab === 'transactions') && (
        <button
          type="button"
          onClick={() => openNewTx('expense')}
          aria-label="Catat transaksi baru"
          className="no-print md:hidden fixed right-4 bottom-[76px] z-30 w-13 h-13 flex items-center justify-center md-shape-lg bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] shadow-md md-ripple cursor-pointer"
        >
          <Plus className="w-6 h-6" />
        </button>
      )}

      {/* Mobile M3 Bottom Navigation Bar (60px) */}
      <nav
        aria-label="Navigasi bawah"
        className="no-print md:hidden fixed bottom-0 left-0 right-0 z-40 h-[60px] bg-[var(--md-sys-color-surface-container-low)]/95 backdrop-blur-md border-t border-[var(--md-sys-color-outline-variant)]/40 grid grid-cols-5 items-center px-1"
      >
        {NAV_ITEMS.map(({ id, label, icon: Icon }) => {
          const active = tab === id;
          return (
            <button
              key={id}
              type="button"
              onClick={() => setTab(id)}
              className="h-full flex flex-col items-center justify-center gap-0.5 cursor-pointer"
            >
              <span
                className={`px-3.5 py-1 rounded-full transition-colors ${
                  active
                    ? 'bg-[var(--md-sys-color-secondary-container)] text-[var(--md-sys-color-on-secondary-container)]'
                    : 'text-[var(--md-sys-color-on-surface-variant)]'
                }`}
              >
                <Icon className="w-4 h-4" />
              </span>
              <span
                className={`text-[10px] leading-tight truncate max-w-full ${
                  active
                    ? 'font-semibold text-[var(--md-sys-color-on-surface)]'
                    : 'text-[var(--md-sys-color-on-surface-variant)]'
                }`}
              >
                {label}
              </span>
            </button>
          );
        })}
      </nav>

      {/* Transaction Create/Edit Modal */}
      <TransactionModal
        open={modalOpen}
        defaultType={defaultTxType}
        editingTx={editingTx}
        onClose={() => setModalOpen(false)}
        onGoToWallets={() => setTab('wallets')}
      />

      {/* Non-blocking M3 Snackbar / Toast */}
      {toast && (
        <div
          role="status"
          className="no-print fixed bottom-[76px] md:bottom-6 left-1/2 -translate-x-1/2 z-50 max-w-sm w-[calc(100%-2rem)] px-4 py-3 md-shape-md bg-[var(--md-sys-color-on-surface)] text-[var(--md-sys-color-surface)] flex items-center justify-between gap-3 text-sm animate-sheet-up"
        >
          <span className="truncate">{toast.text}</span>
          <button
            type="button"
            onClick={dismissToast}
            aria-label="Tutup notifikasi"
            className="shrink-0 opacity-80 hover:opacity-100 cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      )}
    </div>
  );
}

export default function App() {
  return (
    <ErrorBoundary>
      <FinanceProvider>
        <SakuShell />
      </FinanceProvider>
    </ErrorBoundary>
  );
}
