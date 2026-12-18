# 1.07 vc44 coordinator: App Check (Play Integrity) needs the GMS version meta-data that play-services-basement reads.
_pm = os.path.join(W, 'AndroidManifest.xml')
_s = rd(_pm)
_a = '<application android:allowBackup="true"'
assert _s.count(_a) == 1, '144-ac: application anchor'
_i = _s.index('>', _s.index(_a)) + 1
assert 'com.google.android.gms.version' not in _s, '144-ac: meta-data already present'
_s = _s[:_i] + '\n        <meta-data android:name="com.google.android.gms.version" android:value="12451000"/>' + _s[_i:]
wr(_pm, _s); LOG.append('OK 144-ac manifest: meta-data com.google.android.gms.version = 12451000')
