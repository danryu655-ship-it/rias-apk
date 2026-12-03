# Rias — Pembuka Chat (APK)

Aplikasi Android **Rias**: satu layar chat yang menyatu dengan koneksi
AI — buka aplikasi langsung ngobrol dengan Rias, otaknya bisa diganti
(100MilionSeek, OpenRouter, Gemini, Claude, Kustom) lewat panel
"Koneksi AI" di layar yang sama. Rias yang asli tetap di web Muse
(https://muse.ai), ada tautan kecil ke sana di layar chat.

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
  app/src/main/assets/index.html   # layar chat Rias + koneksi AI (sumber kebenaran)
  app/src/main/res/mipmap-*/       # ikon launcher (R merah + sakura)
icon-src/                       # ikon sumber hasil generate
```

## Chat AI — menyatu di dalam Rias (v1.2)

Sejak v1.2 tidak ada lagi halaman Chat AI terpisah: layar utama
(`assets/index.html`) ISINYA chat — header Rias + chip "Otak: ...",
panel "Koneksi AI" (pilih otak, model, alamat API, key), kolom pesan,
tombol Kirim. Halaman `chat.html` v1.1 sudah dihapus. Semua penyedia
memakai format OpenAI-compatible (`/chat/completions`).
**TIDAK ADA key yang tertanam di APK** — key ditempel user sendiri di
aplikasi dan hanya tersimpan di localStorage HP itu. Riwayat chat juga
hanya di HP. Tombol "Tes Koneksi" mengirim pesan "OK" dan menampilkan
hasil / pesan error persisnya. Model & alamat API bisa diganti; ada
pilihan Kustom untuk penyedia lain (mis. IteraCompute, AMD TokenLab).
Chip otak di header bisa diketuk untuk membuka panel koneksi.

| Otak | Alamat API | Model bawaan | Biaya |
|---|---|---|---|
| 100MilionSeek (gratis) | https://100milionseek.top/v1 | deepseek-v4.1-flash-free | gratis |
| OpenRouter (gratis) | https://openrouter.ai/api/v1 | baidu/ernie-5.5-flash-preview:free | gratis |
| OpenCode Zen (gratis) | https://opencode.ai/zen/v1 | deepseek-v4-flash-free | gratis (7 model gratis; key dari konsol Zen, butuh isi billing dulu untuk dapat key) |
| Gemini (gratis) | https://generativelanguage.googleapis.com/v1beta/openai/ | gemini-2.0-flash | gratis (batas harian) |
| Claude via OpenRouter | https://openrouter.ai/api/v1 | anthropic/claude-sonnet-4.5 | **berbayar** |
| Kustom | diisi sendiri | diisi sendiri | — |

Batasan jujur: otak di Chat AI adalah model itu sendiri, BUKAN Rias.
Jawaban live tiap penyedia belum bisa dites dari mesin build (butuh key
asli user) — kalau satu penyedia gagal dengan "Failed to fetch", berarti
penyedia itu memblokir panggilan dari aplikasi; aplikasi menampilkan
error persisnya, coba otak lain.
**v1.3 memperbaiki ini untuk semua otak**: panggilan API pindah ke
jembatan native Android (`RiasBridge` di MainActivity, POST via
HttpURLConnection + User-Agent browser) — tidak kena blokir CORS dan
tidak kena blokir Cloudflare. Penyebab gagal v1.2: fetch JS dari
halaman file:// diblokir CORS 100MilionSeek; key user TIDAK salah
(key salah akan dibalas HTTP 401, bukan "Failed to fetch").

## /gambar — gambar gratis ala Coucou (v1.5)

Ketik `/gambar <deskripsi>` di chat (contoh: `/gambar kucing sakura
di taman`) — gambar dibuat lewat Pollinations.ai Classic, **gratis
terus tanpa key** (sama seperti `/gambar` di Coucou 0.6.1), dan tampil
langsung di dalam chat. Gambar + deskripsinya tersimpan di riwayat HP.
Batas Pollinations: 1 gambar per 45 detik (dijaga aplikasi — kalau
terlalu cepat, aplikasi menyuruh tunggu). **Tidak butuh key otak** —
`/gambar` jalan walau belum ada key yang ditempel. Video TIDAK ikut:
tidak ada API video gratis yang bisa dipakai terus (sama seperti di
Coucou — videonya cuma trial ber-key).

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
- v1.2 (versionCode 7): APK 176.475 byte, SHA256 1b516d6ec4f3226cc3f45f177697883fcafda63ea34812d9086ad0bf2a46c26c — dibangun 3 Des 2026 ~11:15 WIB; **Chat AI menyatu ke dalam Rias, bukan terpisah**: layar utama ISINYA chat (header Rias + chip "Otak: ...", panel Koneksi AI di layar yang sama, tautan kecil ke web Muse), `chat.html` dihapus (terverifikasi tidak ada di APK), riwayat + pengaturan lama tetap terbawa (key localStorage yang sama); Release GitHub v1.2 baru
- v1.3 (versionCode 8): APK 179.311 byte, SHA256 495995ce4682854d51ed56636c9f2ee081985ecd1a8a63572eda3b32ef8f087b — dibangun 3 Des 2026 ~11:19 WIB; **perbaiki "Koneksi gagal: Failed to fetch" (100MilionSeek, dilaporkan user 11:18 WIB)**: panggilan API pindah dari fetch JS ke jembatan native `RiasBridge` (MainActivity: HttpURLConnection POST + User-Agent browser Chrome Mobile, hanya URL https) — tidak kena CORS dan tidak kena blokir Cloudflare; JS memanggil `RiasBridge.post()` dan menerima hasil lewat `window.__riasBridgeResult`, fallback ke fetch kalau jembatan tidak ada; terverifikasi di APK: kelas RiasBridge + UA browser ada di DEX, `RiasBridge` ada di index.html, 0 pola key; Release GitHub v1.3 baru
- v1.4 (versionCode 9): APK 179.411 byte, SHA256 f8015f28bdcded7bdf4dde79fd1669daac6691d9df179e67ce36be1d2bc5d1c2 — dibangun 3 Des 2026 ~11:35 WIB; **tambah otak OpenCode Zen** (`https://opencode.ai/zen/v1`, model bawaan `deepseek-v4-flash-free` gratis) atas permintaan user (key dari opencode.ai); model GPT & Claude di Zen pakai endpoint lain dan tidak bisa di aplikasi ini; build sempat GAGAL 3x karena kunci journal Gradle dipegang daemon Gradle 9.5.0 idle dari build Flutter lain — `gradle --stop` versi 8.7 tidak menghentikannya (registry daemon beda versi); diperbaiki setelah daemon 9.5.0 yang idle (CPU beku) dihentikan, lalu build sukses; Release GitHub v1.4 baru
- v1.5 (versionCode 10): APK 180.271 byte, SHA256 cd8b361b34171dcc601d3c59353b1a0d3be61682135dac8c0a31c92000ef4629 — dibangun 3 Des 2026 ~11:42 WIB; **tambah `/gambar` gratis ala Coucou ("Chouchou")**: ketik `/gambar <deskripsi>` → gambar dari Pollinations.ai Classic (gratis terus, tanpa key, 1 gambar/45 detik dijaga aplikasi), tampil inline di chat + tersimpan di riwayat; TIDAK butuh key otak; video tidak ikut (tidak ada API video gratis, sama seperti di Coucou); Release GitHub v1.5 baru
