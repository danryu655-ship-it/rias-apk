# Rias — Pembuka Chat (APK)

Aplikasi Android **Pembuka Rias**: layar awal bermerek Rias (avatar R,
"Halo, aku Rias...", tombol **Buka Chat Rias**) yang membuka chat Rias di
web Muse (https://muse.ai) di dalam WebView aplikasi, plus halaman
**Chat AI** untuk ngobrol langsung dengan otak pilihan (lihat bawah).

## Yang aplikasi ini TIDAK lakukan

- **Bukan Rias itu sendiri.** Rias tidak punya API publik, jadi tidak ada
  APK yang bisa menjalankan Rias di dalam aplikasi. Aplikasi ini hanya
  membukakan jalan ke chat Rias di web Muse.
- **Login tidak dibagikan.** Kalau web Muse meminta login, user login
  sendiri di dalam WebView; aplikasi ini tidak menyimpan atau meneruskan
  password apa pun.
- **Butuh internet.** Tanpa koneksi, yang tampil hanya layar awal + pesan
  bahwa chat tidak bisa dibuka.

## Struktur repo

```
android/                        # proyek Android (WebView wrapper)
  settings.gradle
  build.gradle
  gradle.properties
  app/build.gradle
  app/src/main/AndroidManifest.xml
  app/src/main/java/com/danryu/rias/MainActivity.java
  app/src/main/assets/index.html   # layar awal (sumber kebenaran)
  app/src/main/assets/chat.html    # halaman Chat AI (otak + key)
  app/src/main/res/mipmap-*/       # ikon launcher (R merah + sakura)
icon-src/                       # ikon sumber hasil generate
```

## Chat AI (v1.1)

Halaman `assets/chat.html`: pilih otak, tempel key, ngobrol. Semua
penyedia memakai format OpenAI-compatible (`/chat/completions`).
**TIDAK ADA key yang tertanam di APK** — key ditempel user sendiri di
aplikasi dan hanya tersimpan di localStorage HP itu. Riwayat chat juga
hanya di HP. Tombol "Tes Koneksi" mengirim pesan "OK" dan menampilkan
hasil / pesan error persisnya. Model & alamat API bisa diganti; ada
pilihan Kustom untuk penyedia lain (mis. IteraCompute, AMD TokenLab).

| Otak | Alamat API | Model bawaan | Biaya |
|---|---|---|---|
| 100MilionSeek (gratis) | https://100milionseek.top/v1 | deepseek-v4.1-flash-free | gratis |
| OpenRouter (gratis) | https://openrouter.ai/api/v1 | baidu/ernie-5.5-flash-preview:free | gratis |
| Gemini (gratis) | https://generativelanguage.googleapis.com/v1beta/openai/ | gemini-2.0-flash | gratis (batas harian) |
| Claude via OpenRouter | https://openrouter.ai/api/v1 | anthropic/claude-sonnet-4.5 | **berbayar** |
| Kustom | diisi sendiri | diisi sendiri | — |

Batasan jujur: otak di Chat AI adalah model itu sendiri, BUKAN Rias.
Jawaban live tiap penyedia belum bisa dites dari mesin build (butuh key
asli user) — kalau satu penyedia gagal dengan "Failed to fetch", berarti
penyedia itu memblokir panggilan dari aplikasi; aplikasi menampilkan
error persisnya, coba otak lain.

## Build

Toolchain: Android SDK platform 35 + build-tools 35.0.0, JDK 17 Corretto,
Gradle 8.7. AGP 8.5.2 meminta build-tools 34.0.0 — pin ke 35.0.0.

```sh
cd android
JAVA_HOME=~/workspace/jdk17 ANDROID_HOME=~/workspace/android-sdk \
GRADLE_USER_HOME=~/workspace/gradle-home \
JAVA_TOOL_OPTIONS=-Djava.net.preferIPv4Stack=true \
~/workspace/gradle-8.7/bin/gradle assembleRelease
# APK: android/app/build/outputs/apk/release/app-release.apk
```

Signing release: `android/key.properties` (gitignored) + signingConfig
release di `app/build.gradle`, memakai keystore bersama
`~/workspace/keystore/nihongosantai-release.keystore` (sama seperti
Travel Nihongo Santai). JANGAN commit key.properties.

## Build terverifikasi

- v1.0 (versionCode 1): APK 172.139 byte, SHA256 5286195a403a54cd23ef2ba903b095f117adfbf6c64e266ebdeb1d5c87ad8391 — dibangun 3 Des 2026 ~08:48 WIB; izin INTERNET di manifest main terverifikasi via `aapt dump permissions`; signing release keystore nihongosantai-release (CN=Danryu, O=Nihongo Santai, SHA256 32:C3:93:69:…:33:63, cocok dengan keystore, BUKAN debug); isi APK terverifikasi berisi https://muse.ai + tombol "Buka Chat Rias"
- v1.0 build 2 (versionCode 2): APK 172.411 byte, SHA256 37f6ea93e44219ab8937729f3d2c44af92fdd3e65131e138c32f40aa67ca382d — dibangun 3 Des 2026 ~09:02 WIB; layar awal disesuaikan dengan layar HP (100dvh + safe-area-inset + viewport-fit=cover, ukuran avatar/teks ikut lebar layar); file Release v1.0 di GitHub diganti dengan build ini (tautan download sama)
- v1.0 build 3 (versionCode 3): APK 172.635 byte, SHA256 45f323d2bac3c8bbbbac3a197f0cb859180304d240fc9d0cad2534c7526bbb2b — dibangun 3 Des 2026 ~09:08 WIB; perbaiki UI clipping: `overflow:hidden` dihapus (itu yang memotong konten saat Display Size/ukuran font HP diperbesar), diganti `overflow-y:auto` + wrapper `margin:auto` sehingga konten bisa di-scroll dan tidak ada yang terpotong; file Release v1.0 di GitHub diganti dengan build ini (tautan download sama)
- v1.0 build 4 (versionCode 4): APK 173.223 byte, SHA256 2b1773817ed169b2b77f445270ed11fbdfe45db49dc94920aea1d26e97dd076e — dibangun 3 Des 2026 ~09:12 WIB; konten tidak mentok ke jam (status bar) & tombol kembali: jarak diambil langsung dari Android via WindowInsets systemBars di MainActivity (terverifikasi ada string `systemBars` di classes.dex) + padding dasar CSS dibesarkan (32px atas / 56px bawah) sebagai pengaman; file Release v1.0 di GitHub diganti dengan build ini (tautan download sama)
- v1.0 build 5 (versionCode 5): APK 173.235 byte, SHA256 c9abc668a082151645c9f2e2141fe30633ca6c46c15cec2822351b5bb60a1150 — dibangun 3 Des 2026 ~09:13 WIB; JANGAN full layar: opt-out edge-to-edge Android 15 via `android:windowOptOutEdgeToEdgeEnforcement=true` di tema (terverifikasi di merged resources hasil build; pola sama seperti Travel v1.0.1) — aplikasi berhenti di antara status bar dan nav bar seperti aplikasi biasa; file Release v1.0 di GitHub diganti dengan build ini (tautan download sama)
- v1.1 (versionCode 6): APK 177.985 byte, SHA256 e4e18ed726876f86e49cd8ba7b86067dc514817e0377d1ad25015da6d7a4b288 — dibangun 3 Des 2026 ~11:04 WIB; **tambah Chat AI** (`assets/chat.html`, tombol Chat AI di layar awal): 5 pilihan otak OpenAI-compatible (100MilionSeek, OpenRouter, Gemini, Claude via OpenRouter, Kustom), key ditempel user + hanya di localStorage HP, tombol Tes Koneksi, sintaks JS dicek `node --check` OK, di dalam APK terverifikasi ada 3 alamat API + 0 pola key tertanam; Release GitHub v1.1 baru (bukan ganti v1.0)
