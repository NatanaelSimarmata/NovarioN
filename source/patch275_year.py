# 275 P0-6 (NOTES-273): tahun rilis di Top Songs artis + Album Info.
# Hanya tiga hook invoke-static ke Nv275Year (public, dipanggil smali paket lain):
#  1. ArtistPage ctor tail  -> onArtistPage(page): tandai id lagu seksi Top Songs.
#  2. AlbumPage ctor tail   -> onAlbumPage(page): tangkap fakta Album Info.
#  3. ItemsKt Lambda18 (subtitle SongItem YouTubeListItem, sesudah joinByBullet
#     artis • durasi) -> subtitle(base, item): tambah " • tahun" hanya untuk
#     id Top Songs yang tahunnya benar-benar diketahui (DB/cache/Deezer).
# Tidak ada emisi Compose baru, tidak ada izin baru, Back/Api Petir/Amura/nav/
# login tidak disentuh. Idempoten: anchor yang sudah terpasang = no-op tercatat.
_nv275 = 'java/com/novarion/app/nv/'
_h275 = open(os.path.join(B, _nv275 + 'Nv275Year.java'), encoding='utf-8').read()
for _m275 in ['public static void onArtistPage(Object page)',
              'public static void onAlbumPage(Object page)',
              'public static String subtitle(String base, Object item)']:
    assert _m275 in _h275, '275 helper harus public (dipanggil smali): ' + _m275

def _hook275(rel, anchor, injected, tag):
    p = smali(rel)
    s = rd(p)
    if injected in s:
        LOG.append('OK 275 %s already hooked (idempotent no-op)' % tag)
        return
    assert s.count(anchor) == 1, '275 anchor %s count %d != 1' % (tag, s.count(anchor))
    wr(p, s.replace(anchor, anchor + injected))
    LOG.append('OK 275 %s' % tag)

# 1) ArtistPage constructor tail (fields already assigned, p0 = page)
_hook275('com/metrolist/innertube/pages/ArtistPage',
         '    iput-boolean p7, p0, Lcom/metrolist/innertube/pages/ArtistPage;->isSubscribed:Z\n',
         '\n    invoke-static {p0}, Lcom/novarion/app/nv/Nv275Year;->onArtistPage(Ljava/lang/Object;)V\n',
         'ArtistPage -> onArtistPage (tandai Top Songs)')

# 2) AlbumPage constructor tail
_hook275('com/metrolist/innertube/pages/AlbumPage',
         '    iput-object p3, p0, Lcom/metrolist/innertube/pages/AlbumPage;->otherVersions:Ljava/util/List;\n',
         '\n    invoke-static {p0}, Lcom/novarion/app/nv/Nv275Year;->onAlbumPage(Ljava/lang/Object;)V\n',
         'AlbumPage -> onAlbumPage (Album Info)')

# 3) SongItem subtitle: artists • duration (v9), item still in v10.
#    Anchor includes the .line markers so only the SongItem branch matches
#    (AlbumItem/ArtistItem/PlaylistItem branches join other registers).
_p275 = smali('com/metrolist/music/ui/component/ItemsKt$$ExternalSyntheticLambda18')
_s275 = rd(_p275)
_inj275 = ('    invoke-static {v9, v10}, Lcom/novarion/app/nv/Nv275Year;->subtitle(Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/String;\n'
           '\n    move-result-object v9\n')
if _inj275 in _s275:
    LOG.append('OK 275 subtitle tahun already hooked (idempotent no-op)')
else:
    _anchor275 = ('    .line 133\n'
                  '    :cond_5\n'
                  '    filled-new-array {v2, v9}, [Ljava/lang/String;\n'
                  '\n    .line 134\n    .line 135\n    .line 136\n'
                  '    move-result-object v2\n'
                  '\n    .line 137\n'
                  '    invoke-static {v2}, Lcom/metrolist/music/utils/StringUtilsKt;->joinByBullet([Ljava/lang/String;)Ljava/lang/String;\n'
                  '\n    .line 138\n    .line 139\n    .line 140\n'
                  '    move-result-object v9\n')
    assert _s275.count(_anchor275) == 1, '275 subtitle anchor count %d != 1' % _s275.count(_anchor275)
    wr(_p275, _s275.replace(_anchor275, _anchor275 + '\n' + _inj275))
    LOG.append('OK 275 subtitle SongItem -> Nv275Year.subtitle (tahun Top Songs)')

LOG.append('OK 275 done')
