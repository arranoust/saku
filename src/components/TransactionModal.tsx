import React, { useEffect, useState } from 'react';
import { Trash2, X } from 'lucide-react';
import {
  CURRENCY_META,
  EXPENSE_CATEGORIES,
  INCOME_CATEGORIES,
  getTodayIso,
} from '../constants/finance';
import { useFinance } from '../context/FinanceContext';
import type { Transaction, TransactionType } from '../types/finance';

interface TransactionModalProps {
  open: boolean;
  defaultType?: TransactionType;
  editingTx: Transaction | null;
  onClose: () => void;
  onGoToWallets: () => void;
}

const QUICK_AMOUNTS_IDR = [25000, 50000, 100000, 250000];
const QUICK_AMOUNTS_OTHER = [10, 25, 50, 100];

export function TransactionModal({
  open,
  defaultType = 'expense',
  editingTx,
  onClose,
  onGoToWallets,
}: TransactionModalProps) {
  const { state, addTransaction, updateTransaction, deleteTransaction, showToast } = useFinance();
  const currency = state.preferences.currency;

  const [type, setType] = useState<TransactionType>(defaultType);
  const [amount, setAmount] = useState('');
  const [title, setTitle] = useState('');
  const [category, setCategory] = useState(EXPENSE_CATEGORIES[0].id);
  const [walletId, setWalletId] = useState('');
  const [toWalletId, setToWalletId] = useState('');
  const [date, setDate] = useState(getTodayIso());
  const [note, setNote] = useState('');
  const [tagsText, setTagsText] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open) return;
    if (editingTx) {
      setType(editingTx.type);
      setAmount(String(editingTx.amount));
      setTitle(editingTx.title);
      setCategory(editingTx.category);
      setWalletId(editingTx.walletId);
      setToWalletId(editingTx.toWalletId ?? '');
      setDate(editingTx.date);
      setNote(editingTx.note ?? '');
      setTagsText((editingTx.tags ?? []).join(', '));
    } else {
      setType(defaultType);
      setAmount('');
      setTitle('');
      setCategory(
        defaultType === 'income'
          ? INCOME_CATEGORIES[0].id
          : defaultType === 'transfer'
          ? 'Transfer'
          : EXPENSE_CATEGORIES[0].id,
      );
      setWalletId(state.wallets[0]?.id ?? '');
      setToWalletId(state.wallets[1]?.id ?? state.wallets[0]?.id ?? '');
      setDate(getTodayIso());
      setNote('');
      setTagsText('');
    }
  }, [open, editingTx, defaultType, state.wallets]);

  if (!open) return null;

  const quickPresets = currency === 'IDR' ? QUICK_AMOUNTS_IDR : QUICK_AMOUNTS_OTHER;
  const categories = type === 'income' ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;

  const handleTypeChange = (next: TransactionType) => {
    setType(next);
    if (next === 'income') setCategory(INCOME_CATEGORIES[0].id);
    else if (next === 'expense') setCategory(EXPENSE_CATEGORIES[0].id);
    else setCategory('Transfer');
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const numAmount = Number(amount);
    if (!(numAmount > 0)) {
      showToast('Masukkan nominal lebih dari 0.', 'error');
      return;
    }
    if (!walletId) {
      showToast('Pilih dompet terlebih dahulu.', 'error');
      return;
    }
    if (type === 'transfer' && (!toWalletId || toWalletId === walletId)) {
      showToast('Pilih dompet tujuan yang berbeda untuk transfer.', 'error');
      return;
    }

    const tags = tagsText
      .split(',')
      .map((t) => t.trim().replace(/^#/, ''))
      .filter(Boolean)
      .slice(0, 8);

    setSubmitting(true);
    try {
      const payload = {
        type,
        amount: numAmount,
        category: type === 'transfer' ? 'Transfer' : category,
        title: title.trim() || (type === 'transfer' ? 'Transfer Antar Dompet' : category),
        note: note.trim() || undefined,
        date,
        walletId,
        toWalletId: type === 'transfer' ? toWalletId : undefined,
        tags,
      };
      if (editingTx) {
        await updateTransaction(editingTx.id, payload);
      } else {
        await addTransaction(payload);
      }
      onClose();
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async () => {
    if (!editingTx) return;
    await deleteTransaction(editingTx.id);
    onClose();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/45 backdrop-blur-[2px] p-0 sm:p-4"
      onClick={onClose}
      role="dialog"
      aria-modal="true"
      aria-label={editingTx ? 'Ubah Transaksi' : 'Catat Transaksi'}
    >
      <div
        className="w-full sm:max-w-lg max-h-[92vh] overflow-y-auto bg-[var(--md-sys-color-surface-container-lowest)] dark:bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)] rounded-t-3xl sm:rounded-3xl p-5 sm:p-6 space-y-5 animate-sheet-up"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="sm:hidden w-10 h-1 bg-[var(--md-sys-color-outline-variant)] rounded-full mx-auto -mt-1 mb-2" />

        <div className="flex items-center justify-between gap-3">
          <h2 className="text-lg font-bold tracking-tight">
            {editingTx ? 'Ubah Transaksi' : 'Catat Transaksi'}
          </h2>
          <button
            type="button"
            onClick={onClose}
            aria-label="Tutup dialog"
            className="w-9 h-9 flex items-center justify-center md-shape-md hover:bg-[var(--md-sys-color-surface-container-high)] cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {state.wallets.length === 0 ? (
          <div className="py-6 text-center space-y-4">
            <p className="text-sm text-[var(--md-sys-color-on-surface-variant)]">
              Anda belum memiliki dompet untuk mencatat transaksi.
            </p>
            <button
              type="button"
              onClick={() => {
                onClose();
                onGoToWallets();
              }}
              className="px-5 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] cursor-pointer"
            >
              Buat Dompet Sekarang
            </button>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="space-y-4">
            {/* M3 Segmented Type Picker */}
            <div className="grid grid-cols-3 gap-1 p-1 bg-[var(--md-sys-color-surface-container-high)] md-shape-md">
              {(
                [
                  ['expense', 'Pengeluaran'],
                  ['income', 'Pemasukan'],
                  ['transfer', 'Transfer'],
                ] as const
              ).map(([val, label]) => (
                <button
                  key={val}
                  type="button"
                  onClick={() => handleTypeChange(val)}
                  className={`py-2 text-xs font-semibold md-shape-sm cursor-pointer transition-colors ${
                    type === val
                      ? 'bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)]'
                      : 'text-[var(--md-sys-color-on-surface-variant)]'
                  }`}
                >
                  {label}
                </button>
              ))}
            </div>

            {/* Amount Input */}
            <div className="space-y-2">
              <label className="block text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Nominal ({CURRENCY_META[currency].symbol})
                <input
                  type="number"
                  required
                  min="0.01"
                  step="any"
                  autoFocus
                  value={amount}
                  onChange={(e) => setAmount(e.target.value)}
                  placeholder="0"
                  className="mt-1 w-full px-4 py-3 text-2xl font-bold font-numeric md-shape-md bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)] border border-[var(--md-sys-color-outline-variant)]/60"
                />
              </label>

              <div className="flex flex-wrap gap-1.5">
                {quickPresets.map((preset) => (
                  <button
                    key={preset}
                    type="button"
                    onClick={() => setAmount(String((Number(amount) || 0) + preset))}
                    className="px-2.5 py-1 text-xs font-numeric font-medium md-shape-sm bg-[var(--md-sys-color-surface-container-high)] hover:bg-[var(--md-sys-color-secondary-container)] text-[var(--md-sys-color-on-surface)] cursor-pointer"
                  >
                    +{preset.toLocaleString('id-ID')}
                  </button>
                ))}
              </div>
            </div>

            {/* Title & Date */}
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
              <label className="sm:col-span-2 space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Keterangan
                <input
                  type="text"
                  maxLength={100}
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  placeholder={type === 'transfer' ? 'cth. Pindah saldo ke dompet tunai' : 'cth. Makan siang'}
                  className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)]"
                />
              </label>

              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Tanggal
                <input
                  type="date"
                  required
                  value={date}
                  onChange={(e) => setDate(e.target.value)}
                  className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)]"
                />
              </label>
            </div>

            {/* Wallets & Category */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                {type === 'transfer' ? 'Dari Dompet' : 'Dompet'}
                <select
                  value={walletId}
                  onChange={(e) => setWalletId(e.target.value)}
                  className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)]"
                >
                  {state.wallets.map((w) => (
                    <option key={w.id} value={w.id}>
                      {w.name}
                    </option>
                  ))}
                </select>
              </label>

              {type === 'transfer' ? (
                <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                  Ke Dompet
                  <select
                    value={toWalletId}
                    onChange={(e) => setToWalletId(e.target.value)}
                    className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)]"
                  >
                    {state.wallets.map((w) => (
                      <option key={w.id} value={w.id}>
                        {w.name}
                      </option>
                    ))}
                  </select>
                </label>
              ) : (
                <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                  Kategori
                  <select
                    value={category}
                    onChange={(e) => setCategory(e.target.value)}
                    className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)]"
                  >
                    {categories.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.label}
                      </option>
                    ))}
                  </select>
                </label>
              )}
            </div>

            {/* Optional Note & Tags */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Catatan (opsional)
                <input
                  type="text"
                  maxLength={240}
                  value={note}
                  onChange={(e) => setNote(e.target.value)}
                  placeholder="Detail tambahan"
                  className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)]"
                />
              </label>

              <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
                Tag (pisah koma)
                <input
                  type="text"
                  value={tagsText}
                  onChange={(e) => setTagsText(e.target.value)}
                  placeholder="kantor, makan"
                  className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)]"
                />
              </label>
            </div>

            {/* Actions */}
            <div className="flex items-center justify-between gap-3 pt-2">
              {editingTx ? (
                <button
                  type="button"
                  onClick={handleDelete}
                  className="inline-flex items-center gap-1.5 px-4 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-error-container)] text-[var(--md-sys-color-on-error-container)] md-ripple cursor-pointer"
                >
                  <Trash2 className="w-4 h-4" />
                  Hapus
                </button>
              ) : (
                <button
                  type="button"
                  onClick={onClose}
                  className="px-4 py-2.5 text-sm font-medium md-shape-md text-[var(--md-sys-color-on-surface-variant)] hover:bg-[var(--md-sys-color-surface-container-high)] cursor-pointer"
                >
                  Batal
                </button>
              )}

              <button
                type="submit"
                disabled={submitting}
                className="px-6 py-2.5 text-sm font-semibold md-shape-md bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer disabled:opacity-60 whitespace-nowrap"
              >
                {submitting ? 'Menyimpan...' : editingTx ? 'Simpan Perubahan' : 'Simpan Transaksi'}
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}
