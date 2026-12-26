export type ThemeMode = 'light' | 'dark' | 'system';
export type CornerStyle = 'minimal' | 'standard' | 'expressive';

export interface SeedPreset {
  id: string;
  name: string;
  hex: string;
}

export const MATERIAL_YOU_PRESETS: SeedPreset[] = [
  { id: 'sage', name: 'Hijau Sage', hex: '#2E6A4F' },
  { id: 'ocean', name: 'Biru Laut', hex: '#0061A4' },
  { id: 'lavender', name: 'Ungu Iris', hex: '#6750A4' },
  { id: 'terracotta', name: 'Bata Hangat', hex: '#9C4132' },
  { id: 'teal', name: 'Toska', hex: '#006A6A' },
  { id: 'amber', name: 'Kuning Madu', hex: '#7D5800' },
];

interface HSL {
  h: number;
  s: number;
  l: number;
}

function clamp(n: number, min: number, max: number): number {
  return Math.min(max, Math.max(min, n));
}

function hexToRgb(hex: string): { r: number; g: number; b: number } {
  const clean = hex.replace('#', '');
  const full = clean.length === 3
    ? clean.split('').map((c) => c + c).join('')
    : clean.padEnd(6, '0').slice(0, 6);
  const num = parseInt(full, 16);
  return {
    r: (num >> 16) & 255,
    g: (num >> 8) & 255,
    b: num & 255,
  };
}

function rgbToHex(r: number, g: number, b: number): string {
  const toHex = (v: number) => clamp(Math.round(v), 0, 255).toString(16).padStart(2, '0');
  return `#${toHex(r)}${toHex(g)}${toHex(b)}`;
}

function hexToHsl(hex: string): HSL {
  const { r: rRaw, g: gRaw, b: bRaw } = hexToRgb(hex);
  const r = rRaw / 255;
  const g = gRaw / 255;
  const b = bRaw / 255;
  const max = Math.max(r, g, b);
  const min = Math.min(r, g, b);
  let h = 0;
  let s = 0;
  const l = (max + min) / 2;

  if (max !== min) {
    const d = max - min;
    s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
    switch (max) {
      case r:
        h = (g - b) / d + (g < b ? 6 : 0);
        break;
      case g:
        h = (b - r) / d + 2;
        break;
      case b:
        h = (r - g) / d + 4;
        break;
    }
    h *= 60;
  }

  return { h: Math.round(h), s: Math.round(s * 100), l: Math.round(l * 100) };
}

function hslToHex(h: number, s: number, l: number): string {
  const hue = ((h % 360) + 360) % 360;
  const sat = clamp(s, 0, 100) / 100;
  const lig = clamp(l, 0, 100) / 100;

  const c = (1 - Math.abs(2 * lig - 1)) * sat;
  const x = c * (1 - Math.abs(((hue / 60) % 2) - 1));
  const m = lig - c / 2;

  let r = 0;
  let g = 0;
  let b = 0;

  if (hue < 60) {
    r = c; g = x; b = 0;
  } else if (hue < 120) {
    r = x; g = c; b = 0;
  } else if (hue < 180) {
    r = 0; g = c; b = x;
  } else if (hue < 240) {
    r = 0; g = x; b = c;
  } else if (hue < 300) {
    r = x; g = 0; b = c;
  } else {
    r = c; g = 0; b = x;
  }

  return rgbToHex((r + m) * 255, (g + m) * 255, (b + m) * 255);
}

function relativeLuminance(hex: string): number {
  const { r, g, b } = hexToRgb(hex);
  const chan = [r, g, b].map((v) => {
    const s = v / 255;
    return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
  });
  return 0.2126 * chan[0] + 0.7152 * chan[1] + 0.0722 * chan[2];
}

function contrastOnColor(bgHex: string, lightText = '#FFFFFF', darkText = '#111412'): string {
  const lum = relativeLuminance(bgHex);
  const contrastWhite = (1.0 + 0.05) / (lum + 0.05);
  const contrastDark = (lum + 0.05) / (relativeLuminance(darkText) + 0.05);
  return contrastWhite >= contrastDark ? lightText : darkText;
}

