# MANIFESTA

*Dream It. Believe It. Become It.* — aplikasi Android native untuk manifestasi dan pengembangan diri. Kotlin, Jetpack Compose, Material 3. Offline-first, Bahasa Indonesia dan English. Tanpa akun, cloud, iklan, atau analitik pihak ketiga.

## Status (jujur)
Seluruh fitur versi 1.0 sudah ditulis sebagai kode. **Belum ada satu pun yang dikompilasi atau diuji di emulator/HP**, karena lingkungan pengembangan tidak memiliki Android SDK. Build pertama di GitHub Actions adalah penentu: kemungkinan ada error kompilasi yang perlu diperbaiki. Pemeriksaan yang sudah dijalankan hanya statis (struktur berkas, string dua bahasa, import, konsistensi database), ditambah 186 unit test yang ditulis tetapi belum pernah dijalankan.

## Fitur versi 1.0
| # | Fitur | Status |
|---|---|---|
| 1 | Manifestation Academy (6 pelajaran, progres) | kode selesai |
| 2 | Law of Attraction Guide (6 prinsip) | kode selesai |
| 3 | Manifestation Journal (terenkripsi) | kode selesai |
| 4 | Scripting | kode selesai |
| 5 | 369 Method Tracker | kode selesai |
| 6 | Daily Affirmations (30, favorit) | kode selesai |
| 7 | Personalized Goals | kode selesai |
| 8 | Gratitude Journal | kode selesai |
| 9 | Guided Visualization (teks, 3 sesi) | kode selesai |
| 10 | 7-Day Challenge | kode selesai |
| 11 | 30-Day Challenge | kode selesai |
| 12 | Breathing Exercise (3 pola) | kode selesai |
| 13 | Mood Tracker | kode selesai |
| 14 | Habit Tracker | kode selesai |
| 15 | Daily Ritual (pagi dan malam) | kode selesai |
| 16 | Progress Calendar | kode selesai |
| 17 | Goal Progress | kode selesai |
| 18 | Native Alarm | kode selesai, belum teruji |
| 19 | Daily Reminder | kode selesai, belum teruji |
| 20 | Pilihan suara alarm | kode selesai, belum teruji |
| 21 | Getaran ON/OFF | kode selesai, belum teruji |
| 22 | Pengulangan alarm (hari ulang, bunyi berulang, tunda) | kode selesai, belum teruji |
| 23 | Jadwal ulang setelah restart | kode selesai, belum teruji |
| 24 | Pengamanan jurnal (biometrik/kunci layar, blokir screenshot) | kode selesai, belum teruji |
| 25 | Backup dan restore jurnal terenkripsi | kode selesai, belum teruji |

Ditunda sesuai keputusan produk: Sleep Sounds, Sleep Timer (v1.1), Vision Board (v1.2), mode gelap.

## Membangun APK
Lewat GitHub Actions (tanpa komputer): lihat panduan di dokumen BUILD-GUIDE.md pada paket laporan, atau ringkasnya:
1. Letakkan `MANIFESTA-github-upload.zip` di root repo dan sebuah workflow yang membuka ZIP lalu menjalankan `gradle :app:assembleDebug`.
2. Buka tab **Actions**, tunggu selesai, unduh artifact `manifesta-debug-apk`.

Lewat Android Studio (JDK 17): buka folder ini, tunggu Gradle sync, jalankan modul `app`. Gradle wrapper belum disertakan; buat dengan `gradle wrapper --gradle-version 8.9`.

APK debug memakai kunci tanda tangan tetap (`app/debug.keystore`, khusus uji, bukan untuk rilis) sehingga versi baru bisa dipasang menimpa versi lama tanpa menghapus data.

## Teknologi
Kotlin 2.0.20, AGP 8.6.1, Compose BOM 2024.09.03, Material 3, Navigation Compose, Room 2.6.1 (KSP), Biometric 1.1.0, minSdk 26, targetSdk 35. Arsitektur: UI Compose + ViewModel, repository, Room, tanpa framework DI.

## Struktur
`app/src/main/java/com/manifesta/app/`: `data/` (db, repository, aturan murni per fitur), `ui/` (layar per fitur, komponen, tema, navigasi), `reminders/` (AlarmManager, penerima siaran, notifikasi), `security/` (biometrik). `tools/audit_imports.py` adalah pemeriksa statis import yang hilang.

## Data dan keamanan
- Isi jurnal, tujuan, kebiasaan, mood, ritual, 369: dienkripsi AES-256-GCM dengan kunci Android Keystore yang terikat perangkat.
- Label pengingat/alarm tidak dienkripsi (tampil di notifikasi).
- Kunci jurnal menjaga akses layar jurnal; screenshot diblokir di layar jurnal.
- Cadangan: hanya jurnal, dienkripsi dengan kata sandi (PBKDF2 + AES-256-GCM); pemulihan hanya menambah entri, tidak menghapus atau menimpa.

## Izin
`POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`. Tidak ada izin internet.

## Database
Room versi 9 dengan 8 migrasi tulis-tangan (1 ke 2 sampai 8 ke 9), belum diverifikasi terhadap skema yang dibuat Room.
