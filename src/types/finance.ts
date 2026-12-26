import type { CornerStyle, ThemeMode } from '../theme/materialYou';

export type CurrencyCode = 'IDR' | 'USD' | 'EUR' | 'SGD' | 'MYR';
export type WalletType = 'cash' | 'bank' | 'ewallet' | 'credit' | 'investment';
export type TransactionType = 'income' | 'expense' | 'transfer';
export type DebtKind = 'payable' | 'receivable';
export type DebtStatus = 'open' | 'settled';
export type RecurringFrequency = 'daily' | 'weekly' | 'monthly' | 'yearly';

export interface UserPreferences {
  displayName: string;
  email?: string;
  photoURL?: string;
  currency: CurrencyCode;
  seedColor: string;
  themeMode: ThemeMode;
  cornerStyle: CornerStyle;
}

export interface Wallet {
  id: string;
  ownerId: string;
  name: string;
  type: WalletType;
  initialBalance: number;
  color: string;
  note?: string;
  createdAt?: string | number;
  updatedAt?: string | number;
}

export interface Transaction {
  id: string;
  ownerId: string;
  type: TransactionType;
  amount: number;
  category: string;
  title: string;
  note?: string;
  date: string; // YYYY-MM-DD
  walletId: string;
  toWalletId?: string;
  tags?: string[];
  createdAt?: string | number;
  updatedAt?: string | number;
}

export interface Budget {
  id: string;
  ownerId: string;
  category: string;
  monthKey: string; // YYYY-MM
  limit: number;
  createdAt?: string | number;
  updatedAt?: string | number;
}

export interface SavingsGoal {
  id: string;
  ownerId: string;
  name: string;
  targetAmount: number;
  currentAmount: number;
  deadline?: string; // YYYY-MM-DD
  color: string;
  createdAt?: string | number;
  updatedAt?: string | number;
}

export interface Debt {
  id: string;
  ownerId: string;
  kind: DebtKind;
  person: string;
  amount: number;
  paidAmount: number;
  dueDate?: string; // YYYY-MM-DD
  note?: string;
  status: DebtStatus;
  createdAt?: string | number;
  updatedAt?: string | number;
}

export interface RecurringBill {
  id: string;
  ownerId: string;
  title: string;
  type: 'income' | 'expense';
  amount: number;
  category: string;
  walletId: string;
  frequency: RecurringFrequency;
  nextDate: string; // YYYY-MM-DD
  createdAt?: string | number;
  updatedAt?: string | number;
}

export interface FinanceState {
  preferences: UserPreferences;
  wallets: Wallet[];
  transactions: Transaction[];
  budgets: Budget[];
  goals: SavingsGoal[];
  debts: Debt[];
  recurring: RecurringBill[];
}

export type AppTab = 'overview' | 'transactions' | 'wallets' | 'planning' | 'settings';
