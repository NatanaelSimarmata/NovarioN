# Truth Final r7 worker "pip" (#2 YouTube video picture-in-picture, #3 draggable mini is pure Java).
# exec'd from patch137.py (globals: smali, rd, wr, LOG, W, os).
# 1) Manifest: MainActivity android:supportsPictureInPicture="true" (configChanges already carries
#    orientation|screenLayout|screenSize|smallestScreenSize, so PiP resize never recreates the activity).
#    No new permission. Name is still com.metrolist.* here; rebrand151 renames later.
# 2) MainActivity gains three thin overrides forwarding to public Nv158Pip (logic + guards live there):
#    onUserLeaveHint (Home/recents gesture -> enter PiP when a YouTube video is playing),
#    onPictureInPictureModeChanged (expand vs dismiss), onResume (restore dialogs after a dismissed PiP).
#    None of the three exists in MainActivity today (checked: only onCreate/onDestroy/onNewIntent/onStart/
#    dispatchTouchEvent), so these are pure additions; super calls keep the original behaviour.

_mf158 = os.path.join(W, 'AndroidManifest.xml')
_s158 = rd(_mf158)
_a158 = ('<activity android:configChanges="density|keyboard|keyboardHidden|navigation|orientation|screenLayout|screenSize|smallestScreenSize" '
         'android:exported="true" android:launchMode="singleTask" android:name="com.metrolist.music.MainActivity" '
         'android:resizeableActivity="true"')
assert _s158.count(_a158) == 1, '158-pip manifest MainActivity anchor count %d' % _s158.count(_a158)
assert 'supportsPictureInPicture' not in _s158, '158-pip manifest already has supportsPictureInPicture'
_s158 = _s158.replace(_a158, _a158 + ' android:supportsPictureInPicture="true"', 1)
wr(_mf158, _s158)
LOG.append('OK 158-pip manifest MainActivity supportsPictureInPicture=true (no new permission)')

_p158 = smali('com/metrolist/music/MainActivity')
_s158 = rd(_p158)
for _sig158 in ('onUserLeaveHint()V', 'onPictureInPictureModeChanged(ZLandroid/content/res/Configuration;)V',
                'onResume()V', 'Nv158Pip'):
    assert _sig158 not in _s158, '158-pip MainActivity already has ' + _sig158
_NV158 = 'Lcom/novarion/app/nv/Nv158Pip;'
_SUP158 = 'Lcom/metrolist/music/Hilt_MainActivity;'
_m158 = (
    '\n.method protected onUserLeaveHint()V\n'
    '    .locals 0\n\n'
    '    invoke-super {p0}, ' + _SUP158 + '->onUserLeaveHint()V\n\n'
    '    invoke-static {p0}, ' + _NV158 + '->onUserLeaveHint(Landroid/app/Activity;)V\n\n'
    '    return-void\n'
    '.end method\n'
    '\n.method public onPictureInPictureModeChanged(ZLandroid/content/res/Configuration;)V\n'
    '    .locals 0\n\n'
    '    invoke-super {p0, p1, p2}, ' + _SUP158 + '->onPictureInPictureModeChanged(ZLandroid/content/res/Configuration;)V\n\n'
    '    invoke-static {p0, p1}, ' + _NV158 + '->onPipModeChanged(Landroid/app/Activity;Z)V\n\n'
    '    return-void\n'
    '.end method\n'
    '\n.method protected onResume()V\n'
    '    .locals 0\n\n'
    '    invoke-super {p0}, ' + _SUP158 + '->onResume()V\n\n'
    '    invoke-static {p0}, ' + _NV158 + '->onResume(Landroid/app/Activity;)V\n\n'
    '    return-void\n'
    '.end method\n')
wr(_p158, _s158.rstrip('\n') + '\n' + _m158)
LOG.append('OK 158-pip MainActivity onUserLeaveHint/onPictureInPictureModeChanged/onResume -> Nv158Pip')
