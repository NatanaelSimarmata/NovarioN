# 1.23 r10 worker "pip" (fix-only: r9 PiP did not appear AT ALL on Home/app-switch).
# exec'd from patch137.py (globals: smali, rd, wr, LOG, W, os). Already hooked in the 161 loop.
#
# Root cause is in Java, not the manifest (full write-up NOTES-161-pip.md / Nv161PipPure):
# r9 suppressed the synchronous manual enterPictureInPictureMode inside onUserLeaveHint while
# auto-enter was "armed", betting on system auto-enter + a 700 ms-late fallback enter. On Nova's
# TECNO HiOS auto-enter never produced a window (and sync() cached its signature + autoArmed
# BEFORE setPictureInPictureParams ran, so one throw there disabled PiP silently with no retry);
# by +700 ms the task is backgrounded and PiP entry is refused. r7/r8 entered synchronously in
# onUserLeaveHint and PiP appeared (giant) — that path is restored in Nv158Pip (auto-enter now
# always off, full -> minimal -> plain params fallback in Nv161Pip).
#
# This patch only guarantees the r9 size levers survive into r10, since they were never actually
# exercised (no window was created to size): MainActivity <layout> default 192x108dip (mini size)
# + min 108x108dip, and supportsPictureInPicture="true". Idempotent: the normal chain
# (patch159 + patch160 already ran) finds the r9 string and changes nothing; the older states
# are repaired defensively so this file also works standalone on an r7/r8 manifest.
# No new permission (19 total, unchanged). resizeableActivity/configChanges untouched.

_mf161 = os.path.join(W, 'AndroidManifest.xml')
_s161 = rd(_mf161)
assert _s161.count('android:supportsPictureInPicture="true"') == 1, \
    '161-pip manifest supportsPictureInPicture count %d (patch158_pip must run first)' \
    % _s161.count('android:supportsPictureInPicture="true"')
_new161 = ('<layout android:defaultHeight="108.0dip" android:defaultWidth="192.0dip" '
           'android:minHeight="108.0dip" android:minWidth="108.0dip"/>')
_olds161 = [
    # r8 state (patch159 ran, patch160 did not): default still 420x700
    ('<layout android:defaultHeight="700.0dip" android:defaultWidth="420.0dip" '
     'android:minHeight="108.0dip" android:minWidth="108.0dip"/>'),
    # r7/original state: default 420x700, min 280x320
    ('<layout android:defaultHeight="700.0dip" android:defaultWidth="420.0dip" '
     'android:minHeight="320.0dip" android:minWidth="280.0dip"/>'),
]
if _s161.count(_new161) == 1:
    LOG.append('OK 161-pip manifest <layout> already 192x108 default / 108x108 min + supportsPiP (idempotent, no change)')
else:
    _hit161 = [o for o in _olds161 if _s161.count(o) == 1]
    assert len(_hit161) == 1, \
        '161-pip manifest <layout> anchor not found (counts new=%d olds=%s)' \
        % (_s161.count(_new161), [_s161.count(o) for o in _olds161])
    _s161 = _s161.replace(_hit161[0], _new161, 1)
    wr(_mf161, _s161)
    LOG.append('OK 161-pip manifest MainActivity <layout> -> default 192x108dip, min 108x108dip (PiP mini-sized, no new permission)')
