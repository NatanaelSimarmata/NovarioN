# NovarioN 1.23 r9 worker "chord" (item 12: real Chord 🎹/🎸), placement fixed r11.
# exec'd from patch137.py (globals: smali, rd, wr, rep, LOG, W, B, os, re).
#
# One additive hunk in PlayerKt.PlayerMoreMenuButton: emit Nv160Chord.button(Composer)
# (40dp 🎹 logo AndroidView) inside the EXECUTE branch, after all slot-consuming
# calls of the original body and immediately before the IosMotionKt.IconButton (⋮)
# invoke, so the logo renders beside the title, before ⋮, on both title rows
# (player + lyrics). Tap opens the Chord view; hold >=2s picks 🎹/🎸.
#
# r11 (NOTES-162-chord.md): the original r9/r10 anchor right after startRestartGroup
# emitted a node BEFORE the $changed/shouldExecute skip decision; on the skip path
# GapComposer.skipToGroupEnd() then threw ComposeRuntimeError "No nodes can be
# emitted before calling skipAndEndGroup" (groupNodeCount != 0) — r10 crash on open.
# Never move this hook back into the prologue. patch162_chord.py (last) guards/moves
# any legacy placement. No new permissions. Idempotent.

_p160c = smali('com/metrolist/music/ui/player/PlayerKt')
if 'Nv160Chord' in rd(_p160c):
    LOG.append('OK 160-chord PlayerKt already patched (idempotent skip)')
else:
    _old160c = (
        '    move-object v4, v1\n'
        '\n'
        '    .line 194\n'
        '    invoke-static/range {v4 .. v11}, Lcom/metrolist/music/ui/component/IosMotionKt;->IconButton(Lkotlin/jvm/functions/Function0;Landroidx/compose/ui/Modifier;ZLandroidx/compose/material3/IconButtonColors;Lkotlin/jvm/functions/Function2;Landroidx/compose/runtime/Composer;II)V\n'
    )
    rep(_p160c, _old160c,
        '    move-object v4, v1\n'
        '\n'
        '    .line 194\n'
        '    invoke-static {v9}, Lcom/novarion/app/nv/Nv160Chord;->button(Landroidx/compose/runtime/Composer;)V\n'
        '\n'
        '    .line 194\n'
        '    invoke-static/range {v4 .. v11}, Lcom/metrolist/music/ui/component/IosMotionKt;->IconButton(Lkotlin/jvm/functions/Function0;Landroidx/compose/ui/Modifier;ZLandroidx/compose/material3/IconButtonColors;Lkotlin/jvm/functions/Function2;Landroidx/compose/runtime/Composer;II)V\n',
        tag='160-chord PlayerMoreMenuButton execute-branch -> Nv160Chord.button logo before ⋮')
    LOG.append('OK 160-chord done')
