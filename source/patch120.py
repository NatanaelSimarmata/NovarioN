# NovarioN 1.20 (vc23) hooks — exec'd from the end of patch119.py
p = smali('com/novarion/app/nv/NvFb')
_s = rd(p); _n = _s.count('"1.19"'); assert _n >= 1, '120 ver'
wr(p, _s.replace('"1.19"', '"1.20"'))
LOG.append('OK 120 NvFb appVersion 1.20')

# Task 5: song ⋮ menu (not playing) -> Nv120Song glass sheet
p = smali('com/metrolist/music/ui/menu/SongMenuKt')
prepend(p, 'public static final SongMenu(Lcom/metrolist/music/db/entities/Song;Lcom/metrolist/music/db/entities/Event;Lcom/metrolist/music/db/entities/PlaylistSong;Ljava/lang/String;Lkotlin/jvm/functions/Function0;ZLandroidx/compose/runtime/Composer;II)V',
        '    move-object/from16 v0, p0\n\n    move-object/from16 v1, p1\n\n    move-object/from16 v2, p2\n\n    move-object/from16 v3, p4\n\n'
        '    invoke-static {v0, v1, v2, v3}, Lcom/novarion/app/nv/Nv120Song;->open(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Lkotlin/jvm/functions/Function0;)Z\n\n'
        '    move-result v0\n\n    if-eqz v0, :nv120_sm\n\n    return-void\n\n    :nv120_sm\n', tag='120-5 SongMenu')
p = smali('com/metrolist/music/ui/menu/YouTubeSongMenuKt')
prepend(p, 'public static final YouTubeSongMenu(Lcom/metrolist/innertube/models/SongItem;Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;II)V',
        '    move-object/from16 v0, p0\n\n    move-object/from16 v1, p1\n\n'
        '    invoke-static {v0, v1}, Lcom/novarion/app/nv/Nv120Song;->openYt(Ljava/lang/Object;Lkotlin/jvm/functions/Function0;)Z\n\n'
        '    move-result v0\n\n    if-eqz v0, :nv120_ysm\n\n    return-void\n\n    :nv120_ysm\n', tag='120-5 YouTubeSongMenu')
LOG.append('OK 120-5 SongMenu / YouTubeSongMenu -> Nv120Song')

# Task 4: list ⋯ menus — remember which list the menu belongs to (rows added in Nv119Ui.menuFilter -> Nv120List.inject)
p = smali('com/metrolist/music/ui/menu/PlaylistScreenMenusKt')
prepend(p, 'public static final AutoPlaylistMenu(ILkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Ljava/util/List;Ljava/lang/String;Landroidx/compose/runtime/Composer;I)V',
        '    move-object/from16 v0, p4\n\n    move-object/from16 v1, p5\n\n    move-object/from16 v2, p3\n\n'
        '    invoke-static {v0, v1, v2}, Lcom/novarion/app/nv/Nv120List;->ctxAuto(Ljava/util/List;Ljava/lang/String;Lkotlin/jvm/functions/Function0;)V\n', tag='120-4 auto')
prepend(p, 'public static final LocalPlaylistMenu(Lcom/metrolist/music/db/entities/Playlist;Ljava/util/List;Landroid/content/Context;ILkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V',
        '    move-object/from16 v0, p0\n\n    move-object/from16 v1, p1\n\n    const/4 v2, 0x0\n\n'
        '    invoke-static {v0, v1, v2}, Lcom/novarion/app/nv/Nv120List;->ctxLocal(Ljava/lang/Object;Ljava/util/List;Lkotlin/jvm/functions/Function0;)V\n', tag='120-4 local')
p = smali('com/metrolist/music/ui/menu/AlbumMenuKt')
prepend(p, 'public static final AlbumMenu(Lcom/metrolist/music/db/entities/Album;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V',
        '    move-object/from16 v0, p0\n\n    move-object/from16 v1, p1\n\n'
        '    invoke-static {v0, v1}, Lcom/novarion/app/nv/Nv120List;->ctxAlbum(Ljava/lang/Object;Lkotlin/jvm/functions/Function0;)V\n', tag='120-4 album')
