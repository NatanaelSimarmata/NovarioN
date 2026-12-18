


import os
_mf243 = os.path.join(W, 'AndroidManifest.xml')
_m243 = open(_mf243, encoding='utf-8').read()
assert 'android:allowBackup="true"' in _m243, '243 allowBackup anchor'
_m243 = _m243.replace('android:allowBackup="true"', 'android:allowBackup="false"', 1)
_a243 = 'android:exported="true" android:name="com.metrolist.music.playback.alarm.MusicAlarmRescheduleReceiver"'
assert _a243 in _m243, '243 alarm receiver anchor'
_m243 = _m243.replace(_a243, _a243.replace('exported="true"', 'exported="false"'), 1)
open(_mf243, 'w', encoding='utf-8').write(_m243)
LOG.append('OK 243 manifest allowBackup=false + alarm receiver non-exported')
