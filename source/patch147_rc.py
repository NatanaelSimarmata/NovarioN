# 1.10 vc47 worker rc (task 4 "Nyanyikan -> NovarioN search"). exec()'d at the end of patch137.py with patch105.py globals.
# MainActivity already owns NovarioN's single "NovarioN" entry in the share sheet (Metrolist's ACTION_SEND text/plain
# intent-filter; the other entry "Kirim ke teman" = Nv113Share stays as it is). No manifest change, no new permission:
# shared text is routed by Nv147Rc.share() as the very first statement of handleDeepLinkIntent (before Nv116.deepLink,
# which reads getData()). false -> old code runs unchanged (YouTube / NovarioN / Spotify links, cleaned to the bare link).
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

# sanity: exactly one ACTION_SEND text/plain filter on MainActivity (the share-sheet entry we extend, not duplicate)
_mf = rd(os.path.join(W, 'AndroidManifest.xml'))
_i = _mf.index('android:name="com.metrolist.music.MainActivity"')
_j = _mf.index('</activity>', _i)
assert _mf[_i:_j].count('<action android:name="android.intent.action.SEND"/>') == 1, '147-rc MainActivity SEND filter'
assert _mf[_i:_j].count('<data android:mimeType="text/plain"/>') == 1, '147-rc MainActivity text/plain'
LOG.append('OK 147-rc manifest check: MainActivity SEND text/plain present once (no new entry)')
LOG.append('OK 147-rc done')
