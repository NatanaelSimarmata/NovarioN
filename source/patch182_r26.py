# NovarioN 1.23 r26 guards (1 task: chat preview fullscreen WA-style). Own-code Java only.
import os as _os182
def _rd182(rel):
    return open(_os182.path.join(B, rel), encoding='utf-8').read()
_J182 = 'java/com/novarion/app/nv/'
assert 'public final class Nv182Pure' in _rd182(_J182 + 'Nv182Pure.java'), '182 public Nv182Pure'
_chat182 = _rd182(_J182 + 'Nv113ChatAct.java')
assert 'Nv183Pure.previewSize' in _chat182, '182 fullscreen window size (r27: real-px Dialog)'
assert 'showFullscreen' in _chat182, '182 showFullscreen'
assert 'previewHeader' in _chat182, '182 WA header'
assert 'Nv182Pure.senderName' in _chat182, '182 sender name'
assert 'Nv182Pure.dayKind' in _chat182, '182 header time'
assert 'downloadBtn' in _chat182, '182 one download button'
assert 'saveBtn' not in _chat182, '182 big pill removed'
assert 'ch181_zoom' not in _chat182, '182 zoom hint removed from preview'
assert 'zoomTouch' in _chat182, '182 pinch zoom kept'
assert 'saveFileToGallery' in _chat182, '182 save to gallery kept'
assert 'ch182_you' in _rd182(_J182 + 'Nv181Dl.java'), '182 i18n keys'
LOG.append('OK 182 r26: chat preview fullscreen WA header + one download top-right, zoom kept')
