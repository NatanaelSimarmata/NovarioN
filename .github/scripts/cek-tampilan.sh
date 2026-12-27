#!/usr/bin/env bash
# Cek bahasa lengkap NovarioN di emulator: Arab, Korea, Jepang, Prancis.
# Tamu lokal saja, tanpa akun server.
set -u
PAKET="com.NovarioN.app"
HASIL="hasil-cek"; mkdir -p "$HASIL"
RINGKAS="$HASIL/ringkasan.txt"; : > "$RINGKAS"
catat(){ echo "$*" | tee -a "$RINGKAS"; }

adb wait-for-device
for i in $(seq 1 60); do
  [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && break
  sleep 2
done
sleep 5
adb shell settings put global hide_error_dialogs 1 >/dev/null 2>&1 || true
adb shell input keyevent 82 >/dev/null 2>&1 || true

# Unduh APK bahasa lengkap dari Drive dan verifikasi MD5.
mkdir -p apk
python3 - <<'PY'
import http.cookiejar, re, urllib.parse, urllib.request
fid = "1Vd_WFfl_w72t1Z3u0n3EPm2xe6u0I6p-"
out = "apk/NovarioN-bahasa.apk"
jar = http.cookiejar.CookieJar()
op = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(jar))
op.addheaders = [("User-Agent", "Mozilla/5.0")]
url = "https://drive.google.com/uc?export=download&id=" + fid
for _ in range(5):
    with op.open(url) as r:
        ctype = r.headers.get_content_type()
        disp = r.headers.get("Content-Disposition", "")
        data = r.read()
    if "attachment" in disp or ctype != "text/html":
        open(out, "wb").write(data)
        break
    html = data.decode("utf-8", "ignore")
    m = re.search(r'<form[^>]+action="([^"]+)"[^>]*>(.*?)</form>', html, re.S)
    if not m:
        raise SystemExit("Form confirm Drive tidak ditemukan")
    fields = dict(re.findall(r'<input[^>]+name="([^"]+)"[^>]+value="([^"]*)"', m.group(2)))
    fields.setdefault("confirm", "t")
    url = m.group(1).replace("&amp;", "&") + "?" + urllib.parse.urlencode(fields)
else:
    raise SystemExit("Unduhan Drive gagal")
PY
echo "5dad4585ccf7e74d829e3f5ee143ca70  apk/NovarioN-bahasa.apk" | md5sum -c - || { catat "MD5 APK bahasa tidak cocok"; exit 1; }
catat "MD5 APK bahasa lengkap cocok"
adb install -r -g "apk/NovarioN-bahasa.apk" > "$HASIL/pasang.txt" 2>&1 \
  && catat "Pasang APK: berhasil" || { catat "Pasang gagal"; cat "$HASIL/pasang.txt"; exit 1; }

# Helper Python: dump UI, screenshot, ketuk teks, pindai teks nyasar.
cat > /tmp/helper.py <<'PY'
import re, subprocess, sys, time
HASIL = "hasil-cek"
def sh(*a):
    return subprocess.run(a, capture_output=True, text=True)
def dump(name):
    sh("adb", "shell", "uiautomator", "dump", "/sdcard/ui.xml")
    sh("adb", "pull", "/sdcard/ui.xml", f"{HASIL}/{name}.xml")
    with open(f"{HASIL}/{name}.png", "wb") as f:
        subprocess.run(["adb", "exec-out", "screencap", "-p"], stdout=f)
    try:
        return open(f"{HASIL}/{name}.xml", encoding="utf-8", errors="ignore").read()
    except OSError:
        return ""
def texts(xml):
    return [t for t in re.findall(r'text="([^"]*)"', xml) if t.strip()]
def tap_xy(x, y):
    sh("adb", "shell", "input", "tap", str(int(x)), str(int(y)))
    time.sleep(2)
