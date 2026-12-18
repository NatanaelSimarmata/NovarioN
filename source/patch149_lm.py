# NovarioN 1.12 vc49 (worker lm) — tasks 10 + 12 "Musik lokal". exec'd from patch137.py (globals of patch105.py).
# (a) LocalMusic.isLocalSongId: "nvl:" ids count as local -> every YouTube path (likes sync, radio, playback report,
#     downloads, video mode, Listen Together, error recovery) already skips them.
# (b) DeviceAwareDataSource.open: nvl uris are read by Nv149LmDs (file / SAF / WebDAV / SMB, FFmpeg WAV) — outermost
#     layer, before the cache and the YouTube resolver.
# (c) DeviceAwareExtractorsFactory.createExtractors(Uri, Map): nvl uris get the all-formats factory (FLAC/OGG/WAV/…).
# (d) LocalLibrarySync: Metrolist's scan must not delete our nvl songs from the DB (it removes local ids without a
#     MediaStore id).
# (e) Route "local_songs" (Pustaka tile) shows the themed Musik lokal screen instead of LocalSongsScreen.
# (f) prefs nv149_lm (server list + encrypted passwords) excluded from backup / device transfer.
import re as _re149

def _lm_one(path, old, new, tag):
    s = rd(path)
    n = s.count(old)
    assert n == 1, '149-lm %s anchor count %d' % (tag, n)
    wr(path, s.replace(old, new, 1))
    LOG.append('OK 149-lm ' + tag)

# (a)
_p = smali('com/metrolist/music/local/LocalMusic')
_lm_one(_p, '''.method public static isLocalSongId(Ljava/lang/String;)Z
    .locals 0
''', '''.method public static isLocalSongId(Ljava/lang/String;)Z
    .locals 1

    invoke-static {p0}, Lcom/novarion/app/nv/Nv149LmSrc;->isLocal(Ljava/lang/String;)Z  # 1.12 vc49 lm

    move-result v0

    if-eqz v0, :nv149_lm_a

    const/4 v0, 0x1

    return v0

    :nv149_lm_a
''', 'LocalMusic.isLocalSongId nvl')

# (b)
_p = smali('com/metrolist/music/local/DeviceAwareDataSource')
_s = rd(_p)
_h = '.method public final open(Landroidx/media3/datasource/DataSpec;)J\n    .locals 5\n'
assert _s.count(_h) == 1, '149-lm DeviceAwareDataSource.open header %d' % _s.count(_h)
_rx = _re149.compile(r'(    invoke-interface \{v0\}, Landroidx/media3/datasource/DataSource\$Factory;->createDataSource\(\)Landroidx/media3/datasource/DataSource;\n(?:\s*\.line \d+\n|\s*\n)*    move-result-object v0\n)')
assert len(_rx.findall(_s)) == 1, '149-lm DeviceAwareDataSource createDataSource %d' % len(_rx.findall(_s))
_s = _rx.sub(lambda m: m.group(1) + '\n    :nv149_lm_b\n', _s, count=1)
_s = _s.replace(_h, _h + '''
    invoke-static {p1}, Lcom/novarion/app/nv/Nv149LmDs;->forSpec(Landroidx/media3/datasource/DataSpec;)Landroidx/media3/datasource/DataSource;  # 1.12 vc49 lm

    move-result-object v0

    if-nez v0, :nv149_lm_b
''', 1)
wr(_p, _s)
LOG.append('OK 149-lm DeviceAwareDataSource.open nvl -> Nv149LmDs')

# (c)
_p = smali('com/metrolist/music/local/DeviceAwareExtractorsFactory')
_lm_one(_p, '''.method public final createExtractors(Landroid/net/Uri;Ljava/util/Map;)[Landroidx/media3/extractor/Extractor;
    .locals 2
''', '''.method public final createExtractors(Landroid/net/Uri;Ljava/util/Map;)[Landroidx/media3/extractor/Extractor;
    .locals 2

    invoke-static {p1}, Lcom/novarion/app/nv/Nv149LmSrc;->isLocalUri(Landroid/net/Uri;)Z  # 1.12 vc49 lm

    move-result v0

    if-eqz v0, :nv149_lm_c

    iget-object v0, p0, Lcom/metrolist/music/local/DeviceAwareExtractorsFactory;->files:Landroidx/media3/extractor/ExtractorsFactory;

    invoke-interface {v0, p1, p2}, Landroidx/media3/extractor/ExtractorsFactory;->createExtractors(Landroid/net/Uri;Ljava/util/Map;)[Landroidx/media3/extractor/Extractor;

    move-result-object v0

    return-object v0

    :nv149_lm_c
''', 'DeviceAwareExtractorsFactory nvl -> files')

# (d)
_p = smali('com/metrolist/music/local/LocalLibrarySync$run$3')
_a = '    invoke-static {v8}, Lcom/metrolist/music/local/LocalMusic;->mediaStoreIdOf(Ljava/lang/String;)Ljava/lang/Long;\n'
_lm_one(_p, _a, '''    invoke-static {v8}, Lcom/novarion/app/nv/Nv149LmSrc;->isLocal(Ljava/lang/String;)Z  # 1.12 vc49 lm: keep nvl songs

    move-result v9

    if-nez v9, :goto_4

''' + _a, 'LocalLibrarySync keeps nvl songs')

# (e)
_p = smali('com/metrolist/music/ui/screens/NavigationBuilderKt$$ExternalSyntheticLambda2')
_lm_one(_p, 'invoke-static {p0, v2, p3, v3}, Lcom/metrolist/music/ui/screens/library/LocalSongsScreenKt;->LocalSongsScreen(Landroidx/navigation/NavHostController;Lcom/metrolist/music/local/LocalSongsViewModel;Landroidx/compose/runtime/Composer;I)V',
        'invoke-static {p0, v2, p3, v3}, Lcom/novarion/app/nv/Nv149Lm;->route(Landroidx/navigation/NavHostController;Ljava/lang/Object;Landroidx/compose/runtime/Composer;I)V',
        'route local_songs -> Nv149Lm.route')

# (f)
for _x in ('backup_rules.xml', 'data_extraction_rules.xml'):
    _xp = os.path.join(W, 'res', 'xml', _x)
    _s = rd(_xp)
    _old = '<exclude domain="sharedpref" path="novarion_spotify_auth.xml" />'
    _n = _s.count(_old)
    assert _n >= 1, '149-lm %s anchor count %d' % (_x, _n)
    _s = _s.replace(_old, _old + '\n        <exclude domain="sharedpref" path="nv149_lm.xml" />')
    wr(_xp, _s)
    LOG.append('OK 149-lm %s: nv149_lm.xml excluded (%d places)' % (_x, _n))
