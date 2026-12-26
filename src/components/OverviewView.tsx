import { useMemo } from 'react';
import {
  ArrowDownLeft,
  ArrowLeftRight,
  ArrowUpRight,
  ChevronLeft,
  ChevronRight,
  Eye,
  EyeOff,
  Plus,
  Sparkles,
  Wallet as WalletIcon,
} from 'lucide-react';
import {
  MONTH_SHORT_ID,
  formatDateId,
  formatMoney,
  formatMonthLabel,
  getCategoryColor,
  shiftMonthKey,
} from '../constants/finance';
import { useFinance } from '../context/FinanceContext';
import type { AppTab, Transaction } from '../types/finance';
import { CashflowBarChart, CategoryDonutChart, type CategorySlice, type MonthlyBarDatum } from './Charts';

interface OverviewViewProps {
  onOpenNewTx: (defaultType?: Transaction['type']) => void;
  onEditTx: (tx: Transaction) => void;
  onNavigate: (tab: AppTab) => void;
}

export function OverviewView({ onOpenNewTx, onEditTx, onNavigate }: OverviewViewProps) {
  const {
    state,
    selectedMonth,
    setSelectedMonth,
    masked,
    toggleMasked,
    walletBalances,
    totalBalance,
    loadSampleData,
    hasLocalMigrationData,
    migrateLocalToCloud,
  } = useFinance();

  const currency = state.preferences.currency;

  const monthTx = useMemo(
    () => state.transactions.filter((t) => t.date.startsWith(selectedMonth)),
    [state.transactions, selectedMonth],
  );

  const monthIncome = useMemo(
    () => monthTx.filter((t) => t.type === 'income').reduce((s, t) => s + t.amount, 0),
    [monthTx],
  );

  const monthExpense = useMemo(
    () => monthTx.filter((t) => t.type === 'expense').reduce((s, t) => s + t.amount, 0),
    [monthTx],
  );

  const netCashflow = monthIncome - monthExpense;
  const savingsRate = monthIncome > 0 ? Math.round(((monthIncome - monthExpense) / monthIncome) * 100) : 0;

  const sixMonthData = useMemo<MonthlyBarDatum[]>(() => {
    const keys: string[] = [];
    for (let i = -5; i <= 0; i++) {
      keys.push(shiftMonthKey(selectedMonth, i));
    }
    return keys.map((key) => {
      const m = Number(key.slice(5, 7));
      const rows = state.transactions.filter((t) => t.date.startsWith(key));
      return {
        monthKey: key,
        label: MONTH_SHORT_ID[(m - 1) % 12],
        income: rows.filter((t) => t.type === 'income').reduce((s, t) => s + t.amount, 0),
        expense: rows.filter((t) => t.type === 'expense').reduce((s, t) => s + t.amount, 0),
      };
    });
  }, [state.transactions, selectedMonth]);

  const categorySlices = useMemo<CategorySlice[]>(() => {
    const totals = new Map<string, number>();
    for (const tx of monthTx) {
      if (tx.type !== 'expense') continue;
      totals.set(tx.category, (totals.get(tx.category) ?? 0) + tx.amount);
    }
    const entries = Array.from(totals.entries()).sort((a, b) => b[1] - a[1]);
    return entries.map(([category, amount]) => ({
      category,
      amount,
      color: getCategoryColor(category, 'expense'),
      percent: monthExpense > 0 ? Math.round((amount / monthExpense) * 100) : 0,
    }));
  }, [monthTx, monthExpense]);

  const monthBudgets = useMemo(
    () => state.budgets.filter((b) => b.monthKey === selectedMonth),
    [state.budgets, selectedMonth],
  );

  const walletMap = useMemo(
    () => new Map(state.wallets.map((w) => [w.id, w.name])),
    [state.wallets],
  );

  const isCompletelyEmpty = state.wallets.length === 0 && state.transactions.length === 0;

  return (
    <div className="space-y-6">
      {/* Header Row & Month Selector */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl sm:text-3xl font-bold tracking-tight text-[var(--md-sys-color-on-surface)] [text-wrap:balance]">
            Halo, {state.preferences.displayName.split(' ')[0]}
          </h1>
          <p className="text-sm text-[var(--md-sys-color-on-surface-variant)] mt-0.5">
            Ringkasan keuangan pribadi · {formatMonthLabel(selectedMonth)}
          </p>
        </div>

        <div className="flex items-center gap-2 self-start sm:self-auto">
          <div className="inline-flex items-center bg-[var(--md-sys-color-surface-container)] md-shape-md p-1">
            <button
              type="button"
              onClick={() => setSelectedMonth(shiftMonthKey(selectedMonth, -1))}
              aria-label="Bulan sebelumnya"
              className="w-9 h-9 flex items-center justify-center md-shape-sm hover:bg-[var(--md-sys-color-surface-container-highest)] text-[var(--md-sys-color-on-surface)] md-ripple cursor-pointer"
            >
              <ChevronLeft className="w-4 h-4" />
            </button>
            <span className="px-3 text-sm font-medium whitespace-nowrap text-[var(--md-sys-color-on-surface)]">
              {formatMonthLabel(selectedMonth)}
            </span>
            <button
              type="button"
              onClick={() => setSelectedMonth(shiftMonthKey(selectedMonth, 1))}
              aria-label="Bulan berikutnya"
              className="w-9 h-9 flex items-center justify-center md-shape-sm hover:bg-[var(--md-sys-color-surface-container-highest)] text-[var(--md-sys-color-on-surface)] md-ripple cursor-pointer"
            >
              <ChevronRight className="w-4 h-4" />
            </button>
          </div>

          <button
            type="button"
            onClick={toggleMasked}
            aria-label={masked ? 'Tampilkan nominal' : 'Sembunyikan nominal'}
            title={masked ? 'Tampilkan nominal' : 'Sembunyikan nominal'}
            className="w-11 h-11 flex items-center justify-center bg-[var(--md-sys-color-surface-container)] md-shape-md hover:bg-[var(--md-sys-color-surface-container-highest)] text-[var(--md-sys-color-on-surface)] md-ripple cursor-pointer shrink-0"
          >
            {masked ? <Eye className="w-4 h-4" /> : <EyeOff className="w-4 h-4" />}
          </button>
        </div>
      </div>

      {/* Migration Banner */}
      {hasLocalMigrationData && (
        <div className="md-shape-lg bg-[var(--md-sys-color-secondary-container)] text-[var(--md-sys-color-on-secondary-container)] p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <p className="text-sm leading-relaxed">
            Ditemukan catatan keuangan lokal di perangkat ini. Pindahkan ke akun cloud Anda?
          </p>
          <button
            type="button"
            onClick={migrateLocalToCloud}
            className="px-4 py-2 text-sm font-medium md-shape-md bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer whitespace-nowrap shrink-0 self-start sm:self-auto"
          >
            Pindahkan ke Cloud
          </button>
        </div>
      )}

      {/* Empty Onboarding State */}
      {isCompletelyEmpty ? (
        <div className="md-tonal-card p-8 sm:p-10 text-center space-y-5">
          <div className="w-14 h-14 mx-auto md-shape-lg bg-[var(--md-sys-color-primary-container)] text-[var(--md-sys-color-on-primary-container)] flex items-center justify-center">
            <WalletIcon className="w-7 h-7" />
          </div>
          <div className="max-w-md mx-auto space-y-2">
            <h2 className="text-xl font-semibold text-[var(--md-sys-color-on-surface)]">
              Mulai catat keuangan Anda
            </h2>
            <p className="text-sm text-[var(--md-sys-color-on-surface-variant)] leading-relaxed">
              Buat dompet pertama Anda, atau muat data contoh ringkas untuk melihat grafik arus kas, anggaran, dan target tabungan secara langsung.
            </p>
          </div>
          <div className="flex flex-wrap items-center justify-center gap-3 pt-1">
            <button
              type="button"
              onClick={() => onNavigate('wallets')}
              className="inline-flex items-center gap-2 px-5 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer whitespace-nowrap"
            >
              <Plus className="w-4 h-4" />
              Buat Dompet Pertama
            </button>
            <button
              type="button"
              onClick={loadSampleData}
              className="inline-flex items-center gap-2 px-5 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-surface-container-highest)] text-[var(--md-sys-color-on-surface)] md-ripple cursor-pointer whitespace-nowrap"
            >
              <Sparkles className="w-4 h-4" />
              Muat Data Contoh
            </button>
          </div>
        </div>
      ) : (
        <>
          {/* Hero Total Balance Card (M3 Primary Container) */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-stretch">
            <div className="lg:col-span-7 md-shape-xl bg-[var(--md-sys-color-primary-container)] text-[var(--md-sys-color-on-primary-container)] p-6 sm:p-7 flex flex-col justify-between gap-6">
              <div className="space-y-1.5">
                <p className="text-sm font-medium opacity-85">Total Saldo Gabungan</p>
                <p className="font-numeric text-3xl sm:text-4xl font-bold tracking-tight">
                  {formatMoney(totalBalance, currency, masked)}
                </p>
                <p className="text-xs opacity-80 pt-1">
                  {state.wallets.length} dompet aktif · {monthTx.length} transaksi di {MONTH_SHORT_ID[Number(selectedMonth.slice(5, 7)) - 1]}
                </p>
              </div>

              <div className="flex flex-wrap items-center gap-2.5">
                <button
                  type="button"
                  onClick={() => onOpenNewTx('expense')}
                  className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer whitespace-nowrap"
                >
                  <ArrowUpRight className="w-4 h-4" />
                  Catat Keluar
                </button>
                <button
                  type="button"
                  onClick={() => onOpenNewTx('income')}
                  className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-surface-container-lowest)]/80 dark:bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)] md-ripple cursor-pointer whitespace-nowrap"
                >
                  <ArrowDownLeft className="w-4 h-4" />
                  Catat Masuk
                </button>
                <button
                  type="button"
                  onClick={() => onOpenNewTx('transfer')}
                  className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-surface-container-lowest)]/60 dark:bg-[var(--md-sys-color-surface-container)]/80 text-[var(--md-sys-color-on-surface)] md-ripple cursor-pointer whitespace-nowrap"
                >
                  <ArrowLeftRight className="w-4 h-4" />
                  Transfer
                </button>
              </div>
            </div>

            {/* Monthly Summary Metrics */}
            <div className="lg:col-span-5 grid grid-cols-2 sm:grid-cols-2 gap-4">
              <div className="md-card p-5 flex flex-col justify-between gap-2">
                <span className="text-xs font-medium text-[var(--md-sys-color-income)] inline-flex items-center gap-1">
                  <ArrowDownLeft className="w-3.5 h-3.5" />
                  Pemasukan
                </span>
                <p className="font-numeric text-lg sm:text-xl font-bold text-[var(--md-sys-color-on-surface)] truncate">
                  {formatMoney(monthIncome, currency, masked)}
                </p>
              </div>

              <div className="md-card p-5 flex flex-col justify-between gap-2">
                <span className="text-xs font-medium text-[var(--md-sys-color-expense)] inline-flex items-center gap-1">
                  <ArrowUpRight className="w-3.5 h-3.5" />
                  Pengeluaran
                </span>
                <p className="font-numeric text-lg sm:text-xl font-bold text-[var(--md-sys-color-on-surface)] truncate">
                  {formatMoney(monthExpense, currency, masked)}
                </p>
              </div>

              <div className="col-span-2 md-card p-5 flex items-center justify-between gap-4">
                <div>
                  <span className="text-xs text-[var(--md-sys-color-on-surface-variant)]">
                    Arus Kas Bersih Bulan Ini
                  </span>
                  <p
                    className={`font-numeric text-xl font-bold mt-0.5 ${
                      netCashflow >= 0
                        ? 'text-[var(--md-sys-color-income)]'
                        : 'text-[var(--md-sys-color-expense)]'
                    }`}
                  >
                    {netCashflow >= 0 ? '+' : ''}
                    {formatMoney(netCashflow, currency, masked)}
                  </p>
                </div>
                <div className="text-right shrink-0">
                  <span className="text-xs text-[var(--md-sys-color-on-surface-variant)]">Rasio Hemat</span>
                  <p className="font-numeric text-lg font-semibold text-[var(--md-sys-color-on-surface)]">
                    {monthIncome > 0 ? `${savingsRate}%` : '—'}
                  </p>
                </div>
              </div>
            </div>
          </div>

          {/* Charts Row */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
            <div className="lg:col-span-7 md-card p-6 space-y-4">
              <div className="flex items-center justify-between gap-4">
                <h2 className="text-base font-semibold text-[var(--md-sys-color-on-surface)]">
                  Tren Arus Kas
                </h2>
                <button
                  type="button"
                  onClick={() => onNavigate('transactions')}
                  className="text-xs font-medium text-[var(--md-sys-color-primary)] hover:underline cursor-pointer whitespace-nowrap"
                >
                  Lihat Riwayat
                </button>
              </div>
              <CashflowBarChart data={sixMonthData} currency={currency} masked={masked} />
            </div>

            <div className="lg:col-span-5 md-card p-6 space-y-4">
              <h2 className="text-base font-semibold text-[var(--md-sys-color-on-surface)]">
                Proporsi Pengeluaran
              </h2>
              <CategoryDonutChart
                slices={categorySlices}
                total={monthExpense}
                currency={currency}
                masked={masked}
              />
            </div>
          </div>

          {/* Bottom Split: Recent Transactions & Wallets + Budget Snapshot */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
            <div className="lg:col-span-7 md-card p-6">
              <div className="flex items-center justify-between gap-4 mb-4">
                <h2 className="text-base font-semibold text-[var(--md-sys-color-on-surface)]">
                  Transaksi Terbaru
                </h2>
                <button
                  type="button"
                  onClick={() => onNavigate('transactions')}
                  className="text-xs font-medium text-[var(--md-sys-color-primary)] hover:underline cursor-pointer whitespace-nowrap"
                >
                  Semua ({state.transactions.length})
                </button>
              </div>

              {monthTx.length === 0 ? (
                <p className="py-10 text-center text-sm text-[var(--md-sys-color-on-surface-variant)]">
                  Belum ada transaksi di {formatMonthLabel(selectedMonth)}.
                </p>
              ) : (
                <div className="divide-y divide-[var(--md-sys-color-outline-variant)]/50">
                  {monthTx.slice(0, 6).map((tx) => {
                    const color = getCategoryColor(tx.category, tx.type);
                    const wName = walletMap.get(tx.walletId) ?? 'Dompet';
                    return (
                      <button
                        key={tx.id}
                        type="button"
                        onClick={() => onEditTx(tx)}
                        className="w-full py-3.5 px-2 -mx-2 flex items-center justify-between gap-3 text-left md-shape-sm hover:bg-[var(--md-sys-color-surface-container)] transition-colors cursor-pointer"
                      >
                        <div className="flex items-center gap-3 min-w-0">
                          <span
                            className="w-9 h-9 md-shape-sm flex items-center justify-center shrink-0 text-white"
                            style={{ backgroundColor: color }}
                          >
                            {tx.type === 'income' ? (
                              <ArrowDownLeft className="w-4 h-4" />
                            ) : tx.type === 'transfer' ? (
                              <ArrowLeftRight className="w-4 h-4" />
                            ) : (
                              <ArrowUpRight className="w-4 h-4" />
                            )}
                          </span>
                          <div className="min-w-0">
                            <p className="text-sm font-medium text-[var(--md-sys-color-on-surface)] truncate">
                              {tx.title}
                            </p>
                            <p className="text-xs text-[var(--md-sys-color-on-surface-variant)] truncate">
                              {tx.category} · {wName} · {formatDateId(tx.date)}
                            </p>
                          </div>
                        </div>
                        <span
                          className={`font-numeric text-sm font-semibold shrink-0 ${
                            tx.type === 'income'
                              ? 'text-[var(--md-sys-color-income)]'
                              : tx.type === 'expense'
                              ? 'text-[var(--md-sys-color-expense)]'
                              : 'text-[var(--md-sys-color-on-surface-variant)]'
                          }`}
                        >
                          {tx.type === 'income' ? '+' : tx.type === 'expense' ? '-' : ''}
                          {formatMoney(tx.amount, currency, masked)}
                        </span>
                      </button>
                    );
                  })}
                </div>
              )}
            </div>

            <div className="lg:col-span-5 space-y-5">
              {/* Wallets Snapshot */}
              <div className="md-card p-6">
                <div className="flex items-center justify-between gap-4 mb-4">
                  <h2 className="text-base font-semibold text-[var(--md-sys-color-on-surface)]">
                    Dompet Anda
                  </h2>
                  <button
                    type="button"
                    onClick={() => onNavigate('wallets')}
                    className="text-xs font-medium text-[var(--md-sys-color-primary)] hover:underline cursor-pointer whitespace-nowrap"
                  >
                    Kelola
                  </button>
                </div>
                <div className="space-y-3">
                  {state.wallets.slice(0, 4).map((w) => (
                    <div key={w.id} className="flex items-center justify-between gap-3">
                      <div className="flex items-center gap-3 min-w-0">
                        <span
                          className="w-3 h-3 rounded-sm shrink-0"
                          style={{ backgroundColor: w.color }}
                        />
                        <span className="text-sm font-medium text-[var(--md-sys-color-on-surface)] truncate">
                          {w.name}
                        </span>
                      </div>
                      <span className="font-numeric text-sm font-semibold text-[var(--md-sys-color-on-surface)] shrink-0">
                        {formatMoney(walletBalances[w.id] ?? 0, currency, masked)}
                      </span>
                    </div>
                  ))}
                </div>
              </div>

              {/* Budgets Snapshot */}
              <div className="md-card p-6">
                <div className="flex items-center justify-between gap-4 mb-4">
                  <h2 className="text-base font-semibold text-[var(--md-sys-color-on-surface)]">
                    Anggaran Bulan Ini
                  </h2>
                  <button
                    type="button"
                    onClick={() => onNavigate('planning')}
                    className="text-xs font-medium text-[var(--md-sys-color-primary)] hover:underline cursor-pointer whitespace-nowrap"
                  >
                    Atur
                  </button>
                </div>
                {monthBudgets.length === 0 ? (
                  <p className="text-sm text-[var(--md-sys-color-on-surface-variant)]">
                    Belum ada batas anggaran di bulan ini.
                  </p>
                ) : (
                  <div className="space-y-3.5">
                    {monthBudgets.slice(0, 3).map((b) => {
                      const spent = monthTx
                        .filter((t) => t.type === 'expense' && t.category === b.category)
                        .reduce((s, t) => s + t.amount, 0);
                      const pct = Math.min(100, Math.round((spent / b.limit) * 100));
                      const over = spent > b.limit;
                      const warn = !over && pct >= 80;
                      return (
                        <div key={b.id} className="space-y-1.5">
                          <div className="flex items-center justify-between gap-2 text-xs">
                            <span className="font-medium text-[var(--md-sys-color-on-surface)] truncate">
                              {b.category}
                            </span>
                            <span
                              className={`font-numeric shrink-0 ${
                                over
                                  ? 'text-[var(--md-sys-color-expense)] font-semibold'
                                  : warn
                                  ? 'text-[var(--md-sys-color-warning)] font-semibold'
                                  : 'text-[var(--md-sys-color-on-surface-variant)]'
                              }`}
                            >
                              {over ? 'Melebihi' : warn ? 'Hampir habis' : `${pct}%`}
                            </span>
                          </div>
                          <div className="h-2 rounded-full bg-[var(--md-sys-color-surface-container-highest)] overflow-hidden">
                            <div
                              className="h-full rounded-full transition-all duration-200"
                              style={{
                                width: `${pct}%`,
                                backgroundColor: over
                                  ? 'var(--md-sys-color-expense)'
                                  : warn
                                  ? 'var(--md-sys-color-warning)'
                                  : 'var(--md-sys-color-primary)',
                              }}
                            />
                          </div>
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
