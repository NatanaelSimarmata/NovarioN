# NovarioN — paket sumber patch (source package)

> Status: **dipublish 2026-12-18** di folder `source/` repo ini (file teks;
> 68 aset biner menyusul via upload web). Paket ini disiapkan dari pohon build
> `build-1.39` untuk build **NovarioN 1.20 (versionCode 20), patch328**
> (APK: 55.376.078 byte, MD5 `fad1ee9c6bab5c67e69812cf854889d5`,
> SHA-256 `395dcd21957d81c78f2b0253e643c256429d25ccda8852b1f6dd1e25575429ad`).
> Lihat `MANIFEST-PUBLISH.md` untuk daftar persis isi paket dan yang sengaja tidak disertakan.

## Apa ini

NovarioN (`com.NovarioN.app`) adalah pemutar musik Android oleh Nova
(Natanael Simarmata), fork dari proyek open-source **Metrolist** (GPL-3.0),
dengan streaming YouTube Music, sumber kualitas audio berjenjang
(file lossless milik pengguna / WebDAV / SMB, Internet Archive, JioSaavn, YouTube),
lirik tersinkron, audio 3D "Amura", jalur bit-perfect, dan fitur sosial/runtutan.
Ringkasan fitur yang jujur (termasuk batasnya) ada di
`assets_add/nv173/README-NovarioN.txt`, file yang sama yang dikirim di dalam APK.

## Batas jujur paket ini (penting)

- NovarioN dikembangkan lewat **APK patching**: sumber asli upstream/fork awal
  terhapus pada 2026-12-02. Paket ini adalah **sumber patch NovarioN**
  (kode `nv` milik NovarioN + skrip patch + sumber native NovarioN + aset tambahan),
  **bukan** source tree upstream Metrolist yang utuh dan bukan proyek Gradle/Kotlin asli.
- Untuk membangun APK persis seperti rilis, masih dibutuhkan input yang **tidak**
  ada di paket ini: decode apktool pristine (`dec/`, dari APK dasar NovarioN 1.04),
  `cp.jar` (classpath), jar/so biner pihak ketiga (`lib144/`, `lib149/`, ONNX Runtime),
  tools (apktool, baksmali, d8, zipalign, apksigner, JDK, Android SDK/NDK r27c),
  dan kunci penandatanganan milik pembangun sendiri. Tanpa itu, paket ini
  tidak bisa menghasilkan APK yang identik bit-per-bit; ia membuktikan kode
  NovarioN-nya, bukan menggantikan seluruh rantai build.
- Dua redaksi dilakukan di salinan ini (lihat `MANIFEST-PUBLISH.md`):
  e-mail pribadi kreator diganti placeholder, dan jalur keystore di `build105.sh`
  diganti variabel lingkungan. Tidak ada secret lain yang ditemukan dalam scan.

## Isi paket

| Path | Isi |
|---|---|
| `java/com/novarion/app/nv/` | 628 file Java sumber NovarioN (`nv`), ±195 ribu baris |
| `patch*.py` (226 file) + `rebrand151.py` | Rantai patch smali/manifest/res; `patch105.py` adalah pintu masuknya (menyalin `dec/` → `work/`, lalu `exec` patch berikutnya berurutan) |
| `build105.sh` | Skrip build utama: patch → javac → d8 → baksmali → rebrand → apktool → zipalign → sign |
| `lib151/usb/`, `lib172/dsd/`, `lib242/aaudio/`, `lib243/dst/` | Sumber native NovarioN (USB DAC, dekoder DSD, AAudio, DST) |
| `lib327/` | JNI Oboe NovarioN + sumber Google Oboe 1.10.0 vendored tanpa modifikasi (Apache-2.0) |
| `lib152/a3d/` | Wrapper Audio 3D NovarioN (`nva3d_*`) + lisensi komponennya |
| `lib153/lame/` | JNI glue LAME NovarioN + skrip build (sumber LAME tidak disertakan, lihat notices) |
| `lib249/build249.sh` | Skrip build `libnva3d.so` + Steam Audio |
| `assets_add/`, `res_add/` | Aset & res tambahan NovarioN, termasuk file lisensi pihak ketiga |
| `qa/refcheck.py`, `qa150/access_check.py`, `qa152/gen_textclasses.py` | Pemeriksa QA yang dipakai build |
| `LICENSE`, `THIRD_PARTY_NOTICES.md`, `CHECKSUMS.sha256`, `MANIFEST-PUBLISH.md` | Lisensi, kredit pihak ketiga, checksum, manifes publish |

## Cara build (garis besar, jujur)

1. Siapkan decode pristine sebagai `dec/` di akar paket (apktool decode dari APK dasar;
   `dec/apktool.yml` rilis ini: `apkFileName: NovarioN-1.04.apk`, minSdk 26, targetSdk 36).
2. Siapkan tools: JDK, apktool, baksmali, d8, zipalign, apksigner, Android SDK
   (`$AJAR` = android.jar), NDK r27c untuk native; sesuaikan `B=` dan
   `~/workspace/tools/env.sh` di `build105.sh` dengan mesinmu.
3. Sediakan `cp.jar` dan biner `lib144/` + `lib149/` (jar Play services/integrity,
   `nv149-smbj.jar`, `.so` per ABI) — atau bangun `.so` dari sumber native di paket ini
   (`lib327/build.sh`, `lib151/usb/build.sh`, `lib172/dsd/build.sh`, `lib242/aaudio/build.sh`,
   `lib243/dst/build.sh`, `lib153/lame/build.sh`, `lib249/build249.sh`).
4. Set `NOVARION_KEYSTORE`, `NOVARION_KEY_ALIAS`, `NOVARION_KS_PASS_FILE` ke kuncimu sendiri
   (hasil build akan berbeda tanda tangannya dari rilis resmi Nova — itu memang seharusnya).
5. Jalankan `bash build105.sh`. QA yang biasa dipakai:
   `python3 qa/refcheck.py work`, `python3 qa150/access_check.py work` (harus 0 pelanggaran).

## Lisensi

NovarioN dilisensikan di bawah **GNU General Public License v3.0** — teks resmi
di `LICENSE`, sama seperti basisnya, Metrolist. Komponen pihak ketiga tetap pada
lisensinya masing-masing; daftar dan buktinya di `THIRD_PARTY_NOTICES.md`.
Data musik & lirik berasal dari YouTube Music, Deezer, LRCLIB, dan penyedia lain
yang disebut di dalam aplikasi; NovarioN tidak berafiliasi dengan mereka.

---

## English summary

NovarioN (`com.NovarioN.app`) is an Android music player by Nova (Natanael Simarmata),
a fork of the open-source **Metrolist** project (GPL-3.0). It is developed by APK
patching; the original upstream source tree was deleted on 2026-12-02. This package is
therefore the **NovarioN patch source** (NovarioN's own `nv` Java code, 226 patch
scripts, NovarioN native sources, and added assets) for build **1.20 (20), patch328** —
not the full upstream source and not a Gradle project. Rebuilding the exact release APK
additionally requires the pristine apktool decode (`dec/`), `cp.jar`, third-party
binaries (`lib144/`, `lib149/`), the usual Android tools/NDK r27c, and your own signing
key; see the Indonesian section above for the outline. Two redactions were made in this
copy (creator e-mail placeholder, keystore path → environment variables); no other
secrets were found. Licensed under **GPL-3.0** (`LICENSE`); third-party components keep
their own licences (`THIRD_PARTY_NOTICES.md`).
