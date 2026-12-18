# NovarioN 1.19 (vc22) hooks — exec'd from the end of patch118.py
p = smali('com/novarion/app/nv/NvFb')
_s = rd(p); _n = _s.count('"1.18"'); assert _n >= 1, '119 ver'
wr(p, _s.replace('"1.18"', '"1.19"'))
LOG.append('OK 119 NvFb appVersion 1.19')
# Task 1: Save to device -> Nv119.saveAsync (off main thread, own toast; finished downloads read from the index)
p = smali('com/metrolist/music/ui/menu/SongMenuKt$SongMenu$14$1$5$1$1$1')
_s = rd(p)
_a = _s.index('    invoke-static {v1, v0, v2}, Lcom/novarion/app/nv/Nv118;->save(')
_b = _s.index('    invoke-virtual {p0}, Landroid/widget/Toast;->show()V\n', _a) + len('    invoke-virtual {p0}, Landroid/widget/Toast;->show()V\n')
_s = _s[:_a] + '    invoke-static {v1, v0, v2}, Lcom/novarion/app/nv/Nv119;->saveAsync(Landroid/content/Context;Lcom/metrolist/music/playback/DownloadUtil;Ljava/lang/String;)V\n\n    :goto_0\n' + _s[_b:]
wr(p, _s)
LOG.append('OK 119 Save to device -> Nv119.saveAsync')
# Task 7: Queue sheet opaque, Kabut Batu colours, playing row brighter
p = smali('com/metrolist/music/ui/player/QueueKt')
_s = rd(p)
_h = '.method public static final Queue-TBEEUPw(Lcom/metrolist/music/ui/component/BottomSheetState;Lcom/metrolist/music/ui/component/BottomSheetState;Landroidx/compose/ui/Modifier;JJJJJZZLkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V\n    .locals 41\n'
assert _s.count(_h) == 1, '119-7 queue head'
_ins = ''
for _reg, _fn in (('p3', 'qBg'), ('p5', 'qOn'), ('p7', 'qText2'), ('p9', 'qBtn'), ('p11', 'qIcon')):
    _ins += '\n    invoke-static {}, Lcom/novarion/app/nv/Nv119Ui;->%s()J\n\n    move-result-wide %s\n' % (_fn, _reg)
_s = _s.replace(_h, _h + _ins)
_old = '    iget-wide v9, v9, Landroidx/compose/material3/ColorScheme;->surfaceContainerHigh:J\n'
assert _s.count(_old) == 1, '119-7 active row'
_s = _s.replace(_old, '    invoke-static {}, Lcom/novarion/app/nv/Nv119Ui;->qActive()J\n\n    move-result-wide v9\n')
wr(p, _s)
p = smali('com/metrolist/music/ui/player/ComposableSingletons$QueueKt$$ExternalSyntheticLambda0')
_s = rd(p)
_i = _s.index('    :pswitch_f\n')
_old = '    invoke-static {v3, v3, v3, v3, v2}, Landroidx/compose/ui/graphics/ColorKt;->Color(FFFFLandroidx/compose/ui/graphics/colorspace/ColorSpace;)J\n'
assert _s.count(_old, _i) == 1, '119-7 queue bg'
_s = _s[:_i] + _s[_i:].replace(_old, '    invoke-static {}, Lcom/novarion/app/nv/Nv119Ui;->qBg()J\n')
wr(p, _s)
LOG.append('OK 119-7 Queue: Kabut Batu colours, opaque sheet background, brighter playing row')
# Task 2: Restore dialog — no "No account found" row; Restore shows "Memulihkan…" right away
p = smali('com/metrolist/music/ui/screens/settings/SettingsHubKt$$ExternalSyntheticLambda10')
_s = rd(p)
_rx = r'    if-nez v6, :cond_19\n(?:\s*\.line \d+\n|\s*\n)*\s*if-eqz v0, :cond_18\n(?:\s*\.line \d+\n|\s*\n)*\s*goto :goto_f\n'
assert len(re.findall(_rx, _s)) == 1, '119-2 account row'
_s = re.sub(_rx, '    goto :cond_18\n', _s)
wr(p, _s)
p = smali('com/metrolist/music/ui/screens/settings/AboutScreenKt$$ExternalSyntheticLambda1')
_s = rd(p)
_old = '    invoke-virtual {v0, v9, v2}, Lcom/metrolist/music/viewmodels/BackupRestoreViewModel;->restore(Landroid/content/Context;Landroid/net/Uri;)V\n'
assert _s.count(_old) == 1, '119-2 restore click'
_s = _s.replace(_old, '    invoke-static {v9}, Lcom/novarion/app/nv/Nv119;->restoring(Landroid/content/Context;)V\n\n' + _old)
wr(p, _s)
LOG.append('OK 119-2 Restore dialog: account row removed, Memulihkan… progress on first tap')
# Task 6: Statistik — 3rd card "Playlist" next to Terpopuler Mingguan / Bulanan
p = smali('com/metrolist/music/ui/screens/StatsScreenKt')
_s = rd(p)
_old = 'Lkotlin/collections/ArraysKt;->filterNotNull([Ljava/lang/Object;)Ljava/util/List;'
assert _s.count(_old) == 1, '119-6 stats'
wr(p, _s.replace(_old, 'Lcom/novarion/app/nv/Nv119Ui;->statsPlaylists([Ljava/lang/Object;)Ljava/util/List;'))
p = smali('androidx/navigation/internal/NavControllerImpl')
prepend(p, 'public final navigate$navigation_runtime_release(Ljava/lang/String;Landroidx/navigation/NavOptions;)V',
        '    invoke-static {p0, p1}, Lcom/novarion/app/nv/Nv119Ui;->nav(Ljava/lang/Object;Ljava/lang/String;)Z\n\n'
        '    move-result v0\n\n    if-eqz v0, :nv119_nav\n\n    return-void\n\n    :nv119_nav\n', tag='119-6 playlist card nav')
