# 258 serak: stream starvation di jaringan lemah (video Nova Blinding Lights,
# Piringan Medium 4G: suara putus-putus ~2 dtk bunyi lalu diam, posisi cuma
# maju 0:17->0:21 dalam 14 dtk video, lalu berhenti sendiri 0:21).
#
# Akar: DefaultLoadControl bufferForPlaybackMs=750 dan
# bufferForPlaybackAfterRebufferMs=2000. Di link pas-pasan playback lanjut
# hanya dengan 2 dtk buffer, habis, stall, lanjut lagi — persis pola burst
# di rekaman Nova (peak audio cuma 0,39, tidak ada clipping; ini underrun,
# bukan distorsi DSP). Naikkan ambang lanjut: awal 750->1500 ms, sesudah
# rebuffer 2000->6000 ms. Trade-off jujur: sesudah stall lagu menunggu
# buffer 6 dtk dulu (diam lebih lama sekali) lalu jauh lebih mulus;
# minBufferMs 50 dtk / maxBufferMs 900 dtk tidak diubah, kualitas/bitrate
# stream TIDAK diturunkan. Watchdog resume + backoff terjemahan ada di
# java/ (Nv258SerakPure, Nv152Aq, Nv151LyFx) — lihat NOTES-258-serak.md.
# Integration: exec from patch137.py chain (globals: smali, rd, wr, LOG),
# after patch258_login and before patch208.
_p = smali('com/metrolist/music/playback/MusicService')
_s = rd(_p)
assert 'bufferForPlaybackAfterRebufferMs' in _s, '258serak wrong file'
_old1 = '    const/16 v14, 0x2ee\n\n    .line 328\n    .line 329\n    const-string v2, "bufferForPlaybackMs"'
_new1 = '    const/16 v14, 0x5dc\n\n    .line 328\n    .line 329\n    const-string v2, "bufferForPlaybackMs"'
assert _s.count(_old1) == 1, '258serak bufferForPlayback anchor %d' % _s.count(_old1)
_s = _s.replace(_old1, _new1)
_old2 = '    const/16 v12, 0x7d0\n\n    .line 338\n    .line 339\n    const-string v13, "bufferForPlaybackAfterRebufferMs"'
_new2 = '    const/16 v12, 0x1770\n\n    .line 338\n    .line 339\n    const-string v13, "bufferForPlaybackAfterRebufferMs"'
assert _s.count(_old2) == 1, '258serak afterRebuffer anchor %d' % _s.count(_old2)
_s = _s.replace(_old2, _new2)
wr(_p, _s)
LOG.append('OK 258 serak bufferForPlayback 750->1500 afterRebuffer 2000->6000 (anti underrun, kualitas tetap)')
