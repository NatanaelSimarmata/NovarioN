# NovarioN 1.23 r18 worker B: FAB tap "rejected" — Search opened then
# popped itself ~500 ms later (mechanism in NOTES-169-searchui.md; fix in
# Nv163Search.java / Nv163SearchPure.java + 1 line in Nv147Rc.java).
# exec'd from patch137.py after the patch168 entries (globals: smali, rd,
# wr, LOG, W, B, os, re). Idempotent: second run is a logged no-op.
#
# Proven: openSearch posts Nv147Rc.focusSearch() at +500 ms; focusSearch
# invokes the captured bottom-nav click (Screens.Search, selected=true)
# to focus the field — the same MainActivity$$ExternalSyntheticLambda50
# invoke the patch167/168 tabTap hook sits in. r17 tabTap ignored
# `selected`, so the synthetic focus tap ran TEARDOWN_POP_THROUGH on the
# just-opened Search menu (r17 video detik 30/32: menu open ~0.4 s, then
# blank-then-Home). Penelusuran Lagu/QS bind the Jelajahi entry itself
# (forced), so they only unbound in place and survived.
#
# Fix is Java-side: focusSearchGuarded() flags the synthetic tap
# synchronously and tabTap skips teardown for it; real tab taps keep
# r17 synchronous teardown. Plus self-healing open gate, verify-after-
# open rebind, bind-only-current-entry, closing self-heal, no null
# route cache. No new smali hook is needed; this patch only guarantees
# the existing tabTap hook idempotently (same anchor as patch167/168),
# so registration order cannot lose it. No composition emission (plain
# click handler), no scope-block lambda touched (qa162), entry points
# public (javap-checked in qa169).

_N169 = 'Lcom/novarion/app/nv/Nv163Search;'
_p = smali('com/metrolist/music/MainActivity$$ExternalSyntheticLambda50')
_s = rd(_p)
_hook169 = ('    iget-object v8, p1, Lcom/metrolist/music/ui/screens/Screens;->route:Ljava/lang/String;\n'
            '\n'
            '    invoke-static {v8, p2}, ' + _N169 + '->tabTap(Ljava/lang/String;Z)V\n'
            '\n')
_anchor169 = ('    move-result p2\n'
              '\n'
              '    .line 26\n'
              '    packed-switch v0, :pswitch_data_0\n')
if _hook169 in _s:
    assert _s.count(_hook169) == 1, '169-searchui tabTap hook count %d' % _s.count(_hook169)
    LOG.append('OK 169-searchui tabTap hook (idempotent skip)')
else:
    assert _s.count(_anchor169) == 1, \
        '169-searchui tabTap anchor %d != 1 in %s' % (_s.count(_anchor169), _p)
    wr(_p, _s.replace(_anchor169,
                      '    move-result p2\n\n' + _hook169 +
                      '    .line 26\n    packed-switch v0, :pswitch_data_0\n'))
    LOG.append('OK 169-searchui tabTap hook in onNavItemClick/onRailItemClick')

LOG.append('OK 169-searchui done')
