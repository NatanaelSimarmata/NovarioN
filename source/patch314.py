# 314 (Nova 2026-12-17): Smart Download kualitas Medium/High/Ultra untuk
# unduhan berikutnya — pastikan ada DAN dipakai (bukan wadah).
# Audit: ubin + ad_quality sudah ada sejak 223, tapi tidak pernah dipakai:
# (1) Nv146Aq.pick mendeteksi unduhan dari stack (frame DownloadUtil),
#     padahal resolver DownloadUtil runBlocking(Dispatchers.IO) dan
#     ekstraksi suspend di fetchPlayerResponses (jaringan) — saat
#     selectBestAudioFormat jalan sesudah resume, frame DownloadUtil
#     sudah hilang dari stack, jadi tier selalu tier jaringan pemutaran;
# (2) choose() pemutaran membuat Medium=Opus terbaik, High=Ultra=tertinggi,
#     jadi ketiga ubin mengunduh file yang sama (unduhan YouTube-only,
#     rantai JioSaavn/Lossless hanya di resolver pemutaran).
# Perbaikan sisi Java: Nv146Aq.markDownload/unmarkDownload +
# Nv146AqPure.chooseDownload (Medium AAC ~128 / High Opus 251 / Ultra
# tertinggi, fallback terdekat) + label jujur sd_quality_note 6 bahasa.
# Di sini: tandai jendela ekstraksi unduhan di satu-satunya tempat yang
# tahu resolve ini untuk unduhan — resolver DownloadUtil
# (DownloadUtil$$ExternalSyntheticLambda1.resolveDataSpec), mengelilingi
# runBlockingK; v5 = key lagu (DataSpec.key), tidak ditimpa invoke.
# Cache-hit StreamUrlCache tidak melewati sini: itu resume unduhan yang
# sama dengan format yang sama (keepOneFile menjaga satu file), unduhan
# baru selalu resolve segar sesudah invalidate saat selesai/gagal.
# Api Petir + Back tidak disentuh. Lihat NOTES-314-smart-download.md.
_nv314 = 'java/com/novarion/app/nv/'
_aq314 = open(os.path.join(B, _nv314 + 'Nv146Aq.java'), encoding='utf-8').read()
for _n in ['public static void markDownload(String id)',
           'public static void unmarkDownload(String id)',
           'chooseDownload(tier, it, br, mi, origIdx)']:
    assert _n in _aq314, '314 Nv146Aq missing ' + _n
_pure314 = open(os.path.join(B, _nv314 + 'Nv146AqPure.java'), encoding='utf-8').read()
assert 'static int chooseDownload(' in _pure314, '314 Nv146AqPure.chooseDownload missing'
_dl314 = open(os.path.join(B, _nv314 + 'Nv105Dl.java'), encoding='utf-8').read()
assert 'sd_quality_note' in _dl314 and 'putInt("ad_quality", qual[0])' in _dl314, \
    '314 UI kualitas/label jujur hilang'

_p314 = smali('com/metrolist/music/playback/DownloadUtil$$ExternalSyntheticLambda1')
_s314 = rd(_p314)
assert '.method public resolveDataSpec(Landroidx/media3/datasource/DataSpec;)Landroidx/media3/datasource/DataSpec;' in _s314, \
    '314 resolver DownloadUtil hilang, anchor berubah'
_old314 = ('    invoke-static {v0, v4}, Lkotlinx/coroutines/AwaitKt;->runBlockingK'
           '(Lkotlin/coroutines/CoroutineContext;Lkotlin/jvm/functions/Function2;)Ljava/lang/Object;\n'
           '\n'
           '    .line 57\n'
           '    .line 58\n'
           '    .line 59\n'
           '    move-result-object v0\n')
if 'Nv146Aq;->markDownload(' in _s314:
    assert _s314.count('Nv146Aq;->markDownload(') == 1, '314 markDownload terpasang dobel'
    assert _s314.count('Nv146Aq;->unmarkDownload(') == 1, '314 unmarkDownload harus tepat sekali'
    LOG.append('OK 314 markDownload resolver DownloadUtil (idempotent skip)')
else:
    assert _s314.count(_old314) == 1, '314 anchor runBlockingK resolver count %d' % _s314.count(_old314)
    _new314 = ('    invoke-static {v5}, Lcom/novarion/app/nv/Nv146Aq;->markDownload(Ljava/lang/String;)V  # 314\n'
               '\n'
               + _old314 +
               '\n'
               '    invoke-static {v5}, Lcom/novarion/app/nv/Nv146Aq;->unmarkDownload(Ljava/lang/String;)V  # 314\n')
    wr(_p314, _s314.replace(_old314, _new314, 1))
    _s314 = rd(_p314)
    assert _s314.count('Nv146Aq;->markDownload(') == 1, '314 markDownload tidak terpasang tepat sekali'
    assert _s314.count('Nv146Aq;->unmarkDownload(') == 1, '314 unmarkDownload tidak terpasang tepat sekali'
    LOG.append('OK 314 markDownload/unmarkDownload mengelilingi runBlocking resolver DownloadUtil')
