# NovarioN 1.23 r21: UI/UX upgrade + "Tampilan & antarmuka" settings + permission rationale.
# exec'd from patch137.py (globals: B, W, rd, wr, LOG, os). Guard-only, idempotent:
# the work itself is own-code Java (Nv174Ui/Nv174UiPure + central hooks), no smali edits,
# no manifest/permission change (stays exactly the r20 19).
import os as _os174

def _rd174(rel):
    return open(_os174.path.join(B, rel), encoding='utf-8').read()

# settings page + pure mapping exist, public (cross-package safety)
_ui174 = _rd174('java/com/novarion/app/nv/Nv174Ui.java')
_pure174 = _rd174('java/com/novarion/app/nv/Nv174UiPure.java')
assert 'public final class Nv174Ui' in _ui174, '174: Nv174Ui not public'
assert 'public final class Nv174UiPure' in _pure174, '174: Nv174UiPure not public'
for _k174 in ('nv174_density', 'nv174_radius', 'nv174_motion', 'nv174_glass',
              'nv174_haptic', 'nv174_contrast', 'nv174_big_touch',
              'ui174_title', 'ui174_cam_d', 'ui174_mic_d', 'ui174_ovl_d'):
    assert _k174 in _ui174, '174: Nv174Ui missing ' + _k174

# hooks wired exactly once
assert _rd174('java/com/novarion/app/nv/Nv109.java').count('Nv174Ui.add(out)') == 1, '174: Nv109 hook'
assert 'Nv174UiPure.densityFactor(Nv174Ui.densityMode())' in _rd174('java/com/novarion/app/nv/Nv157Set.java'), '174: density factor'
_n120 = _rd174('java/com/novarion/app/nv/Nv120.java')
assert 'Nv174UiPure.scaledRadius(rPx, Nv174Ui.radiusMode())' in _n120, '174: radius scale'
assert 'Nv174Ui.contrastOn()' in _n120, '174: contrast'
_lock174 = _rd174('java/com/novarion/app/nv/Nv107Lock.java')
for _n174 in ('Nv174UiPure.glassBlur(glass174)', 'Nv174UiPure.glassLens(glass174)', 'Nv174UiPure.iosMotion(motion174)'):
    assert _n174 in _lock174, '174: lock missing ' + _n174
# locked Nova choices stay locked, not duplicated as r21 settings
assert '"slimNavBar"' in _rd174('java/com/novarion/app/nv/Nv134.java'), '174: slimNavBar lock lost'
assert '"slimNavBar"' not in _ui174 and '"gridItemSize"' not in _ui174, '174: locked setting duplicated'

# README shipped with UI/UX + permission rationale sections
_readme174 = _rd174('assets_add/nv173/README-NovarioN.txt')
for _n174 in ('INTERFACE AND UI/UX SETTINGS', 'PERMISSION RATIONALE', 'Tampilan &'):
    assert _n174 in _readme174, '174: README missing ' + _n174
assert _os174.path.exists(_os174.path.join(W, 'assets', 'nv173', 'README-NovarioN.txt')), \
    '174: README not in work/assets (assets_add copy order?)'

# manifest hygiene unchanged: no debuggable, cleartext base stays false (r20)
_man174 = rd(_os174.path.join(W, 'AndroidManifest.xml'))
assert 'android:debuggable="true"' not in _man174, '174: debuggable build'
_nsc174 = rd(_os174.path.join(W, 'res', 'xml', 'network_security_config.xml'))
assert '<base-config cleartextTrafficPermitted="false">' in _nsc174, '174: cleartext base regressed'

LOG.append('OK 174-ui Tampilan & antarmuka settings + permission rationale guards')
