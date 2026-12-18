# NovarioN 1.23 r14 worker E (Nova 2026-12-13 17:44: quality badge overlapped the title-row
# ⋮ in Audio/Video; move it centred between elapsed/remaining times under the progress bar,
# tasks/r14-badge-position.jpg). exec'd from patch137.py LAST (globals: smali, rd, wr, LOG, B,
# os, re). Coordinator: append 'patch165_badge.py' to the r14 worker list in patch137.py
# (append-only; this worker did not edit patch137.py).
#
# Hook: Nv158Pl.badge(composer) between the elapsed-time Text and the remaining-time Text of
# PlayerKt.PlayerProgressSection. That Row is fillMaxWidth + SpaceBetween + CenterVertically
# (verified in dec smali: OffsetKt.SpaceBetween, Alignment.CenterVertically, padding 20/24dp),
# so three children put the pill centred between the labels at any display size — replacing the
# old right-side overlay View at ~52% height in Nv158Pl.step (removed; step now only gates).
#
# qa162 safety (NOTES-162-chord.md): badge() emits an AndroidView node, so it must run ONLY in
# the execute branch, after the shouldExecute skip decision and after every slot-consuming call
# of the original body. In PlayerProgressSection all rememberedValue (4x) and
# rememberComposableLambda (3x) calls precede the elapsed-time Text; the hook sits after that
# Text, unconditional, before the remaining-time conditional — skip path (skipToGroupEnd) emits
# nothing, execute path always emits exactly one AndroidView group at the same position.
# Registers: composer is v26 at the anchor (Text arg slot; v12 was clobbered by Text args and is
# restored from v26 by the original move-object right before the hook). invoke-static {v12}
# clobbers no caller register. Nv158Pl.badge is PUBLIC (cross-package).
# Idempotent; asserts exactly one hook in exactly this method.

_p165b = smali('com/metrolist/music/ui/player/PlayerKt')
_s165b = rd(_p165b)
_hook165b = '    invoke-static {v12}, Lcom/novarion/app/nv/Nv158Pl;->badge(Landroidx/compose/runtime/Composer;)V\n'
_n165b = _s165b.count('Lcom/novarion/app/nv/Nv158Pl;->badge(')
assert _n165b <= 1, f'165-badge: Nv158Pl.badge hooked {_n165b}x in PlayerKt (duplicate badge)'

_i165b = _s165b.index('.method public static final PlayerProgressSection')
_j165b = _s165b.index('.end method', _i165b)
_body165b = _s165b[_i165b:_j165b]

if _n165b == 1:
    assert _hook165b in _body165b, '165-badge: existing hook outside PlayerProgressSection'
    LOG.append('OK 165-badge already hooked (idempotent)')
else:
    # Anchor: end of the elapsed-time Text invoke + composer restore, before the remaining-time
    # conditional (if-eqz v32, :cond_24). .line numbers tolerated via regex.
    _m165b = re.search(
        r'(    invoke-static/range \{v6 \.\. v29\}, Landroidx/compose/material3/TextKt;->Text-Nvy7gAk\([^\n]*\n'
        r'(?:\s*\.line \d+\n|\s*\n)*'
        r'    move-object/from16 v12, v26\n)'
        r'((?:\s*\.line \d+\n|\s*\n)*'
        r'    if-eqz v32, :cond_24\n)',
        _body165b)
    assert _m165b, '165-badge: elapsed-time Text anchor not found in PlayerProgressSection'
    _new165b = (_body165b[:_m165b.end(1)] + '\n' + _hook165b + _body165b[_m165b.start(2):])
    _s165b = _s165b[:_i165b] + _new165b + _s165b[_j165b:]
    wr(_p165b, _s165b)
    LOG.append('OK 165-badge Nv158Pl.badge between elapsed/remaining times (PlayerProgressSection)')

# Structural proof on the result: execute-branch only, after skip decision + slot consumers,
# between the two time Texts, before skipToGroupEnd.
_s165b = rd(_p165b)
_i165b = _s165b.index('.method public static final PlayerProgressSection')
_body165b = _s165b[_i165b:_s165b.index('.end method', _i165b)]
assert _body165b.count('Lcom/novarion/app/nv/Nv158Pl;->badge(') == 1, '165-badge: hook count != 1'
_h165b = _body165b.index(_hook165b)
for _needle165b in ['shouldExecute', 'rememberedValue', 'rememberComposableLambda',
                    'if-eqz v9, :cond_27', 'SpaceBetween']:
    assert _body165b.rindex(_needle165b) < _h165b, f'165-badge: {_needle165b} must precede hook'
_t165b = [m.start() for m in re.finditer(r'TextKt;->Text-Nvy7gAk\(', _body165b)]
assert len(_t165b) == 2 and _t165b[0] < _h165b < _t165b[1], '165-badge: hook not between time Texts'
assert _h165b < _body165b.index('skipToGroupEnd'), '165-badge: hook after skipToGroupEnd'
assert _h165b < _body165b.index('\n    :cond_27\n'), '165-badge: hook in skip branch'
LOG.append('OK 165-badge structural check (execute branch, between time Texts)')
