# NovarioN 1.23 r11 worker "chord" (r10 crash on open: ComposeRuntimeError
# "No nodes can be emitted before calling skipAndEndGroup" at
# PlayerKt.PlayerMoreMenuButton:198 skipToGroupEnd).
# exec'd from patch137.py LAST (globals: smali, rd, wr, rep, LOG, W, B, os, re).
# Coordinator: add 'patch162_chord.py' at the END of the worker list in patch137.py.
#
# Root cause (proven from dec/ smali, NOTES-162-chord.md): patch160/161 inserted
# Nv160Chord.button(composer) right after PlayerMoreMenuButton's startRestartGroup
# (.line 10), i.e. BEFORE its $changed/shouldExecute skip decision (.line 68-72,
# skip branch :cond_9 -> skipToGroupEnd .line 198). button() emits an AndroidView
# node; GapComposer.end() folds that node into the parent group's groupNodeCount
# (groupNodeCount = pop() + childNodeCount), and skipToGroupEnd() throws
# ComposeRuntimeError iff groupNodeCount != 0. So the first recompose in which
# PlayerMoreMenuButton's params are unchanged (skip path) crashed. In r9 the node
# was never emitted (NoSuchMethodError swallowed), so no crash and no logo; r10
# fixed the emission and exposed this.
#
# Fix: emit ONLY inside the execute branch, after every slot-consuming call of the
# original body (changed/rememberedValue/rememberComposableLambda) and immediately
# before the IosMotionKt.IconButton (⋮) invoke, so the 🎹 logo still renders
# before ⋮ in the title row. Skip path then emits nothing (groupNodeCount == 0,
# skipToGroupEnd legal, existing node retained by the slot table); execute path
# always emits exactly one AndroidView group at the same sequential position.
# Registers v4..v11 are already loaded for IconButton at the anchor; the extra
# invoke-static {v9} clobbers no caller register (v9 = composer, also IconButton's
# composer arg). patch160/161 in this tree now insert at the same safe anchor;
# this patch additionally MOVES a legacy top-of-method hook if one is present
# (old tree / partial chain) and self-heals if absent. Idempotent.

_p162c = smali('com/metrolist/music/ui/player/PlayerKt')
_s162c = rd(_p162c)
_btn162c = '    invoke-static {v9}, Lcom/novarion/app/nv/Nv160Chord;->button(Landroidx/compose/runtime/Composer;)V\n'
_n162c = _s162c.count('Lcom/novarion/app/nv/Nv160Chord;->button(')
assert _n162c <= 1, f'162-chord: Nv160Chord.button hooked {_n162c}x in PlayerKt (duplicate logo)'

# Legacy r9/r10 placement: immediately after startRestartGroup, before shouldExecute.
_old162c = (
    '    invoke-virtual {v9, v0}, Landroidx/compose/runtime/GapComposer;->startRestartGroup(I)Landroidx/compose/runtime/Composer;\n'
    '\n'
    '    .line 10\n'
    + _btn162c
)
# Safe placement: end of execute branch, right before the ⋮ IconButton invoke.
_anchor162c = (
    '    move-object v4, v1\n'
    '\n'
    '    .line 194\n'
    '    invoke-static/range {v4 .. v11}, Lcom/metrolist/music/ui/component/IosMotionKt;->IconButton(Lkotlin/jvm/functions/Function0;Landroidx/compose/ui/Modifier;ZLandroidx/compose/material3/IconButtonColors;Lkotlin/jvm/functions/Function2;Landroidx/compose/runtime/Composer;II)V\n'
)
_new162c = (
    '    move-object v4, v1\n'
    '\n'
    '    .line 194\n'
    + _btn162c +
    '\n'
    '    .line 194\n'
    '    invoke-static/range {v4 .. v11}, Lcom/metrolist/music/ui/component/IosMotionKt;->IconButton(Lkotlin/jvm/functions/Function0;Landroidx/compose/ui/Modifier;ZLandroidx/compose/material3/IconButtonColors;Lkotlin/jvm/functions/Function2;Landroidx/compose/runtime/Composer;II)V\n'
)

if _new162c in _s162c:
    assert _n162c == 1 and _old162c not in _s162c
    LOG.append('OK 162-chord hook already inside execute branch before IconButton (idempotent skip)')
else:
    if _old162c in _s162c:
        # move legacy emit-before-skip hook out of the prologue
        rep(_p162c, _old162c,
            '    invoke-virtual {v9, v0}, Landroidx/compose/runtime/GapComposer;->startRestartGroup(I)Landroidx/compose/runtime/Composer;\n',
            tag='162-chord remove legacy button() before shouldExecute (r10 crash)')
    else:
        assert _n162c == 0, '162-chord: button() hooked at unknown location, refusing to guess'
    rep(_p162c, _anchor162c, _new162c,
        tag='162-chord PlayerMoreMenuButton execute-branch -> Nv160Chord.button logo before ⋮')
    _s162c = rd(_p162c)
    assert _s162c.count('Lcom/novarion/app/nv/Nv160Chord;->button(') == 1
    # structural invariant: hook after shouldExecute decision, before IconButton
    assert _s162c.index('shouldExecute') < _s162c.index('Nv160Chord;->button(') < _s162c.index('IosMotionKt;->IconButton')
    LOG.append('OK 162-chord done (hook inside execute branch, skip path emits nothing)')
