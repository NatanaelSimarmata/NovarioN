# NovarioN 1.23 r15 worker C: phone Back shrinks the full player to mini at every display size
# (Nova r14 verdict F on TECNO LI7 / Android 15). exec'd from patch137.py after patch165_*
# (globals: smali, rd, wr, LOG, B, os, re). Idempotent.
#
# Proven root causes (NOTES-166-back.md):
#  1. Registration order is the opposite of the r7/r14 notes. PlayerKt's plain BackHandler
#     (Player.kt:766, gate Nv158Set.backEnabled since patch158_set) is composed BEFORE the
#     BottomSheet() call at the end of BottomSheetPlayer, and NavigationEventDispatcher
#     addHandler() uses addFirst (LIFO), so BottomSheet's PredictiveBackHandler always wins
#     while composed+enabled. The r14 gate widening therefore never decided a settled-state
#     Back; the predictive coroutine was the sole path (collect -> collapseSoft, but
#     CancellationException -> expandSoft), and it is not even composed while isCollapsed()
#     (true during the whole "adjusting" window).
#  2. The r14 adjusting fallback called getValue_D9Ej5fM() (underscore) which does not exist
#     (real: getValue-D9Ej5fM, dash) -> NoSuchMethodError swallowed -> fallback always false.
#     Fixed in Java: Nv166Back.armed reads Animatable.getValue(); Nv158Set.backEnabled delegates.
#
# Fix here: insert ONE plain BackHandler inside BottomSheet() immediately after the
# PredictiveBackHandler if/else groups (:goto_28) and before the sheet content is composed.
# Order becomes nav/home < PlayerKt plain < predictive < this handler < content handlers
# (queue menu / lyrics selection, composed inside the content, still win). Dialogs, menu
# sheets (ModalBottomSheet), YouTube watch page and editor are separate windows, untouched.
# Completed Back (button or released predictive gesture) -> collapseSoft() directly via the
# existing PlayerKt$$ExternalSyntheticLambda5 case 3 (public class, same lambda PlayerKt uses);
# cancelled gesture -> nothing (sheet stays full, no expandSoft snap-back). BottomSheet() is
# only used by the player sheet and the queue sheet; for the queue the same handler collapses
# the queue sheet first, which is the wanted Back meaning there too.
#
# qa162 safety: BottomSheet body is in its execute branch at :goto_28 (past shouldExecute);
# the insert is unconditional (same group emitted on every execute pass, BackHandler is a
# restart group) and emits no node before any skipToGroupEnd. Registers: v0=composer,
# v1=state (both live, read-only here); v2/v12/v13 are dead at :goto_28 (v12/v13 overwritten
# by the next two instructions, v2 overwritten on both following paths before any read).
# Nv166Back.armed is PUBLIC (cross-package call from ui.component).
#
# Anchor in dec naming (com/metrolist/...); the coordinator rename maps it like patch158_set.

_p166 = smali('com/metrolist/music/ui/component/BottomSheetKt')
_s166 = rd(_p166)
_hook166 = 'Lcom/novarion/app/nv/Nv166Back;->armed('
_n166 = _s166.count(_hook166)
assert _n166 <= 1, f'166-back: Nv166Back.armed hooked {_n166}x in BottomSheetKt'

_i166 = _s166.index('.method public static final BottomSheet(')
_j166 = _s166.index('.end method', _i166)
_body166 = _s166[_i166:_j166]
assert _body166.count('PredictiveBackHandler') == 1, '166-back: predictive anchor count'

_insert166 = (
    '    # r15-166: authoritative Back -> collapseSoft (see patch166_back.py)\n'
    '    invoke-static {v1}, Lcom/novarion/app/nv/Nv166Back;->armed(Lcom/metrolist/music/ui/component/BottomSheetState;)Z\n'
    '\n'
    '    move-result v2\n'
    '\n'
    '    new-instance v13, Lcom/metrolist/music/ui/player/PlayerKt$$ExternalSyntheticLambda5;\n'
    '\n'
    '    const/4 v12, 0x3\n'
    '\n'
    '    invoke-direct {v13, v1, v12}, Lcom/metrolist/music/ui/player/PlayerKt$$ExternalSyntheticLambda5;-><init>(Lcom/metrolist/music/ui/component/BottomSheetState;B)V\n'
    '\n'
    '    const/4 v12, 0x0\n'
    '\n'
    '    invoke-static {v12, v12, v0, v13, v2}, Landroidx/activity/compose/BackHandlerKt;->BackHandler(IILandroidx/compose/runtime/Composer;Lkotlin/jvm/functions/Function0;Z)V\n'
    '\n'
)

if _n166 == 1:
    # r16: patch167_back.py rewrites this insert into its conditional form; accept both
    assert _insert166 in _body166 or 'cond_167_off' in _body166, \
        '166-back: existing hook malformed/outside BottomSheet'
    LOG.append('OK 166-back already hooked (idempotent)')
else:
    _anchor166 = (
        '    :goto_28\n'
        '    invoke-virtual {v1}, Lcom/metrolist/music/ui/component/BottomSheetState;->isCollapsed()Z\n'
    )
    assert _body166.count(_anchor166) == 1, '166-back: :goto_28 anchor not unique in BottomSheet'
    # the anchor must sit after the predictive block (registration order is the whole point)
    assert _body166.index('PredictiveBackHandler') < _body166.index(_anchor166), \
        '166-back: anchor before PredictiveBackHandler'
    _body166 = _body166.replace(_anchor166,
                                '    :goto_28\n' + _insert166 +
                                '    invoke-virtual {v1}, Lcom/metrolist/music/ui/component/BottomSheetState;->isCollapsed()Z\n')
    _s166 = _s166[:_i166] + _body166 + _s166[_j166:]
    wr(_p166, _s166)
    LOG.append('OK 166-back plain BackHandler after PredictiveBackHandler in BottomSheet (collapseSoft)')

# Structural proof on the result.
_s166 = rd(_p166)
_i166 = _s166.index('.method public static final BottomSheet(')
_body166 = _s166[_i166:_s166.index('.end method', _i166)]
assert _body166.count(_hook166) == 1, '166-back: hook count != 1 after patch'
assert _body166.index('PredictiveBackHandler') < _body166.index(_hook166), \
    '166-back: hook not after predictive handler'
assert _body166.index('shouldExecute') < _body166.index(_hook166), \
    '166-back: hook before skip decision (qa162 pre-skip emit)'
