# NovarioN 1.23 r22 worker C tasks 10-12: YouTube full theme imagery, settings card groups +
# side-by-side account cards, Jelajahi 3-column grid. exec'd from patch137.py (globals: B, W, rd, LOG, os).
# Guard-only, idempotent: the work itself is own-code Java (Nv177YtTheme/Nv177ThemePure + hooks in
# YouTube-theme / settings-hub / explore-grid files), no smali edits, no manifest/permission change.
import os as _os177
import re as _re177

def _rd177(rel):
    return open(_os177.path.join(B, rel), encoding='utf-8').read()

_J177 = 'java/com/novarion/app/nv/'

# new classes public (cross-package safety), pure constants as specified
_pure177 = _rd177(_J177 + 'Nv177ThemePure.java')
_yt177 = _rd177(_J177 + 'Nv177YtTheme.java')
assert 'public final class Nv177ThemePure' in _pure177, '177: Nv177ThemePure not public'
assert 'public final class Nv177YtTheme' in _yt177, '177: Nv177YtTheme not public'
assert 'public static void apply(View v, int bg, boolean dark)' in _yt177, '177: apply not public'
assert 'public static final int COLS = 3;' in _pure177, '177: Jelajahi must be 3 columns'
# badge identity: no purple (hue 245..305)
for _hex177 in _re177.findall(r'BADGE = \{([^}]*)\}', _pure177)[0].split(','):
    _hex177 = _hex177.strip()
    if not _hex177:
        continue
    _v177 = int(_hex177, 16)
    _r177, _g177, _b177 = (_v177 >> 16) & 255, (_v177 >> 8) & 255, _v177 & 255
    _mx177, _mn177 = max(_r177, _g177, _b177), min(_r177, _g177, _b177)
    if _mx177 != _mn177:
        _d177 = float(_mx177 - _mn177)
        if _mx177 == _r177:
            _h177 = 60 * (((_g177 - _b177) / _d177) % 6)
        elif _mx177 == _g177:
            _h177 = 60 * ((_b177 - _r177) / _d177 + 2)
        else:
            _h177 = 60 * ((_r177 - _g177) / _d177 + 4)
        assert not (245 <= _h177 % 360 <= 305), '177: purple badge ' + _hex177

# 10: YouTube layer imagery wired once per surface, rows transparent, cached bitmaps only
for _f177, _n177 in [('Nv140YtMode.java', 'Nv177YtTheme.background('),
                     ('Nv140UiList.java', 'Nv177YtTheme.apply(this, p.bg, p.dark)'),
                     ('Nv140UiPages.java', 'Nv177YtTheme.apply(col, p.bg, p.dark)'),
                     ('Nv140ChPage.java', 'Nv177YtTheme.apply(root, p.bg, p.dark)'),
                     ('Nv152YtAccount.java', 'Nv177YtTheme.apply(this, p.bg, p.dark)')]:
    assert _n177 in _rd177(_J177 + _f177), '177: yt theme hook missing in ' + _f177
assert _rd177(_J177 + 'Nv140YtMode.java').count('Nv177YtTheme.apply(root, p.bg, p.dark)') == 2, '177: mode+page roots'
for _f177 in ['Nv140UiList.java', 'Nv140ChPage.java']:
    assert 'press(col, p, p.bg' not in _rd177(_J177 + _f177), '177: opaque row covers imagery ' + _f177
    assert 'press(r, p, p.bg' not in _rd177(_J177 + _f177), '177: opaque row covers imagery ' + _f177
for _n177 in ['Nv110Bg.art(c, mode)', 'Nv147ThLive.poster(c, live, false)', 'scrimColor']:
    assert _n177 in _yt177, '177: cached imagery source missing ' + _n177

# 11: settings hub card groups, all entries/routes kept exactly once, r21 UI settings intact
_hub177 = _rd177(_J177 + 'Nv137Hub.java')
for _n177 in ['HUB_GROUPS', 's177_g_audio', 's177_g_data', 's177_g_more', 'groupCard', 'groupHeader',
              '"nv:suara"', '"nv:antrean"', '"nv:timer"', '"nv:tampilan"', '"nv:bahasa"', '"nv:perangkat"',
              '"settings/ai"', '"settings/storage"', 'Nv174Ui.minRowDp()', 'Nv174Ui.haptic(v)',
              'builtVer = Nv174Ui.ver()', 'Nv148Lb.t("lb148_title")']:
    assert _n177 in _hub177, '177: hub missing ' + _n177
_grid177 = _hub177.split('static final String[][] GRID = {', 1)[1].split('};', 1)[0]
assert _grid177.count('{"nv:') + _grid177.count('{"settings/') == 8, '177: hub grid must keep 8 tiles'
_acc177 = _rd177(_J177 + 'Nv113.java')
for _n177 in ['ac113_nv', '228 Nova 19:12']:  # r33
    assert _n177 in _acc177, '177: account cards missing ' + _n177
assert '"slimNavBar"' not in _hub177 and '"gridItemSize"' not in _hub177, '177: locked setting duplicated in hub'

# 12: Jelajahi grids 3 columns, no 2-column row logic left in either grid
for _f177 in ['Nv146ExGrid.java', 'Nv108Browse.java']:
    _s177 = _rd177(_J177 + _f177)
    assert 'Nv177ThemePure.rowStart(i)' in _s177, '177: 3-col rows missing ' + _f177
    assert 'Nv177ThemePure.fillers' in _s177, '177: 3-col fillers missing ' + _f177
    assert 'i % 2 == 0' not in _s177, '177: 2-column logic left in ' + _f177
assert 'cardTextSp' in _rd177(_J177 + 'Nv146ExCard.java'), '177: explore card text sizing'

# manifest hygiene unchanged when the work tree exists: 19 permissions, no debuggable
_man177 = _os177.path.join(W, 'AndroidManifest.xml')
if _os177.path.exists(_man177):
    _m177 = rd(_man177)
    assert _m177.count('<uses-permission') == 19, '177: permission count changed'
    assert 'android:debuggable="true"' not in _m177, '177: debuggable build'

LOG.append('OK 177-theme yt imagery + settings card groups/account pair + Jelajahi 3-col guards')
