


_draw168qs = os.path.join(W, 'res', 'drawable')
os.makedirs(_draw168qs, exist_ok=True)
_vec168qs = '''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp"
    android:viewportWidth="24" android:viewportHeight="24">
    <path android:fillColor="#00000000" android:strokeColor="@android:color/white"
        android:strokeWidth="2" android:strokeLineCap="round"
        android:pathData="M4.5,15 L4.5,12.5 A7.5,7.5 0 0,1 19.5,12.5 L19.5,15" />
    <path android:fillColor="@android:color/white"
        android:pathData="M6.2,13.2 L4.5,13.2 A1.7,1.7 0 0,0 2.8,14.9 L2.8,18.1 A1.7,1.7 0 0,0 4.5,19.8 L6.2,19.8 Z" />
    <path android:fillColor="@android:color/white"
        android:pathData="M17.8,13.2 L19.5,13.2 A1.7,1.7 0 0,1 21.2,14.9 L21.2,18.1 A1.7,1.7 0 0,1 19.5,19.8 L17.8,19.8 Z" />
    <path android:fillColor="#00000000" android:strokeColor="@android:color/white"
        android:strokeWidth="2.4" android:strokeLineCap="round" android:strokeLineJoin="round"
        android:pathData="M9,19.5 L9,10.5 L15,19.5 L15,10.5" />
</vector>
'''
_f168qs = os.path.join(_draw168qs, 'nv168_qs_n.xml')
_old168qs = rd(_f168qs) if os.path.exists(_f168qs) else None
assert _old168qs is None or _old168qs == _vec168qs, '168-qs nv168_qs_n.xml exists with unexpected content'
wr(_f168qs, _vec168qs)
LOG.append('OK 168-qs drawable nv168_qs_n.xml (N + headset vector, white for QS tinting)')


_mf168qs = os.path.join(W, 'AndroidManifest.xml')
_s168qs = rd(_mf168qs)
_perms168qs = _s168qs.count('uses-permission')
_tile168qs = re.findall(r'<service[^>]*MusicRecognizerTileService[^>]*>', _s168qs)
assert len(_tile168qs) == 1, '168-qs tile service tag count %d' % len(_tile168qs)
_tag168qs = _tile168qs[0]
assert 'android.permission.BIND_QUICK_SETTINGS_TILE' in _tag168qs, '168-qs tile permission changed: ' + _tag168qs
if 'android:icon="@drawable/nv168_qs_n"' in _tag168qs:
    LOG.append('OK 168-qs tile icon already nv168_qs_n (idempotent no-op)')
else:
    assert 'android:icon="@drawable/mic"' in _tag168qs, '168-qs tile icon anchor changed: ' + _tag168qs
    _new168qs = _tag168qs.replace('android:icon="@drawable/mic"',
                                  'android:icon="@drawable/nv168_qs_n"', 1)
    _s168qs = _s168qs.replace(_tag168qs, _new168qs, 1)
    wr(_mf168qs, _s168qs)
    LOG.append('OK 168-qs tile manifest icon -> @drawable/nv168_qs_n (label/state/logic untouched)')

_s168qs = rd(_mf168qs)
assert _s168qs.count('uses-permission') == _perms168qs, '168-qs permission count changed'
_tile168qs = re.findall(r'<service[^>]*MusicRecognizerTileService[^>]*>', _s168qs)
assert len(_tile168qs) == 1 and 'android:icon="@drawable/nv168_qs_n"' in _tile168qs[0], \
    '168-qs tile icon verify failed'
assert rd(_f168qs) == _vec168qs, '168-qs drawable verify failed'
LOG.append('OK 168-qs done (permissions unchanged: %d uses-permission in work manifest)' % _perms168qs)
