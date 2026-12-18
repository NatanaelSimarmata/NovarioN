


import os as _os153l

def _l153_fail(msg):
    raise Exception('patch153_loc: ' + msg)

_mf = _os153l.path.join(W, 'AndroidManifest.xml')
_m = rd(_mf)
_anchor = '<uses-permission android:name="android.permission.READ_MEDIA_AUDIO"/>'
if _m.count(_anchor) != 1:
    _l153_fail('READ_MEDIA_AUDIO anchor not found exactly once')
if 'android.permission.READ_MEDIA_VIDEO' in _m:
    _l153_fail('READ_MEDIA_VIDEO already declared (unexpected — check other patches)')
_m = _m.replace(_anchor, _anchor + '\n    <uses-permission android:name="android.permission.READ_MEDIA_VIDEO"/>')
wr(_mf, _m)
LOG.append('OK 153-loc manifest: READ_MEDIA_VIDEO added (Android 13+ video list for Perangkat › Video / Musik lokal › Video)')
