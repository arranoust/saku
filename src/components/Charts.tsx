import { useState } from 'react';
import { formatCompactMoney, formatMoney } from '../constants/finance';
import type { CurrencyCode } from '../types/finance';

export interface MonthlyBarDatum {
  monthKey: string;
  label: string;
  income: number;
  expense: number;
}

export function CashflowBarChart({
  data,
  currency,
  masked,
}: {
  data: MonthlyBarDatum[];
  currency: CurrencyCode;
  masked: boolean;
}) {
  const [hoverIdx, setHoverIdx] = useState<number | null>(null);
  const maxVal = Math.max(
    1,
    ...data.flatMap((d) => [d.income, d.expense]),
  );

  const hasAnyData = data.some((d) => d.income > 0 || d.expense > 0);
  if (!hasAnyData) {
    return (
      <div className="h-48 flex items-center justify-center text-sm text-[var(--md-sys-color-on-surface-variant)]">
        Belum ada arus kas pada periode ini.
      </div>
    );
  }

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-4 text-xs text-[var(--md-sys-color-on-surface-variant)]">
        <div className="flex items-center gap-4">
          <span className="inline-flex items-center gap-1.5">
            <span className="w-2.5 h-2.5 rounded-sm bg-[var(--md-sys-color-income)]" />
            Pemasukan
          </span>
          <span className="inline-flex items-center gap-1.5">
            <span className="w-2.5 h-2.5 rounded-sm bg-[var(--md-sys-color-expense)]" />
            Pengeluaran
          </span>
        </div>
        {hoverIdx !== null && data[hoverIdx] ? (
          <span className="font-numeric text-[var(--md-sys-color-on-surface)] truncate">
            {data[hoverIdx].label}: +{formatCompactMoney(data[hoverIdx].income, currency)} / -
            {formatCompactMoney(data[hoverIdx].expense, currency)}
          </span>
        ) : (
          <span>6 bulan terakhir</span>
        )}
      </div>

      <div className="grid grid-cols-6 gap-2 sm:gap-4 items-end h-44 pt-2 border-b border-[var(--md-sys-color-outline-variant)]/60">
        {data.map((d, idx) => {
          const incPct = d.income > 0 ? Math.max(6, Math.round((d.income / maxVal) * 100)) : 0;
          const expPct = d.expense > 0 ? Math.max(6, Math.round((d.expense / maxVal) * 100)) : 0;
          const active = hoverIdx === idx;
          return (
            <button
              key={d.monthKey}
              type="button"
              onMouseEnter={() => setHoverIdx(idx)}
              onMouseLeave={() => setHoverIdx(null)}
              onFocus={() => setHoverIdx(idx)}
              onBlur={() => setHoverIdx(null)}
              aria-label={`${d.label}: Pemasukan ${formatMoney(d.income, currency, masked)}, Pengeluaran ${formatMoney(d.expense, currency, masked)}`}
              className={`h-full flex flex-col justify-end items-center gap-1 rounded-t-lg px-1 pt-1 transition-colors cursor-pointer ${
                active ? 'bg-[var(--md-sys-color-surface-container-high)]/60' : ''
              }`}
            >
              <div className="w-full h-36 flex items-end justify-center gap-1 sm:gap-1.5">
                <div
                  className="w-2.5 sm:w-3.5 rounded-t-md bg-[var(--md-sys-color-income)] transition-all duration-200"
                  style={{ height: `${incPct}%` }}
                />
                <div
                  className="w-2.5 sm:w-3.5 rounded-t-md bg-[var(--md-sys-color-expense)] transition-all duration-200"
                  style={{ height: `${expPct}%` }}
                />
              </div>
              <span className="text-[11px] font-medium text-[var(--md-sys-color-on-surface-variant)] pb-2">
                {d.label}
              </span>
            </button>
          );
        })}
      </div>
    </div>
  );
}

export interface CategorySlice {
  category: string;
  amount: number;
  color: string;
  percent: number;
}

export function CategoryDonutChart({
  slices,
  total,
  currency,
  masked,
}: {
  slices: CategorySlice[];
  total: number;
  currency: CurrencyCode;
  masked: boolean;
}) {
  if (slices.length === 0 || total <= 0) {
    return (
      <div className="h-44 flex items-center justify-center text-sm text-[var(--md-sys-color-on-surface-variant)]">
        Belum ada pengeluaran di bulan ini.
      </div>
    );
  }

  const size = 136;
  const stroke = 16;
  const radius = (size - stroke) / 2;
  const circumference = 2 * Math.PI * radius;
  let cumulative = 0;

  return (
    <div className="flex flex-col sm:flex-row items-center gap-6">
      <div className="relative shrink-0" style={{ width: size, height: size }}>
        <svg width={size} height={size} viewBox={`0 0 ${size} ${size}`} className="-rotate-90">
          <circle
            cx={size / 2}
            cy={size / 2}
            r={radius}
            fill="none"
            stroke="var(--md-sys-color-surface-container-highest)"
            strokeWidth={stroke}
          />
          {slices.map((s) => {
            const len = (s.amount / total) * circumference;
            const dashOffset = -cumulative;
            cumulative += len;
            return (
              <circle
                key={s.category}
                cx={size / 2}
                cy={size / 2}
                r={radius}
                fill="none"
                stroke={s.color}
                strokeWidth={stroke}
                strokeDasharray={`${Math.max(0, len - 2)} ${circumference}`}
                strokeDashoffset={dashOffset}
                strokeLinecap="butt"
              />
            );
          })}
        </svg>
        <div className="absolute inset-0 flex flex-col items-center justify-center text-center px-2">
          <span className="text-[11px] text-[var(--md-sys-color-on-surface-variant)]">Total Keluar</span>
          <span className="font-numeric text-xs font-semibold text-[var(--md-sys-color-on-surface)] mt-0.5 truncate max-w-full">
            {masked ? '••••' : formatCompactMoney(total, currency)}
          </span>
        </div>
      </div>

      <div className="w-full space-y-2.5 min-w-0">
        {slices.slice(0, 5).map((s) => (
          <div key={s.category} className="space-y-1">
            <div className="flex items-center justify-between gap-2 text-xs">
              <span className="inline-flex items-center gap-2 min-w-0 text-[var(--md-sys-color-on-surface)]">
                <span
                  className="w-2.5 h-2.5 rounded-sm shrink-0"
                  style={{ backgroundColor: s.color }}
                />
                <span className="truncate font-medium">{s.category}</span>
              </span>
              <span className="font-numeric text-[var(--md-sys-color-on-surface-variant)] shrink-0">
                {s.percent}% · {masked ? '••••' : formatMoney(s.amount, currency)}
              </span>
            </div>
            <div className="h-1.5 rounded-full bg-[var(--md-sys-color-surface-container-highest)] overflow-hidden">
              <div
                className="h-full rounded-full transition-all duration-200"
                style={{ width: `${s.percent}%`, backgroundColor: s.color }}
              />
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
