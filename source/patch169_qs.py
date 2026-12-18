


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
