import React, { useRef, useState } from 'react';
import {
  Cloud,
  Download,
  ImagePlus,
  LogIn,
  LogOut,
  Monitor,
  Moon,
  Printer,
  Sparkles,
  Sun,
  Trash2,
  Upload,
} from 'lucide-react';
import { CURRENCY_META } from '../constants/finance';
import { useFinance } from '../context/FinanceContext';
import {
  MATERIAL_YOU_PRESETS,
  extractSeedColorFromImage,
  type CornerStyle,
  type ThemeMode,
} from '../theme/materialYou';
import type { CurrencyCode } from '../types/finance';

export function SettingsView() {
  const {
    user,
    syncMode,
    state,
    updatePreferences,
    signInGoogle,
    signOutUser,
    loadSampleData,
    clearLocalData,
    importJsonData,
    showToast,
  } = useFinance();

  const imgInputRef = useRef<HTMLInputElement | null>(null);
  const jsonInputRef = useRef<HTMLInputElement | null>(null);
  const [extracting, setExtracting] = useState(false);

  const prefs = state.preferences;

  const handleImageColorExtract = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setExtracting(true);
    try {
      const hex = await extractSeedColorFromImage(file);
      await updatePreferences({ seedColor: hex });
      showToast(`Warna Material You diambil dari gambar (${hex}).`, 'success');
    } catch {
      showToast('Gagal mengekstrak warna dari gambar.', 'error');
    } finally {
      setExtracting(false);
      e.target.value = '';
    }
  };

  const handleExportJson = () => {
    const blob = new Blob([JSON.stringify(state, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `saku-backup-${new Date().toISOString().slice(0, 10)}.json`;
    a.click();
    URL.revokeObjectURL(url);
    showToast('Cadangan JSON berhasil diunduh.', 'success');
  };

  const handleImportJson = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const text = await file.text();
    await importJsonData(text);
    e.target.value = '';
  };

  return (
    <div className="space-y-6 max-w-4xl">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-[var(--md-sys-color-on-surface)]">
          Pengaturan & Material You
        </h1>
        <p className="text-sm text-[var(--md-sys-color-on-surface-variant)] mt-0.5">
          Sesuaikan palet warna dinamis, mode tampilan, mata uang, dan sinkronisasi data.
        </p>
      </div>

      {/* Material You Theme Customizer */}
      <section className="md-card p-6 space-y-6">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
          <div>
            <h2 className="text-base font-semibold text-[var(--md-sys-color-on-surface)]">
              Warna Dinamis Material You
            </h2>
            <p className="text-xs text-[var(--md-sys-color-on-surface-variant)] mt-0.5">
              Seluruh permukaan, tombol, dan aksen dihasilkan otomatis dari satu warna dasar.
            </p>
          </div>
          <span className="font-numeric text-xs text-[var(--md-sys-color-on-surface-variant)]">
            Aktif · {prefs.seedColor.toUpperCase()}
          </span>
        </div>

        {/* Live Color Role Preview Swatches */}
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
          <div className="md-shape-md p-3 bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)]">
            <p className="text-xs font-semibold">Primary</p>
            <p className="text-[11px] opacity-80 mt-0.5">Aksi utama</p>
          </div>
          <div className="md-shape-md p-3 bg-[var(--md-sys-color-primary-container)] text-[var(--md-sys-color-on-primary-container)]">
            <p className="text-xs font-semibold">Primary Container</p>
            <p className="text-[11px] opacity-80 mt-0.5">Kartu saldo</p>
          </div>
          <div className="md-shape-md p-3 bg-[var(--md-sys-color-secondary-container)] text-[var(--md-sys-color-on-secondary-container)]">
            <p className="text-xs font-semibold">Secondary</p>
            <p className="text-[11px] opacity-80 mt-0.5">Navigasi aktif</p>
          </div>
          <div className="md-shape-md p-3 bg-[var(--md-sys-color-tertiary-container)] text-[var(--md-sys-color-on-tertiary-container)]">
            <p className="text-xs font-semibold">Tertiary</p>
            <p className="text-[11px] opacity-80 mt-0.5">Sorotan aksen</p>
          </div>
        </div>

        {/* Seed Presets */}
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-2.5">
          {MATERIAL_YOU_PRESETS.map((preset) => {
            const selected = prefs.seedColor.toUpperCase() === preset.hex.toUpperCase();
            return (
              <button
                key={preset.id}
                type="button"
                onClick={() => updatePreferences({ seedColor: preset.hex })}
                className={`p-3 md-shape-md text-left transition-all cursor-pointer border ${
                  selected
                    ? 'border-[var(--md-sys-color-primary)] bg-[var(--md-sys-color-primary-container)]/40'
                    : 'border-[var(--md-sys-color-outline-variant)]/60 bg-[var(--md-sys-color-surface-container-low)] hover:bg-[var(--md-sys-color-surface-container)]'
                }`}
              >
                <span
                  className="block w-8 h-8 rounded-full mb-2"
                  style={{ backgroundColor: preset.hex }}
                />
                <span className="block text-xs font-medium text-[var(--md-sys-color-on-surface)] truncate">
                  {preset.name}
                </span>
              </button>
            );
          })}
        </div>

        {/* Custom Color Picker + Wallpaper Extraction */}
        <div className="flex flex-wrap items-center gap-3 pt-1">
          <label className="inline-flex items-center gap-2.5 px-4 py-2 text-sm font-medium md-shape-md bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)] cursor-pointer hover:bg-[var(--md-sys-color-surface-container-highest)]">
            <input
              type="color"
              value={prefs.seedColor}
              onChange={(e) => updatePreferences({ seedColor: e.target.value })}
              className="w-6 h-6 rounded border-0 bg-transparent cursor-pointer"
            />
            Pilih Warna Kustom
          </label>

          <button
            type="button"
            onClick={() => imgInputRef.current?.click()}
            disabled={extracting}
            className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-secondary-container)] text-[var(--md-sys-color-on-secondary-container)] md-ripple cursor-pointer whitespace-nowrap"
          >
            <ImagePlus className="w-4 h-4" />
            {extracting ? 'Membaca gambar...' : 'Ambil Warna dari Foto'}
          </button>
          <input
            ref={imgInputRef}
            type="file"
            accept="image/*"
            onChange={handleImageColorExtract}
            className="hidden"
          />
        </div>

        {/* Mode & Corner Style */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-5 pt-2 border-t border-[var(--md-sys-color-outline-variant)]/50">
          <div className="space-y-2">
            <p className="text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
              Mode Tema
            </p>
            <div className="inline-flex w-full bg-[var(--md-sys-color-surface-container)] p-1 md-shape-md">
              {(
                [
                  ['light', 'Terang', Sun],
                  ['dark', 'Gelap', Moon],
                  ['system', 'Sistem', Monitor],
                ] as [ThemeMode, string, typeof Sun][]
              ).map(([mode, label, Icon]) => (
                <button
                  key={mode}
                  type="button"
                  onClick={() => updatePreferences({ themeMode: mode })}
                  className={`flex-1 inline-flex items-center justify-center gap-1.5 py-2 text-xs font-medium md-shape-sm cursor-pointer whitespace-nowrap ${
                    prefs.themeMode === mode
                      ? 'bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)]'
                      : 'text-[var(--md-sys-color-on-surface-variant)]'
                  }`}
                >
                  <Icon className="w-3.5 h-3.5" />
                  {label}
                </button>
              ))}
            </div>
          </div>

          <div className="space-y-2">
            <p className="text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
              Bentuk Sudut (M3 Shape)
            </p>
            <div className="inline-flex w-full bg-[var(--md-sys-color-surface-container)] p-1 md-shape-md">
              {(
                [
                  ['minimal', 'Ringkas'],
                  ['standard', 'Standar'],
                  ['expressive', 'Ekspresif'],
                ] as [CornerStyle, string][]
              ).map(([style, label]) => (
                <button
                  key={style}
                  type="button"
                  onClick={() => updatePreferences({ cornerStyle: style })}
                  className={`flex-1 py-2 text-xs font-medium md-shape-sm cursor-pointer whitespace-nowrap ${
                    prefs.cornerStyle === style
                      ? 'bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)]'
                      : 'text-[var(--md-sys-color-on-surface-variant)]'
                  }`}
                >
                  {label}
                </button>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* Profile & Currency */}
      <section className="md-card p-6 space-y-4">
        <h2 className="text-base font-semibold text-[var(--md-sys-color-on-surface)]">
          Profil & Mata Uang
        </h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
            Nama Panggilan
            <input
              type="text"
              maxLength={80}
              value={prefs.displayName}
              onChange={(e) => updatePreferences({ displayName: e.target.value })}
              className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)]"
            />
          </label>
          <label className="space-y-1 text-xs font-medium text-[var(--md-sys-color-on-surface-variant)]">
            Mata Uang Utama
            <select
              value={prefs.currency}
              onChange={(e) => updatePreferences({ currency: e.target.value as CurrencyCode })}
              className="w-full px-3 py-2.5 text-sm md-shape-sm bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)]"
            >
              {(Object.entries(CURRENCY_META) as [CurrencyCode, { label: string }][]).map(([code, m]) => (
                <option key={code} value={code}>
                  {m.label}
                </option>
              ))}
            </select>
          </label>
        </div>
      </section>

      {/* Cloud Account Sync */}
      <section className="md-card p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-start gap-3">
          <span className="w-10 h-10 md-shape-md bg-[var(--md-sys-color-primary-container)] text-[var(--md-sys-color-on-primary-container)] flex items-center justify-center shrink-0">
            <Cloud className="w-5 h-5" />
          </span>
          <div>
            <h2 className="text-base font-semibold text-[var(--md-sys-color-on-surface)]">
              {syncMode === 'cloud' ? 'Tersinkronisasi ke Cloud' : 'Penyimpanan Lokal Perangkat'}
            </h2>
            <p className="text-xs text-[var(--md-sys-color-on-surface-variant)] mt-0.5">
              {user
                ? `${user.displayName ?? 'Akun Google'} · ${user.email ?? ''}`
                : 'Masuk dengan Google agar catatan keuangan Anda aman dan tersinkronisasi lintas perangkat.'}
            </p>
          </div>
        </div>
        {user ? (
          <button
            type="button"
            onClick={signOutUser}
            className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-surface-container-highest)] text-[var(--md-sys-color-on-surface)] md-ripple cursor-pointer whitespace-nowrap self-start sm:self-auto"
          >
            <LogOut className="w-4 h-4" />
            Keluar
          </button>
        ) : (
          <button
            type="button"
            onClick={signInGoogle}
            className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-primary)] text-[var(--md-sys-color-on-primary)] md-ripple cursor-pointer whitespace-nowrap self-start sm:self-auto"
          >
            <LogIn className="w-4 h-4" />
            Masuk dengan Google
          </button>
        )}
      </section>

      {/* Data Tools */}
      <section className="md-card p-6 space-y-4">
        <h2 className="text-base font-semibold text-[var(--md-sys-color-on-surface)]">
          Cadangan, Laporan & Data
        </h2>
        <div className="flex flex-wrap gap-2.5">
          <button
            type="button"
            onClick={handleExportJson}
            className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)] hover:bg-[var(--md-sys-color-surface-container-highest)] md-ripple cursor-pointer whitespace-nowrap"
          >
            <Download className="w-4 h-4" />
            Ekspor Backup JSON
          </button>

          <button
            type="button"
            onClick={() => jsonInputRef.current?.click()}
            className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)] hover:bg-[var(--md-sys-color-surface-container-highest)] md-ripple cursor-pointer whitespace-nowrap"
          >
            <Upload className="w-4 h-4" />
            Impor JSON
          </button>
          <input
            ref={jsonInputRef}
            type="file"
            accept="application/json"
            onChange={handleImportJson}
            className="hidden"
          />

          <button
            type="button"
            onClick={() => window.print()}
            className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-surface-container)] text-[var(--md-sys-color-on-surface)] hover:bg-[var(--md-sys-color-surface-container-highest)] md-ripple cursor-pointer whitespace-nowrap"
          >
            <Printer className="w-4 h-4" />
            Cetak Laporan
          </button>

          <button
            type="button"
            onClick={loadSampleData}
            className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-secondary-container)] text-[var(--md-sys-color-on-secondary-container)] md-ripple cursor-pointer whitespace-nowrap"
          >
            <Sparkles className="w-4 h-4" />
            Muat Data Contoh
          </button>

          {!user && (
            <button
              type="button"
              onClick={clearLocalData}
              className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-medium md-shape-md bg-[var(--md-sys-color-error-container)] text-[var(--md-sys-color-on-error-container)] md-ripple cursor-pointer whitespace-nowrap"
            >
              <Trash2 className="w-4 h-4" />
              Hapus Data Lokal
            </button>
          )}
        </div>
      </section>
    </div>
  );
}
