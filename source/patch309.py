# 309 Otomatis Perbarui data (Nova 2026-12-17 13:19): tuas 'Otomatis' di
# kartu Akun Google (bawaan mati, per akun), pilihan Perhari/Mingguan/
# Bulanan hanya saat tuas aktif dan diingat. Jadwal dicek di lifecycle
# existing (Nv139Sync.foreground/background + buka halaman akun), tanpa
# izin baru/alarm persis; jatuh tempo -> jalur Perbarui data yang sama
# persis (Nv152Sync.run -> Nv139Sync.upload, guard merge/kosong utuh),
# cap Terakhir diperbarui yang sama.
# Guard read-only/idempoten; TIDAK didaftarkan di patch137.py (tugas 309).
_nv309 = 'java/com/novarion/app/nv/'
_pure309 = open(os.path.join(B, _nv309 + 'Nv152SyncPure.java'), encoding='utf-8').read()
_ui309 = open(os.path.join(B, _nv309 + 'Nv152Sync.java'), encoding='utf-8').read()
_sync309 = open(os.path.join(B, _nv309 + 'Nv139Sync.java'), encoding='utf-8').read()
for _n in ['public static int autoPeriod(int stored)',
           'public static long autoNextDue(long last, int period, TimeZone tz)',
           'public static boolean autoDue(long last, int period, long now, TimeZone tz)',
           'public static boolean autoRetryOk(long lastTry, long now)']:
    assert _n in _pure309, '309 pure missing ' + _n
assert 'public static void maybeAuto(final Context c, int delaySec)' in _ui309, '309 maybeAuto PUBLIC hilang'
assert 'getBoolean("auto_on_" + me, false)' in _ui309, '309 bawaan harus mati'
assert 'box.setVisibility(autoOn() ? View.VISIBLE : View.GONE)' in _ui309, '309 chip hanya saat aktif'
assert 'static void press(Context c) { run(c, true); }' in _ui309, '309 press manual lewat run'
assert _ui309.count('Nv139Sync.upload(') == 1, '309 jalur upload harus tepat satu'
assert 'run(c, false)' in _ui309, '309 otomatis lewat run yang sama'
for _k in ['sync309_auto', 'sync309_daily', 'sync309_weekly', 'sync309_monthly']:
    assert '"%s"' % _k in _ui309, '309 string hilang ' + _k
assert 'Nv152Sync.maybeAuto(app, 8)' in _sync309, '309 cek saat aplikasi dibuka hilang'
assert 'Nv152Sync.maybeAuto(app, 0)' in _sync309, '309 cek saat latar hilang'
for _bad in ['AlarmManager', 'SCHEDULE_EXACT_ALARM', 'WorkManager']:
    assert _bad not in _ui309 and _bad not in _sync309, '309 dilarang ' + _bad
assert 'Nv167DataPure.refusedParts(locN, srvN)' in _sync309, '309 guard kosong server hilang'
LOG.append('309 otomatis perbarui data guard ok')
