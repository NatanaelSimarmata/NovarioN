# NovarioN 1.00 vc37 — task 3 Dynamic Island (worker "di"). exec'd from patch137.py.
# All logic is own Java (Nv137Di / Nv137DiView); hook = one line in Nv105.init (Java, not smali).
# Manifest: SYSTEM_ALERT_WINDOW is required. The original Metrolist manifest (dec/) ALREADY declares it, so normally
# nothing changes here; add it only if it is missing (never twice), assert exactly one afterwards.
_mf137 = os.path.join(W, 'AndroidManifest.xml')
_ms137 = rd(_mf137)
_perm137 = '<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW"/>'
if _ms137.count('android.permission.SYSTEM_ALERT_WINDOW') == 0:
    _a137 = '<uses-permission android:name="android.permission.INTERNET"/>'
    assert _ms137.count(_a137) == 1, 'di137 manifest anchor'
    _ms137 = _ms137.replace(_a137, _a137 + '\n    ' + _perm137)
    wr(_mf137, _ms137)
    LOG.append('137 di: manifest + SYSTEM_ALERT_WINDOW')
else:
    LOG.append('137 di: SYSTEM_ALERT_WINDOW already in manifest (original Metrolist) - unchanged')
assert rd(_mf137).count('android.permission.SYSTEM_ALERT_WINDOW') == 1, 'di137 SYSTEM_ALERT_WINDOW count'
assert 'AccessibilityService' not in rd(_mf137) and 'BIND_ACCESSIBILITY_SERVICE' not in rd(_mf137), 'di137 no accessibility'
