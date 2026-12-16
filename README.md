# Android Shield — Pertahanan Android

Aplikasi Android native Kotlin + Jetpack Compose untuk pemeriksaan keamanan dasar pada perangkat Android tanpa root.

## Versi 2.2.0
- Semua fitur 2.1.0.
- Tombol hapus seluruh Security History dengan dialog konfirmasi.
- Penghapusan hanya menghapus catatan riwayat lokal; tidak memengaruhi hasil pemindaian aplikasi atau pengaturan perangkat.

## Versi 2.1.0
- Inventaris aplikasi non-sistem yang terlihat oleh Android.
- Indikator tinjauan berdasarkan sumber pemasangan yang tidak diketahui dan izin sensitif yang diizinkan.
- Permission Analyzer untuk kamera, mikrofon, lokasi, kontak, telepon, SMS, media, penyimpanan, notifikasi, dan sensor.
- Ringkasan izin yang diminta serta status izin saat ini (diizinkan/belum diizinkan).
- Security History lokal menggunakan Room Database, menyimpan hingga 50 ringkasan pemeriksaan terbaru.
- Riwayat memuat waktu pemeriksaan, jumlah aplikasi terlihat/perlu ditinjau, izin sensitif, dan indikator perangkat.
- Data riwayat tersimpan di perangkat dan tidak dikirim ke server.

## Riwayat versi 2.0.0
- Inventaris aplikasi non-sistem yang terlihat oleh Android.
- Indikator untuk meninjau aplikasi dengan sumber pemasangan yang tidak diketahui (bukan deteksi malware).
- Pemeriksaan kondisi perangkat dan konektivitas.
- Pemantauan berkala menggunakan WorkManager (interval 12 jam).
- Notifikasi untuk kondisi kunci layar tidak aman atau ADB aktif, jika izin notifikasi diberikan.
- App Lock contoh yang benar-benar mensyaratkan autentikasi sebelum merender halaman internal.

## Build
- Android Studio
- JDK 17
- Android SDK 35
- Gradle sync, lalu jalankan modul `:app`.

## Batasan dan privasi
- Android membatasi visibilitas paket. Daftar aplikasi dapat tidak lengkap; proyek ini tidak meminta QUERY_ALL_PACKAGES.
- Sumber installer yang tidak diketahui bukan bukti bahwa aplikasi berbahaya. Tinjau aplikasi secara manual dan gunakan Google Play Protect.
- WorkManager berjalan berkala, bukan real-time; Android dapat menunda pekerjaan untuk optimasi baterai.
- Notifikasi memerlukan izin runtime pada Android 13 ke atas.
- App Lock hanya melindungi halaman internal contoh di aplikasi ini, bukan aplikasi lain.
- Pemeriksaan jaringan hanya membaca status konektivitas Android.
- Play Integrity belum aktif. Diperlukan konfigurasi Google Play Console/Cloud dan backend HTTPS untuk memverifikasi token; jangan pernah menyimpan rahasia server di APK.
- Tidak ada aplikasi yang dapat menjamin perangkat 100% bebas peretasan.

## Tahap berikutnya
1. Implementasi Play Integrity Standard API dan endpoint backend verifikasi.
2. Pengaturan monitoring dan preferensi notifikasi.
3. Pengujian kompatibilitas Android 8–15, audit dependensi, dan hardening release.
