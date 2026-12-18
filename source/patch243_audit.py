# NovarioN 1.21 patch243: tutup celah audit statis 16 Des 2026 (S1 keamanan manifes).
# allowBackup true->false (Cadangkan manual di aplikasi tidak memakai Android backup,
# jadi tidak ada fitur yang hilang; token login tidak bisa diekstrak lewat backup).
# MusicAlarmRescheduleReceiver exported true->false (broadcast sistem BOOT_COMPLETED
# tetap diterima receiver non-exported). MusicService/widget/MediaButton tetap exported
# karena memang harus dijangkau sistem/launcher; izin sensitif tetap hanya fitur nyata
# (overlay=Dynamic Island, kamera=poster/QR, mikrofon=Kenali lagu, video=Musik lokal).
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
