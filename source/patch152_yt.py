# NovarioN 1.23 vc23 (worker yt) — C6 "remember last mode". exec'd from patch137.py (globals of patch105.py).
# Logic: java/com/novarion/app/nv/Nv152Yt.java (+ Nv152YtPure, unit-tested in qa152/yt). Both hooks are public static,
# never throw (try/catch inside), and only ADD a call — the original MainActivity code runs unchanged after them.
# (a) MainActivity.onCreate: right after NvCtx.init(this) -> Nv152Yt.onCreate(this, savedInstanceState)
#     (cold launcher start + last mode "yt" + Google user + YouTube signed in -> YouTube mode opens once the window is attached).
# (b) MainActivity.onNewIntent: right after super.onNewIntent -> Nv152Yt.onNewIntent(this, intent)
#     (notification / widget / Dynamic Island / deep link / share while the YouTube mode is up -> the mode steps aside).

def _yt152_one(path, old, new, tag):
    s = rd(path)
    n = s.count(old)
    assert n == 1, '152-yt %s anchor count %d' % (tag, n)
    wr(path, s.replace(old, new, 1))
    LOG.append('OK 152-yt ' + tag)

_NV152 = 'Lcom/novarion/app/nv/Nv152Yt;'
_p152 = smali('com/metrolist/music/MainActivity')

# (a) onCreate (p1 = the Bundle at this point; .locals 4)
_yt152_one(_p152,
'''    invoke-static {p0}, Lcom/novarion/app/upd/NvUpdate;->init(Landroid/content/Context;)V

    invoke-static {p0}, Lcom/novarion/app/nv/NvCtx;->init(Landroid/content/Context;)V
''',
'''    invoke-static {p0}, Lcom/novarion/app/upd/NvUpdate;->init(Landroid/content/Context;)V

    invoke-static {p0}, Lcom/novarion/app/nv/NvCtx;->init(Landroid/content/Context;)V

    invoke-static {p0, p1}, ''' + _NV152 + '''->onCreate(Landroid/app/Activity;Landroid/os/Bundle;)V
''', 'MainActivity.onCreate -> Nv152Yt.onCreate (C6 restore YouTube mode)')

# (b) onNewIntent (.locals 0 is enough: only p0/p1 are passed)
_yt152_one(_p152,
'''    invoke-super {p0, p1}, Landroidx/activity/ComponentActivity;->onNewIntent(Landroid/content/Intent;)V
''',
'''    invoke-super {p0, p1}, Landroidx/activity/ComponentActivity;->onNewIntent(Landroid/content/Intent;)V

    invoke-static {p0, p1}, ''' + _NV152 + '''->onNewIntent(Landroid/app/Activity;Landroid/content/Intent;)V
''', 'MainActivity.onNewIntent -> Nv152Yt.onNewIntent (C6 targets keep priority)')