p = smali('com/metrolist/music/ui/menu/YouTubeAlbumMenuKt')
prepend(p, 'public static final YouTubeAlbumMenu(Lcom/metrolist/innertube/models/AlbumItem;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V',
        '    move-object/from16 v0, p0\n\n    move-object/from16 v1, p1\n\n'
        '    invoke-static {v0, v1}, Lcom/novarion/app/nv/Nv120List;->ctxYtAlbum(Ljava/lang/Object;Lkotlin/jvm/functions/Function0;)V\n', tag='120-4 yt album')
p = smali('com/metrolist/music/ui/menu/YouTubePlaylistMenuKt')
prepend(p, 'public static final YouTubePlaylistMenu(Lcom/metrolist/innertube/models/PlaylistItem;Ljava/util/List;Lkotlinx/coroutines/CoroutineScope;Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;II)V',
        '    move-object/from16 v0, p0\n\n    move-object/from16 v1, p1\n\n    move-object/from16 v2, p3\n\n'
        '    invoke-static {v0, v1, v2}, Lcom/novarion/app/nv/Nv120List;->ctxYtPl(Ljava/lang/Object;Ljava/util/List;Lkotlin/jvm/functions/Function0;)V\n', tag='120-4 yt playlist')
LOG.append('OK 120-4 list menu context hooks (auto / local / album / YouTube album / YouTube playlist)')

# Task 5: Home speed dial only when something is pinned (1.19 always hid it)
p = smali('com/metrolist/music/ui/screens/HomeScreenKt')
_s = rd(p)
_rx = r'(    sget-object v3, Lcom/metrolist/music/ui/screens/HomeSection\$SpeedDial;->INSTANCE:Lcom/metrolist/music/ui/screens/HomeSection\$SpeedDial;\n(?:\s*\.line \d+\n|\s*\n)*)    goto :cond_44\n'
assert len(re.findall(_rx, _s)) == 1, '120 home speed dial'
wr(p, re.sub(_rx, r'\1    invoke-static {}, Lcom/novarion/app/nv/Nv120;->hasPinned()Z\n\n    move-result v4\n\n    if-eqz v4, :cond_44\n\n    if-nez v2, :cond_44\n', _s))
LOG.append('OK 120-5 Home speed dial shown only with pinned items')

# Task 3: NovarioN dialogs follow the theme (NvUtil.dark = theme mode; fixed white / dark boxes -> theme card colour)
p = smali('com/novarion/app/nv/NvUtil')
prepend(p, 'static dark(Landroid/content/Context;)Z',
        '    invoke-static {}, Lcom/novarion/app/nv/Nv120Ui;->known()Z\n\n    move-result v0\n\n    if-eqz v0, :nv120_dk\n\n'
        '    invoke-static {p0}, Lcom/novarion/app/nv/Nv120Ui;->dark(Landroid/content/Context;)Z\n\n    move-result v0\n\n    return v0\n\n    :nv120_dk\n', tag='120-3 NvUtil.dark')
_n = 0
for _c in ('NvDev', 'NvName', 'NvDiscoverView', 'NvGate'):
    p = smali('com/novarion/app/nv/' + _c)
    _s = rd(p)
    _s, k1 = re.subn(r'    const (v\d+), -0x80806\n', r'    invoke-static {}, Lcom/novarion/app/nv/Nv120Ui;->bgLight()I\n\n    move-result \1\n', _s)
    _s, k2 = re.subn(r'    const (v\d+), -0xe1e1de\n', r'    invoke-static {}, Lcom/novarion/app/nv/Nv120Ui;->bgDark()I\n\n    move-result \1\n', _s)
    assert k1 + k2 >= 1, '120-3 ' + _c
    _n += k1 + k2
    wr(p, _s)
assert _n == 9, '120-3 box colours %d' % _n
LOG.append('OK 120-3 NvUtil.dark follows the theme; %d fixed dialog box colours -> theme card' % _n)

# Task 4: verified link https://natanaelsimarmata.github.io/p/?id=… opens shared lists in the app (autoVerify kept)
mf = os.path.join(W, 'AndroidManifest.xml')
_s = rd(mf)
_old = '                <data android:pathPrefix="/NovarioN/listen"/>\n'
assert _s.count(_old) == 1, '120 manifest'
_s = _s.replace(_old, _old + '                <data android:pathPrefix="/p"/>\n')
wr(mf, _s)
LOG.append('OK 120-4 manifest: natanaelsimarmata.github.io /p (shared lists) in the verified filter')
exec(open(os.path.join(B, "patch120b.py")).read())
