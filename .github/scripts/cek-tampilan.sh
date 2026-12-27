#!/usr/bin/env bash
# Cek NovarioN di emulator CI: pasang, buka, screenshot layar penting.
# Tanpa akun tamu/test: berhenti sebelum membuat akun.
set -u
PAKET="com.NovarioN.app"; HASIL="hasil-cek"; mkdir -p "$HASIL"
RINGKAS="$HASIL/ringkasan.txt"; : > "$RINGKAS"
catat(){ echo "$*" | tee -a "$RINGKAS"; }
adb wait-for-device
for i in $(seq 1 60); do [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && break; sleep 2; done
sleep 5
adb shell settings put global hide_error_dialogs 1 >/dev/null 2>&1 || true
adb shell input keyevent 82 >/dev/null 2>&1 || true
for l in com.google.android.apps.nexuslauncher com.android.launcher3; do adb shell pm disable-user --user 0 "$l" >/dev/null 2>&1 || true; adb shell am force-stop "$l" >/dev/null 2>&1 || true; done
# Pakai build cek terbaru dari Drive, bukan APK lama workflow.
mkdir -p apk
python3 - <<'PYEOF'
import http.cookiejar, re, urllib.parse, urllib.request
fid="1qC8NTBCSAdqRCHJbHVccllkL84_e12Fz"; out="apk/NovarioN 1.24 cek-ci.apk"
jar=http.cookiejar.CookieJar(); op=urllib.request.build_opener(urllib.request.HTTPCookieProcessor(jar)); op.addheaders=[("User-Agent","Mozilla/5.0")]
url="https://drive.google.com/uc?export=download&id="+fid
for _ in range(5):
    with op.open(url) as r:
        ctype=r.headers.get_content_type(); disp=r.headers.get("Content-Disposition",""); data=r.read()
    if "attachment" in disp or ctype!="text/html":
        open(out,"wb").write(data); break
    html=data.decode("utf-8","ignore"); m=re.search(r'<form[^>]+action="([^"]+)"[^>]*>(.*?)</form>',html,re.S)
    if not m: raise SystemExit("Form confirm Drive tidak ditemukan")
    fields=dict(re.findall(r'<input[^>]+name="([^"]+)"[^>]+value="([^"]*)"',m.group(2))); fields.setdefault("confirm","t")
    url=m.group(1).replace("&amp;","&")+"?"+urllib.parse.urlencode(fields)
else: raise SystemExit("Unduhan Drive gagal")
PYEOF
echo "4844991f92d293882d5ab7a6218dba62  apk/NovarioN 1.24 cek-ci.apk" | md5sum -c - || { catat "MD5 APK cek tidak cocok"; exit 1; }
rm -f "apk/NovarioN 1.24.apk"
APK="$(ls apk/*.apk 2>/dev/null | head -n1)"; [ -n "$APK" ] || { catat "APK tidak ditemukan"; exit 1; }
md5sum "$APK" | tee -a "$RINGKAS"
if adb install -r -g "$APK" > "$HASIL/pasang.txt" 2>&1; then catat "Pasang APK: berhasil"; else catat "Pasang APK: gagal"; cat "$HASIL/pasang.txt"; exit 1; fi
adb shell pm grant "$PAKET" android.permission.POST_NOTIFICATIONS >/dev/null 2>&1 || true
adb logcat -c >/dev/null 2>&1 || true
UKURAN="$(adb shell wm size | tr -d '\r' | sed -n 's/.*: \([0-9]*\)x\([0-9]*\)/\1 \2/p')"
LEBAR="${UKURAN%% *}"; TINGGI="${UKURAN##* }"; LEBAR="${LEBAR:-1080}"; TINGGI="${TINGGI:-2400}"
catat "Layar emulator: ${LEBAR}x${TINGGI}"
foto(){ sleep 2; adb shell screencap -p "/sdcard/$1.png" >/dev/null 2>&1; adb pull "/sdcard/$1.png" "$HASIL/$1.png" >/dev/null 2>&1; adb shell uiautomator dump "/sdcard/$1.xml" >/dev/null 2>&1; adb pull "/sdcard/$1.xml" "$HASIL/$1.xml" >/dev/null 2>&1; catat "Screenshot: $1.png"; }
ketuk_teks(){
  local berkas; berkas="$(ls -t "$HASIL"/*.xml 2>/dev/null | head -n1)"; [ -n "$berkas" ] || return 1
  python3 - "$berkas" "$1" > /tmp/titik.txt <<'PY'
import re,sys
isi=open(sys.argv[1],encoding="utf-8",errors="ignore").read(); cari=sys.argv[2].lower(); pilihan=[]
for m in re.finditer(r'<node[^>]*>',isi):
    n=m.group(0); t=re.search(r'text="([^"]*)"',n); c=re.search(r'content-desc="([^"]*)"',n); b=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n)
    if not b: continue
    label=((t.group(1) if t else "")+" "+(c.group(1) if c else "")).strip().lower()
    if not label: continue
    x1,y1,x2,y2=map(int,b.groups())
    if x2-x1<8 or y2-y1<8: continue
    skor=0 if label==cari else (1 if label.startswith(cari) else (2 if cari in label else 9))
    if skor<9: pilihan.append((skor,(x2-x1)*(y2-y1),(x1+x2)//2,(y1+y2)//2))
if pilihan: pilihan.sort(); print(pilihan[0][2],pilihan[0][3])
PY
  if [ -s /tmp/titik.txt ]; then read -r X Y < /tmp/titik.txt; adb shell input tap "$X" "$Y" >/dev/null 2>&1; catat "Ketuk: $1"; sleep 3; return 0; fi
  catat "Tidak ketemu: $1"; return 1
}
geser(){ adb shell input swipe $((LEBAR/2)) $((TINGGI*75/100)) $((LEBAR/2)) $((TINGGI*30/100)) 400 >/dev/null 2>&1; sleep 1; }
kembali(){ adb shell input keyevent 4 >/dev/null 2>&1; sleep 2; }
# Cari label, geser sampai 4x bila belum tampil.
cari_ketuk(){
  local label="$1" nama="$2" i
  for i in 1 2 3 4 5; do
    foto "cari-$nama-$i"
    if ketuk_teks "$label"; then foto "$nama"; return 0; fi
    geser
  done
  foto "$nama-tidak-ketemu"; catat "Layar tidak terjangkau: $label"; return 1
}
adb shell monkey -p "$PAKET" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 6; foto "00-awal"
ketuk_teks "Bahasa Indonesia" || true; foto "00b-bahasa"
ketuk_teks "Lanjutkan" || ketuk_teks "Lanjut" || ketuk_teks "Mulai" || ketuk_teks "Continue" || true
sleep 4; foto "00c-sambutan"
jelajah(){
  catat "Beranda/layar dalam tampil, mulai jelajah."
  foto "01-beranda"
  ketuk_teks "Pengaturan" || ketuk_teks "Settings" || ketuk_teks "Perpustakaan" || true; foto "02-pengaturan-atau-perpustakaan"
  cari_ketuk "Upgrade Kualitas" "03-upgrade-kualitas" || cari_ketuk "Quantity Pax" "03-quantity-pax" || cari_ketuk "Peningkatan Kualitas" "03-peningkatan" || true
  foto "04-hub-quantity-pax"
  cari_ketuk "Peningkatan Kualitas" "05-peningkatan-foto" || true; foto "05b-peningkatan-detail"; kembali; foto "05c-hub-lagi"
  cari_ketuk "Penghapus" "06-penghapus" || true; foto "06b-penghapus-detail"; kembali; foto "06c-hub-lagi"
  cari_ketuk "Perluas" "07-perluasan" || true; foto "07b-perluasan-label"; kembali; foto "07c-hub-lagi"
  cari_ketuk "Warna AI" "08-warna-ai" || catat "Warna AI tidak tampil sebagai menu sendiri; ada di dalam Foto/Video."
  foto "08b-warna-ai-atau-hub"; kembali; kembali; foto "08c-kembali"
  cari_ketuk "Unduh dari Tautan" "09-unduh-dari-tautan" || true; foto "09b-unduh-grid"; kembali; foto "09c-kembali"
  cari_ketuk "Jaga Server" "10-jaga-server" || true; foto "10b-jaga-server-ikon"
}
ada_beranda(){ grep -qiE 'text="(Beranda|Obrolan|Perpustakaan|Home|Chats|Library)"|content-desc="(Beranda|Obrolan|Perpustakaan|Pengaturan)"' "$1" 2>/dev/null; }
if ada_beranda "$HASIL/00c-sambutan.xml"; then
  jelajah
else
  catat "TERKUNCI LOGIN: sambutan hanya Masuk dengan Google / Masuk sebagai tamu. Tamu tidak ditekan agar tidak membuat sesi/akun test."
  foto "01-terkunci-login"
  kembali; foto "02-sesudah-back"
  catat "Coba deep-link YouTube tanpa login."
  adb shell am start -a android.intent.action.VIEW -d "'https://www.youtube.com/watch?v=dQw4w9WgXcQ'" "$PAKET" >/dev/null 2>&1 || true
  sleep 5; foto "03-deep-link-youtube"
  if ada_beranda "$HASIL/03-deep-link-youtube.xml"; then jelajah; else catat "Deep-link YouTube tetap terkunci login."; fi
  catat "Coba share teks tautan TikTok ke NovarioN tanpa login."
  adb shell am start -a android.intent.action.SEND --es android.intent.extra.TEXT "'https://www.tiktok.com/@novarion.cosmos6/video/7721768324518055169'" -t text/plain -n "$PAKET/com.novarion.app.nv.Nv113Share" >/dev/null 2>&1 || true
  sleep 5; foto "04-share-tautan-tiktok"
  if ada_beranda "$HASIL/04-share-tautan-tiktok.xml"; then jelajah; else catat "Share tautan tetap terkunci / layar share apa adanya di screenshot 04."; fi
  kembali; foto "05-sesudah-share-back"
  catat "Coba deep-link novarion://listen tanpa login."
  adb shell am start -a android.intent.action.VIEW -d "'novarion://listen'" "$PAKET" >/dev/null 2>&1 || true
  sleep 5; foto "06-deep-link-novarion"
  if ada_beranda "$HASIL/06-deep-link-novarion.xml"; then jelajah; else catat "Semua jalur tanpa login terkunci; Quantity Pax/Peningkatan/Perluasan/Unduh dari Tautan/Jaga Server/Warna AI/Penghapus tidak terjangkau tanpa masuk."; fi
  foto "07-akhir-terkunci"
fi
adb logcat -d > "$HASIL/logcat.txt" 2>&1 || true
python3 - "$HASIL/logcat.txt" "$PAKET" > "$HASIL/crash.txt" <<'PY'
import sys
baris=open(sys.argv[1],encoding="utf-8",errors="ignore").read().splitlines(); paket=sys.argv[2]
for i,b in enumerate(baris):
    if "FATAL EXCEPTION" in b and any(paket in x for x in baris[i:i+4]): print("\n".join(baris[i:i+12]))
PY
if adb shell pidof "$PAKET" >/dev/null 2>&1; then catat "Aplikasi masih jalan di akhir cek."; else catat "Aplikasi tidak jalan di akhir cek."; fi
if [ -s "$HASIL/crash.txt" ]; then catat "Crash NovarioN ditemukan, lihat crash.txt"; head -n 40 "$HASIL/crash.txt"; exit 1; fi
catat "Tidak ada crash NovarioN di logcat."
