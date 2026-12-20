# ARKA AI ULTRA — Android starter

Aplikasi Android native berbasis Kotlin + Jetpack Compose. Versi awal menyediakan:
- Chat cloud melalui OpenRouter Chat Completions API.
- API key dimasukkan sendiri dari Pengaturan (tidak ditanam di source code).
- ID model dapat diganti.
- Riwayat percakapan selama aplikasi berjalan.
- Halaman awal Film Studio sebagai placeholder workflow.

## Build APK melalui HP Android (GitHub Actions)
1. Buat akun GitHub dan repository baru bernama `arka-ai-ultra`.
2. Upload seluruh isi folder project ini ke repository (bukan folder ZIP-nya).
3. Buka tab **Actions** dan izinkan GitHub Actions jika diminta.
4. Workflow **Build Android APK** akan berjalan otomatis.
5. Buka hasil run yang sukses, lalu unduh artifact `ARKA-AI-ULTRA-debug-apk`.
6. Ekstrak ZIP artifact dan instal `app-debug.apk` di Android.
7. Jika diminta, izinkan instalasi aplikasi dari sumber tersebut.

## Build di komputer dengan Android Studio
Buka folder project, tunggu Gradle sync, lalu jalankan task `app > Tasks > build > assembleDebug`.
APK ada di `app/build/outputs/apk/debug/app-debug.apk`.

## Menghubungkan AI
1. Buat akun di https://openrouter.ai/
2. Buat API key di https://openrouter.ai/keys
3. Buka ARKA AI > ikon pengaturan.
4. Tempel API key dan gunakan model ID yang tersedia di katalog OpenRouter.
5. Model default `openrouter/auto` dapat diganti sesuai model yang ingin dipakai.

## Keamanan dan batas versi awal
- API key hanya disimpan di memori aplikasi dan hilang saat aplikasi ditutup.
- Untuk aplikasi pribadi, ini menghindari penyimpanan key permanen. Jangan bagikan APK yang berisi key milikmu.
- Untuk aplikasi yang dibagikan ke orang lain, jangan gunakan API key langsung dari aplikasi. Buat backend/proxy sendiri dengan autentikasi dan pembatasan biaya.
- Chat cloud memerlukan internet dan dapat dikenai biaya sesuai model.
- Film Studio pada versi 1 adalah kerangka antarmuka, belum menghasilkan video. Generator video akan ditambahkan sebagai tahap terpisah.
- Chat lokal/offline belum dihubungkan pada versi ini.
