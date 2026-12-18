


_mf147 = os.path.join(W, 'AndroidManifest.xml')
_ms147 = rd(_mf147)
assert _ms147.count('android.permission.SYSTEM_ALERT_WINDOW') == 1, 'di147: SYSTEM_ALERT_WINDOW must be declared once'
assert _ms147.count('android:name="com.novarion.app.nv.Nv146DiAct"') == 1, 'di147: 1.09 fallback panel activity kept'
assert 'BIND_ACCESSIBILITY_SERVICE' not in _ms147 and 'AccessibilityService' not in _ms147, 'di147: no accessibility'
assert 'BIND_NOTIFICATION_LISTENER_SERVICE' not in _ms147, 'di147: no notification listener'
LOG.append('OK 147-di manifest check: no change (overlay AI panel uses SYSTEM_ALERT_WINDOW; Nv146DiAct kept as fallback)')
