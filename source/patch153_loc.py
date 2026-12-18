# NovarioN 1.23 r2 (vc23 fix build) — worker "loc" (exec'd from patch137.py; helpers rd/wr/LOG/W from patch105.py)
# Task 10/10b: Buat Proyek › Pilih lagu › Perangkat › Video and Pustaka › Musik lokal › Video list the phone's videos.
# Android 13+ (API 33) only lets an app list other apps' videos in MediaStore with READ_MEDIA_VIDEO (READ_MEDIA_AUDIO covers
# audio only). Android <= 12 is already covered by READ_EXTERNAL_STORAGE (maxSdkVersion 32). Without the permission the user
# can still convert a video picked with the system file picker ("Pilih file video…"), so the app keeps working if it is denied.
# No other manifest / smali change: everything else is Java (Nv153Loc*, Nv149Lm, Nv122).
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
