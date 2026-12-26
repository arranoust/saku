# Saku — Pencatat Keuangan Android Native

Versi rewrite native dari **Saku** menggunakan **Kotlin + Jetpack Compose + Material 3 (Material You)** dengan penyimpanan **100% lokal & offline** (tanpa Firebase, tanpa login, dan tanpa izin internet).

> Versi web sebelumnya tetap tersimpan di riwayat Git (commit `a822c04`).

## Fitur Utama
- **Ringkasan**: saldo total aktif, tombol sembunyikan saldo, arus kas bersih & rasio tabungan, grafik batang 6 bulan terakhir (interaktif), donut chart pengeluaran per kategori, progres anggaran, dan transaksi terbaru.
- **Transaksi**: pengeluaran, pemasukan, dan transfer antar dompet dengan nominal cepat, pemilih tanggal native, pencarian, filter (bulan ini/semua, tipe, dompet), duplikasi, hapus, dan ekspor **CSV**.
- **Dompet & Target Tabungan**: kelola rekening/tunai/e-wallet/investasi/kartu kredit dengan saldo terhitung otomatis serta target tabungan + fitur setor.
- **Perencanaan**:
  - **Anggaran bulanan** per kategori dengan indikator peringatan (80% & 100%).
  - **Jadwal rutin** (harian/mingguan/bulanan/tahunan) dengan tombol **Catat Sekarang** atomik.
  - **Hutang & Piutang** lengkap dengan cicilan dan status otomatis *Lunas*.
- **Material You Native**:
  - Otomatis mengikuti warna **wallpaper HP** pada Android 12+ (`dynamicLightColorScheme` / `dynamicDarkColorScheme`).
  - Toggle manual untuk memilih salah satu dari **6 preset warna Saku**.
  - Pilihan mode tema (**Terang / Gelap / Sistem**) dan bentuk sudut (**Ringkas / Standar / Ekspresif**).
  - Adaptive & monochrome launcher icon (Android 13+ themed icon).
- **100% Lokal & Privasi**:
  - Database **Room (SQLite, WAL mode, indexed)** dan preferensi **DataStore**.
  - Tidak ada izin `INTERNET` di `AndroidManifest.xml`.
  - Backup & restore penuh via **JSON** (Storage Access Framework) serta ekspor **CSV**.
  - Cloud backup Android dinonaktifkan pada `backup_rules.xml` & `data_extraction_rules.xml`.

## Stack Teknis
- Kotlin `2.1.21` · AGP `8.10.0` · Gradle `8.11.1` · KSP `2.1.21-2.0.1`
- Jetpack Compose BOM `2025.04.01` · Material 3 · Navigation Compose `2.8.9`
- Room `2.7.0` · DataStore Preferences `1.1.4` · Lifecycle `2.9.0`
- Kotlinx Serialization JSON `1.8.1`
- `minSdk = 26` (Android 8.0+) · `targetSdk = 35` · `compileSdk = 35`
- Release build mengaktifkan **R8 minify + shrinkResources** agar APK tetap ringan.

## Build Otomatis di Cloud (GitHub Actions — Tanpa Perlu Android Studio)
Proyek ini sudah dilengkapi workflow [`.github/workflows/build-android.yml`](.github/workflows/build-android.yml).
1. Buka tab **Actions** di repository GitHub (`arranoust/saku`).
2. Pilih run terbaru **Build Saku Android APK**.
3. Setelah selesai (tanda centang hijau), unduh artifact **`saku-release-apk`** (sudah dioptimasi R8 & ringan, siap install di HP).
   - Untuk build release yang bisa di-update tanpa uninstall ulang, kamu bisa menambahkan secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, dan `KEY_PASSWORD` di *Settings → Secrets and variables → Actions*.

## Cara Build & Install Lokal (Opsional)
1. Install **Android Studio** (Meerkat atau lebih baru, sudah termasuk JDK 17 & Android SDK).
2. Buka folder `d:\Projects\saku` di Android Studio (*File → Open*).
3. Tunggu **Gradle Sync** selesai (Android Studio akan otomatis mengunduh Gradle & dependensi).
4. Hubungkan HP Android dengan **USB Debugging** aktif (atau jalankan Emulator).
5. Klik **Run ▶** untuk debug, atau **Build → Generate App Bundles or APKs → Generate APKs** untuk menghasilkan APK ringan (versi release memakai R8).

## Struktur Proyek
```
app/src/main/java/com/saku/finance/
├── SakuApplication.kt
├── MainActivity.kt
├── data/
│   ├── model/Models.kt
│   ├── local/
│   │   ├── Entities.kt
│   │   ├── Daos.kt
│   │   ├── SakuDatabase.kt
│   │   └── PreferencesStore.kt
│   └── repository/
│       ├── FinanceRepository.kt
│       └── SampleData.kt
├── ui/
│   ├── theme/ (MaterialYou.kt, SakuTheme.kt)
│   ├── state/SakuViewModel.kt
│   ├── components/ (Charts.kt, CommonComponents.kt, TransactionSheet.kt)
│   ├── screens/ (Overview, Transactions, Wallets, Planning, Settings)
│   └── SakuApp.kt
└── util/ (FinanceConstants.kt, Formatters.kt)
```
