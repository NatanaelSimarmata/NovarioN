# NovarioN 1.23 r33 worker D (tasks 7, 9, 11a-f). Own-code Java + smali hooks.
# Registration (coordinator, in patch137.py after patch188_r32.py):
#   for _f189d in ['patch189_d.py']:
#       if os.path.exists(os.path.join(B, _f189d)):
#           exec(open(os.path.join(B, _f189d)).read())
import os as _os189d
def _rd189d(rel):
    return open(_os189d.path.join(B, rel), encoding='utf-8').read()
_J189d = 'java/com/novarion/app/nv/'
assert 'public final class Nv189DPure' in _rd189d(_J189d + 'Nv189DPure.java'), '189d public Nv189DPure'
for _m in ['public static boolean keepOnTaskClear', 'public static boolean btState',
           'public static boolean canJoinRoom', 'public static boolean keepScreenOn']:
    assert _m in _rd189d(_J189d + 'Nv189DPure.java'), '189d pure ' + _m

# 7 muted: room chat blocked, join untouched
_chat189 = _rd189d(_J189d + 'Nv132Chat.java')
assert 'Nv157Am.block()' in _chat189, '189d room chat mute block'
assert 'static void join(String room)' in _chat189 and 'Nv157Am' not in _chat189.split('static void join(String room)')[1].split('static final class Msg')[0], '189d join has no mute gate'
assert 'Nv157Am.guard(a, root, in)' in _rd189d(_J189d + 'Nv132ChatUi.java'), '189d room composer guard'

# 11b/11d rows deleted (filter + search), 11f QS row name/logo
_hub189 = _rd189d(_J189d + 'Nv137Hub.java')
assert 'PERANGKAT_DROP' in _hub189 and 'lambda$-259548258' in _hub189 and 'lambda$-899676703' in _hub189, '189d drop rows'
assert 'pause_music_when_media_is_muted' in _hub189 and 'keep_playing_on_focus_loss' in _hub189, '189d search drop'
_qs189 = _rd189d(_J189d + 'Nv158Qs.java')
assert 'rowIcon(icon), text("qs158_tile"), text("qs189_desc")' in _qs189, '189d QS row name+logo'
assert 'text("qs158_title")' not in _qs189, '189d old QS row title gone'

_L189 = r'(?:[ \t]*\n|[ \t]*\.line \d+\n)*[ ]*'

# 9 Top Charts (Jelajahi): drop the 'charts_na' note at the end of fillCharts
_p189 = smali('com/novarion/app/nv/NvDiscoverView')
rep(_p189,
    r'    const-string p2, "charts_na"\n' + _L189 +
    r'invoke-static \{p2\}, Lcom/novarion/app/nv/NvText;->t\(Ljava/lang/String;\)Ljava/lang/String;\n' + _L189 +
    r'move-result-object p2\n' + _L189 +
    r'invoke-virtual \{p0, p1, p2\}, Lcom/novarion/app/nv/NvDiscoverView;->note\(Landroid/widget/LinearLayout;Ljava/lang/String;\)V\n',
    '', regex=True, tag='189d 9 charts_na note removed')

# 11a OFF must keep playing: super.onTaskRemoved pauseAllPlayersAndStopSelf()
# unless startedInForeground && isPlaying() that instant. Bypass it while
# playback is intended and live (Nv189DPure.keepOnTaskClear); paused/idle
# still falls through to super cleanup.
_p189 = smali('com/metrolist/music/playback/MusicService')
rep(_p189,
    '    invoke-super {p0, p1}, Landroidx/media3/session/MediaSessionService;->onTaskRemoved(Landroid/content/Intent;)V\n',
    '    iget-object v0, p0, Lcom/metrolist/music/playback/MusicService;->player:Landroidx/media3/exoplayer/ExoPlayerImpl;\n'
    '    if-eqz v0, :cond_nv189super\n'
    '    invoke-virtual {v0}, Landroidx/media3/exoplayer/ExoPlayerImpl;->getPlayWhenReady()Z\n'
    '    move-result v1\n'
    '    invoke-virtual {v0}, Landroidx/media3/exoplayer/ExoPlayerImpl;->getPlaybackState()I\n'
    '    move-result v2\n'
    '    invoke-static {v1, v2}, Lcom/novarion/app/nv/Nv189DPure;->keepOnTaskClear(ZI)Z\n'
    '    move-result v0\n'
    '    if-eqz v0, :cond_nv189super\n'
    '    return-void\n'
    '    :cond_nv189super\n'
    '    invoke-super {p0, p1}, Landroidx/media3/session/MediaSessionService;->onTaskRemoved(Landroid/content/Intent;)V\n',
    tag='189d 11a task-clear OFF keeps playing')

# 11b behaviour deleted: PauseOnMute read forced false (trim reset above stays)
rep(_p189,
    r'(sget-object v1, Lcom/metrolist/music/constants/PreferenceKeysKt;->PauseOnMute:Landroidx/datastore/preferences/core/Preferences\$Key;[\s\S]*?'
    r'invoke-virtual \{v0\}, Ljava/lang/Boolean;->booleanValue\(\)Z\n' + _L189 + r'move-result v0\n)',
    r'\1    const/4 v0, 0x0\n', regex=True, tag='189d 11b pause-on-mute behaviour deleted')

# 11d behaviour deleted: keepPlaying supplier always false (Mode Fokus stays)
_p189 = smali('com/metrolist/music/playback/MusicService$$ExternalSyntheticLambda6')
rep(_p189,
    '    iget-boolean p0, p0, Lcom/metrolist/music/playback/MusicService;->keepPlayingOnFocusLoss:Z\n',
    '    const/4 p0, 0x0\n',
    tag='189d 11d keep-playing-on-focus-loss behaviour deleted')

# 11c Bluetooth resume: hearing-aid/BLE-broadcast types too, null-player
# guard, resume while BUFFERING as well as READY.
_p189 = smali('com/metrolist/music/playback/MusicService$audioDeviceCallback$1')
rep(_p189,
    r'(const/4 v5, 0x7\n' + _L189 + r'if-eq v4, v5, :cond_2\n)',
    r'\1    const/16 v5, 0x17\n    if-eq v4, v5, :cond_2\n    const/16 v5, 0x1e\n    if-eq v4, v5, :cond_2\n',
    regex=True, tag='189d 11c BT hearing-aid/BLE-broadcast types')
rep(_p189,
    r'(iget-object p1, p0, Lcom/metrolist/music/playback/MusicService;->player:Landroidx/media3/exoplayer/ExoPlayerImpl;\n' + _L189 +
    r')(invoke-virtual \{p1\}, Landroidx/media3/exoplayer/ExoPlayerImpl;->getPlaybackState\(\)I\n)',
    r'\1    if-eqz p1, :cond_3\n    \2',
    regex=True, tag='189d 11c BT null-player guard')
rep(_p189,
    r'    const/4 v0, 0x3\n' + _L189 + r'if-ne p1, v0, :cond_3\n',
    '    invoke-static {p1}, Lcom/novarion/app/nv/Nv189DPure;->btState(I)Z\n'
    '    move-result v0\n'
    '    if-eqz v0, :cond_3\n',
    regex=True, tag='189d 11c BT resume buffering+ready')

LOG.append('OK 189d r33-D: muted join/chat, charts_na note gone, Perangkat 11a-f')
