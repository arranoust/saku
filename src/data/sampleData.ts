import { getCurrentMonthKey, getTodayIso } from '../constants/finance';
import type { FinanceState, UserPreferences } from '../types/finance';

export const DEFAULT_PREFERENCES: UserPreferences = {
  displayName: 'Pengguna Saku',
  currency: 'IDR',
  seedColor: '#2E6A4F',
  themeMode: 'system',
  cornerStyle: 'standard',
};

export function createEmptyState(): FinanceState {
  return {
    preferences: { ...DEFAULT_PREFERENCES },
    wallets: [],
    transactions: [],
    budgets: [],
    goals: [],
    debts: [],
    recurring: [],
  };
}

/**
 * Compact, realistic Indonesian sample dataset (10 documents total to stay quota-friendly).
 */
export function buildSampleData(ownerId: string): Omit<FinanceState, 'preferences'> {
  const month = getCurrentMonthKey();
  const today = getTodayIso();
  const day = (n: number) => `${month}-${String(Math.min(28, Math.max(1, n))).padStart(2, '0')}`;

  return {
    wallets: [
      {
        id: 'wallet_bca_demo',
        ownerId,
        name: 'Bank BCA',
        type: 'bank',
        initialBalance: 8500000,
        color: '#0061A4',
        note: 'Rekening gaji & tabungan harian',
      },
      {
        id: 'wallet_cash_demo',
        ownerId,
        name: 'Dompet Tunai',
        type: 'cash',
        initialBalance: 750000,
        color: '#2E6A4F',
        note: 'Uang pegangan harian',
      },
    ],
    transactions: [
      {
        id: 'tx_salary_demo',
        ownerId,
        type: 'income',
        amount: 9500000,
        category: 'Gaji',
        title: 'Gaji Bulanan',
        note: 'Transfer payroll kantor',
        date: day(1),
        walletId: 'wallet_bca_demo',
        tags: ['rutin'],
      },
      {
        id: 'tx_food_demo',
        ownerId,
        type: 'expense',
        amount: 185000,
        category: 'Makan & Minum',
        title: 'Belanja dapur & makan siang',
        date: today,
        walletId: 'wallet_cash_demo',
      },
      {
        id: 'tx_bill_demo',
        ownerId,
        type: 'expense',
        amount: 420000,
        category: 'Tagihan',
        title: 'Listrik & internet rumah',
        date: day(5),
        walletId: 'wallet_bca_demo',
        tags: ['tagihan'],
      },
      {
        id: 'tx_transport_demo',
        ownerId,
        type: 'expense',
        amount: 260000,
        category: 'Transportasi',
        title: 'Isi bensin & tol',
        date: day(8),
        walletId: 'wallet_bca_demo',
      },
    ],
    budgets: [
      {
        id: 'budget_food_demo',
        ownerId,
        category: 'Makan & Minum',
        monthKey: month,
        limit: 2000000,
      },
      {
        id: 'budget_transport_demo',
        ownerId,
        category: 'Transportasi',
        monthKey: month,
        limit: 800000,
      },
    ],
    goals: [
      {
        id: 'goal_emergency_demo',
        ownerId,
        name: 'Dana Darurat',
        targetAmount: 25000000,
        currentAmount: 8500000,
        deadline: `${Number(month.slice(0, 4)) + 1}-06-30`,
        color: '#2E6A4F',
      },
    ],
    debts: [],
    recurring: [
      {
        id: 'rec_internet_demo',
        ownerId,
        title: 'Langganan Internet Rumah',
        type: 'expense',
        amount: 320000,
        category: 'Tagihan',
        walletId: 'wallet_bca_demo',
        frequency: 'monthly',
        nextDate: day(25),
      },
    ],
  };
}
