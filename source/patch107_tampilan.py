# 1.07 (Nova 15:02-15:10): Settings > Tampilan rows 1-10 removed (values locked in Nv105.init -> Nv107Lock),
# high refresh rate feature removed (phone decides), bottom-nav icons always the normal (LINE) set.
# exec'd from patch106.py (shares rd/wr/rep/smali/LOG).

# ---- (a) ban the 10 rows in Nv102.BANNED (Appearance "Tema" group)
_ROWS107 = ['lambda$-988644228', 'lambda$-1518450829', 'lambda$2099986583', 'lambda$-1166642994', 'lambda$-69325105',
            'lambda$-421132940', 'lambda$676184949', 'lambda$1773502838', 'lambda$-1424146569', 'lambda$-326828680',
            'lambda$255431651',
            'lambda$1068092853', 'lambda$607239486']  # 12 = Gaya animasi kata per kata (15:22), 13 = efek cahaya lirik (15:25)  # 11 = Lirik eksperimental (Nova 15:17)
p = smali('com/novarion/app/nv/Nv102')
_old = ('    filled-new-array {v0, v1, v2, v3}, [[Ljava/lang/String;\n\n    move-result-object v0\n\n'
        '    sput-object v0, Lcom/novarion/app/nv/Nv102;->BANNED:[[Ljava/lang/String;\n')
_n = 4 + len(_ROWS107)
# build explicitly (registers: v0..v3 hold the 4 old entries; v4 = array; v5/v6/v7 temps)
_new = '    const/16 v5, 0x%x\n    new-array v4, v5, [[Ljava/lang/String;\n' % _n
for k, r in enumerate(['v0', 'v1', 'v2', 'v3']):
    _new += '    const/16 v5, 0x%x\n    aput-object %s, v4, v5\n' % (k, r)
for k, lam in enumerate(_ROWS107):
    _new += ('    const-string v6, "com.metrolist.music.ui.screens.settings.ComposableSingletons$AppearanceSettingsKt"\n'
             '    const-string v7, "%s"\n'
             '    filled-new-array {v6, v7}, [Ljava/lang/String;\n'
             '    move-result-object v6\n'
             '    const/16 v5, 0x%x\n'
             '    aput-object v6, v4, v5\n') % (lam, 4 + k)
_new += '    sput-object v4, Lcom/novarion/app/nv/Nv102;->BANNED:[[Ljava/lang/String;\n'
rep(p, _old, _new, tag='107 ban Tampilan rows 1-10')
rep(p, '.method static constructor <clinit>()V\n    .locals 5\n', '.method static constructor <clinit>()V\n    .locals 8\n', tag='107 clinit locals 8')

# ---- (b) high refresh rate: never touch the window refresh rate
p = smali('com/metrolist/music/MainActivity$MetrolistApp$3$1')
replace_method(p, 'public final invokeSuspend(Ljava/lang/Object;)Ljava/lang/Object;',
               '    .locals 0\n\n    sget-object p0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;\n\n    return-object p0',
               tag='107 refresh rate: MainActivity effect is a no-op')
p = smali('com/metrolist/music/ui/screens/lockscreen/LockScreenLyricsActivity')
rep(p, '    :try_start_0\n    invoke-static {p0}, Lcom/metrolist/music/utils/DataStoreKt;->getDataStore(Landroid/content/Context;)Landroidx/datastore/core/DataStore;\n',
       '    :try_start_0\n    goto/16 :goto_4\n\n    invoke-static {p0}, Lcom/metrolist/music/utils/DataStoreKt;->getDataStore(Landroid/content/Context;)Landroidx/datastore/core/DataStore;\n',
       tag='107 refresh rate: lock-screen lyrics skips display mode')

# ---- (c) bottom navigation icons: normal set even though iconFamily = IOS
p = smali('com/metrolist/music/ui/component/IosIconsKt')
rep(p, r'(    invoke-virtual \{v0\}, Ljava/lang/Enum;->ordinal\(\)I\n(?:\s*\.line \d+\n)*\s*move-result v0\n)',
       r'\1\n'
       '    invoke-static {p0}, Lcom/metrolist/music/ui/component/IosIconsKt;->nvIsNavIcon(I)Z\n\n'
       '    move-result v1\n\n    if-eqz v1, :nv107_keep\n\n    const/4 v0, 0x0\n\n    :nv107_keep\n',
       regex=True, tag='107 nav icons -> LINE family')
