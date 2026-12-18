# 301 Animasi Penelusuran Lagu pasti tampil: overlay tidak diizinkan/gagal
# -> panel Kenali lagu dalam aplikasi (bar level mic asli yang sama, panel
# pemilik mic, ketemu -> Search terisi); jalur overlay QS yang T tidak
# berubah — NOTES-301-animasi-layar.md. Guard read-only/idempoten.
_nv301 = 'java/com/novarion/app/nv/'
_pure301 = open(os.path.join(B, _nv301 + 'Nv169QsPure.java'), encoding='utf-8').read()
_ov301 = open(os.path.join(B, _nv301 + 'Nv169Qs.java'), encoding='utf-8').read()
_qs301 = open(os.path.join(B, _nv301 + 'Nv159Qs.java'), encoding='utf-8').read()
_svc301 = open(os.path.join(B, _nv301 + 'Nv159QsSvc.java'), encoding='utf-8').read()
_rc301 = open(os.path.join(B, _nv301 + 'Nv146Rc.java'), encoding='utf-8').read()
for _n in ['MODE_PANEL = 2', 'public static int surface(boolean overlayShown)']:
    assert _n in _pure301, '301 pure missing ' + _n
for _n in ['public static boolean canOverlay(Context c)', 'static boolean show(final Context a)',
           '301: panel fallback']:
    assert _n in _ov301, '301 overlay missing ' + _n
for _n in ['boolean overlay = Nv169Qs.show(a);',
           'Nv169QsPure.surface(overlay) == Nv169QsPure.MODE_PANEL',
           'if (openPanel(a)) { finishTramp(a); return true; }',
           'static boolean openPanel(Context c)',
           'if (!Nv169Qs.canOverlay(svc))',
           'new Intent(c, RecognitionLaunchActivity.class)',
           'X_ORIGIN, Nv159QsPure.ORIGIN_NOTIFICATION',
           'Nv105T.p("qs301_panel"']:
    assert _n in _qs301, '301 qs missing ' + _n
# akar 301 tidak boleh kembali: hasil show() diabaikan = dengar tak terlihat
assert 'Nv169Qs.show(a); //' not in _qs301, '301: hasil overlay diabaikan lagi'
assert 'getForegroundService(c, 15921' not in _qs301, \
    '301: notifikasi fallback langsung ke service lagi (tanpa animasi)'
for _n in ['origin != Nv159QsPure.ORIGIN_TRAMPOLINE && !Nv169Qs.isShowing()',
           'Nv169Qs.show(this)', '298 auto-open Search']:
    assert _n in _svc301, '301 svc missing ' + _n
for _n in ['Nv169Qs.setLevel(lvl);', 'p.orb.setLevel(lvl);', 'drawBars298(']:
    assert _n in _rc301, '301 panel missing ' + _n
LOG.append('301 animasi layar penelusuran guard ok')
