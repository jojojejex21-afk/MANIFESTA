# MANIFESTA

*Dream It. Believe It. Become It.* — aplikasi Android native (Kotlin, Jetpack Compose, Material 3), offline-first, Indonesia + English.

## Status
Status: TASK 001, 003 sampai 011, 013 sampai 020 selesai di tingkat kode (semua fitur versi 1.0 sudah ada di kode). Belum ada satu pun yang dikompilasi atau diuji di perangkat. Sisa: Task 021 (penyelesaian, APK debug) yang bergantung pada hasil build GitHub Actions.

## Menjalankan
- **Android Studio** (JDK 17): File > Open folder ini, tunggu Gradle sync, Run `app`.
- **Command line**: `gradle :app:assembleDebug` (Gradle 8.9). Gradle wrapper belum disertakan; buat dengan `gradle wrapper --gradle-version 8.9`.
- **GitHub Actions**: `.github/workflows/android-build.yml` membangun APK debug dan mengunggahnya sebagai artifact.

## Struktur
`app/src/main/java/com/manifesta/app/`: `ui/theme`, `ui/components`, `ui/screens`, `ui/navigation`, `data/` (Task 004), `domain/`.
Laporan tugas ada di `artifacts/`.