LOG.append('OK 119-6 Stats Playlist card')
# Task 8: player ⋮ -> NovarioN sheet (Nv119Menu); Sound style processor; no speed-dial pin rows; Home speed dial hidden
p = smali('com/metrolist/music/ui/player/QueueKt$$ExternalSyntheticLambda31')
_s = rd(p)
_old = '    new-instance v0, Lcom/metrolist/music/ui/player/QueueKt$$ExternalSyntheticLambda57;\n'
_i = _s.index('    packed-switch v0, :pswitch_data_0\n')
_j = _s.index(_old, _i)
assert 'BottomSheetPageState;' in _s[_i:_j] and _s.count(_old) == 2, '119-8 menu hook'
_s = _s[:_j] + ('    invoke-static {v6, v5, v4, p0}, Lcom/novarion/app/nv/Nv119Menu;->open(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Z\n\n'
                '    move-result v0\n\n    if-eqz v0, :nv119_menu\n\n    return-object v3\n\n    :nv119_menu\n') + _s[_j:]
wr(p, _s)
p = smali('com/metrolist/music/playback/MusicService$createRenderersFactory$1')
_s = rd(p)
_old = '    const/4 v2, 0x6\n\n    new-array v2, v2, [Landroidx/media3/common/audio/BaseAudioProcessor;\n'
if _s.count(_old) != 1:
    _old = re.search(r'    const/4 v2, 0x6\n(?:\s*\.line \d+\n|\s*\n)*\s*new-array v2, v2, \[Landroidx/media3/common/audio/BaseAudioProcessor;\n', _s).group(0)
_s = _s.replace(_old, '    const/4 v2, 0x7\n\n    new-array v2, v2, [Landroidx/media3/common/audio/BaseAudioProcessor;\n')
_old = '    new-instance p0, Lcom/novarion/app/nv/NvVis$Proc;\n'
assert _s.count(_old) == 1, '119-8 vis'
_s = _s.replace(_old, '    new-instance p0, Lcom/novarion/app/nv/Nv119Fx;\n\n    invoke-direct {p0}, Lcom/novarion/app/nv/Nv119Fx;-><init>()V\n\n    aput-object p0, v2, v1\n\n    const/4 v1, 0x6\n\n' + _old)
wr(p, _s)
p = smali('com/metrolist/music/ui/component/MenuKt')
prepend(p, 'public static final Material3MenuGroup(Ljava/util/List;ILandroidx/compose/runtime/Composer;II)V',
        '    invoke-static {p0}, Lcom/novarion/app/nv/Nv119Ui;->menuFilter(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object p0\n', tag='119-8 no pin rows')
p = smali('com/metrolist/music/ui/screens/HomeScreenKt')
_s = rd(p)
_rx = r'(    sget-object v3, Lcom/metrolist/music/ui/screens/HomeSection\$SpeedDial;->INSTANCE:Lcom/metrolist/music/ui/screens/HomeSection\$SpeedDial;\n(?:\s*\.line \d+\n|\s*\n)*)    if-nez v2, :cond_44\n'
assert len(re.findall(_rx, _s)) == 1, '119-8 home speed dial'
wr(p, re.sub(_rx, r'\1    goto :cond_44\n', _s))
LOG.append('OK 119-8 player sheet, sound style processor, pin rows removed, Home speed dial hidden')
# ---------------------------------------------------------------- chain: 1.20
exec(open(os.path.join(B, "patch120.py")).read())
