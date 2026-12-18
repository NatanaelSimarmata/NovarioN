# NovarioN 1.23 r28 (7 tasks). Own-code Java + 2 smali hooks (Fokus Musik).
import os as _os184
def _rd184(rel):
    return open(_os184.path.join(B, rel), encoding='utf-8').read()
_J184 = 'java/com/novarion/app/nv/'
assert 'public final class Nv184Pure' in _rd184(_J184 + 'Nv184Pure.java'), '184 public Nv184Pure'
assert 'public final class Nv184Focus' in _rd184(_J184 + 'Nv184Focus.java'), '184 public Nv184Focus'
_chat = _rd184(_J184 + 'Nv113ChatAct.java')
assert 'Nv181Pure.zoomClamp(zoom[0] * d.getScaleFactor())' in _chat, '184 zoom (r29: r27 sensitivity restored)'
assert 'videoSeekBar' in _chat and 'SeekBar' in _chat and 'seekTo' in _chat, '184 seek bar'
assert 'new MediaController' not in _chat, '184 no dead MediaController'
assert 'previewHeader' in _chat and 'downloadBtn' in _chat, '184 header/download kept'
_imp = _rd184(_J184 + 'Nv181Imp.java')
for _k in ['analyse(', 'detectCuts', 'audioBeats', 'detectBeats', 'snapToBeats',
           'capcutMeta', 'reconcile', 'contactSheets', 'geminiClassify',
           'Nv143AiUse.commit', 'skeletonPlan', 'ensureSlots', 'imp184_dl_fail']:
    assert _k in _imp, '184 import ' + _k
assert 'basicData' not in _imp, '184 no fallback/existing-template offer'
_di = _rd184(_J184 + 'Nv137Di.java'); _div = _rd184(_J184 + 'Nv137DiView.java')
assert 'userScale' in _di and 'sizeExpandedWindow' in _di and 'ensureCardControls' in _di, '184 DI expanded size+content'
assert 'symShift' in _di and 'lockShiftX' in _di and 'expandedShiftX' in _di, '184 DI symmetry'
assert 'ensureCardControls' in _div and 'tgt = e ? expScale' in _div, '184 DI controls + animation target'
assert 'diUserScale' in _rd184(_J184 + 'Nv184Pure.java'), '184 diUserScale'
_txt = _rd184(_J184 + 'Nv145Di.java')
assert 'also sizes the expanded card' in _txt and 'mengatur ukuran kartu yang diperluas' in _txt, '184 size text'
assert 'keeps its own slim size' not in _txt and 'ukurannya sendiri' not in _txt, '184 old merged-size text gone'
_hub = _rd184(_J184 + 'Nv137Hub.java')
assert 'Nv184Focus.addRow' in _hub and 'MODE_SUARA' in _hub, '184 Fokus Musik row in Suara'
_foc = _rd184(_J184 + 'Nv184Focus.java')
assert 'fokus184_title' in _foc and 'getMode()' in _foc and 'focusIgnore' in _foc, '184 focus call detection'

# --- smali hook 1: Fokus Musik swallows focus loss/duck at the coordinator entry
_p184 = smali('com/metrolist/music/playback/AudioFocusCoordinator$$ExternalSyntheticLambda0')
prepend(_p184, 'public final onAudioFocusChange(I)V',
        '    invoke-static {p1}, Lcom/novarion/app/nv/Nv184Focus;->ignore(I)Z\n'
        '    move-result v0\n'
        '    if-eqz v0, :cond_nv184\n'
        '    return-void\n'
        '    :cond_nv184\n',
        tag='184 Fokus Musik ignore focus loss/duck (calls still pause)')

# --- smali hook 2: willPauseWhenDucked(true) so ducking is delivered to our
# listener (which already ducks via multiplier when Fokus Musik is OFF, and
# swallows it when ON) instead of the system silently lowering the volume.
_p184b = smali('com/metrolist/music/playback/AudioManagerFocusPort')
rep(_p184b,
    '    invoke-virtual {p1}, Landroid/media/AudioFocusRequest$Builder;->build()Landroid/media/AudioFocusRequest;\n',
    '    invoke-virtual {p1, v0}, Landroid/media/AudioFocusRequest$Builder;->setWillPauseWhenDucked(Z)Landroid/media/AudioFocusRequest$Builder;\n'
    '    move-result-object p1\n'
    '    invoke-virtual {p1}, Landroid/media/AudioFocusRequest$Builder;->build()Landroid/media/AudioFocusRequest;\n',
    tag='184 setWillPauseWhenDucked(true)')
_pl = _rd184(_J184 + 'Nv159Pl.java')
assert 'stickyOn' in _pl and 'setSticky' in _pl and 'nv184_tr_on' in _pl, '184 sticky translate session'
assert 'Nv159Pl.ensureStarted' in _rd184(_J184 + 'Nv105.java'), '184 sticky tap capture at init'
LOG.append('OK 184 r28: zoom+seek, Import recreate DSP+Gemini, DI expanded size/content+symmetry, Fokus Musik, sticky translate')
