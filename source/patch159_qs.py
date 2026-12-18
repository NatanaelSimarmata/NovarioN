# 1.23 r8 worker "qs" (#9 QS tile "Penelusuran Lagu" listens without opening the app).
# exec'd from patch137.py (globals: smali, rd, wr, rep, prepend, replace_method, LOG, W, B, os, re).
#
# Route: tile onClick (patch158_qs.py -> Nv158Qs.onClick -> Nv159Qs.tileClick)
#   -> startActivityAndCollapse(RecognitionLaunchActivity + qs159_tile)  [existing transparent
#      trampoline: collapses QS, briefly-visible activity, user stays in the other app]
#   -> Nv159QsSvc microphone foreground service (Nv146Rc never-reject engine)
#   -> MainActivity RECOGNITION + qs159_* extras -> Nv159Qs.handleIntent -> Jelajahi search.
# No new permission: FOREGROUND_SERVICE, FOREGROUND_SERVICE_MICROPHONE, RECORD_AUDIO and
# POST_NOTIFICATIONS are already declared (19 total; asserted below, none added).
# The original widget flow through RecognitionLaunchActivity (no qs159_tile extra) and the
# widget's RecognitionForegroundService are untouched.

# 1) Manifest: assert the permissions + trampoline we rely on, declare the microphone FGS.
_mf159qs = os.path.join(W, 'AndroidManifest.xml')
_s159qs = rd(_mf159qs)
for _perm159qs in ('android.permission.FOREGROUND_SERVICE"',  # closing quote: not the _MICROPHONE/_MEDIA_PLAYBACK/... ones
                   'android.permission.FOREGROUND_SERVICE_MICROPHONE',
                   'android.permission.RECORD_AUDIO',
                   'android.permission.POST_NOTIFICATIONS'):
    assert _s159qs.count(_perm159qs) == 1, '159-qs permission %s count %d' % (_perm159qs, _s159qs.count(_perm159qs))
_tramp159qs = ('<activity android:excludeFromRecents="true" android:exported="false" android:launchMode="singleTask" '
               'android:name="com.metrolist.music.recognition.RecognitionLaunchActivity" android:noHistory="true" '
               'android:theme="@style/Theme.Metrolist.Transparent"/>')
assert _s159qs.count(_tramp159qs) == 1, '159-qs transparent trampoline activity anchor count %d' % _s159qs.count(_tramp159qs)
_anchor159qs = '<service android:exported="false" android:foregroundServiceType="microphone" android:name="com.metrolist.music.recognition.RecognitionForegroundService"/>'
assert _s159qs.count(_anchor159qs) == 1, '159-qs RecognitionForegroundService anchor count %d' % _s159qs.count(_anchor159qs)
assert 'Nv159QsSvc' not in _s159qs, '159-qs manifest already patched'
_svc159qs = '<service android:exported="false" android:foregroundServiceType="microphone" android:name="com.novarion.app.nv.Nv159QsSvc"/>'
wr(_mf159qs, _s159qs.replace(_anchor159qs, _anchor159qs + '\n        ' + _svc159qs))
LOG.append('OK 159-qs manifest Nv159QsSvc microphone FGS declared (exported=false, no new permission)')

# 2) Trampoline: qs159_tile taps go to Nv159Qs.trampoline; original widget flow otherwise.
_p159qs = smali('com/metrolist/music/recognition/RecognitionLaunchActivity')
assert 'Nv159Qs' not in rd(_p159qs), '159-qs trampoline smali already patched'
prepend(_p159qs, 'public final handleRecognitionLaunch()V',
    '    invoke-static {p0}, Lcom/novarion/app/nv/Nv159Qs;->trampoline(Landroid/app/Activity;)Z\n\n'
    '    move-result v0\n\n'
    '    if-eqz v0, :qs159_orig\n\n'
    '    return-void\n\n'
    '    :qs159_orig\n',
    tag='159-qs trampoline -> Nv159Qs.trampoline (qs159_tile only)')
# onNewIntent must refresh the intent first, or a second tile tap would see the stale extras.
replace_method(_p159qs, 'public final onNewIntent(Landroid/content/Intent;)V',
    '    .locals 0\n\n'
    '    invoke-super {p0, p1}, Landroid/app/Activity;->onNewIntent(Landroid/content/Intent;)V\n\n'
    '    invoke-virtual {p0, p1}, Landroid/app/Activity;->setIntent(Landroid/content/Intent;)V\n\n'
    '    invoke-virtual {p0}, Lcom/metrolist/music/recognition/RecognitionLaunchActivity;->handleRecognitionLaunch()V\n\n'
    '    return-void\n',
    tag='159-qs trampoline onNewIntent setIntent + handle')

# 3) Result intent: qs159_* extras -> Jelajahi search; original recognition navigation otherwise.
_p159main = smali('com/metrolist/music/MainActivity')
assert 'Nv159Qs' not in rd(_p159main), '159-qs MainActivity smali already patched'
prepend(_p159main, 'public static handleRecognitionIntent(Landroid/content/Intent;Landroidx/navigation/NavHostController;)V',
    '    invoke-static {p0, p1}, Lcom/novarion/app/nv/Nv159Qs;->handleIntent(Landroid/content/Intent;Landroidx/navigation/NavHostController;)Z\n\n'
    '    move-result v0\n\n'
    '    if-eqz v0, :qs159_orig\n\n'
    '    return-void\n\n'
    '    :qs159_orig\n',
    tag='159-qs handleRecognitionIntent -> Nv159Qs.handleIntent (qs159 result -> Jelajahi)')
LOG.append('OK 159-qs done')