_s = rd(p)
_s += '''
.method static nvIsNavIcon(I)Z
    .locals 3

    :try_start_nv
    sget-object v0, Lcom/metrolist/music/ui/screens/Screens;->MainScreens:Ljava/util/List;

    if-eqz v0, :nv_no

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :nv_loop
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :nv_no

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    instance-of v2, v1, Lcom/metrolist/music/ui/screens/Screens;

    if-eqz v2, :nv_loop

    check-cast v1, Lcom/metrolist/music/ui/screens/Screens;

    iget v2, v1, Lcom/metrolist/music/ui/screens/Screens;->iconIdActive:I

    if-eq v2, p0, :nv_yes

    iget v2, v1, Lcom/metrolist/music/ui/screens/Screens;->iconIdInactive:I

    if-eq v2, p0, :nv_yes

    goto :nv_loop
    :try_end_nv
    .catchall {:try_start_nv .. :try_end_nv} :nv_err

    :nv_yes
    const/4 v0, 0x1

    return v0

    :nv_err
    move-exception v0

    :nv_no
    const/4 v0, 0x0

    return v0
.end method
'''
wr(p, _s)
LOG.append('OK 107 nvIsNavIcon added')

# ---- (d) Experimental lyrics removed (Nova 15:17): always the stable Lyrics component
p = smali('com/metrolist/music/ui/component/LyricsKt')
rep(p, r'(    invoke-virtual \{v6\}, Ljava/lang/Boolean;->booleanValue\(\)Z\n(?:\s*\.line \d+\n)*\s*move-result v6\n)((?:\s*\.line \d+\n)*\s*if-eqz v6, :cond_6\n(?:\s*\.line \d+\n)*\s*const v6, 0x254a49b\n)',
    r'\1\n    const/4 v6, 0x0\n\2', regex=True, tag='107 experimental lyrics never used')

# ---- (e) Lyrics defaults (Nova 15:23): text size 31 sp, line spacing 1.1, position CENTER; animation default APPLE
for cls in ['com/metrolist/music/ui/component/OriginalLyricsKt', 'com/metrolist/music/ui/component/ExperimentalLyricsKt',
            'com/metrolist/music/ui/screens/lockscreen/LockScreenLyricsActivityKt',
            'com/metrolist/music/ui/screens/settings/AppearanceSettingsKt']:
    p = smali(cls)
    rep(p, r'(->LyricsTextSizeKey:Landroidx/datastore/preferences/core/Preferences\$Key;\n(?:\s*\n|\s*\.line \d+\n)*\s*const/high16 [vp]\d+, )0x41c00000    # 24.0f',
        r'\g<1>0x41f80000    # 31.0f', regex=True, tag='107 lyrics text size default 31')
    rep(p, r'(->LyricsLineSpacingKey:Landroidx/datastore/preferences/core/Preferences\$Key;\n(?:\s*\n|\s*\.line \d+\n)*\s*const [vp]\d+, )0x3f(?:99999a|a66666)    # 1\.[23]f',
        r'\g<1>0x3f8ccccd    # 1.1f', regex=True, tag='107 lyrics line spacing default 1.1')
p = smali('com/metrolist/music/ui/component/LyricsMotionKt')
rep(p, 'sget-object v0, Lcom/metrolist/music/ui/screens/settings/LyricsPosition;->LEFT:', 'sget-object v0, Lcom/metrolist/music/ui/screens/settings/LyricsPosition;->CENTER:', tag='107 DEFAULT_LYRICS_POSITION CENTER')
p = smali('com/metrolist/music/ui/component/OriginalLyricsKt')
rep(p, 'sget-object v6, Lcom/metrolist/music/ui/screens/settings/LyricsPosition;->LEFT:', 'sget-object v6, Lcom/metrolist/music/ui/screens/settings/LyricsPosition;->CENTER:', tag='107 stable lyrics position default CENTER')
p = smali('com/metrolist/music/ui/screens/settings/AppearanceSettingsKt')
rep(p, 'sget-object v10, Lcom/metrolist/music/constants/LyricsAnimationStyle;->FADE:', 'sget-object v10, Lcom/metrolist/music/constants/LyricsAnimationStyle;->APPLE:', tag='107 settings animation default APPLE')

