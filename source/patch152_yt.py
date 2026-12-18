


def _yt152_one(path, old, new, tag):
    s = rd(path)
    n = s.count(old)
    assert n == 1, '152-yt %s anchor count %d' % (tag, n)
    wr(path, s.replace(old, new, 1))
    LOG.append('OK 152-yt ' + tag)

_NV152 = 'Lcom/novarion/app/nv/Nv152Yt;'
_p152 = smali('com/metrolist/music/MainActivity')


_yt152_one(_p152,
'''    invoke-static {p0}, Lcom/novarion/app/upd/NvUpdate;->init(Landroid/content/Context;)V

    invoke-static {p0}, Lcom/novarion/app/nv/NvCtx;->init(Landroid/content/Context;)V
''',
'''    invoke-static {p0}, Lcom/novarion/app/upd/NvUpdate;->init(Landroid/content/Context;)V

    invoke-static {p0}, Lcom/novarion/app/nv/NvCtx;->init(Landroid/content/Context;)V

    invoke-static {p0, p1}, ''' + _NV152 + '''->onCreate(Landroid/app/Activity;Landroid/os/Bundle;)V
''', 'MainActivity.onCreate -> Nv152Yt.onCreate (C6 restore YouTube mode)')


_yt152_one(_p152,
'''    invoke-super {p0, p1}, Landroidx/activity/ComponentActivity;->onNewIntent(Landroid/content/Intent;)V
''',
'''    invoke-super {p0, p1}, Landroidx/activity/ComponentActivity;->onNewIntent(Landroid/content/Intent;)V

    invoke-static {p0, p1}, ''' + _NV152 + '''->onNewIntent(Landroid/app/Activity;Landroid/content/Intent;)V
''', 'MainActivity.onNewIntent -> Nv152Yt.onNewIntent (C6 targets keep priority)')
