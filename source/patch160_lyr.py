# 1.23 r9 worker "lyr" (S6: moving loading animation while a lyrics translation is being made).
# exec'd from patch137.py (globals: smali, rd, wr, rep, prepend, replace_method, LOG, W, B, os, re).
# Coordinator: add 'patch160_lyr.py' to the r9 worker list in patch137.py (not edited here).
#
# Full-lyrics view (Audio/Video): the original composition already branches on
# LyricsTranslationHelper$TranslationStatus$Translating and shows a static status card
# ("Translating lyrics…"). We insert one dots row (Nv160Lyr.spinner, an AndroidView) at the top
# of that branch in BOTH variants, above the existing card — no duplicate label/entry:
#   1) Experimental (default): OriginalLyricsKt$$ExternalSyntheticLambda24, the
#      LyricsTranslationHeader content lambda; composer is v14 there.
#   2) Original (legacy): OriginalLyricsKt$$ExternalSyntheticLambda7 (LazyColumn content);
#      composer is v12 there.
# The insert sits inside the branch's startReplaceGroup, so Compose removes the row the moment
# status leaves Translating — Success/Error card takes over, no infinite spinner on failure.
# Vinyl quick lyrics / panel / landscape need no smali (Nv145PlView + Nv151LyFx + Nv160LyrPure).
# No new permissions, no new strings (app's ai_translating_lyrics / ai_error_translation_failed).
# Idempotent: a file already containing Nv160Lyr is left untouched.

_spin160 = '    invoke-static {%s}, Lcom/novarion/app/nv/Nv160Lyr;->spinner(Landroidx/compose/runtime/Composer;)V\n\n'

# 1) Experimental lyrics header content (Lambda24): Translating branch, composer v14.
_p160a = smali('com/metrolist/music/ui/component/OriginalLyricsKt$$ExternalSyntheticLambda24')
if 'Nv160Lyr' in rd(_p160a):
    LOG.append('OK 160-lyr experimental header already patched (idempotent skip)')
else:
    _old160a = (
        '    instance-of v1, v0, Lcom/metrolist/music/lyrics/LyricsTranslationHelper$TranslationStatus$Translating;\n'
        '\n'
        '    .line 182\n'
        '    .line 183\n'
        '    if-eqz v1, :cond_4\n'
        '\n'
        '    .line 184\n'
        '    .line 185\n'
        '    const v0, -0x10373615\n'
        '\n'
        '    .line 186\n'
        '    .line 187\n'
        '    .line 188\n'
        '    invoke-virtual {v14, v0}, Landroidx/compose/runtime/GapComposer;->startReplaceGroup(I)V\n'
    )
    rep(_p160a, _old160a, _old160a + '\n    .line 188\n' + (_spin160 % 'v14'),
        tag='160-lyr experimental Translating branch -> Nv160Lyr.spinner dots row')

# 2) Original lyrics (Lambda7): Translating branch, composer v12.
_p160b = smali('com/metrolist/music/ui/component/OriginalLyricsKt$$ExternalSyntheticLambda7')
if 'Nv160Lyr' in rd(_p160b):
    LOG.append('OK 160-lyr original lyrics already patched (idempotent skip)')
else:
    _old160b = (
        '    instance-of v10, v4, Lcom/metrolist/music/lyrics/LyricsTranslationHelper$TranslationStatus$Translating;\n'
        '\n'
        '    .line 166\n'
        '    .line 167\n'
        '    const/high16 v16, 0x40800000    # 4.0f\n'
        '\n'
        '    .line 168\n'
        '    .line 169\n'
        '    const/high16 v17, 0x41800000    # 16.0f\n'
        '\n'
        '    .line 170\n'
        '    .line 171\n'
        '    if-eqz v10, :cond_4\n'
        '\n'
        '    .line 172\n'
        '    .line 173\n'
        '    const v4, 0x9cd133a\n'
        '\n'
        '    .line 174\n'
        '    .line 175\n'
        '    .line 176\n'
        '    invoke-virtual {v12, v4}, Landroidx/compose/runtime/GapComposer;->startReplaceGroup(I)V\n'
    )
    rep(_p160b, _old160b, _old160b + '\n    .line 176\n' + (_spin160 % 'v12'),
        tag='160-lyr original Translating branch -> Nv160Lyr.spinner dots row')

LOG.append('OK 160-lyr done')
