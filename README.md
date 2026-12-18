# NovarioN

Pemutar musik Android gratis tanpa iklan oleh **Novarion Cosmos**,
fork dari proyek open-source [Metrolist](https://github.com/mostafaalagamy/Metrolist)
(GPL-3.0). Streaming YouTube Music, mesin audio audiophile, lirik tersinkron,
dan fitur sosial — dalam satu aplikasi.

**Unduh:** [rilis terbaru](https://github.com/NatanaelSimarmata/NovarioN/releases/latest)
· **Situs:** https://natanaelsimarmata.github.io/
· **Source:** [`source/`](source/)

## Pemutar

Tiga wajah pemutar — **Kartu** (kartu 3D melayang dengan pantulan air yang
mengikuti bass), **Piringan** (piringan hitam berputar), dan **Clasic**
(lirik besar membesar mengikuti lagu) — plus Dynamic Island, widget, dan
mode YouTube dengan PiP.

## Audio

- **5 tingkat kualitas**: Medium, High, Ultra, Extreme Hi-Res, Impossible
  Master. Label kualitas hanya dari header file yang terbukti — tidak ada
  upscale atau label palsu. Kalau sumber lossless tidak ketemu, aplikasi
  jujur turun tingkat dan menyebutkan alasannya.
- **Lossless** dari file milikmu sendiri (lokal, WebDAV, SMB), addon
  pilihanmu sendiri (Pengaturan › Sumber, termasuk katalog addon NovarioN),
  dan sumber lossless daring. Lagu bisa naik ke Lossless di tengah pemutaran
  saat file aslinya ketemu.
- **Unduhan Ultra mencoba Lossless dulu**; kalau benar-benar tidak ada,
  labelnya jujur. Smart Download: Medium/High/Ultra. Lirik lagu unduhan
  tersimpan untuk offline.
- **EQ 10 band** (31 Hz–16 kHz) + **AutoEQ pintar** parametrik maks. 10
  filter, anti-clipping otomatis, **Audiophile Profile** per DAC/headphone.
- **Amura Audio 3D** (Steam Audio) menyala bawaan, diunduh sesuai
  perangkatmu saja supaya APK tetap ramping.
- Jalur bit-perfect dengan Google Oboe dan **Fondasi Ultra**: rute output
  aktif, sample rate, dan status exclusive ditampilkan apa adanya — kalau
  perangkat tidak memberi mode exclusive, aplikasi mengatakannya, tidak
  mengaku bit-perfect.
- **PC Connect**: kendalikan pemutaran dari browser PC lewat jaringan
  lokal + PIN.
- Export/transcode MP3 dan WAV, preset ekspor TikTok/WhatsApp
  Status/Instagram.

## Lirik & NovarioN AI

- Banyak penyedia lirik, termasuk **Velora Lyrics**.
- **Romanisasi 13 bahasa** langsung aktif (termasuk Jepang dengan kamus
  bacaan JMdict+KANJIDIC2, Korea, dan Arab), bisa dimatikan per lagu.
- **Chord 🎹/🎸** di atas lirik tersinkron, lengkap diagram jari.
  Chord dibuat AI, bisa tidak akurat.
- Karaoke slider waktu lirik, Recap tahunan, chip NovarioN AI
  "Putar My Mix".

## Tampilan, bahasa & sosial

- **20 bahasa UI** (label inti; string langka fallback Inggris).
- **Atur Beranda**, Jumlah kaca Tinggi/Normal/Rendah, **Liquid Glass**
  sebagai toggle terpisah, Dynamic Island, widget.
- Login Google, sinkron data antarperangkat, Chat Global, profil gaya
  Instagram, akun privat, runtutan api.

## Perpustakaan & integrasi

- **Tab Saved** di Musik lokal: bagikan dari TikTok/Instagram/YouTube/
  medsos lain masuk sini.
- **Pencari duplikat** Musik lokal, hapus hanya setelah konfirmasi.
- **Wear OS menyatu di APK**: aplikasi jam terpasang otomatis ke jam
  Wear OS yang terhubung, tanpa APK terpisah.
- **Last.fm dengan API key milikmu sendiri**; key tersimpan terenkripsi
  di perangkat saja.
- **Cadangan pengaturan & tema**: ekspor/impor satu berkas, tanpa token
  atau key.

## Transparansi & lisensi

- Source code terbuka di [`source/`](source/) — paket sumber patch
  NovarioN beserta batas jujurnya (bukan source tree upstream utuh;
  baca `source/README.md`).
- 19 izin, semuanya terkait fitur. Tanpa iklan.
- NovarioN dilisensikan di bawah **GNU General Public License v3.0** —
  teks resmi di [`LICENSE`](LICENSE), sama seperti basisnya, Metrolist.
  Komponen pihak ketiga tetap pada lisensinya masing-masing; daftarnya di
  `source/THIRD_PARTY_NOTICES.md`.
- Nama dan logo NovarioN, kunci penandatanganan, server, dan data pengguna
  tidak ikut dalam lisensi kode.
- Data musik & lirik berasal dari YouTube Music, Deezer, LRCLIB, dan
  penyedia lain yang disebut di dalam aplikasi; NovarioN tidak
  berafiliasi dengan mereka.

## Dukungan

- Email: novarion-support@googlegroups.com
- Saweria: https://saweria.co/NovarioN · Ko-fi: https://ko-fi.com/novarion31
- TikTok: [@novarion.cosmos6](https://www.tiktok.com/@novarion.cosmos6)
