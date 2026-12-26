import React from 'react';
import { AlertCircle, RefreshCw } from 'lucide-react';

interface State {
  hasError: boolean;
  message: string;
}

export class ErrorBoundary extends React.Component<{ children: React.ReactNode }, State> {
  constructor(props: { children: React.ReactNode }) {
    super(props);
    this.state = { hasError: false, message: '' };
  }

  static getDerivedStateFromError(error: Error): State {
    let msg = error.message || 'Terjadi kesalahan pada aplikasi.';
    try {
      const parsed = JSON.parse(msg);
      if (parsed?.error) {
        msg = `${parsed.error} (${parsed.operationType ?? 'operasi'} ${parsed.path ?? ''})`;
      }
    } catch {
      // Plain error message
    }
    return { hasError: true, message: msg };
  }

  componentDidCatch(error: Error, info: React.ErrorInfo): void {
    console.error('ErrorBoundary caught:', error, info);
  }

  render() {
    if (this.state.hasError) {
      return (
        <div className="min-h-screen flex items-center justify-center p-6 bg-[var(--md-sys-color-surface)] text-[var(--md-sys-color-on-surface)]">
          <div className="md-card max-w-md w-full p-6 border border-[var(--md-sys-color-outline-variant)]">
            <div className="flex items-center gap-3 text-[var(--md-sys-color-error)] mb-3">
              <AlertCircle className="w-6 h-6 shrink-0" />
              <h2 className="text-lg font-semibold">Terjadi Kendala</h2>
            </div>
            <p className="text-sm text-[var(--md-sys-color-on-surface-variant)] leading-relaxed mb-5 break-words">
              {this.state.message}
            </p>
            <button
              type="button"
              onClick={() => window.location.reload()}
              className="inline-flex items-center justify-center gap-2 px-5 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer whitespace-nowrap"
            >
              <RefreshCw className="w-4 h-4" />
              Muat Ulang
            </button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}
