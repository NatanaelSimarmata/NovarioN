


_p160pl = smali('com/metrolist/music/playback/MusicService')
if 'Nv160Pl' in rd(_p160pl):
    LOG.append('OK 160-pl already patched (idempotent skip)')
else:
    prepend(_p160pl, 'public final onMediaItemTransition(ILandroidx/media3/common/MediaItem;)V',
            '    invoke-static {p2}, Lcom/novarion/app/nv/Nv160Pl;->noteItem(Landroidx/media3/common/MediaItem;)V  # 1.23 r9 pl badge identity\n\n',
            tag='160-pl MusicService.onMediaItemTransition -> Nv160Pl.noteItem')
