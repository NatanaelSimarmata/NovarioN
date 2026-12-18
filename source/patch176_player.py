# NovarioN 1.23 r22 worker B tasks 6-9 (player/menu/vinyl): Back delay, Bagi ke teman,
# Audio tab removed (Piringan|Video, Efisien locks Piringan), Vinyl ambient moon + lyrics
# clip, Vinyl menu detail/album. exec'd from patch137.py (globals: B, W, rd, wr, LOG, os).
# Guard-only, idempotent: work is own-code Java, no smali edits, no manifest/permission
# change (stays exactly the r21 19). Coordinator registration (after patch174_ui.py):
#   for _f176 in ['patch176_player.py']:
#       if os.path.exists(os.path.join(B, _f176)):
#           exec(open(os.path.join(B, _f176)).read())
import os as _os176

def _rd176(rel):
    return open(_os176.path.join(B, rel), encoding='utf-8').read()

# new helper + pure exist and are PUBLIC (cross-package: DI menu hook calls the helper)
_h176 = _rd176('java/com/novarion/app/nv/Nv176Player.java')
_p176 = _rd176('java/com/novarion/app/nv/Nv176PlayerPure.java')
assert 'public final class Nv176Player ' in _h176, '176: Nv176Player not public'
assert 'public final class Nv176PlayerPure' in _p176, '176: Nv176PlayerPure not public'
for _k176 in ('pm176_share', 'Bagi ke teman', 'Nv113Share.class', 'EXTRA_TEXT', 'EXTRA_SUBJECT'):
    assert _k176 in _h176, '176: helper missing ' + _k176
assert 'createChooser' not in _h176, '176: share sheet must stay bypassed'

# menu order: detail < Bagi ke teman < Dengar Bersama < ambient; LT kept once
_m176 = _rd176('java/com/novarion/app/nv/Nv119Menu.java')
assert _m176.index('t("pm119_info")') < _m176.index('Nv176Player.shareLabel()') < _m176.index('t("pm119_amb")'), '179: menu order LT removed'
assert 'rowV(a, g1, "people"' not in _m176, '179: LT row removed from player menu'
assert 'showSongDetails(a, md)' in _m176, '176: Vinyl detail fallback missing'
assert 'collapseVerified(Nv168Back.latest((BottomSheetState) sheet))' in _m176, \
    '176: album/LT verified collapse missing'

# Audio tab removed; Efisien locks Piringan (player layer)
_pt176 = _rd176('java/com/novarion/app/nv/Nv147Pt.java')
_ptp176 = _rd176('java/com/novarion/app/nv/Nv147PtPure.java')
_pl176 = _rd176('java/com/novarion/app/nv/Nv145Pl.java')
assert 'new String[]{kartu, vinyl, gambar}' in _ptp176, '203: pill labels not Kartu|Piringan|Clasic'
assert 'Nv176PlayerPure.effView(Nv159Set.locked(), rawView())' in _pt176, '176: Efisien view gate'
assert 'Nv159SetPure.effStyle' not in _pl176, '176: Efisien-Audio overlay gate back'
assert 'public static float pxPerDp()' in _pl176, '176: pxPerDp cache missing'
_off176 = _pl176.split('static float sheetOffsetPx')[1].split('static float playerProgress')[0]
assert 'Nv157Set.density()' not in _off176, '176: sheetOffsetPx prefs read per frame (Back delay)'
assert 'Nv157Set.density()' not in _rd176('java/com/novarion/app/nv/Nv169Back.java'), \
    '176: snapDown prefs read on Back path'

# Vinyl ambient moon + lyrics clip
_v176 = _rd176('java/com/novarion/app/nv/Nv145PlView.java')
for _k176 in ('hit("ambient"', 'Nv179Sleep.show(a)', 'discCapBelowArc', 'lyricsPanelTop'):
    assert _k176 in _v176, '176: vinyl missing ' + _k176
assert 'case "moon":' in _rd176('java/com/novarion/app/nv/Nv145PlIc.java'), '176: moon icon missing'

LOG.append('OK 176-player Back cache + Bagi ke teman + Piringan|Gambar + Vinyl ambient/lyrics/detail guards')
