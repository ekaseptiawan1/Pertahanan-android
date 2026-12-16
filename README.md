# Android Shield — Pertahanan Android

Aplikasi Android native berbasis Kotlin + Jetpack Compose untuk menampilkan pemeriksaan keamanan dasar perangkat.

## Fitur versi awal
- Status kunci layar.
- Informasi level patch keamanan Android.
- Pemeriksaan status USB debugging (ADB).
- Pemeriksaan opsi pengembang.
- Tombol pemeriksaan ulang.
- Antarmuka dashboard gelap.

## Cara membuka
1. Clone repository.
2. Buka folder hasil clone di Android Studio.
3. Gunakan JDK 17 dan Android SDK 35.
4. Sinkronkan Gradle, lalu jalankan pada perangkat Android.

## Batasan keamanan
Aplikasi Android biasa berjalan di sandbox dan tidak dapat mengambil alih perlindungan inti OS. Aplikasi ini tidak menjanjikan perlindungan 100%, tidak memindai isi privat aplikasi lain, dan tidak memblokir semua serangan. Pemeriksaan yang belum tersedia harus ditampilkan sebagai belum diketahui, bukan dianggap aman.

## Rencana pengembangan
- Integrasi Play Integrity API dengan backend untuk memverifikasi integritas aplikasi.
- BiometricPrompt untuk mengunci fitur sensitif di dalam aplikasi.
- Penyimpanan lokal terenkripsi untuk data milik aplikasi.
- Riwayat pemeriksaan dan notifikasi peringatan.
- Audit dependensi dan pengujian keamanan sebelum rilis.