def tap_text(xml, options, exact=False):
    for opt in options:
        for m in re.finditer(r'text="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
            t = m.group(1)
            if (t == opt) if exact else (opt.lower() in t.lower()):
                x = (int(m.group(2)) + int(m.group(4))) // 2
                y = (int(m.group(3)) + int(m.group(5))) // 2
                tap_xy(x, y)
                return t
    return None
def scroll(down=True):
    if down:
        sh("adb", "shell", "input", "swipe", "540", "1800", "540", "700", "400")
    else:
        sh("adb", "shell", "input", "swipe", "540", "700", "540", "1800", "400")
    time.sleep(1.5)
def back():
    sh("adb", "shell", "input", "keyevent", "4")
    time.sleep(1.5)
PY

cek_bahasa(){
  local kode="$1" nama_asli="$2"
  catat "=== Bahasa: $kode ($nama_asli) ==="
  adb shell pm clear "$PAKET" >/dev/null 2>&1
  adb shell monkey -p "$PAKET" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  sleep 6
  python3 - "$kode" "$nama_asli" <<'PY' | tee -a "$RINGKAS"
import sys, time
sys.path.insert(0, "/tmp")
from helper import dump, texts, tap_text, tap_xy, scroll, back, sh
kode, nama = sys.argv[1], sys.argv[2]

xml = dump(f"{kode}-00-pilih-bahasa")
# Cari nama bahasa asli, gulir bila perlu.
for i in range(6):
    if tap_text(xml, [nama], exact=True) or tap_text(xml, [nama]):
        print(f"{kode}: bahasa {nama} dipilih")
        break
    scroll()
    xml = dump(f"{kode}-00-pilih-bahasa-{i+1}")
else:
    print(f"{kode}: GAGAL menemukan bahasa {nama}")
xml = dump(f"{kode}-01-bahasa-terpilih")
# Tombol lanjut di bawah.
lanjut = ["Lanjutkan","Continue","続ける","Folytatás","繼續","Continuer","Continuar","Weiter","Continua","Doorgaan","Продолжить","Продовжити","Kontynuuj","Devam","متابعة","जारी","계속","ดำเนินการต่อ","Tiếp tục"]
if not tap_text(xml, lanjut):
    tap_xy(540, 2250)
xml = dump(f"{kode}-02-sambutan")
tap_text(xml, ["Don’t allow", "Don't allow", "Allow"])
xml = dump(f"{kode}-02b-sambutan")
# Masuk sebagai tamu (varian bahasa).
tamu = ["tamu","Guest","ゲスト","vendég","訪客","invité","invitado","convidado","Gast","ospite","gast","гост","гість","gość","misafir","ضيف","अतिथि","게스트","แขก","khách"]
if tap_text(xml, tamu):
    print(f"{kode}: tombol tamu diketuk")
else:
    print(f"{kode}: tombol tamu tidak ketemu, teks: {texts(xml)[:12]}")
xml = dump(f"{kode}-03-dialog-tamu")
# Isi nama tamu bila ada kolom.
if tap_text(xml, ["Ketik namamu", "Nama kamu", "اسمك", "이름", "名前", "nom", "name"]):
    sh("adb", "shell", "input", "text", "Tamu")
    time.sleep(1)
xml = dump(f"{kode}-04-nama-tamu")
masuk = ["Masuk","Sign in","ログイン","Bejelentkezés","登入","Se connecter","Iniciar sesión","Entrar","Anmelden","Accedi","Inloggen","Войти","Увійти","Zaloguj","Giriş","دخول","साइन इन","로그인","เข้าสู่ระบบ","Đăng nhập"]
tap_text(xml, masuk, exact=True) or tap_text(xml, masuk)
xml = dump(f"{kode}-05-konfirmasi")
simpan = ["Ya, simpan","Save","保存","Mentés","儲存","Enregistrer","Guardar","Speichern","Salva","Opslaan","Сохранить","Зберегти","Zapisz","Kaydet","حفظ","सहेजें","저장","บันทึก","Lưu","Oui","Yes","はい","예"]
tap_text(xml, simpan)
time.sleep(3)
xml = dump(f"{kode}-06-beranda")
print(f"{kode}: beranda teks awal: {texts(xml)[:15]}")
# Buka Pengaturan: coba label, lalu avatar kanan atas, lalu ikon gir.
atur = ["Pengaturan","Settings","設定","Beállítások","設定","Paramètres","Ajustes","Configurações","Einstellungen","Impostazioni","Instellingen","Настройки","Налаштування","Ustawienia","Ayarlar","الإعدادات","सेटिंग","설정","การตั้งค่า","Cài đặt"]
if not tap_text(xml, atur):
    tap_xy(990, 170)
    xml = dump(f"{kode}-07-profil")
    print(f"{kode}: profil teks: {texts(xml)[:15]}")
    if not tap_text(xml, atur):
        tap_xy(990, 170)
        xml = dump(f"{kode}-07b-profil")
        tap_text(xml, atur)
xml = dump(f"{kode}-08-pengaturan")
print(f"{kode}: pengaturan teks awal: {texts(xml)[:20]}")
for i in range(3):
    scroll()
    xml = dump(f"{kode}-08-pengaturan-gulir{i+1}")
# Kembali ke atas lalu buka Tampilan.
for i in range(4):
    scroll(down=False)
xml = dump(f"{kode}-09-pengaturan-atas")
tampil = ["Tampilan","Appearance","外観","Megjelenés","外觀","Apparence","Apariencia","Aparência","Erscheinungsbild","Aspetto","Uiterlijk","Внешний вид","Зовнішній вигляд","Wygląd","Görünüm","المظهر","दिखावट","외관","ลักษณะ","Giao diện"]
for i in range(5):
    if tap_text(xml, tampil):
        print(f"{kode}: menu Tampilan dibuka")
        break
    scroll()
    xml = dump(f"{kode}-09-cari-tampilan-{i+1}")
else:
    print(f"{kode}: menu Tampilan tidak ketemu")
xml = dump(f"{kode}-10-tampilan")
print(f"{kode}: tampilan teks awal: {texts(xml)[:20]}")
for i in range(4):
    scroll()
    xml = dump(f"{kode}-10-tampilan-gulir{i+1}")
back()
xml = dump(f"{kode}-11-sesudah-back")
PY
}

BATCH=2
case "$BATCH" in
1) DAFTAR="en id en-GB ja hu zh-HK fr" ;;
2) DAFTAR="es pt de it nl ru uk" ;;
*) DAFTAR="pl tr ar hi ko th vi" ;;
esac
catat "Batch $BATCH: $DAFTAR"
for k in $DAFTAR; do
  case "$k" in
    en) cek_bahasa en "English (US)" ;;
    id) cek_bahasa id "Bahasa Indonesia" ;;
    en-GB) cek_bahasa en-GB "English (UK)" ;;
    ja) cek_bahasa ja "日本語" ;;
    hu) cek_bahasa hu "Magyar" ;;
    zh-HK) cek_bahasa zh-HK "中文 (香港)" ;;
    fr) cek_bahasa fr "Français" ;;
    es) cek_bahasa es "Español" ;;
    pt) cek_bahasa pt "Português" ;;
    de) cek_bahasa de "Deutsch" ;;
    it) cek_bahasa it "Italiano" ;;
    nl) cek_bahasa nl "Nederlands" ;;
    ru) cek_bahasa ru "Русский" ;;
    uk) cek_bahasa uk "Українська" ;;
    pl) cek_bahasa pl "Polski" ;;
    tr) cek_bahasa tr "Türkçe" ;;
    ar) cek_bahasa ar "العربية" ;;
    hi) cek_bahasa hi "हिन्दी" ;;
    ko) cek_bahasa ko "한국어" ;;
    th) cek_bahasa th "ไทย" ;;
    vi) cek_bahasa vi "Tiếng Việt" ;;
  esac
