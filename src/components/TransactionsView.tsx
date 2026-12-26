import { useMemo, useState } from 'react';
import {
  ArrowDownLeft,
  ArrowLeftRight,
  ArrowUpRight,
  Copy,
  Download,
  Pencil,
  Plus,
  Search,
  Trash2,
} from 'lucide-react';
import {
  EXPENSE_CATEGORIES,
  INCOME_CATEGORIES,
  formatDateId,
  formatMoney,
  formatMonthLabel,
  getCategoryColor,
} from '../constants/finance';
import { useFinance } from '../context/FinanceContext';
import type { Transaction, TransactionType } from '../types/finance';

interface TransactionsViewProps {
  onOpenNewTx: (defaultType?: TransactionType) => void;
  onEditTx: (tx: Transaction) => void;
}

export function TransactionsView({ onOpenNewTx, onEditTx }: TransactionsViewProps) {
  const { state, selectedMonth, masked, deleteTransaction, addTransaction, showToast } = useFinance();
  const [queryText, setQueryText] = useState('');
  const [typeFilter, setTypeFilter] = useState<'all' | TransactionType>('all');
  const [walletFilter, setWalletFilter] = useState('all');
  const [categoryFilter, setCategoryFilter] = useState('all');
  const [scopeFilter, setScopeFilter] = useState<'month' | 'all'>('month');

  const currency = state.preferences.currency;
  const walletMap = useMemo(
    () => new Map(state.wallets.map((w) => [w.id, w.name])),
    [state.wallets],
  );

  const allCategories = useMemo(() => {
    const set = new Set<string>([
      ...EXPENSE_CATEGORIES.map((c) => c.id),
      ...INCOME_CATEGORIES.map((c) => c.id),
      'Transfer',
    ]);
    return Array.from(set);
  }, []);

  const filtered = useMemo(() => {
    const q = queryText.trim().toLowerCase();
    return state.transactions.filter((tx) => {
      if (scopeFilter === 'month' && !tx.date.startsWith(selectedMonth)) return false;
      if (typeFilter !== 'all' && tx.type !== typeFilter) return false;
      if (walletFilter !== 'all' && tx.walletId !== walletFilter && tx.toWalletId !== walletFilter) return false;
      if (categoryFilter !== 'all' && tx.category !== categoryFilter) return false;
      if (q) {
        const hay = `${tx.title} ${tx.category} ${tx.note ?? ''} ${(tx.tags ?? []).join(' ')}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });
  }, [state.transactions, scopeFilter, selectedMonth, typeFilter, walletFilter, categoryFilter, queryText]);

  const totals = useMemo(() => {
    const income = filtered.filter((t) => t.type === 'income').reduce((s, t) => s + t.amount, 0);
    const expense = filtered.filter((t) => t.type === 'expense').reduce((s, t) => s + t.amount, 0);
    return { income, expense, net: income - expense };
  }, [filtered]);

  const groupedByDate = useMemo(() => {
    const map = new Map<string, Transaction[]>();
    for (const tx of filtered) {
      const list = map.get(tx.date) ?? [];
      list.push(tx);
      map.set(tx.date, list);
    }
    return Array.from(map.entries()).sort((a, b) => b[0].localeCompare(a[0]));
  }, [filtered]);

  const exportCsv = () => {
    const header = ['Tanggal', 'Tipe', 'Judul', 'Kategori', 'Dompet', 'Dompet Tujuan', 'Nominal', 'Catatan', 'Tag'];
    const escape = (v: string | number | undefined) => `"${String(v ?? '').replace(/"/g, '""')}"`;
    const rows = filtered.map((t) => [
      t.date,
      t.type,
      t.title,
      t.category,
      walletMap.get(t.walletId) ?? t.walletId,
      t.toWalletId ? walletMap.get(t.toWalletId) ?? t.toWalletId : '',
      t.amount,
      t.note ?? '',
      (t.tags ?? []).join('; '),
    ].map(escape).join(','));
    const csv = [header.join(','), ...rows].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `saku-transaksi-${scopeFilter === 'month' ? selectedMonth : 'semua'}.csv`;
    a.click();
    URL.revokeObjectURL(url);
    showToast('CSV berhasil diunduh.', 'success');
  };

  const handleDuplicate = async (tx: Transaction) => {
    await addTransaction({
      type: tx.type,
      amount: tx.amount,
      category: tx.category,
      title: `${tx.title} (Salinan)`,
      note: tx.note,
      date: tx.date,
      walletId: tx.walletId,
      toWalletId: tx.toWalletId,
      tags: tx.tags,
    });
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-[var(--md-sys-color-on-surface)]">
            Riwayat Transaksi
          </h1>
          <p className="text-sm text-[var(--md-sys-color-on-surface-variant)] mt-0.5">
            {filtered.length} catatan · {scopeFilter === 'month' ? formatMonthLabel(selectedMonth) : 'Semua waktu'}
          </p>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={exportCsv}
            disabled={filtered.length === 0}
            className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)] hover:bg-[var(--md-sys-color-surface-container-highest)] disabled:opacity-45 md-ripple cursor-pointer whitespace-nowrap"
          >
            <Download className="w-4 h-4" />
            Ekspor CSV
          </button>
          <button
            type="button"
            onClick={() => onOpenNewTx('expense')}
            className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer whitespace-nowrap"
          >
            <Plus className="w-4 h-4" />
            Catat
          </button>
        </div>
      </div>

      {/* Summary Strip */}
      <div className="grid grid-cols-3 gap-3 sm:gap-4">
        <div className="md-card p-4">
          <p className="text-xs text-[var(--md-sys-color-on-surface-variant)]">Total Masuk</p>
          <p className="font-numeric text-sm sm:text-lg font-bold text-[var(--md-sys-color-income)] mt-0.5 truncate">
            +{formatMoney(totals.income, currency, masked)}
          </p>
        </div>
        <div className="md-card p-4">
          <p className="text-xs text-[var(--md-sys-color-on-surface-variant)]">Total Keluar</p>
          <p className="font-numeric text-sm sm:text-lg font-bold text-[var(--md-sys-color-expense)] mt-0.5 truncate">
            -{formatMoney(totals.expense, currency, masked)}
          </p>
        </div>
        <div className="md-card p-4">
          <p className="text-xs text-[var(--md-sys-color-on-surface-variant)]">Selisih</p>
          <p className="font-numeric text-sm sm:text-lg font-bold text-[var(--md-sys-color-on-surface)] mt-0.5 truncate">
            {totals.net >= 0 ? '+' : ''}
            {formatMoney(totals.net, currency, masked)}
          </p>
        </div>
      </div>

      {/* Search & Filter Toolbar */}
      <div className="md-tonal-card p-4 space-y-3">
        <div className="flex flex-col sm:flex-row gap-3">
          <div className="relative flex-1">
            <Search className="w-4 h-4 absolute left-3.5 top-1/2 -translate-y-1/2 text-[var(--md-sys-color-on-surface-variant)]" />
            <input
              type="text"
              value={queryText}
              onChange={(e) => setQueryText(e.target.value)}
              placeholder="Cari judul, kategori, catatan, atau tag..."
              className="w-full pl-10 pr-4 py-2.5 text-sm md-shape-md bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] placeholder:text-[var(--md-sys-color-on-surface-variant)] border border-[var(--md-sys-color-outline-variant)]/60"
            />
          </div>

          <div className="inline-flex bg-[var(--md-sys-color-surface-container-highest)] p-1 md-shape-md self-start">
            <button
              type="button"
              onClick={() => setScopeFilter('month')}
              className={`px-3 py-1.5 text-xs font-medium md-shape-sm whitespace-nowrap cursor-pointer ${
                scopeFilter === 'month'
                  ? 'bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)]'
                  : 'text-[var(--md-sys-color-on-surface-variant)]'
              }`}
            >
              Bulan Ini
            </button>
            <button
              type="button"
              onClick={() => setScopeFilter('all')}
              className={`px-3 py-1.5 text-xs font-medium md-shape-sm whitespace-nowrap cursor-pointer ${
                scopeFilter === 'all'
                  ? 'bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)]'
                  : 'text-[var(--md-sys-color-on-surface-variant)]'
              }`}
            >
              Semua
            </button>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <div className="inline-flex flex-wrap gap-1 bg-[var(--md-sys-color-surface-container-highest)] p-1 md-shape-md">
            {(
              [
                ['all', 'Semua'],
                ['expense', 'Keluar'],
                ['income', 'Masuk'],
                ['transfer', 'Transfer'],
              ] as const
            ).map(([val, label]) => (
              <button
                key={val}
                type="button"
                onClick={() => setTypeFilter(val)}
                className={`px-3 py-1.5 text-xs font-medium md-shape-sm whitespace-nowrap cursor-pointer ${
                  typeFilter === val
                    ? 'bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)]'
                    : 'text-[var(--md-sys-color-on-surface-variant)]'
                }`}
              >
                {label}
              </button>
            ))}
          </div>

          <select
            value={walletFilter}
            onChange={(e) => setWalletFilter(e.target.value)}
            aria-label="Filter dompet"
            className="px-3 py-2 text-xs font-medium md-shape-md bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60 cursor-pointer"
          >
            <option value="all">Semua Dompet</option>
            {state.wallets.map((w) => (
              <option key={w.id} value={w.id}>
                {w.name}
              </option>
            ))}
          </select>

          <select
            value={categoryFilter}
            onChange={(e) => setCategoryFilter(e.target.value)}
            aria-label="Filter kategori"
            className="px-3 py-2 text-xs font-medium md-shape-md bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60 cursor-pointer"
          >
            <option value="all">Semua Kategori</option>
            {allCategories.map((c) => (
              <option key={c} value={c}>
                {c}
              </option>
            ))}
          </select>
        </div>
      </div>

      {/* Grouped Transaction List */}
      {groupedByDate.length === 0 ? (
        <div className="md-card p-10 text-center space-y-2">
          <p className="text-base font-semibold text-[var(--md-sys-color-on-surface)]">
            Tidak ada transaksi ditemukan
          </p>
          <p className="text-sm text-[var(--md-sys-color-on-surface-variant)]">
            Coba ubah filter pencarian atau catat transaksi baru.
          </p>
        </div>
      ) : (
        <div className="space-y-4">
          {groupedByDate.map(([date, rows]) => {
            const dailyNet = rows.reduce(
              (sum, t) => sum + (t.type === 'income' ? t.amount : t.type === 'expense' ? -t.amount : 0),
              0,
            );
            return (
              <div key={date} className="md-card overflow-hidden">
                <div className="px-5 py-2.5 bg-[var(--md-sys-color-surface-container-low)] flex items-center justify-between text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                  <span>{formatDateId(date)}</span>
                  <span className="font-numeric">
                    {dailyNet >= 0 ? '+' : ''}
                    {formatMoney(dailyNet, currency, masked)}
                  </span>
                </div>
                <div className="divide-y divide-[var(--md-sys-color-outline-variant)]/40">
                  {rows.map((tx) => {
                    const color = getCategoryColor(tx.category, tx.type);
                    const fromName = walletMap.get(tx.walletId) ?? 'Dompet';
                    const toName = tx.toWalletId ? walletMap.get(tx.toWalletId) ?? 'Dompet' : '';
                    return (
                      <div
                        key={tx.id}
                        className="px-5 py-3.5 flex items-center justify-between gap-3 hover:bg-[var(--md-sys-color-surface-container)]/60 transition-colors"
                      >
                        <button
                          type="button"
                          onClick={() => onEditTx(tx)}
                          className="flex items-center gap-3 min-w-0 flex-1 text-left cursor-pointer"
                        >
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
                              {tx.category} · {tx.type === 'transfer' ? `${fromName} ke ${toName}` : fromName}
                              {tx.note ? ` · ${tx.note}` : ''}
                              {tx.tags?.length ? ` · #${tx.tags.join(' #')}` : ''}
                            </p>
                          </div>
                        </button>

                        <div className="flex items-center gap-2 shrink-0">
                          <span
                            className={`font-numeric text-sm font-semibold ${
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

                          <div className="hidden sm:flex items-center gap-1 ml-1">
                            <button
                              type="button"
                              onClick={() => onEditTx(tx)}
                              title="Ubah transaksi"
                              aria-label="Ubah transaksi"
                              className="w-8 h-8 flex items-center justify-center md-shape-sm hover:bg-[var(--md-sys-color-surface-container-highest)] text-[var(--md-sys-color-on-surface-variant)] cursor-pointer"
                            >
                              <Pencil className="w-3.5 h-3.5" />
                            </button>
                            <button
                              type="button"
                              onClick={() => handleDuplicate(tx)}
                              title="Duplikat"
                              aria-label="Duplikat transaksi"
                              className="w-8 h-8 flex items-center justify-center md-shape-sm hover:bg-[var(--md-sys-color-surface-container-highest)] text-[var(--md-sys-color-on-surface-variant)] cursor-pointer"
                            >
                              <Copy className="w-3.5 h-3.5" />
                            </button>
                            <button
                              type="button"
                              onClick={() => deleteTransaction(tx.id)}
                              title="Hapus"
                              aria-label="Hapus transaksi"
                              className="w-8 h-8 flex items-center justify-center md-shape-sm hover:bg-[var(--md-sys-color-error-container)] text-[var(--md-sys-color-error)] cursor-pointer"
                            >
                              <Trash2 className="w-3.5 h-3.5" />
                            </button>
                          </div>
                        </div>
                      </div>
                    );
                  })}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
