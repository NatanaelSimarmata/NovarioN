


import io

def edit(path, pairs):
    s = io.open(path, encoding='utf-8').read()
    for old, new in pairs:
        n = s.count(old)
        assert n == 1, (path, old[:90], n)
        s = s.replace(old, new)
    io.open(path, 'w', encoding='utf-8').write(s)
    print('ok', path, len(pairs))

J = 'java/com/novarion/app/nv/'


edit(J + 'Nv109.java', [
    ('''            {CS, "lambda$-1009891614"}, // hide_youtube_shorts''',
     '''            {CS, "lambda$-1009891614"}, // hide_youtube_shorts
            {CS, "lambda$-369763169"},  // 323 hide_video_songs: layer video sudah dihapus (Kartu|Piringan|Clasic)'''),
    ('''            "force_bottom_navbar", "show_cached_playlist", "hide_youtube_shorts", "hide_youtube_shorts_desc",''',
     '''            "force_bottom_navbar", "show_cached_playlist", "hide_youtube_shorts", "hide_youtube_shorts_desc",
            "hide_video_songs", // 323: baris hantu dihapus, jangan muncul di pencarian pengaturan'''),
])


edit(J + 'Nv133.java', [
    ('''            "app_language", "content_country", "hide_explicit", "hide_video_songs", "search_music_only", "prefer_audio_version"));''',
     '''            "app_language", "content_country", "hide_explicit", "search_music_only", "prefer_audio_version")); // 323: hide_video_songs dihapus'''),
])


edit(J + 'Nv152SetPure.java', [
    ('''    public static final String[] LOCK_OFF = {"animatedArtwork", "spotifyCanvas"};''',
     '''    public static final String[] LOCK_OFF = {"animatedArtwork", "spotifyCanvas", "hideVideoSongs"}; // 323'''),
])

print('patch323 done')