export function generateMaterialYouTokens(seedHex: string, isDark: boolean): Record<string, string> {
  const safeHex = /^#[0-9a-fA-F]{6}$/.test(seedHex) ? seedHex : '#2E6A4F';
  const base = hexToHsl(safeHex);
  const h = base.h;
  const pSat = clamp(base.s, 30, 68);
  const sSat = clamp(Math.round(pSat * 0.36), 10, 26);
  const tHue = (h + 52) % 360;
  const tSat = clamp(Math.round(pSat * 0.62), 22, 48);
  const nSat = clamp(Math.round(pSat * 0.08), 3, 6);
  const nvSat = clamp(Math.round(pSat * 0.14), 5, 10);

  if (!isDark) {
    const primary = hslToHex(h, pSat, 34);
    const primaryContainer = hslToHex(h, clamp(pSat + 8, 30, 74), 87);
    const secondary = hslToHex(h, sSat, 37);
    const secondaryContainer = hslToHex(h, sSat + 8, 88);
    const tertiary = hslToHex(tHue, tSat, 35);
    const tertiaryContainer = hslToHex(tHue, clamp(tSat + 10, 25, 65), 88);

    return {
      '--md-sys-color-primary': primary,
      '--md-sys-color-on-primary': contrastOnColor(primary),
      '--md-sys-color-primary-container': primaryContainer,
      '--md-sys-color-on-primary-container': hslToHex(h, clamp(pSat + 6, 30, 70), 14),

      '--md-sys-color-secondary': secondary,
      '--md-sys-color-on-secondary': contrastOnColor(secondary),
      '--md-sys-color-secondary-container': secondaryContainer,
      '--md-sys-color-on-secondary-container': hslToHex(h, sSat + 6, 15),

      '--md-sys-color-tertiary': tertiary,
      '--md-sys-color-on-tertiary': contrastOnColor(tertiary),
      '--md-sys-color-tertiary-container': tertiaryContainer,
      '--md-sys-color-on-tertiary-container': hslToHex(tHue, tSat + 6, 14),

      '--md-sys-color-surface': hslToHex(h, nSat, 97.5),
      '--md-sys-color-surface-dim': hslToHex(h, nSat, 88),
      '--md-sys-color-surface-bright': hslToHex(h, nSat, 98.5),
      '--md-sys-color-surface-container-lowest': '#FFFFFF',
      '--md-sys-color-surface-container-low': hslToHex(h, nSat, 95.5),
      '--md-sys-color-surface-container': hslToHex(h, nSat, 93.2),
      '--md-sys-color-surface-container-high': hslToHex(h, nSat, 90.8),
      '--md-sys-color-surface-container-highest': hslToHex(h, nSat, 88.2),

      '--md-sys-color-on-surface': hslToHex(h, nvSat, 11),
      '--md-sys-color-on-surface-variant': hslToHex(h, nvSat, 30),
      '--md-sys-color-outline': hslToHex(h, nvSat, 48),
      '--md-sys-color-outline-variant': hslToHex(h, nvSat, 81),

      '--md-sys-color-error': '#BA1A1A',
      '--md-sys-color-on-error': '#FFFFFF',
      '--md-sys-color-error-container': '#FFDAD6',
      '--md-sys-color-on-error-container': '#410002',

      '--md-sys-color-income': '#186A42',
      '--md-sys-color-income-container': '#D1F2E0',
      '--md-sys-color-expense': '#B3261E',
      '--md-sys-color-expense-container': '#F9DEDC',
      '--md-sys-color-warning': '#8F5600',
      '--md-sys-color-warning-container': '#FFDDB3',
    };
  }

  const primary = hslToHex(h, clamp(pSat + 10, 35, 76), 74);
  const primaryContainer = hslToHex(h, clamp(pSat, 28, 65), 24);
  const secondary = hslToHex(h, sSat + 6, 76);
  const secondaryContainer = hslToHex(h, sSat + 2, 26);
  const tertiary = hslToHex(tHue, tSat + 8, 76);
  const tertiaryContainer = hslToHex(tHue, tSat, 26);

  return {
    '--md-sys-color-primary': primary,
    '--md-sys-color-on-primary': hslToHex(h, clamp(pSat + 8, 30, 70), 14),
    '--md-sys-color-primary-container': primaryContainer,
    '--md-sys-color-on-primary-container': hslToHex(h, clamp(pSat + 8, 32, 74), 88),

    '--md-sys-color-secondary': secondary,
    '--md-sys-color-on-secondary': hslToHex(h, sSat + 4, 15),
    '--md-sys-color-secondary-container': secondaryContainer,
    '--md-sys-color-on-secondary-container': hslToHex(h, sSat + 6, 88),

    '--md-sys-color-tertiary': tertiary,
    '--md-sys-color-on-tertiary': hslToHex(tHue, tSat + 6, 14),
    '--md-sys-color-tertiary-container': tertiaryContainer,
    '--md-sys-color-on-tertiary-container': hslToHex(tHue, tSat + 8, 88),

    '--md-sys-color-surface': hslToHex(h, nSat, 7.5),
    '--md-sys-color-surface-dim': hslToHex(h, nSat, 7),
    '--md-sys-color-surface-bright': hslToHex(h, nSat, 22),
    '--md-sys-color-surface-container-lowest': hslToHex(h, nSat, 5.2),
    '--md-sys-color-surface-container-low': hslToHex(h, nSat, 10.5),
    '--md-sys-color-surface-container': hslToHex(h, nSat, 12.8),
    '--md-sys-color-surface-container-high': hslToHex(h, nSat, 16.5),
    '--md-sys-color-surface-container-highest': hslToHex(h, nSat, 20.5),

    '--md-sys-color-on-surface': hslToHex(h, nvSat, 90),
    '--md-sys-color-on-surface-variant': hslToHex(h, nvSat, 76),
    '--md-sys-color-outline': hslToHex(h, nvSat, 56),
    '--md-sys-color-outline-variant': hslToHex(h, nvSat, 27),

    '--md-sys-color-error': '#FFB4AB',
    '--md-sys-color-on-error': '#690005',
    '--md-sys-color-error-container': '#93000A',
    '--md-sys-color-on-error-container': '#FFDAD6',

    '--md-sys-color-income': '#7CDAAB',
    '--md-sys-color-income-container': '#12402A',
    '--md-sys-color-expense': '#F2B8B5',
    '--md-sys-color-expense-container': '#601410',
    '--md-sys-color-warning': '#FFBA6B',
    '--md-sys-color-warning-container': '#5C3600',
  };
}

