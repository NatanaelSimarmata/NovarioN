# NovarioN 1.18 (vc21) hooks — exec'd from the end of patch117.py
p = smali('com/novarion/app/nv/NvFb')
_s = rd(p); _n = _s.count('"1.17"'); assert _n >= 1, '118 ver'
wr(p, _s.replace('"1.17"', '"1.18"'))
LOG.append('OK 118 NvFb appVersion 1.18')
# Song menu "Save to device": stock DownloadExporter named WebM files .webm -> MediaProvider rejects them in
# Music/ (video/webm) and falls back to Download/NovarioN. Route it to Nv118.save (Music/NovarioN, audio ext).
p = smali('com/metrolist/music/ui/menu/SongMenuKt$SongMenu$14$1$5$1$1$1')
_s = rd(p)
_old = '    invoke-virtual {p1, v1, v0, v2, p0}, Lcom/metrolist/music/utils/DownloadExporter;->export-BWLJW6A(Landroid/content/Context;Lcom/metrolist/music/playback/DownloadUtil;Ljava/lang/String;Lkotlin/coroutines/jvm/internal/ContinuationImpl;)Ljava/lang/Object;\n'
assert _s.count(_old) == 1, '118 save hook'
_s = _s.replace(_old, '    invoke-static {v1, v0, v2}, Lcom/novarion/app/nv/Nv118;->save(Landroid/content/Context;Lcom/metrolist/music/playback/DownloadUtil;Ljava/lang/String;)Ljava/lang/Object;\n')
wr(p, _s)
LOG.append('OK 118 Save to device -> Nv118.save')

exec(open(os.path.join(B, "patch119.py")).read())
