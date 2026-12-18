


p = smali('com/metrolist/music/MainActivity')
_s = rd(p)
_sig = '.method public final handleDeepLinkIntent(Landroid/content/Intent;Landroidx/navigation/NavHostController;)V\n    .locals 8\n\n'
_anc = _sig + '    invoke-static {p0, p1, p2}, Lcom/novarion/app/nv/Nv116;->deepLink(Landroid/app/Activity;Landroid/content/Intent;Landroidx/navigation/NavHostController;)Z\n'
assert _s.count(_anc) == 1, '147-rc handleDeepLinkIntent anchor'
assert _s.count('Nv147Rc;->share') == 0, '147-rc already patched'
rep(p, _anc,
    _sig +
    '    invoke-static {p0, p1, p2}, Lcom/novarion/app/nv/Nv147Rc;->share(Landroid/app/Activity;Landroid/content/Intent;Landroidx/navigation/NavHostController;)Z\n\n'
    '    move-result v0\n\n'
    '    if-eqz v0, :nv147_rc_share\n\n'
    '    return-void\n\n'
    '    :nv147_rc_share\n'
    + _anc[len(_sig):], tag='147-rc handleDeepLinkIntent -> Nv147Rc.share (shared text -> NovarioN search)')


_mf = rd(os.path.join(W, 'AndroidManifest.xml'))
_i = _mf.index('android:name="com.metrolist.music.MainActivity"')
_j = _mf.index('</activity>', _i)
assert _mf[_i:_j].count('<action android:name="android.intent.action.SEND"/>') == 1, '147-rc MainActivity SEND filter'
assert _mf[_i:_j].count('<data android:mimeType="text/plain"/>') == 1, '147-rc MainActivity text/plain'
LOG.append('OK 147-rc manifest check: MainActivity SEND text/plain present once (no new entry)')
LOG.append('OK 147-rc done')