export function getShapeTokens(cornerStyle: CornerStyle): Record<string, string> {
  switch (cornerStyle) {
    case 'minimal':
      return {
        '--md-sys-shape-sm': '6px',
        '--md-sys-shape-md': '8px',
        '--md-sys-shape-lg': '12px',
        '--md-sys-shape-xl': '16px',
      };
    case 'expressive':
      return {
        '--md-sys-shape-sm': '14px',
        '--md-sys-shape-md': '20px',
        '--md-sys-shape-lg': '28px',
        '--md-sys-shape-xl': '32px',
      };
    default:
      return {
        '--md-sys-shape-sm': '10px',
        '--md-sys-shape-md': '16px',
        '--md-sys-shape-lg': '22px',
        '--md-sys-shape-xl': '28px',
      };
  }
}

export function resolveIsDark(mode: ThemeMode): boolean {
  if (mode === 'dark') return true;
  if (mode === 'light') return false;
  if (typeof window !== 'undefined' && window.matchMedia) {
    return window.matchMedia('(prefers-color-scheme: dark)').matches;
  }
  return false;
}

export function applyMaterialYouTheme(
  seedHex: string,
  themeMode: ThemeMode,
  cornerStyle: CornerStyle,
): boolean {
  const isDark = resolveIsDark(themeMode);
  const root = document.documentElement;
  root.classList.toggle('dark', isDark);

  const colorTokens = generateMaterialYouTokens(seedHex, isDark);
  Object.entries(colorTokens).forEach(([key, value]) => {
    root.style.setProperty(key, value);
  });

  const shapeTokens = getShapeTokens(cornerStyle);
  Object.entries(shapeTokens).forEach(([key, value]) => {
    root.style.setProperty(key, value);
  });

  return isDark;
}

/**
 * Extracts a vivid dominant seed color from an uploaded image (Material You wallpaper extraction).
 */
export async function extractSeedColorFromImage(file: File): Promise<string> {
  const dataUrl = await new Promise<string>((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result));
    reader.onerror = () => reject(new Error('Gagal membaca gambar'));
    reader.readAsDataURL(file);
  });

  const img = await new Promise<HTMLImageElement>((resolve, reject) => {
    const el = new Image();
    el.onload = () => resolve(el);
    el.onerror = () => reject(new Error('Format gambar tidak didukung'));
    el.src = dataUrl;
  });

  const canvas = document.createElement('canvas');
  const size = 48;
  canvas.width = size;
  canvas.height = size;
  const ctx = canvas.getContext('2d');
  if (!ctx) return '#2E6A4F';

  ctx.drawImage(img, 0, 0, size, size);
  const { data } = ctx.getImageData(0, 0, size, size);

  const buckets = new Map<number, { r: number; g: number; b: number; weight: number }>();

  for (let i = 0; i < data.length; i += 4) {
    const r = data[i];
    const g = data[i + 1];
    const b = data[i + 2];
    const a = data[i + 3];
    if (a < 180) continue;

    const hex = rgbToHex(r, g, b);
    const hsl = hexToHsl(hex);
    // Favor saturated, mid-luminance hues so Material You seed stays vibrant & balanced
    if (hsl.l < 14 || hsl.l > 88 || hsl.s < 16) continue;

    const hueBucket = Math.floor(hsl.h / 18);
    const weight = 1 + hsl.s / 35;
    const prev = buckets.get(hueBucket);
    if (prev) {
      prev.r += r * weight;
      prev.g += g * weight;
      prev.b += b * weight;
      prev.weight += weight;
    } else {
      buckets.set(hueBucket, { r: r * weight, g: g * weight, b: b * weight, weight });
    }
  }

  let best: { r: number; g: number; b: number; weight: number } | null = null;
  buckets.forEach((val) => {
    if (!best || val.weight > best.weight) best = val;
  });

  if (!best) {
    // Fallback to overall average color
    let r = 0, g = 0, b = 0, count = 0;
    for (let i = 0; i < data.length; i += 4) {
      if (data[i + 3] < 180) continue;
      r += data[i];
      g += data[i + 1];
      b += data[i + 2];
      count++;
    }
    if (count === 0) return '#2E6A4F';
    return rgbToHex(r / count, g / count, b / count);
  }

  const chosen = best as { r: number; g: number; b: number; weight: number };
  const rawHex = rgbToHex(chosen.r / chosen.weight, chosen.g / chosen.weight, chosen.b / chosen.weight);
  const hsl = hexToHsl(rawHex);
  return hslToHex(hsl.h, clamp(hsl.s, 40, 72), clamp(hsl.l, 32, 48));
}
