#!/usr/bin/env python3
# 323 (1.22 vc22): Nova 2026-12-17 23:23 — besok rilis, hari ini fokus cari fitur
# yang sebenarnya tidak ada tapi tampil di aplikasi, contoh "Sembunyikan video
# musik" padahal layer video sudah dihapus total diganti Clasic. Hapus baris
# hantu, build lokal QA, JANGAN upload (Nova cek besok, izin upload setelah cek).
# Versi jadi 1.22 (22) sesuai perintah Nova (turun dari 1.30 vc30: install di HP
# yang sudah 1.30 perlu uninstall dulu).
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

# --- 1. Baris "Sembunyikan video musik" (hide_video_songs) dihapus dari grup Umum.
# Title lambda terverifikasi: ComposableSingletons$ContentSettingsKt
# lambda$-369763169 = Lambda3 case 5 -> string 0x7f110413 hide_video_songs.
edit(J + 'Nv109.java', [
    ('''            {CS, "lambda$-1009891614"}, // hide_youtube_shorts''',
     '''            {CS, "lambda$-1009891614"}, // hide_youtube_shorts
            {CS, "lambda$-369763169"},  // 323 hide_video_songs: layer video sudah dihapus (Kartu|Piringan|Clasic)'''),
    ('''            "force_bottom_navbar", "show_cached_playlist", "hide_youtube_shorts", "hide_youtube_shorts_desc",''',
     '''            "force_bottom_navbar", "show_cached_playlist", "hide_youtube_shorts", "hide_youtube_shorts_desc",
            "hide_video_songs", // 323: baris hantu dihapus, jangan muncul di pencarian pengaturan'''),
])

# --- 2. Pencarian pengaturan: hide_video_songs bukan lagi entri Umum yang dipindah
# ke Tampilan; tanpa ini Nv133.search meneruskannya. Tetangga (hide_explicit,
# search_music_only, prefer_audio_version) tetap: masih berfungsi nyata.
edit(J + 'Nv133.java', [
    ('''            "app_language", "content_country", "hide_explicit", "hide_video_songs", "search_music_only", "prefer_audio_version"));''',
     '''            "app_language", "content_country", "hide_explicit", "search_music_only", "prefer_audio_version")); // 323: hide_video_songs dihapus'''),
])

# --- 3. Nilai lama dikunci OFF: pengguna yang dulu menyalakan toggle itu tidak
# lagi kehilangan lagu video dari daftar/antrean tanpa baris untuk mematikannya.
edit(J + 'Nv152SetPure.java', [
    ('''    public static final String[] LOCK_OFF = {"animatedArtwork", "spotifyCanvas"};''',
     '''    public static final String[] LOCK_OFF = {"animatedArtwork", "spotifyCanvas", "hideVideoSongs"}; // 323'''),
])

print('patch323 done')