done

# Pindai teks Inggris/Indonesia nyasar di semua dump per bahasa.
DAFTAR="$DAFTAR" python3 - <<'PY' | tee -a "$RINGKAS"
import glob, os, re
inggris = ["Settings", "Appearance", "Music waves", "App icon", "Display size",
           "Show outside", "Hide player", "Sign in", "Continue", "Guest",
           "Home", "Library", "Search", "Download", "Save", "Cancel", "Back",
           "Close", "Playlist", "Waves on the screen", "Current look"]
indo = ["Pengaturan", "Tampilan", "Masuk sebagai tamu", "Lanjutkan", "Perpustakaan",
        "Beranda", "Simpan", "Batal", "Kembali", "Unduh", "Pilih bahasa"]
for kode in os.environ["DAFTAR"].split():
    temuan = {}
    for path in sorted(glob.glob(f"hasil-cek/{kode}-*.xml")):
        if "-00-pilih" in path: continue
        xml = open(path, encoding="utf-8", errors="ignore").read()
        for t in re.findall(r'text="([^"]*)"', xml):
            if "notifications?" in t: continue
            for kata in (indo if kode.startswith("en") else inggris if kode=="id" else inggris+indo):
                if kata.lower() in t.lower() and t.strip():
                    temuan.setdefault(kata, set()).add(t.strip()[:80])
    if temuan:
        print(f"PINDAI {kode}: teks nyasar ditemukan:")
        for kata, contoh in sorted(temuan.items()):
            print(f"  - {kata!r}: {sorted(contoh)[:3]}")
    else:
        print(f"PINDAI {kode}: bersih, tidak ada Inggris/Indonesia nyasar")
PY

adb logcat -d > "$HASIL/logcat.txt" 2>&1 || true
if grep -q "FATAL EXCEPTION" "$HASIL/logcat.txt"; then
  grep -A5 "FATAL EXCEPTION" "$HASIL/logcat.txt" | head -20 | tee "$HASIL/crash.txt"
  catat "Ada FATAL EXCEPTION di logcat"
else
  catat "Tidak ada crash NovarioN di logcat"
fi
catat "Cek bahasa selesai"
ls "$HASIL" | tee -a "$RINGKAS"
