# NovarioN 1.23 r9 worker pl (r8 item 5 Nt: network icon gone, search-result playback had no badge).
# exec'd from patch137.py (globals: smali, rd, wr, rep, prepend, LOG, W, B, os, re). Idempotent:
# re-running on an already-patched tree is a no-op (logged), never a double hook.
#
# Hook: MusicService.onMediaItemTransition(reason, item) -> Nv160Pl.noteItem(item) prepended.
# That callback fires for every queue/source (home, library, playlist, search results, radio), so
# Nv152Aq.curId tracks the actually-playing song even when the resolver hooks never register
# Nv152Aq's listener (Medium tier, downloaded songs, below-Ultra outer()). The badge itself reads
# identity from the player's current item (Nv158Pl.read / Nv160PlPure); this hook keeps Kualitas
# audio + bit-exact state honest for search-result playback too. noteItem is public (smali-called,
# cross-package) and never throws into the service. No new permission, no manifest change.
_p160pl = smali('com/metrolist/music/playback/MusicService')
if 'Nv160Pl' in rd(_p160pl):
    LOG.append('OK 160-pl already patched (idempotent skip)')
else:
    prepend(_p160pl, 'public final onMediaItemTransition(ILandroidx/media3/common/MediaItem;)V',
            '    invoke-static {p2}, Lcom/novarion/app/nv/Nv160Pl;->noteItem(Landroidx/media3/common/MediaItem;)V  # 1.23 r9 pl badge identity\n\n',
            tag='160-pl MusicService.onMediaItemTransition -> Nv160Pl.noteItem')
