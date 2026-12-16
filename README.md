# Android Shield — Pertahanan Android

Aplikasi Android native Kotlin + Jetpack Compose untuk pemeriksaan keamanan dasar pada perangkat Android tanpa root.

## Versi 1.1.0
- Dashboard keamanan.
- Pemeriksaan kunci layar, patch Android, ADB, dan opsi pengembang.
- Pemeriksaan status koneksi, validasi internet Android, jenis transport, dan indikasi VPN.
- App Lock biometrik untuk fitur internal aplikasi.
- Ringkasan temuan lokal.

## Build
- Android Studio
- JDK 17
- Android SDK 35
- Gradle sync, lalu jalankan modul `:app`.

## Batasan penting
- Pemeriksaan jaringan hanya membaca status konektivitas Android; bukan inspeksi paket, audit TLS menyeluruh, atau deteksi semua serangan.
- App Lock melindungi fitur internal aplikasi ini saja, bukan aplikasi lain di perangkat.
- Anti-malware penuh memerlukan pendekatan yang sesuai kebijakan Google Play dan tidak dapat membaca data privat aplikasi lain.
- Pemantauan latar belakang/notifikasi belum diimplementasikan pada versi ini.
- Play Integrity membutuhkan backend tepercaya untuk memverifikasi token. Jangan menyimpan rahasia server di APK.
- Tidak ada aplikasi yang dapat menjamin perangkat 100% tidak bisa diretas.

## Roadmap
1. Pemindaian daftar aplikasi yang terlihat oleh Android dengan indikator risiko transparan.
2. Security Monitor memakai WorkManager dan notifikasi dengan izin pengguna.
3. Integrasi Play Integrity API + backend HTTPS.
4. Penyimpanan preferensi dan riwayat pemeriksaan secara aman.
5. Pengujian perangkat nyata, audit dependensi, dan hardening release.
