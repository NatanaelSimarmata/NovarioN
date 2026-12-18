# 1.23 r8 worker "pip" (#1 PiP window too big -> small like the in-app Back/^ mini player).
# exec'd from patch137.py (globals: smali, rd, wr, LOG, W, os).
#
# Root cause (proof in Nv159PipPure javadoc): MainActivity's original <layout> carries
# minWidth=280dip/minHeight=320dip. Android's PiP size spec treats that as the activity's preferred
# PiP size and uses it (adjusted to the video aspect) as the DEFAULT PiP size: for 16:9 the height
# stays 320dp and the width becomes 320*16/9=569dp, clamped by the system to almost the full screen
# width — Nova's r7 screenshot. The aspect ratio / source-rect hint passed in code were not the cause.
#
# Fix: square 108x108dp min size. Same formula then gives 192x108dp for 16:9 (mini-card size),
# 108x192dp for 9:16, 144x108dp for 4:3, 252x108dp for 21:9. defaultWidth/defaultHeight
# (420x700dp freeform launch size) stay untouched; the smaller min only also lets the user shrink
# a split-screen/freeform window further than before. No new permission (19 total, unchanged).

_mf159 = os.path.join(W, 'AndroidManifest.xml')
_s159 = rd(_mf159)
_old159 = ('<layout android:defaultHeight="700.0dip" android:defaultWidth="420.0dip" '
           'android:minHeight="320.0dip" android:minWidth="280.0dip"/>')
_new159 = ('<layout android:defaultHeight="700.0dip" android:defaultWidth="420.0dip" '
           'android:minHeight="108.0dip" android:minWidth="108.0dip"/>')
assert _s159.count(_new159) == 0, '159-pip manifest <layout> already shrunk (double patch?)'
assert _s159.count(_old159) == 1, '159-pip manifest <layout> anchor count %d' % _s159.count(_old159)
_s159 = _s159.replace(_old159, _new159, 1)
wr(_mf159, _s159)
LOG.append('OK 159-pip manifest MainActivity <layout> min 280x320 -> 108x108dip (PiP mini-sized, no new permission)')
