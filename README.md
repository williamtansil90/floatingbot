# Floating Paste

Aplikasi Android floating overlay untuk menempelkan teks preset dengan cepat di aplikasi lain.

## Fitur

- **Floating bar** yang muncul di atas aplikasi lain (WhatsApp, browser, notes, dll.)
- **3 tombol paste** dengan teks yang bisa dikustomisasi
- **Tombol settings** (ikon gear) untuk mengatur teks masing-masing tombol
- **Draggable** — geser bar floating dengan handle `≡`
- Default teks: `Hello`, `World`, `Good Night`

## Teknologi

- **Kotlin** + **Android SDK** native
- `TYPE_APPLICATION_OVERLAY` untuk floating window
- **Accessibility Service** untuk paste teks ke field input di app lain
- SharedPreferences untuk menyimpan teks tombol

## Cara Setup

### 1. Buka di Android Studio

1. Buka folder proyek ini di Android Studio
2. Tunggu Gradle sync selesai
3. Connect device Android (API 26+) atau gunakan emulator
4. Run ▶

### 2. Build via command line

```bash
# Pastikan ANDROID_HOME sudah diset
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Cara Pakai

1. Buka aplikasi **Floating Paste**
2. Aktifkan **Izin Overlay** → izinkan "Tampilkan di atas aplikasi lain"
3. Aktifkan **Izin Accessibility** → cari **Floating Paste Helper** → ON
4. (Opsional) Buka **Pengaturan Teks** untuk ubah teks tombol 1, 2, 3
5. Tap **Mulai Floating** — bar floating akan muncul
6. Buka app lain, tap kolom teks, lalu tap tombol di floating bar

## Struktur Proyek

```
app/src/main/java/com/floatingpaste/
├── MainActivity.kt           # Halaman utama & permission
├── SettingsActivity.kt       # Atur teks 3 tombol
├── FloatingOverlayService.kt # Floating window service
├── PasteAccessibilityService.kt # Paste helper
└── PrefsManager.kt           # Penyimpanan teks
```

## Catatan

- Accessibility diperlukan karena Android tidak mengizinkan app lain mengetik langsung tanpa izin khusus
- Pastikan kursor/fokus ada di kolom input sebelum menekan tombol paste
- Beberapa app (banking, password field) mungkin memblokir paste via accessibility

## Requirements

- Android 8.0 (API 26) atau lebih baru
- Android Studio Hedgehog atau lebih baru (disarankan)
