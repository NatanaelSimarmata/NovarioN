# NovarioN 1.16 patch238 (Nova 2026-12-15 20:38-20:40):
# 1) Crash ColorSpace id 62 diperbaiki di java Nv105Theme (alphaOf/c()).
# 2) Toggle terjemahan lirik tidak bisa OFF: di LyricsMenu, cabang OFF
#    (pswitch_10) hanya emit clearTranslationsTrigger + hasActive=false
#    bila LyricsEntity non-null. Lirik fallback LRCLIB tidak punya entity
#    (207) -> tap OFF tidak melakukan apa-apa, sticky tetap on, lagu
#    berikutnya auto-nyala lagi. Perbaikan: entity null tetap lompat ke
#    emit clear (DB tidak ada yang dibersihkan).
# 3) Auto-load terjemahan tersimpan di Original/ExperimentalLyrics
#    digerbangi Nv159Pl.translationOff() (explicit OFF per sesi login),
#    agar lagu berikutnya tidak menghidupkan lagi setelah OFF.
# Back tidak disentuh. Terdaftar di akhir patch137.py sebelum 208.

# --- 2) LyricsMenu toggle OFF tanpa entity tetap clear
_p238 = smali('com/metrolist/music/ui/menu/SongMenuKt$$ExternalSyntheticLambda54')
rep(_p238,
    '    check-cast v0, Lcom/metrolist/music/db/entities/LyricsEntity;\n\n'
    '    .line 613\n    .line 614\n    if-eqz v0, :cond_8\n',
    '    check-cast v0, Lcom/metrolist/music/db/entities/LyricsEntity;\n\n'
    '    .line 613\n    .line 614\n    if-eqz v0, :nv238_clear\n',
    tag='238 lyrics toggle OFF entity-null -> clear')
rep(_p238,
    '    sget-object v0, Lcom/metrolist/music/lyrics/LyricsTranslationHelper;->_clearTranslationsTrigger:',
    '    :nv238_clear\n'
    '    sget-object v0, Lcom/metrolist/music/lyrics/LyricsTranslationHelper;->_clearTranslationsTrigger:',
    tag='238 nv238_clear label')

# --- 3) gerbang explicit-OFF di auto-load Original/Experimental
for _rel238 in ['com/metrolist/music/ui/component/OriginalLyricsKt$OriginalLyrics$5$1',
                'com/metrolist/music/ui/component/ExperimentalLyricsKt$ExperimentalLyrics$8$1']:
    _p238 = smali(_rel238)
    _s238 = rd(_p238)
    _i238 = _s238.index('.method public final invokeSuspend')
    _j238 = _s238.index('.end method', _i238)
    _body238 = _s238[_i238:_j238]
    assert _body238.count('.locals 2') == 1, _rel238
    assert _body238.count('loadTranslationsFromDatabase') == 1, _rel238
    _body238 = _body238.replace('.locals 2', '.locals 3', 1)
    _old238 = ('    invoke-static {p1, v0, v1, p0}, Lcom/metrolist/music/lyrics/LyricsTranslationHelper;'
               '->loadTranslationsFromDatabase(Ljava/util/List;Lcom/metrolist/music/db/entities/LyricsEntity;'
               'Ljava/lang/String;Ljava/lang/String;)V')
    assert _body238.count(_old238) == 1, _rel238
    _new238 = ('    invoke-static {}, Lcom/novarion/app/nv/Nv159Pl;->translationOff()Z\n\n'
               '    move-result v2\n\n'
               '    if-nez v2, :cond_0\n\n' + _old238)
    _body238 = _body238.replace(_old238, _new238, 1)
    wr(_p238, _s238[:_i238] + _body238 + _s238[_j238:])
    LOG.append('OK 238 explicit-OFF gate loadTranslationsFromDatabase (%s)' % _rel238)
