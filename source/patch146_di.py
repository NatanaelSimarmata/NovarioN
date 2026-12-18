# NovarioN 1.09 vc46 — worker "di" (tasks 3 + 4). exec'd from patch137.py with patch105.py globals (W, rd, wr, LOG).
# Task 3 (1 tap = expand) and task 4 logic are own Java (Nv137Di*, Nv146Di*, small entry edits in Nv142AiUi).
# Only change here: manifest entry for the transparent AI panel activity com.novarion.app.nv.Nv146DiAct
# (✦ on the island card -> AI panel over the current app; mic needs a foreground activity).
# exported=false, translucent framework theme (same as Nv113Share/Nv113Glink/Nv105WidgetOk), excludeFromRecents,
# own empty taskAffinity (finishing returns to the previous app), no new permission.
_mf146 = os.path.join(W, 'AndroidManifest.xml')
_ms146 = rd(_mf146)
_name146 = 'android:name="com.novarion.app.nv.Nv146DiAct"'
assert _ms146.count(_name146) == 0, 'di146: Nv146DiAct already in manifest'
_anchor146 = 'android:name="com.novarion.app.nv.Nv113Acct" android:theme="@android:style/Theme.Material.NoActionBar"/>'
assert _ms146.count(_anchor146) == 1, 'di146 manifest anchor (Nv113Acct activity)'
_act146 = ('<activity android:configChanges="density|keyboard|keyboardHidden|navigation|orientation|screenLayout|screenSize|smallestScreenSize|uiMode" '
           'android:excludeFromRecents="true" android:exported="false" ' + _name146 + ' '
           'android:taskAffinity="" android:theme="@android:style/Theme.Translucent.NoTitleBar" android:windowSoftInputMode="adjustResize"/>')
_ms146 = _ms146.replace(_anchor146, _anchor146 + '\n        ' + _act146)
wr(_mf146, _ms146)
_chk146 = rd(_mf146)
assert _chk146.count(_name146) == 1, 'di146 Nv146DiAct count'
assert 'AccessibilityService' not in _chk146 and 'BIND_ACCESSIBILITY_SERVICE' not in _chk146, 'di146 no accessibility'
LOG.append('OK 146-di manifest: + activity Nv146DiAct (translucent AI panel, exported=false, excludeFromRecents, taskAffinity="")')
