import React, { useMemo, useState } from 'react';
import { CalendarClock, CheckCircle2, Plus, Trash2 } from 'lucide-react';
import {
  EXPENSE_CATEGORIES,
  FREQUENCY_LABELS,
  INCOME_CATEGORIES,
  formatDateId,
  formatMoney,
  formatMonthLabel,
  getTodayIso,
} from '../constants/finance';
import { useFinance } from '../context/FinanceContext';
import type { DebtKind, RecurringFrequency } from '../types/finance';

export function PlanningView() {
  const {
    state,
    selectedMonth,
    masked,
    upsertBudget,
    deleteBudget,
    addRecurring,
    payRecurring,
    deleteRecurring,
    addDebt,
    payDebt,
    deleteDebt,
  } = useFinance();

  const currency = state.preferences.currency;
  const [sectionTab, setSectionTab] = useState<'budgets' | 'recurring' | 'debts'>('budgets');

  // Budget form
  const [bCategory, setBCategory] = useState(EXPENSE_CATEGORIES[0].id);
  const [bLimit, setBLimit] = useState('');

  // Recurring form
  const [rTitle, setRTitle] = useState('');
  const [rType, setRType] = useState<'expense' | 'income'>('expense');
  const [rAmount, setRAmount] = useState('');
  const [rCategory, setRCategory] = useState('Tagihan');
  const [rWalletId, setRWalletId] = useState(state.wallets[0]?.id ?? '');
  const [rFreq, setRFreq] = useState<RecurringFrequency>('monthly');
  const [rDate, setRDate] = useState(getTodayIso());

  // Debt form
  const [dKind, setDKind] = useState<DebtKind>('payable');
  const [dPerson, setDPerson] = useState('');
  const [dAmount, setDAmount] = useState('');
  const [dDue, setDDue] = useState('');
  const [dNote, setDNote] = useState('');
  const [payMap, setPayMap] = useState<Record<string, string>>({});

  const monthBudgets = useMemo(
    () => state.budgets.filter((b) => b.monthKey === selectedMonth),
    [state.budgets, selectedMonth],
  );

  const monthExpenseByCategory = useMemo(() => {
    const map = new Map<string, number>();
    for (const tx of state.transactions) {
      if (tx.type !== 'expense' || !tx.date.startsWith(selectedMonth)) continue;
      map.set(tx.category, (map.get(tx.category) ?? 0) + tx.amount);
    }
    return map;
  }, [state.transactions, selectedMonth]);

  const walletMap = useMemo(
    () => new Map(state.wallets.map((w) => [w.id, w.name])),
    [state.wallets],
  );

  const handleBudgetSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!(Number(bLimit) > 0)) return;
    await upsertBudget(bCategory, selectedMonth, Number(bLimit));
    setBLimit('');
  };

  const handleRecurringSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const walletId = rWalletId || state.wallets[0]?.id;
    if (!walletId || !rTitle.trim() || !(Number(rAmount) > 0)) return;
    await addRecurring({
      title: rTitle.trim(),
      type: rType,
      amount: Number(rAmount),
      category: rCategory,
      walletId,
      frequency: rFreq,
      nextDate: rDate,
    });
    setRTitle('');
    setRAmount('');
  };

  const handleDebtSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!dPerson.trim() || !(Number(dAmount) > 0)) return;
    await addDebt({
      kind: dKind,
      person: dPerson.trim(),
      amount: Number(dAmount),
      paidAmount: 0,
      dueDate: dDue || undefined,
      note: dNote.trim() || undefined,
    });
    setDPerson('');
    setDAmount('');
    setDDue('');
    setDNote('');
  };

  const totalPayable = state.debts
    .filter((d) => d.kind === 'payable' && d.status === 'open')
    .reduce((s, d) => s + (d.amount - d.paidAmount), 0);

  const totalReceivable = state.debts
    .filter((d) => d.kind === 'receivable' && d.status === 'open')
    .reduce((s, d) => s + (d.amount - d.paidAmount), 0);

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-[var(--md-sys-color-on-surface)]">
            Perencanaan Keuangan
          </h1>
          <p className="text-sm text-[var(--md-sys-color-on-surface-variant)] mt-0.5">
            Anggaran bulanan, tagihan rutin, dan catatan hutang/piutang.
          </p>
        </div>

        <div className="inline-flex bg-[var(--md-sys-color-surface-container)] p-1 md-shape-md self-start">
          {(
            [
              ['budgets', 'Anggaran'],
              ['recurring', 'Tagihan Rutin'],
              ['debts', 'Hutang & Piutang'],
            ] as const
          ).map(([key, label]) => (
            <button
              key={key}
              type="button"
              onClick={() => setSectionTab(key)}
              className={`px-3.5 py-2 text-xs font-medium md-shape-sm whitespace-nowrap cursor-pointer ${
                sectionTab === key
                  ? 'bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)]'
                  : 'text-[var(--md-sys-color-on-surface-variant)] hover:text-[var(--md-sys-color-on-surface)]'
              }`}
            >
              {label}
            </button>
          ))}
        </div>
      </div>

      {/* Budgets Tab */}
      {sectionTab === 'budgets' && (
        <div className="space-y-5">
          <form onSubmit={handleBudgetSubmit} className="md-tonal-card p-5 flex flex-col sm:flex-row gap-3 items-end">
            <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)] flex-1 w-full">
              Kategori ({formatMonthLabel(selectedMonth)})
              <select
                value={bCategory}
                onChange={(e) => setBCategory(e.target.value)}
                className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
              >
                {EXPENSE_CATEGORIES.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.label}
                  </option>
                ))}
              </select>
            </label>

            <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)] flex-1 w-full">
              Batas Anggaran
              <input
                type="number"
                min="1"
                required
                step="any"
                value={bLimit}
                onChange={(e) => setBLimit(e.target.value)}
                placeholder="cth. 1500000"
                className="w-full px-3 py-2.5 text-sm font-numeric md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
              />
            </label>

            <button
              type="submit"
              className="inline-flex items-center justify-center gap-2 px-5 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer whitespace-nowrap w-full sm:w-auto"
            >
              <Plus className="w-4 h-4" />
              Simpan Batas
            </button>
          </form>

          {monthBudgets.length === 0 ? (
            <div className="md-card p-8 text-center text-sm text-[var(--md-sys-color-on-surface-variant)]">
              Belum ada anggaran untuk {formatMonthLabel(selectedMonth)}. Tetapkan batas pengeluaran agar tetap terkendali.
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {monthBudgets.map((b) => {
                const spent = monthExpenseByCategory.get(b.category) ?? 0;
                const pct = Math.min(100, Math.round((spent / b.limit) * 100));
                const over = spent > b.limit;
                const warn = !over && pct >= 80;
                const remaining = b.limit - spent;
                return (
                  <div key={b.id} className="md-card p-5 space-y-3">
                    <div className="flex items-start justify-between gap-3">
                      <div>
                        <p className="text-base font-semibold text-[var(--md-sys-color-on-surface)]">
                          {b.category}
                        </p>
                        <p
                          className={`text-xs mt-0.5 font-medium ${
                            over
                              ? 'text-[var(--md-sys-color-expense)]'
                              : warn
                              ? 'text-[var(--md-sys-color-warning)]'
                              : 'text-[var(--md-sys-color-income)]'
                          }`}
                        >
                          {over
                            ? `Melebihi anggaran ${formatMoney(Math.abs(remaining), currency, masked)}`
                            : warn
                            ? `Hampir habis · sisa ${formatMoney(remaining, currency, masked)}`
                            : `Aman · sisa ${formatMoney(remaining, currency, masked)}`}
                        </p>
                      </div>
                      <button
                        type="button"
                        onClick={() => deleteBudget(b.id)}
                        aria-label={`Hapus anggaran ${b.category}`}
                        className="w-8 h-8 flex items-center justify-center md-shape-sm hover:bg-[var(--md-sys-color-error-container)] text-[var(--md-sys-color-on-surface-variant)] hover:text-[var(--md-sys-color-error)] cursor-pointer"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>

                    <div className="h-2.5 rounded-full bg-[var(--md-sys-color-surface-container-highest)] overflow-hidden">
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

                    <div className="flex items-center justify-between text-xs font-numeric text-[var(--md-sys-color-on-surface-variant)]">
                      <span>Terpakai {formatMoney(spent, currency, masked)}</span>
                      <span>Batas {formatMoney(b.limit, currency, masked)}</span>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {/* Recurring Bills Tab */}
      {sectionTab === 'recurring' && (
        <div className="space-y-5">
          {state.wallets.length === 0 ? (
            <div className="md-card p-6 text-sm text-[var(--md-sys-color-on-surface-variant)]">
              Buat minimal satu dompet terlebih dahulu sebelum menambahkan tagihan rutin.
            </div>
          ) : (
            <form onSubmit={handleRecurringSubmit} className="md-tonal-card p-5 space-y-4">
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
                <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                  Nama Tagihan / Jadwal
                  <input
                    type="text"
                    required
                    maxLength={80}
                    value={rTitle}
                    onChange={(e) => setRTitle(e.target.value)}
                    placeholder="cth. Langganan Internet"
                    className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                  />
                </label>

                <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                  Tipe
                  <select
                    value={rType}
                    onChange={(e) => {
                      const val = e.target.value as 'expense' | 'income';
                      setRType(val);
                      setRCategory(val === 'expense' ? 'Tagihan' : INCOME_CATEGORIES[0].id);
                    }}
                    className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                  >
                    <option value="expense">Pengeluaran Rutin</option>
                    <option value="income">Pemasukan Rutin</option>
                  </select>
                </label>

                <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                  Nominal
                  <input
                    type="number"
                    required
                    min="1"
                    step="any"
                    value={rAmount}
                    onChange={(e) => setRAmount(e.target.value)}
                    placeholder="350000"
                    className="w-full px-3 py-2.5 text-sm font-numeric md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                  />
                </label>

                <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                  Kategori
                  <select
                    value={rCategory}
                    onChange={(e) => setRCategory(e.target.value)}
                    className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                  >
                    {(rType === 'expense' ? EXPENSE_CATEGORIES : INCOME_CATEGORIES).map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.label}
                      </option>
                    ))}
                  </select>
                </label>

                <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                  Dompet
                  <select
                    value={rWalletId || state.wallets[0]?.id || ''}
                    onChange={(e) => setRWalletId(e.target.value)}
                    className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                  >
                    {state.wallets.map((w) => (
                      <option key={w.id} value={w.id}>
                        {w.name}
                      </option>
                    ))}
                  </select>
                </label>

                <div className="grid grid-cols-2 gap-2">
                  <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                    Siklus
                    <select
                      value={rFreq}
                      onChange={(e) => setRFreq(e.target.value as RecurringFrequency)}
                      className="w-full px-2.5 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                    >
                      {Object.entries(FREQUENCY_LABELS).map(([k, v]) => (
                        <option key={k} value={k}>
                          {v}
                        </option>
                      ))}
                    </select>
                  </label>

                  <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                    Berikutnya
                    <input
                      type="date"
                      value={rDate}
                      onChange={(e) => setRDate(e.target.value)}
                      className="w-full px-2 py-2.5 text-xs md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                    />
                  </label>
                </div>
              </div>

              <div className="flex justify-end">
                <button
                  type="submit"
                  className="inline-flex items-center gap-2 px-5 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer whitespace-nowrap"
                >
                  <Plus className="w-4 h-4" />
                  Tambah Tagihan Rutin
                </button>
              </div>
            </form>
          )}

          {state.recurring.length === 0 ? (
            <div className="md-card p-8 text-center text-sm text-[var(--md-sys-color-on-surface-variant)]">
              Belum ada jadwal tagihan rutin atau langganan.
            </div>
          ) : (
            <div className="md-card divide-y divide-[var(--md-sys-color-outline-variant)]/50">
              {state.recurring.map((bill) => (
                <div key={bill.id} className="p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                  <div className="flex items-start gap-3 min-w-0">
                    <span className="w-10 h-10 md-shape-sm bg-[var(--md-sys-color-tertiary-container)] text-[var(--md-sys-color-on-tertiary-container)] flex items-center justify-center shrink-0">
                      <CalendarClock className="w-5 h-5" />
                    </span>
                    <div className="min-w-0">
                      <p className="text-sm font-semibold text-[var(--md-sys-color-on-surface)] truncate">
                        {bill.title}
                      </p>
                      <p className="text-xs text-[var(--md-sys-color-on-surface-variant)] mt-0.5">
                        {FREQUENCY_LABELS[bill.frequency]} · {bill.category} · {walletMap.get(bill.walletId) ?? 'Dompet'} · Jatuh tempo {formatDateId(bill.nextDate)}
                      </p>
                    </div>
                  </div>
                  <div className="flex items-center gap-2 shrink-0 self-end sm:self-auto">
                    <span
                      className={`font-numeric text-sm font-bold mr-2 ${
                        bill.type === 'income'
                          ? 'text-[var(--md-sys-color-income)]'
                          : 'text-[var(--md-sys-color-expense)]'
                      }`}
                    >
                      {bill.type === 'income' ? '+' : '-'}
                      {formatMoney(bill.amount, currency, masked)}
                    </span>
                    <button
                      type="button"
                      onClick={() => payRecurring(bill.id)}
                      className="px-3.5 py-2 text-xs font-medium md-shape-sm bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer whitespace-nowrap"
                    >
                      Catat Sekarang
                    </button>
                    <button
                      type="button"
                      onClick={() => deleteRecurring(bill.id)}
                      aria-label={`Hapus ${bill.title}`}
                      className="w-8 h-8 flex items-center justify-center md-shape-sm hover:bg-[var(--md-sys-color-error-container)] text-[var(--md-sys-color-on-surface-variant)] hover:text-[var(--md-sys-color-error)] cursor-pointer"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* Debts & Receivables Tab */}
      {sectionTab === 'debts' && (
        <div className="space-y-5">
          <div className="grid grid-cols-2 gap-4">
            <div className="md-card p-5">
              <p className="text-xs text-[var(--md-sys-color-on-surface-variant)]">Total Hutang (Belum Lunas)</p>
              <p className="font-numeric text-lg sm:text-xl font-bold text-[var(--md-sys-color-expense)] mt-1">
                {formatMoney(totalPayable, currency, masked)}
              </p>
            </div>
            <div className="md-card p-5">
              <p className="text-xs text-[var(--md-sys-color-on-surface-variant)]">Total Piutang (Belum Diterima)</p>
              <p className="font-numeric text-lg sm:text-xl font-bold text-[var(--md-sys-color-income)] mt-1">
                {formatMoney(totalReceivable, currency, masked)}
              </p>
            </div>
          </div>

          <form onSubmit={handleDebtSubmit} className="md-tonal-card p-5 space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Jenis
                <select
                  value={dKind}
                  onChange={(e) => setDKind(e.target.value as DebtKind)}
                  className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                >
                  <option value="payable">Hutang Saya</option>
                  <option value="receivable">Piutang Orang</option>
                </select>
              </label>

              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Nama Pihak
                <input
                  type="text"
                  required
                  maxLength={60}
                  value={dPerson}
                  onChange={(e) => setDPerson(e.target.value)}
                  placeholder="cth. Budi"
                  className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                />
              </label>

              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Nominal
                <input
                  type="number"
                  required
                  min="1"
                  step="any"
                  value={dAmount}
                  onChange={(e) => setDAmount(e.target.value)}
                  placeholder="500000"
                  className="w-full px-3 py-2.5 text-sm font-numeric md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                />
              </label>

              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Jatuh Tempo
                <input
                  type="date"
                  value={dDue}
                  onChange={(e) => setDDue(e.target.value)}
                  className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                />
              </label>

              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Catatan
                <input
                  type="text"
                  maxLength={160}
                  value={dNote}
                  onChange={(e) => setDNote(e.target.value)}
                  placeholder="Opsional"
                  className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container-high)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                />
              </label>
            </div>
            <div className="flex justify-end">
              <button
                type="submit"
                className="inline-flex items-center gap-2 px-5 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer whitespace-nowrap"
              >
                <Plus className="w-4 h-4" />
                Simpan Catatan
              </button>
            </div>
          </form>

          {state.debts.length === 0 ? (
            <div className="md-card p-8 text-center text-sm text-[var(--md-sys-color-on-surface-variant)]">
              Tidak ada catatan hutang atau piutang.
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {state.debts.map((d) => {
                const remain = Math.max(0, d.amount - d.paidAmount);
                const settled = d.status === 'settled';
                const pct = Math.min(100, Math.round((d.paidAmount / d.amount) * 100));
                return (
                  <div key={d.id} className="md-card p-5 space-y-3.5">
                    <div className="flex items-start justify-between gap-3">
                      <div className="min-w-0">
                        <p className="text-base font-semibold text-[var(--md-sys-color-on-surface)] truncate">
                          {d.person}
                        </p>
                        <p className="text-xs text-[var(--md-sys-color-on-surface-variant)] mt-0.5">
                          {d.kind === 'payable' ? 'Hutang saya' : 'Piutang orang'} ·{' '}
                          {settled ? 'Lunas' : `Sisa ${formatMoney(remain, currency, masked)}`}
                          {d.dueDate ? ` · Tempo ${formatDateId(d.dueDate)}` : ''}
                        </p>
                      </div>
                      <button
                        type="button"
                        onClick={() => deleteDebt(d.id)}
                        aria-label={`Hapus catatan ${d.person}`}
                        className="w-8 h-8 flex items-center justify-center md-shape-sm hover:bg-[var(--md-sys-color-error-container)] text-[var(--md-sys-color-on-surface-variant)] hover:text-[var(--md-sys-color-error)] cursor-pointer shrink-0"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>

                    <div className="h-2 rounded-full bg-[var(--md-sys-color-surface-container-highest)] overflow-hidden">
                      <div
                        className="h-full rounded-full transition-all duration-200"
                        style={{
                          width: `${pct}%`,
                          backgroundColor: settled
                            ? 'var(--md-sys-color-income)'
                            : d.kind === 'payable'
                            ? 'var(--md-sys-color-expense)'
                            : 'var(--md-sys-color-primary)',
                        }}
                      />
                    </div>

                    {settled ? (
                      <p className="inline-flex items-center gap-1.5 text-xs font-medium text-[var(--md-sys-color-income)]">
                        <CheckCircle2 className="w-4 h-4" />
                        Sudah lunas ({formatMoney(d.amount, currency, masked)})
                      </p>
                    ) : (
                      <div className="flex items-center gap-2">
                        <input
                          type="number"
                          min="1"
                          max={remain}
                          step="any"
                          value={payMap[d.id] ?? ''}
                          onChange={(e) => setPayMap((prev) => ({ ...prev, [d.id]: e.target.value }))}
                          placeholder="Cicilan"
                          className="flex-1 min-w-0 px-3 py-2 text-xs font-numeric md-shape-sm bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)]"
                        />
                        <button
                          type="button"
                          onClick={async () => {
                            const amt = Number(payMap[d.id]) || remain;
                            await payDebt(d.id, amt);
                            setPayMap((prev) => ({ ...prev, [d.id]: '' }));
                          }}
                          className="px-3.5 py-2 text-xs font-medium md-shape-sm bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer whitespace-nowrap"
                        >
                          {Number(payMap[d.id]) > 0 ? 'Catat Bayar' : 'Tandai Lunas'}
                        </button>
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
