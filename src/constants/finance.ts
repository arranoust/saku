import type { CurrencyCode, RecurringFrequency, WalletType } from '../types/finance';

export const CURRENCY_META: Record<CurrencyCode, { label: string; locale: string; symbol: string; decimals: number }> = {
  IDR: { label: 'Rupiah (IDR)', locale: 'id-ID', symbol: 'Rp', decimals: 0 },
  USD: { label: 'Dolar AS (USD)', locale: 'en-US', symbol: '$', decimals: 2 },
  EUR: { label: 'Euro (EUR)', locale: 'de-DE', symbol: '€', decimals: 2 },
  SGD: { label: 'Dolar Singapura (SGD)', locale: 'en-SG', symbol: 'S$', decimals: 2 },
  MYR: { label: 'Ringgit (MYR)', locale: 'ms-MY', symbol: 'RM', decimals: 2 },
};

export const WALLET_TYPES: { value: WalletType; label: string }[] = [
  { value: 'cash', label: 'Tunai' },
  { value: 'bank', label: 'Rekening Bank' },
  { value: 'ewallet', label: 'E-Wallet' },
  { value: 'investment', label: 'Investasi' },
  { value: 'credit', label: 'Kartu Kredit' },
];

export const WALLET_COLORS = [
  '#2E6A4F',
  '#0061A4',
  '#6750A4',
  '#9C4132',
  '#006A6A',
  '#7D5800',
  '#4A5568',
  '#AD1457',
];

export interface CategoryMeta {
  id: string;
  label: string;
  color: string;
}

export const EXPENSE_CATEGORIES: CategoryMeta[] = [
  { id: 'Makan & Minum', label: 'Makan & Minum', color: '#D97706' },
  { id: 'Belanja', label: 'Belanja', color: '#0284C7' },
  { id: 'Transportasi', label: 'Transportasi', color: '#0D9488' },
  { id: 'Tagihan', label: 'Tagihan', color: '#DC2626' },
  { id: 'Hunian', label: 'Hunian', color: '#4F46E5' },
  { id: 'Kesehatan', label: 'Kesehatan', color: '#059669' },
  { id: 'Hiburan', label: 'Hiburan', color: '#9333EA' },
  { id: 'Pendidikan', label: 'Pendidikan', color: '#2563EB' },
  { id: 'Keluarga', label: 'Keluarga', color: '#DB2777' },
  { id: 'Lainnya', label: 'Lainnya', color: '#64748B' },
];

export const INCOME_CATEGORIES: CategoryMeta[] = [
  { id: 'Gaji', label: 'Gaji', color: '#16A34A' },
  { id: 'Bonus', label: 'Bonus', color: '#0D9488' },
  { id: 'Usaha', label: 'Usaha', color: '#0284C7' },
  { id: 'Investasi', label: 'Investasi', color: '#4F46E5' },
  { id: 'Hadiah', label: 'Hadiah', color: '#D97706' },
  { id: 'Lainnya', label: 'Lainnya', color: '#64748B' },
];

export const FREQUENCY_LABELS: Record<RecurringFrequency, string> = {
  daily: 'Harian',
  weekly: 'Mingguan',
  monthly: 'Bulanan',
  yearly: 'Tahunan',
};

export const MONTH_NAMES_ID = [
  'Januari', 'Februari', 'Maret', 'April', 'Mei', 'Juni',
  'Juli', 'Agustus', 'September', 'Oktober', 'November', 'Desember',
];

export const MONTH_SHORT_ID = [
  'Jan', 'Feb', 'Mar', 'Apr', 'Mei', 'Jun',
  'Jul', 'Agu', 'Sep', 'Okt', 'Nov', 'Des',
];

export function getCategoryColor(category: string, type: 'income' | 'expense' | 'transfer'): string {
  if (type === 'transfer') return '#4F46E5';
  const list = type === 'income' ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;
  return list.find((c) => c.id === category)?.color ?? '#64748B';
}

export function formatMoney(amount: number, currency: CurrencyCode, masked = false): string {
  if (masked) return `${CURRENCY_META[currency].symbol} ••••••`;
  const meta = CURRENCY_META[currency];
  return new Intl.NumberFormat(meta.locale, {
    style: 'currency',
    currency,
    minimumFractionDigits: meta.decimals,
    maximumFractionDigits: meta.decimals,
  }).format(Number.isFinite(amount) ? amount : 0);
}

export function formatCompactMoney(amount: number, currency: CurrencyCode): string {
  const abs = Math.abs(amount);
  const sign = amount < 0 ? '-' : '';
  const sym = CURRENCY_META[currency].symbol;
  if (abs >= 1_000_000_000) return `${sign}${sym}${(abs / 1_000_000_000).toFixed(1)}M`;
  if (abs >= 1_000_000) return `${sign}${sym}${(abs / 1_000_000).toFixed(1)}jt`;
  if (abs >= 1_000) return `${sign}${sym}${Math.round(abs / 1_000)}rb`;
  return `${sign}${sym}${Math.round(abs)}`;
}

export function getTodayIso(): string {
  const d = new Date();
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

export function getCurrentMonthKey(): string {
  return getTodayIso().slice(0, 7);
}

export function shiftMonthKey(monthKey: string, delta: number): string {
  const [y, m] = monthKey.split('-').map(Number);
  const d = new Date(y, m - 1 + delta, 1);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
}

export function formatMonthLabel(monthKey: string): string {
  const [y, m] = monthKey.split('-').map(Number);
  return `${MONTH_NAMES_ID[(m - 1) % 12]} ${y}`;
}

export function formatDateId(isoDate: string): string {
  const [y, m, d] = isoDate.split('-').map(Number);
  if (!y || !m || !d) return isoDate;
  return `${d} ${MONTH_SHORT_ID[m - 1]} ${y}`;
}

export function advanceDate(isoDate: string, frequency: RecurringFrequency): string {
  const [y, m, d] = isoDate.split('-').map(Number);
  const dt = new Date(y, m - 1, d);
  if (frequency === 'daily') dt.setDate(dt.getDate() + 1);
  else if (frequency === 'weekly') dt.setDate(dt.getDate() + 7);
  else if (frequency === 'monthly') dt.setMonth(dt.getMonth() + 1);
  else dt.setFullYear(dt.getFullYear() + 1);
  return `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}-${String(dt.getDate()).padStart(2, '0')}`;
}

export function generateSafeId(prefix: string): string {
  const rand = Math.random().toString(36).slice(2, 10);
  const ts = Date.now().toString(36);
  return `${prefix}_${ts}_${rand}`.replace(/[^a-zA-Z0-9_-]/g, '').slice(0, 64);
}
