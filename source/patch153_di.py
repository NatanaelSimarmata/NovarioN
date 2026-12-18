# NovarioN 1.23 r2 (worker di, phone-test items 19-22 / task 4) — exec'd from patch137.py (globals of patch105.py).
# One smali hook: the Dynamic Island also starts with the playback service. Before, Nv137Di.init ran only from
# MainActivity.onCreate (Nv105.init), so when the process was (re)started for playback only (HiOS cleaned the app,
# media button / notification / Bluetooth resume) the island never came back while music played.
# MusicService.onCreate: `move-object/from16 v2, p0` (v2 = this) precedes the super call; we add our call right after
# super.onCreate() (Hilt has injected the fields by then). Context argument = the service; Nv137Di uses its app context.

_ms153 = smali('com/metrolist/music/playback/MusicService')
_a153 = '    invoke-super {v2}, Lcom/metrolist/music/playback/Hilt_MusicService;->onCreate()V\n'
rep(_ms153, _a153,
    _a153 + '\n    invoke-static {v2}, Lcom/novarion/app/nv/Nv153Di;->onService(Landroid/content/Context;)V\n',
    tag='153-di MusicService.onCreate -> Nv153Di.onService')
assert rd(_ms153).count('Lcom/novarion/app/nv/Nv153Di;->onService(Landroid/content/Context;)V') == 1
LOG.append('OK 153-di guard onService once')
