


def _aq_one(path, old, new, tag):
    s = rd(path)
    n = s.count(old)
    assert n == 1, '152-aq %s anchor count %d' % (tag, n)
    wr(path, s.replace(old, new, 1))
    LOG.append('OK 152-aq ' + tag)

_NV = 'Lcom/novarion/app/nv/Nv152Aq;'


_p = smali('com/metrolist/music/playback/MusicService$$ExternalSyntheticLambda24')
assert 'Nv152Aq' not in rd(_p), '152-aq resolver already patched'
assert rd(_p).count('    :goto_1c\n    return-object v0\n') == 1, '152-aq resolver return anchor'
_aq_one(_p,
'''    :cond_c
    if-eqz v27, :cond_d
''',
'''    :cond_c
    invoke-static {v1, v8}, ''' + _NV + '''->http(Landroidx/media3/datasource/DataSpec;Ljava/lang/String;)Landroidx/media3/datasource/DataSpec;  # 1.23 vc23 aq

    move-result-object v0

    if-nez v0, :goto_1c

    if-eqz v27, :cond_d
''', 'resolver :cond_c -> Nv152Aq.http (JioSaavn / Internet Archive)')


_p = smali('com/metrolist/music/local/DeviceAwareDataSource')
_aq_one(_p,
'''    .locals 5

    invoke-static {p1}, Lcom/novarion/app/nv/Nv149LmDs;->forSpec(Landroidx/media3/datasource/DataSpec;)Landroidx/media3/datasource/DataSource;  # 1.12 vc49 lm
''',
'''    .locals 5

    invoke-static {p1}, ''' + _NV + '''->outer(Landroidx/media3/datasource/DataSpec;)Landroidx/media3/datasource/DataSpec;  # 1.23 vc23 aq

    move-result-object p1

    invoke-static {p1}, Lcom/novarion/app/nv/Nv149LmDs;->forSpec(Landroidx/media3/datasource/DataSpec;)Landroidx/media3/datasource/DataSource;  # 1.12 vc49 lm
''', 'DeviceAwareDataSource.open -> Nv152Aq.outer (own lossless files)')


_p = smali('com/metrolist/music/local/DeviceAwareExtractorsFactory')
_aq_one(_p,
'''    .locals 2

    invoke-static {p1}, Lcom/novarion/app/nv/Nv149LmSrc;->isLocalUri(Landroid/net/Uri;)Z  # 1.12 vc49 lm

    move-result v0

    if-eqz v0, :nv149_lm_c

    iget-object v0, p0, Lcom/metrolist/music/local/DeviceAwareExtractorsFactory;->files:Landroidx/media3/extractor/ExtractorsFactory;
''',
'''    .locals 2

    invoke-static {p1}, ''' + _NV + '''->allFormats(Landroid/net/Uri;)Z  # 1.23 vc23 aq

    move-result v0

    if-nez v0, :nv152_aq_files

    invoke-static {p1}, Lcom/novarion/app/nv/Nv149LmSrc;->isLocalUri(Landroid/net/Uri;)Z  # 1.12 vc49 lm

    move-result v0

    if-eqz v0, :nv149_lm_c

    :nv152_aq_files
    iget-object v0, p0, Lcom/metrolist/music/local/DeviceAwareExtractorsFactory;->files:Landroidx/media3/extractor/ExtractorsFactory;
''', 'DeviceAwareExtractorsFactory -> Nv152Aq.allFormats (FLAC / WAV)')
