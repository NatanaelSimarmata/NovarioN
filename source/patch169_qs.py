# 1.23 r18 worker D (QS listening effect non-pausing): manifest side is assert-only.
# exec'd from patch137.py AFTER patch168_qs.py (coordinator: add 'patch169_qs.py' after it,
# in the _f158 list or a new r18 list). Globals: rd, wr, LOG, W, os, re.
# Idempotent: it never writes the manifest, so every run is the same logged verification.
#
# The effect moved from the trampoline activity (r17 Nv168Qs, which paused the video
# underneath) to a WindowManager overlay window (Nv169Qs). That needs SYSTEM_ALERT_WINDOW,
# which is ALREADY declared exactly once — in dec/ (original Metrolist) and in work/ (19
# uses-permission total, Dynamic Island uses it) — so no permission is added here and the
# count must not change. The runtime "draw over other apps" grant is checked in Nv169Qs;
# without it there is no effect and listening stays notification-only (non-pausing).
# Also pinned: the r17 tile logo (nv168_qs_n, Nova-approved) and the r9 trampoline
# taskAffinity="" (own task) must survive, and no full-screen-intent permission may appear.

_mf169qs = os.path.join(W, 'AndroidManifest.xml')
_s169qs = rd(_mf169qs)
_perms169qs = _s169qs.count('uses-permission')
assert _s169qs.count('android.permission.SYSTEM_ALERT_WINDOW') == 1, \
    '169-qs SYSTEM_ALERT_WINDOW count %d (must already be declared once, never added here)' \
    % _s169qs.count('android.permission.SYSTEM_ALERT_WINDOW')
assert 'USE_FULL_SCREEN_INTENT' not in _s169qs, '169-qs full-screen intent must not appear'

_tile169qs = re.findall(r'<service[^>]*MusicRecognizerTileService[^>]*>', _s169qs)
assert len(_tile169qs) == 1, '169-qs tile service tag count %d' % len(_tile169qs)
assert 'android:icon="@drawable/nv168_qs_n"' in _tile169qs[0], \
    '169-qs tile logo changed (patch168_qs must run first): ' + _tile169qs[0]

_tramp169qs = re.findall(r'<activity[^>]*RecognitionLaunchActivity[^>]*/>', _s169qs)
assert len(_tramp169qs) == 1, '169-qs trampoline activity tag count %d' % len(_tramp169qs)
assert 'android:taskAffinity=""' in _tramp169qs[0], \
    '169-qs trampoline taskAffinity lost (patch160_qs must run first): ' + _tramp169qs[0]

assert rd(_mf169qs).count('uses-permission') == _perms169qs, '169-qs permission count changed'
LOG.append('OK 169-qs manifest verified, unchanged (SYSTEM_ALERT_WINDOW already declared once; '
           'tile logo nv168_qs_n; trampoline own task; %d uses-permission)' % _perms169qs)
