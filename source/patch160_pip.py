# 1.23 r9 worker "pip" (#1 PiP still giant on Home after r8; expand opened a different video).
# exec'd from patch137.py (globals: smali, rd, wr, LOG, W, os). Coordinator: hook AFTER patch159_pip.py
# in the 160 loop; do not edit patch137.py/patch105.py for this worker.
#
# Evidence (tasks/r8test-1-pip.mp4, frame-measured; full write-up NOTES-160-pip.md): the video is
# square 1:1, the in-app mini is small 16:9, but the Home PiP window was ~274x306dp (aspect ~0.89)
# despite r8's manifest min 108x108dp — close to the OLD min 280x320dp, far from 108x108. So on
# TECNO HiOS the min size alone does not decide PiP size. The one manifest size r8 left untouched
# is defaultWidth/defaultHeight 420x700dp; if HiOS (like some OEM PiP builds) sizes the window
# from that default rectangle adjusted to the aspect, 420x700 at 1:1 -> a giant near-square
# clamped to the screen, exactly what Nova filmed. Fix here: default becomes the mini size
# 192x108dp (16:9), keeping r8's square 108x108dp min. Java side (Nv160PipPure/Nv158Pip) floors
# landscape/square aspect to 16:9, pre-sets params + setAutoEnterEnabled on API 31+, and guards
# expand against feed tap-through. Trade-off, accepted: freeform/split-screen launch size of
# MainActivity becomes 192x108dp instead of 420x700dp (user can still resize up; min unchanged).
# resizeableActivity=true and configChanges (orientation|screenLayout|screenSize|
# smallestScreenSize) already correct for PiP — untouched. No new permission (19 total).
# Idempotent: a second run finds the new string, logs, and changes nothing.

_mf160 = os.path.join(W, 'AndroidManifest.xml')
_s160 = rd(_mf160)
_old160 = ('<layout android:defaultHeight="700.0dip" android:defaultWidth="420.0dip" '
           'android:minHeight="108.0dip" android:minWidth="108.0dip"/>')
_new160 = ('<layout android:defaultHeight="108.0dip" android:defaultWidth="192.0dip" '
           'android:minHeight="108.0dip" android:minWidth="108.0dip"/>')
if _s160.count(_new160) == 1 and _s160.count(_old160) == 0:
    LOG.append('OK 160-pip manifest <layout> already 192x108 default / 108x108 min (idempotent, no change)')
else:
    assert _s160.count(_old160) == 1, \
        '160-pip manifest <layout> anchor count %d (patch159_pip must run first)' % _s160.count(_old160)
    assert _s160.count(_new160) == 0, '160-pip manifest <layout> already shrunk (double patch?)'
    _s160 = _s160.replace(_old160, _new160, 1)
    wr(_mf160, _s160)
    LOG.append('OK 160-pip manifest MainActivity <layout> default 420x700 -> 192x108dip, min stays 108x108dip (PiP mini-sized, no new permission)')
