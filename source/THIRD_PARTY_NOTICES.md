# Third-party notices — NovarioN 1.20 (20) patch328

Daftar ini disusun dari bukti di pohon build `build-1.39` (file lisensi di
`assets_add/`, `lib152/a3d/LICENSES.md`, komentar skrip build, dan header sumber).
"Di paket" = sumber/lisensinya ikut paket ini; "di APK" = binernya ada di APK rilis
tetapi sumbernya tidak ikut paket ini (lihat `MANIFEST-PUBLISH.md`).

## Basis aplikasi

| Komponen | Lisensi | Bukti / catatan |
|---|---|---|
| Metrolist (basis fork NovarioN) | GPL-3.0 | `assets_add/nv173/README-NovarioN.txt`: "based on the open-source Metrolist project (GPL-3.0)"; teks GPL-3.0 di `LICENSE`. Sumber upstream utuh tidak di paket ini (terhapus 2026-12-02; paket ini sumber patch NovarioN). |
| ExoPlayer / Media3, AndroidX, Kotlin (dari basis Metrolist, di dalam decode dasar) | Apache-2.0 (umumnya) | Disebut di README in-APK ("ExoPlayer/Media3 pipeline"); biner ada di decode dasar `dec/` yang tidak disertakan. Kredit per-komponen upstream belum diaudit ulang di paket ini — jangan anggap daftar ini lengkap untuk isi `dec/`. |

## Native & audio

| Komponen | Versi | Lisensi | Di paket? |
|---|---|---|---|
| Google Oboe | 1.10.0 | Apache-2.0 | Ya — vendored tanpa modifikasi di `lib327/oboe/` (+ `LICENSE`, `MODULE_LICENSE_APACHE2`); JNI NovarioN di `lib327/nvaaudio_oboe_jni.cpp` |
| Steam Audio (Valve) `libphonon.so` — engine "Amura" | SDK 4.8.1 | Apache-2.0 | Lisensi ya (`assets_add/nv249/steam-audio.LICENSE.txt`, `lib152/a3d/licenses/`); biner resmi Valve tidak disertakan (diunduh per ABI oleh aplikasi / dari SDK resmi, sha256 SDK dicatat di `lib249/build249.sh`) |
| Google Resonance Audio (+ SADIE HRTF) | master `4556a46a…` | Apache-2.0 | Lisensi ya (`assets_add/nv152/`); sumber upstream tidak disertakan, tarball + sha256 dicatat di `lib152/a3d/LICENSES.md` |
| OpenAL Soft | 1.24.3 | LGPL-2.0-or-later (static) | Lisensi ya; sumber tidak disertakan — tawaran sumber LGPL & sha256 tarball di `lib152/a3d/LICENSES.md`, wrapper NovarioN di `lib152/a3d/` |
| Eigen | 3.4.0 | MPL-2.0 | Lisensi ya (`eigen.COPYING.MPL2.txt`); sumber tidak disertakan |
| pffft (marton78) | `e0bf595c…` | BSD-like (FFTPACK) | Lisensi ya; sumber tidak disertakan |
| fmt (di dalam OpenAL Soft) | 11.1.1 | MIT-style | Lisensi ya (`fmt.LICENSE.txt`) |
| FFmpeg (`libnvff.so`, audio-only) | 7.1.1 | LGPL-2.1-or-later (CONFIG_GPL/NONFREE=0) | Tidak — sumber & skrip build FFmpeg (`ff149/`) tidak ada di pohon `build-1.39`; konfigurasi dicatat di catatan build, biner di APK. **Celah transparansi: lengkapi sebelum publish bila memungkinkan.** |
| LAME (`libnvlame.so`) | 3.100 | LGPL (lihat `assets_add/nv153/lame.COPYING.LGPL.txt`) | Sebagian — JNI glue + `build.sh` NovarioN di `lib153/lame/` (sha256 tarball resmi dicatat di skrip); sumber LAME tidak disertakan |
| NovarioN native sendiri: `libnvusb`, `libnvdsd`, `libnvaaudio` (AAudio), `libnvdst`, wrapper `libnva3d` | — | GPL-3.0 (sama dengan aplikasi) | Ya — `lib151/`, `lib172/`, `lib242/`, `lib243/`, `lib152/a3d/nva3d_*` |

## Java / Android libraries (biner, tidak di paket)

| Komponen | Lisensi | Bukti |
|---|---|---|
| smbj 0.14.0 (SMB2/3) + asn-one 0.6.0 + mbassador 1.3.0 + slf4j-api 2.0.9, direlokasi ke `lib149/nv149-smbj.jar` | Apache-2.0 / Apache-2.0 / MIT / MIT | Catatan build 149-lm; jar tidak disertakan |
| Google Play services basement/tasks, Play Integrity, core-common (`lib144/*.aar/jar`) | Lisensi Google (proprietary SDK terms) | File di pohon build; tidak disertakan |
| ONNX Runtime 1.32.0 Android | MIT | `assets_add/nv131/LICENSE-onnxruntime.txt` + `ThirdPartyNotices-onnxruntime.txt` (ikut paket); biner diunduh terpisah, tidak di APK dasar |

## Model AI (diunduh terpisah atas permintaan pengguna, bukan di APK)

| Komponen | Lisensi | Bukti |
|---|---|---|
| SCNet / SCNet-large (Tong et al., ICASSP 2024), ekspor int8 ONNX oleh audiojs | MIT | `assets_add/nv131/LICENSE-scnet.txt`, `README-AI.txt` |
| Mel-Band RoFormer vocals (Kimberley Jensen), ekspor ONNX audiojs | MIT | `assets_add/nv131/LICENSE-mel-roformer.txt`, `README-AI.txt` |
| BTC chord recognition (jayg996/BTC-ISMIR19), checkpoint resmi | MIT (repo); data latih CC BY-NC-SA — risiko tafsir dicatat di sumber | `java/.../Nv260BtcPure.java` header; skeleton `assets_add/nv280/btc-skeleton.onnx.gz` ikut paket |
| Beat This! (AutoMix) | MIT (kode + bobot) | `java/.../Nv259BeatPure.java` header |

## Font & aset

| Komponen | Lisensi | Bukti |
|---|---|---|
| Font lirik: Bodoni Moda, Bungee, Cinzel, Monoton, Orbitron, Pacifico, UnifrakturCook (subset Latin) | SIL OFL 1.1 | `assets_add/nv122/OFL-fonts.txt` (teks lengkap per font) |
| Figtree (Bold/Medium/SemiBold) | SIL OFL 1.1 (font Google Fonts) | File di `assets_add/nv105/`; teks OFL generik ada di `OFL-fonts.txt`, atribusi khusus Figtree belum tercantum terpisah — lengkapi bila publish |
| Tekstur air `nv122_water.png` | CC0 1.0 (dibuat untuk NovarioN) | `assets_add/nv122/WATER-texture.txt` |
| Aset gambar/video/flame lain di `assets_add/`, `res_add/` | Karya NovarioN (GPL-3.0 sebagai bagian aplikasi) kecuali disebut lain | Perlu konfirmasi Nova untuk aset yang berasal dari desain/video kirimannya sendiri sebelum publish |

## Layanan data (bukan kode di paket; kredit di aplikasi)

YouTube Music (streaming), Deezer (API gratis, label "Data dari Deezer"),
LRCLIB & penyedia lirik lain, Internet Archive, JioSaavn, KlikBatak.com &
Doding Simalungun (Velora Lyrics, atribusi dipertahankan di aplikasi).
NovarioN tidak berafiliasi dengan penyedia-penyedia tersebut.