# ---- (f) 1.08 CRASH FIX: R8 had stripped the static fields LyricsPosition.CENTER/RIGHT (only LEFT kept),
# so the CENTER sget-objects above threw NoSuchFieldError (Settings > Appearance, lyrics). Restore the fields.
p = smali('com/metrolist/music/ui/screens/settings/LyricsPosition')
_LP = 'Lcom/metrolist/music/ui/screens/settings/LyricsPosition;'
rep(p, '.field public static final enum LEFT:%s\n' % _LP,
    '.field public static final enum LEFT:%s\n\n.field public static final enum CENTER:%s\n\n.field public static final enum RIGHT:%s\n' % (_LP, _LP, _LP),
    tag='108 LyricsPosition: declare CENTER/RIGHT fields')
rep(p, '    filled-new-array {v0, v1, v2}, [%s\n' % _LP,
    '    sput-object v1, %s->CENTER:%s\n\n    sput-object v2, %s->RIGHT:%s\n\n    filled-new-array {v0, v1, v2}, [%s\n' % (_LP, _LP, _LP, _LP, _LP),
    tag='108 LyricsPosition: assign CENTER/RIGHT in <clinit>')

# ---- (g) 1.08: inlined BuildConfig.VERSION_NAME/VERSION_CODE leftovers ("1.04" / "1.04 (5)") -> real 1.08 (11)
# (crash report header, playback-error report, Last.fm UA, changelog/updater/dialog/MainActivity copies). coil3 "1.04" is unrelated.
_VER, _VC = '1.15', 18
for _rel, _old, _new in [
        ('com/metrolist/music/utils/CrashHandler', '"\\nApp version: 1.04 (5)\\n"', '"\\nApp version: %s (%d)\\n"' % (_VER, _VC)),
        ('com/metrolist/music/ui/player/PlaybackErrorKt', '"\\nApp version: 1.04 (5)\\nArchitecture: universal\\n"', '"\\nApp version: %s (%d)\\nArchitecture: universal\\n"' % (_VER, _VC)),
        ('com/metrolist/lastfm/LastFM', '"NovarioN/1.04"', '"NovarioN/%s"' % '1.00'),
        ('com/metrolist/music/utils/Updater$checkForUpdate$2', '"1.04"', '"%s"' % '1.00'),
        ('com/metrolist/music/ui/component/DialogKt$$ExternalSyntheticLambda8', '"1.04"', '"%s"' % '1.00'),
        ('com/metrolist/music/ui/screens/settings/ChangelogScreenKt$ChangelogScreen$1$1', '"1.04"', '"%s"' % '1.00'),
        ('com/metrolist/music/ui/screens/settings/SyncSettingsKt$$ExternalSyntheticLambda20', '"1.04"', '"%s"' % '1.00'),
        ('com/metrolist/music/MainActivity$MetrolistApp$2$1', '"1.04"', '"%s"' % '1.00'),
        ('com/metrolist/music/MainActivity$onCreate$3$1', '"1.04"', '"%s"' % '1.00'),
        ('com/metrolist/music/MainActivity$onCreate$4$1', '"1.04"', '"%s"' % '1.00'),
        ('com/metrolist/music/MainActivity', '"1.04"', '"%s"' % '1.00')]:
    rep(smali(_rel), _old, _new, tag='108 version string ' + _rel.split('/')[-1])

# ---- (h) 1.08: search box placeholder on the 2nd ("Spotify") tab: "Search on device…" -> "Search Spotify…"
# (Library search keeps "Search on device…"; YouTube tab unchanged)
p = smali('androidx/compose/material3/ButtonKt$$ExternalSyntheticLambda5')
rep(p, '    :cond_3\n    const v0, 0x7f1106f4\n',
    '    :cond_3\n    invoke-static {}, Lcom/novarion/app/nv/Nv108Browse;->markDevice()V\n\n    const v0, 0x7f1106f4\n',
    tag='108 placeholder: mark device-tab hint')
rep(p, r'(    :goto_2\n    invoke-static \{v0, v1\}, Landroidx/tracing/Trace;->stringResource\(ILandroidx/compose/runtime/Composer;\)Ljava/lang/String;\n(?:\s*\.line \d+\n)*\s*move-result-object v14\n)',
    r'\1\n    invoke-static {v14, v1}, Lcom/novarion/app/nv/Nv108Browse;->hint(Ljava/lang/String;Landroidx/compose/runtime/Composer;)Ljava/lang/String;\n\n    move-result-object v14\n',
    regex=True, tag='108 placeholder: Search Spotify…')

# ---- (i..o) 1.08 additions: play in order, Privasi removed, Bahasa/konten, auto-download on like, updater
exec(open(os.path.join(B, "patch108_more.py")).read())
