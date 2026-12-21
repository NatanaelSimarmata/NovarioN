#!/usr/bin/env bash
# Buka layar-layar penting NovarioN, ambil screenshot, kumpulkan logcat.
set -u

PAKET="com.NovarioN.app"
HASIL="hasil-cek"
mkdir -p "$HASIL"
RINGKAS="$HASIL/ringkasan.txt"
: > "$RINGKAS"

catat() { echo "$*" | tee -a "$RINGKAS"; }

adb wait-for-device
# Tunggu boot benar-benar selesai, bukan cuma perangkat terlihat.
for i in $(seq 1 60); do
  [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && break
  sleep 2
done
sleep 5
# Sembunyikan dialog error/ANR sistem dan matikan Pixel Launcher:
# dialog "Pixel Launcher isn't responding" itulah yang menutupi semua layar
# pada run #1 dan #2, jadi aplikasi tidak pernah benar-benar tercek.
adb shell settings put global hide_error_dialogs 1 >/dev/null 2>&1 || true
adb shell input keyevent 82 >/dev/null 2>&1 || true
for launcher in com.google.android.apps.nexuslauncher com.android.launcher3; do
  adb shell pm disable-user --user 0 "$launcher" >/dev/null 2>&1 || true
  adb shell am force-stop "$launcher" >/dev/null 2>&1 || true
done
adb shell settings put global window_animation_scale 0 >/dev/null 2>&1 || true
adb shell settings put global transition_animation_scale 0 >/dev/null 2>&1 || true
adb shell settings put global animator_duration_scale 0 >/dev/null 2>&1 || true

APK="$(ls apk/*.apk 2>/dev/null | head -n 1)"
if [ -z "$APK" ]; then
  catat "APK tidak ditemukan."
  exit 1
fi
catat "APK: $APK"

if adb install -r -g "$APK" > "$HASIL/pasang.txt" 2>&1; then
  catat "Pasang APK: berhasil"
else
  catat "Pasang APK: gagal, lihat pasang.txt"
  cat "$HASIL/pasang.txt"
  exit 1
fi

adb shell pm grant "$PAKET" android.permission.POST_NOTIFICATIONS >/dev/null 2>&1 || true
adb logcat -c >/dev/null 2>&1 || true

UKURAN="$(adb shell wm size | tr -d '\r' | sed -n 's/.*: \([0-9]*\)x\([0-9]*\)/\1 \2/p')"
LEBAR="$(echo "$UKURAN" | cut -d' ' -f1)"
TINGGI="$(echo "$UKURAN" | cut -d' ' -f2)"
LEBAR="${LEBAR:-1080}"
TINGGI="${TINGGI:-2400}"
catat "Layar emulator: ${LEBAR}x${TINGGI}"

foto() {
  local nama="$1"
  tangani_dialog_launcher || true
  sleep 2
  adb shell screencap -p "/sdcard/$nama.png" >/dev/null 2>&1
  adb pull "/sdcard/$nama.png" "$HASIL/$nama.png" >/dev/null 2>&1
  adb shell uiautomator dump "/sdcard/$nama.xml" >/dev/null 2>&1
  adb pull "/sdcard/$nama.xml" "$HASIL/$nama.xml" >/dev/null 2>&1
  catat "Screenshot: $nama.png"
}

# Dialog "Pixel Launcher isn't responding": ketuk Wait persis, jangan Close app.
tangani_dialog_launcher() {
  adb shell uiautomator dump /sdcard/dialog.xml >/dev/null 2>&1 || return 1
  adb pull /sdcard/dialog.xml "$HASIL/dialog.xml" >/dev/null 2>&1 || return 1
  if grep -qiE "Pixel Launcher|isn't responding|is not responding" "$HASIL/dialog.xml"; then
    catat "Dialog Pixel Launcher terdeteksi, ketuk Wait"
    python3 - "$HASIL/dialog.xml" <<'PYEOF' > /tmp/wait.txt
import re,sys
isi=open(sys.argv[1],encoding="utf-8",errors="ignore").read()
for m in re.finditer(r'<node[^>]*>',isi):
    n=m.group(0)
    t=re.search(r'text="([^"]*)"',n)
    b=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n)
    if t and b and t.group(1).strip().lower()=="wait":
        x1,y1,x2,y2=map(int,b.groups()); print((x1+x2)//2,(y1+y2)//2); break
PYEOF
    if [ -s /tmp/wait.txt ]; then read -r X Y < /tmp/wait.txt; adb shell input tap "$X" "$Y" >/dev/null 2>&1; sleep 3; return 0; fi
  fi
  return 1
}

# Ketuk elemen berdasarkan teks atau keterangan aksesibilitas dari dump terakhir.
ketuk_teks() {
  local cari="$1" berkas
  # dialog.xml hanya untuk dialog launcher; jangan sampai jadi dump layar.
  berkas="$(ls -t "$HASIL"/*.xml 2>/dev/null | grep -v '/dialog\.xml$' | head -n 1)"
  [ -n "$berkas" ] || return 1
  python3 - "$berkas" "$cari" > /tmp/titik.txt <<'PY'
import re, sys
isi = open(sys.argv[1], encoding="utf-8", errors="ignore").read()
cari = sys.argv[2].lower()
pilihan = []
for m in re.finditer(r'<node[^>]*>', isi):
    simpul = m.group(0)
    teks = re.search(r'text="([^"]*)"', simpul)
    ket = re.search(r'content-desc="([^"]*)"', simpul)
    batas = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', simpul)
    if not batas:
        continue
    label = ((teks.group(1) if teks else "") + " " + (ket.group(1) if ket else "")).strip().lower()
    if not label:
        continue
    x1, y1, x2, y2 = map(int, batas.groups())
    if x2 - x1 < 8 or y2 - y1 < 8:
        continue
    import os
    skor = (0 if label == cari else 9) if os.environ.get("PERSIS")=="1" else (0 if label == cari else (1 if label.startswith(cari) else (2 if cari in label else 9)))
    if skor < 9:
        pilihan.append((skor, (x2 - x1) * (y2 - y1), (x1 + x2) // 2, (y1 + y2) // 2))
if pilihan:
    pilihan.sort()
    print(pilihan[0][2], pilihan[0][3])
PY
  if [ -s /tmp/titik.txt ]; then
    read -r X Y < /tmp/titik.txt
    adb shell input tap "$X" "$Y" >/dev/null 2>&1
    catat "Ketuk: $cari"
    sleep 2
    return 0
  fi
  catat "Tidak ketemu di layar: $cari"
  return 1
}

ketuk_persen() {
  local X=$(( LEBAR * $1 / 100 )) Y=$(( TINGGI * $2 / 100 ))
  adb shell input tap "$X" "$Y" >/dev/null 2>&1
  sleep 2
}

geser_ke_atas() {
  adb shell input swipe $((LEBAR/2)) $((TINGGI*75/100)) $((LEBAR/2)) $((TINGGI*30/100)) 400 >/dev/null 2>&1
  sleep 1
}

kembali() {
  adb shell input keyevent 4 >/dev/null 2>&1
  sleep 2
}

# Isi kolom nama tamu dari bounds EditText di dump, bukan ketuk tengah layar:
# ketuk 50%/50% pada run #6/#7 tidak kena kolomnya, nama tidak pernah terisi.
isi_nama_tamu() {
  local berkas="$1"
  python3 - "$berkas" > /tmp/kolom.txt <<'PY'
import re, sys
isi = open(sys.argv[1], encoding="utf-8", errors="ignore").read()
for m in re.finditer(r'<node[^>]*>', isi):
    n = m.group(0)
    if 'class="android.widget.EditText"' not in n:
        continue
    b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n)
    if b:
        x1, y1, x2, y2 = map(int, b.groups())
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
  if [ -s /tmp/kolom.txt ]; then
    read -r X Y < /tmp/kolom.txt
    adb shell input tap "$X" "$Y" >/dev/null 2>&1
    sleep 1
    adb shell input text "PengujiIklan" >/dev/null 2>&1
    sleep 1
    catat "Nama tamu diisi: PengujiIklan"
    return 0
  fi
  catat "Kolom nama tamu tidak ketemu di dump."
  return 1
}

# Buka aplikasi.
adb shell monkey -p "$PAKET" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 6
foto "00-awal"

# Lewati pilihan bahasa / sambutan bila muncul.
ketuk_teks "Bahasa Indonesia" || true
foto "00b-awal"
ketuk_teks "Lanjutkan" || ketuk_teks "Lanjut" || ketuk_teks "Mulai" || true
sleep 4
foto "00c-sambutan"
# Masuk sebagai tamu: sambutan -> Continue as guest / Lanjut sebagai tamu,
# dialog nama -> isi -> Enter / tombol lanjut, sampai Beranda benar tampil.
MASUK=0
for i in 1 2 3 4 5 6 7 8; do
  foto "00d-tamu-$i"
  if grep -qiE 'text="(Beranda|Obrolan|Home|Chats)"' "$HASIL/00d-tamu-$i.xml" 2>/dev/null; then MASUK=1; break; fi
  # Dialog konfirmasi "Simpan nama ini?" dicek paling dulu: Masuk hanya
  # membuka dialog ini (run #8), tanpa ketuk Ya, simpan tidak sampai Beranda.
  if grep -qiE 'text="(Ya, simpan|Yes, save)"' "$HASIL/00d-tamu-$i.xml" 2>/dev/null; then
    PERSIS=1 ketuk_teks "Ya, simpan" || PERSIS=1 ketuk_teks "Yes, save" || true
    sleep 4; continue
  fi
  # Dialog nama dicek dulu sebelum tombol tamu, supaya tidak salah ketuk.
  if grep -qiE "Your name|Nama kamu|Nama Anda" "$HASIL/00d-tamu-$i.xml" 2>/dev/null; then
    isi_nama_tamu "$HASIL/00d-tamu-$i.xml" || true
    foto "00e-nama"
    if grep -q 'text="PengujiIklan"' "$HASIL/00e-nama.xml" 2>/dev/null; then
      catat "Nama PengujiIklan tampil di kolom."
    else
      catat "Nama PengujiIklan belum tampil di kolom, coba lagi putaran berikut."
      continue
    fi
    # Tombol masuk persis dari dump; tanpa ketuk koordinat tebakan dan
    # tanpa Enter/Back yang bisa membuang keluar aplikasi.
    PERSIS=1 ketuk_teks "Masuk" || PERSIS=1 ketuk_teks "Lanjut" || PERSIS=1 ketuk_teks "Lanjutkan" || PERSIS=1 ketuk_teks "Continue" || PERSIS=1 ketuk_teks "OK" || true
    sleep 4; continue
  fi
  if ketuk_teks "Continue as guest" || ketuk_teks "Lanjut sebagai tamu" || ketuk_teks "Sebagai tamu" || ketuk_teks "Start listening"; then sleep 3; continue; fi
  ketuk_teks "Lanjutkan" || ketuk_teks "Lanjut" || ketuk_teks "Continue" || true
  sleep 3
done
if [ "$MASUK" != "1" ]; then
  # Belum masuk Beranda: berhenti di sini. Lanjut mengetuk/Back dari layar
  # sambutan hanya membuang keluar aplikasi (run #6/#7) dan screenshot
  # berikutnya jadi menyesatkan.
  foto "01-belum-masuk"
  catat "Belum sampai Beranda, cek layar berikutnya dilewati."
  adb logcat -d > "$HASIL/logcat.txt" 2>&1 || true
  python3 - "$HASIL/logcat.txt" "$PAKET" > "$HASIL/crash.txt" <<'PY'
import sys
baris = open(sys.argv[1], encoding="utf-8", errors="ignore").read().splitlines()
paket = sys.argv[2]
for i, b in enumerate(baris):
    if "FATAL EXCEPTION" in b and any(paket in x for x in baris[i:i+4]):
        print("\n".join(baris[i:i+12]))
PY
  if [ -s "$HASIL/crash.txt" ]; then
    catat "Crash NovarioN ditemukan, lihat crash.txt"
    exit 1
  fi
  catat "Tidak ada crash NovarioN di logcat."
  exit 1
fi
foto "01-beranda"
adb shell screenrecord --time-limit 90 /sdcard/iklan.mp4 >/dev/null 2>&1 &
REKAM=$!

# Tab bawah.
for tab in Obrolan Chats Jelajah Explore Perpustakaan Library Pengaturan Settings; do
  if ketuk_teks "$tab"; then
    foto "02-$(echo "$tab" | tr '[:upper:]' '[:lower:]')"
    if [ "$tab" = "Pengaturan" ] || [ "$tab" = "Settings" ]; then
      geser_ke_atas
      foto "02b-pengaturan-bawah"
    fi
  fi
done

ketuk_teks "Beranda" || ketuk_teks "Home" || true
foto "03-beranda-lagi"

# Mode YouTube bila tombolnya ada di beranda.
if ketuk_teks "YouTube"; then
  foto "04-youtube"
  kembali
fi

# Ketuk lagu pertama yang terlihat, lalu pemutar mini bila ada.
ketuk_persen 50 42
foto "05-setelah-ketuk-lagu"
ketuk_persen 50 88
foto "06-pemutar"

for gaya in Kartu Piringan Clasic; do
  if ketuk_teks "$gaya"; then
    foto "07-$(echo "$gaya" | tr '[:upper:]' '[:lower:]')"
  fi
done

# Menu titik tiga di pemutar.
ketuk_teks "Lainnya" || ketuk_teks "More" || ketuk_teks "⋯" || ketuk_teks "..." || true
foto "08-menu-pemutar"
kembali

# Baris lirik / antrean.
ketuk_teks "Lirik" || true
foto "09-lirik"
kembali
ketuk_teks "Antrean" || true
foto "10-antrean"
kembali

# Panel AI dari beranda.
kembali
ketuk_teks "Beranda" || ketuk_teks "Home" || true
PERSIS=1 ketuk_teks "NovarioN AI" || PERSIS=1 ketuk_teks "AI" || true
foto "11-ai"
ketuk_persen 50 92
adb shell input text "halo" >/dev/null 2>&1
sleep 1
foto "12-ai-ketik"

adb shell pkill -INT screenrecord >/dev/null 2>&1 || true
sleep 3
adb pull /sdcard/iklan.mp4 "$HASIL/iklan.mp4" >/dev/null 2>&1 || true
catat "Video: iklan.mp4"
# Log dan keadaan akhir.
adb logcat -d > "$HASIL/logcat.txt" 2>&1 || true
# Hanya crash proses NovarioN yang dihitung; crash SystemUI/launcher
# emulator (run #6) bukan crash aplikasi.
python3 - "$HASIL/logcat.txt" "$PAKET" > "$HASIL/crash.txt" <<'PY'
import sys
baris = open(sys.argv[1], encoding="utf-8", errors="ignore").read().splitlines()
paket = sys.argv[2]
for i, b in enumerate(baris):
    if "FATAL EXCEPTION" in b and any(paket in x for x in baris[i:i+4]):
        print("\n".join(baris[i:i+12]))
PY

if adb shell pidof "$PAKET" >/dev/null 2>&1; then
  catat "Aplikasi masih jalan di akhir cek."
else
  catat "Aplikasi tidak jalan di akhir cek."
fi

if [ -s "$HASIL/crash.txt" ]; then
  catat "Crash NovarioN ditemukan, lihat crash.txt"
  head -n 40 "$HASIL/crash.txt"
  exit 1
fi

catat "Tidak ada crash NovarioN di logcat."
