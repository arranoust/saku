import React, { useState } from 'react';
import { Plus, Target, Trash2, Wallet as WalletIcon } from 'lucide-react';
import {
  WALLET_COLORS,
  WALLET_TYPES,
  formatDateId,
  formatMoney,
} from '../constants/finance';
import { useFinance } from '../context/FinanceContext';
import type { WalletType } from '../types/finance';

export function WalletsView() {
  const {
    state,
    walletBalances,
    totalBalance,
    masked,
    addWallet,
    deleteWallet,
    addGoal,
    depositGoal,
    deleteGoal,
  } = useFinance();

  const currency = state.preferences.currency;

  const [showWalletForm, setShowWalletForm] = useState(false);
  const [wName, setWName] = useState('');
  const [wType, setWType] = useState<WalletType>('bank');
  const [wBalance, setWBalance] = useState('');
  const [wColor, setWColor] = useState(WALLET_COLORS[0]);
  const [wNote, setWNote] = useState('');

  const [showGoalForm, setShowGoalForm] = useState(false);
  const [gName, setGName] = useState('');
  const [gTarget, setGTarget] = useState('');
  const [gCurrent, setGCurrent] = useState('');
  const [gDeadline, setGDeadline] = useState('');
  const [gColor, setGColor] = useState(WALLET_COLORS[1]);

  const [depositMap, setDepositMap] = useState<Record<string, string>>({});

  const handleAddWallet = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!wName.trim()) return;
    await addWallet({
      name: wName.trim(),
      type: wType,
      initialBalance: Number(wBalance) || 0,
      color: wColor,
      note: wNote.trim() || undefined,
    });
    setWName('');
    setWBalance('');
    setWNote('');
    setShowWalletForm(false);
  };

  const handleAddGoal = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!gName.trim() || !(Number(gTarget) > 0)) return;
    await addGoal({
      name: gName.trim(),
      targetAmount: Number(gTarget),
      currentAmount: Math.max(0, Number(gCurrent) || 0),
      deadline: gDeadline || undefined,
      color: gColor,
    });
    setGName('');
    setGTarget('');
    setGCurrent('');
    setGDeadline('');
    setShowGoalForm(false);
  };

  const handleDeposit = async (goalId: string) => {
    const val = Number(depositMap[goalId]);
    if (!(val > 0)) return;
    await depositGoal(goalId, val);
    setDepositMap((prev) => ({ ...prev, [goalId]: '' }));
  };

  const walletTypeLabel = (t: WalletType) =>
    WALLET_TYPES.find((x) => x.value === t)?.label ?? t;

  return (
    <div className="space-y-8">
      {/* Wallets Section */}
      <section className="space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold tracking-tight text-[var(--md-sys-color-on-surface)]">
              Dompet & Rekening
            </h1>
            <p className="text-sm text-[var(--md-sys-color-on-surface-variant)] mt-0.5">
              Total aset tercatat ·{' '}
              <span className="font-numeric font-semibold text-[var(--md-sys-color-on-surface)]">
                {formatMoney(totalBalance, currency, masked)}
              </span>
            </p>
          </div>
          <button
            type="button"
            onClick={() => setShowWalletForm((v) => !v)}
            className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer whitespace-nowrap self-start sm:self-auto"
          >
            <Plus className="w-4 h-4" />
            {showWalletForm ? 'Tutup Form' : 'Tambah Dompet'}
          </button>
        </div>

        {showWalletForm && (
          <form onSubmit={handleAddWallet} className="md-tonal-card p-5 space-y-4 animate-sheet-up">
            <h2 className="text-base font-semibold text-[var(--md-sys-color-on-surface)]">
              Dompet Baru
            </h2>
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Nama Dompet
                <input
                  type="text"
                  required
                  maxLength={50}
                  value={wName}
                  onChange={(e) => setWName(e.target.value)}
                  placeholder="cth. Bank Mandiri"
                  className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                />
              </label>

              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Jenis
                <select
                  value={wType}
                  onChange={(e) => setWType(e.target.value as WalletType)}
                  className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                >
                  {WALLET_TYPES.map((t) => (
                    <option key={t.value} value={t.value}>
                      {t.label}
                    </option>
                  ))}
                </select>
              </label>

              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Saldo Awal
                <input
                  type="number"
                  step="any"
                  value={wBalance}
                  onChange={(e) => setWBalance(e.target.value)}
                  placeholder="0"
                  className="w-full px-3 py-2.5 text-sm font-numeric md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                />
              </label>

              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Catatan (opsional)
                <input
                  type="text"
                  maxLength={160}
                  value={wNote}
                  onChange={(e) => setWNote(e.target.value)}
                  placeholder="Rekening utama"
                  className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                />
              </label>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-4">
              <div className="flex items-center gap-2">
                <span className="text-xs text-[var(--md-sys-color-on-surface-variant)]">Warna:</span>
                {WALLET_COLORS.map((hex) => (
                  <button
                    key={hex}
                    type="button"
                    aria-label={`Pilih warna ${hex}`}
                    onClick={() => setWColor(hex)}
                    className={`w-7 h-7 rounded-full cursor-pointer transition-transform ${
                      wColor === hex ? 'scale-110 ring-2 ring-offset-2 ring-[var(--md-sys-color-on-surface)]' : ''
                    }`}
                    style={{ backgroundColor: hex }}
                  />
                ))}
              </div>
              <button
                type="submit"
                className="px-5 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer whitespace-nowrap"
              >
                Simpan Dompet
              </button>
            </div>
          </form>
        )}

        {state.wallets.length === 0 ? (
          <div className="md-card p-8 text-center text-sm text-[var(--md-sys-color-on-surface-variant)]">
            Belum ada dompet. Tambahkan rekening bank, dompet tunai, atau e-wallet Anda.
          </div>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {state.wallets.map((w) => {
              const bal = walletBalances[w.id] ?? 0;
              return (
                <div key={w.id} className="md-card p-5 flex flex-col justify-between gap-5">
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex items-center gap-3 min-w-0">
                      <span
                        className="w-10 h-10 md-shape-md flex items-center justify-center text-white shrink-0"
                        style={{ backgroundColor: w.color }}
                      >
                        <WalletIcon className="w-5 h-5" />
                      </span>
                      <div className="min-w-0">
                        <p className="text-base font-semibold text-[var(--md-sys-color-on-surface)] truncate">
                          {w.name}
                        </p>
                        <p className="text-xs text-[var(--md-sys-color-on-surface-variant)] truncate">
                          {walletTypeLabel(w.type)}
                          {w.note ? ` · ${w.note}` : ''}
                        </p>
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => deleteWallet(w.id)}
                      aria-label={`Hapus dompet ${w.name}`}
                      title="Hapus dompet"
                      className="w-8 h-8 flex items-center justify-center md-shape-sm hover:bg-[var(--md-sys-color-error-container)] text-[var(--md-sys-color-on-surface-variant)] hover:text-[var(--md-sys-color-error)] cursor-pointer shrink-0"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>

                  <div>
                    <p className="text-xs text-[var(--md-sys-color-on-surface-variant)]">Saldo Saat Ini</p>
                    <p className="font-numeric text-xl font-bold text-[var(--md-sys-color-on-surface)] mt-0.5 truncate">
                      {formatMoney(bal, currency, masked)}
                    </p>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </section>

      {/* Savings Goals Section */}
      <section className="space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <h2 className="text-xl font-bold tracking-tight text-[var(--md-sys-color-on-surface)]">
              Target Tabungan
            </h2>
            <p className="text-sm text-[var(--md-sys-color-on-surface-variant)] mt-0.5">
              Pantau progres dana darurat, liburan, atau impian Anda.
            </p>
          </div>
          <button
            type="button"
            onClick={() => setShowGoalForm((v) => !v)}
            className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-secondary-container)] text-[var(--md-sys-color-on-secondary-container)] md-ripple cursor-pointer whitespace-nowrap self-start sm:self-auto"
          >
            <Target className="w-4 h-4" />
            {showGoalForm ? 'Tutup Form' : 'Target Baru'}
          </button>
        </div>

        {showGoalForm && (
          <form onSubmit={handleAddGoal} className="md-tonal-card p-5 space-y-4 animate-sheet-up">
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Nama Target
                <input
                  type="text"
                  required
                  maxLength={60}
                  value={gName}
                  onChange={(e) => setGName(e.target.value)}
                  placeholder="cth. Dana Darurat"
                  className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                />
              </label>

              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Nominal Target
                <input
                  type="number"
                  required
                  min="1"
                  step="any"
                  value={gTarget}
                  onChange={(e) => setGTarget(e.target.value)}
                  placeholder="10000000"
                  className="w-full px-3 py-2.5 text-sm font-numeric md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                />
              </label>

              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Terkumpul Saat Ini
                <input
                  type="number"
                  min="0"
                  step="any"
                  value={gCurrent}
                  onChange={(e) => setGCurrent(e.target.value)}
                  placeholder="0"
                  className="w-full px-3 py-2.5 text-sm font-numeric md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                />
              </label>

              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Tenggat (opsional)
                <input
                  type="date"
                  value={gDeadline}
                  onChange={(e) => setGDeadline(e.target.value)}
                  className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                />
              </label>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-4">
              <div className="flex items-center gap-2">
                <span className="text-xs text-[var(--md-sys-color-on-surface-variant)]">Warna:</span>
                {WALLET_COLORS.slice(0, 6).map((hex) => (
                  <button
                    key={hex}
                    type="button"
                    aria-label={`Pilih warna ${hex}`}
                    onClick={() => setGColor(hex)}
                    className={`w-7 h-7 rounded-full cursor-pointer ${
                      gColor === hex ? 'ring-2 ring-offset-2 ring-[var(--md-sys-color-on-surface)]' : ''
                    }`}
                    style={{ backgroundColor: hex }}
                  />
                ))}
              </div>
              <button
                type="submit"
                className="px-5 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer whitespace-nowrap"
              >
                Simpan Target
              </button>
            </div>
          </form>
        )}

        {state.goals.length === 0 ? (
          <div className="md-card p-8 text-center text-sm text-[var(--md-sys-color-on-surface-variant)]">
            Belum ada target tabungan. Buat target untuk menjaga konsistensi menabung.
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {state.goals.map((g) => {
              const pct = Math.min(100, Math.round((g.currentAmount / g.targetAmount) * 100));
              const done = g.currentAmount >= g.targetAmount;
              return (
                <div key={g.id} className="md-card p-5 space-y-4">
                  <div className="flex items-start justify-between gap-3">
                    <div className="min-w-0">
                      <p className="text-base font-semibold text-[var(--md-sys-color-on-surface)] truncate">
                        {g.name}
                      </p>
                      <p className="text-xs text-[var(--md-sys-color-on-surface-variant)] mt-0.5">
                        {done ? 'Tercapai' : `${pct}% tercapai`}
                        {g.deadline ? ` · Target ${formatDateId(g.deadline)}` : ''}
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => deleteGoal(g.id)}
                      aria-label={`Hapus target ${g.name}`}
                      className="w-8 h-8 flex items-center justify-center md-shape-sm hover:bg-[var(--md-sys-color-error-container)] text-[var(--md-sys-color-on-surface-variant)] hover:text-[var(--md-sys-color-error)] cursor-pointer shrink-0"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>

                  <div className="space-y-2">
                    <div className="flex items-baseline justify-between gap-2 text-xs">
                      <span className="font-numeric font-semibold text-[var(--md-sys-color-on-surface)]">
                        {formatMoney(g.currentAmount, currency, masked)}
                      </span>
                      <span className="font-numeric text-[var(--md-sys-color-on-surface-variant)]">
                        dari {formatMoney(g.targetAmount, currency, masked)}
                      </span>
                    </div>
                    <div className="h-2.5 rounded-full bg-[var(--md-sys-color-surface-container-highest)] overflow-hidden">
                      <div
                        className="h-full rounded-full transition-all duration-200"
                        style={{ width: `${pct}%`, backgroundColor: g.color }}
                      />
                    </div>
                  </div>

                  <div className="flex items-center gap-2">
                    <input
                      type="number"
                      min="1"
                      step="any"
                      value={depositMap[g.id] ?? ''}
                      onChange={(e) => setDepositMap((prev) => ({ ...prev, [g.id]: e.target.value }))}
                      placeholder="Nominal setor"
                      className="flex-1 min-w-0 px-3 py-2 text-xs font-numeric md-shape-sm bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)]"
                    />
                    <button
                      type="button"
                      onClick={() => handleDeposit(g.id)}
                      className="px-4 py-2 text-xs font-medium md-shape-sm bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer whitespace-nowrap"
                    >
                      Setor
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </section>
    </div>
  );
}
