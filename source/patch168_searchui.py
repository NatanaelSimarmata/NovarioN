# NovarioN 1.23 r17 worker B: ghost Search UI flickering over Beranda/
# Jelajahi after using Search (teardown logic in Nv163Search.java /
# Nv163SearchPure.java, mechanism in NOTES-168-searchui.md).
# exec'd from patch137.py after the patch167 entries (globals: smali, rd,
# wr, LOG, W, B, os, re). Idempotent: second run is a logged no-op.
#
# Proven from smali (NOTES-168): Search shares the search_input NavHost
# destination with Jelajahi; tab navigation popUpTo(start){saveState} +
# launchSingleTop + restoreState; restoreState creates a NEW entry object
# (same id), so r16's delayed identity-checked pop could never fire for a
# restored entry, FAB opens stacked duplicate search_input entries, and
# the +300 ms clear+bump morphed the exiting Search layer into the faint
# ghost in tasks/r16test.mp4. Fix is synchronous teardown in the tab
# click, before navigateToTab can saveState the Search entry.
#
# Smali need is exactly the r16 tabTap hook (MainActivity$$ExternalSynthetic
# Lambda50.invoke = onNavItemClick + onRailItemClick, after move-result
# p2, before packed-switch; v8 dead there). This patch guarantees it
# idempotently whether or not patch167_searchui already inserted it, so
# patch order cannot lose the hook. No composition emission (plain click
# handler), no scope-block lambda touched (qa162), entry point public
# (javap-checked in qa168).

_N168 = 'Lcom/novarion/app/nv/Nv163Search;'
_p = smali('com/metrolist/music/MainActivity$$ExternalSyntheticLambda50')
_s = rd(_p)
_hook168 = ('    iget-object v8, p1, Lcom/metrolist/music/ui/screens/Screens;->route:Ljava/lang/String;\n'
            '\n'
            '    invoke-static {v8, p2}, ' + _N168 + '->tabTap(Ljava/lang/String;Z)V\n'
            '\n')
_anchor168 = ('    move-result p2\n'
              '\n'
              '    .line 26\n'
              '    packed-switch v0, :pswitch_data_0\n')
if _hook168 in _s:
    assert _s.count(_hook168) == 1, '168-searchui tabTap hook count %d' % _s.count(_hook168)
    LOG.append('OK 168-searchui tabTap hook (idempotent skip)')
else:
    assert _s.count(_anchor168) == 1, \
        '168-searchui tabTap anchor %d != 1 in %s' % (_s.count(_anchor168), _p)
    wr(_p, _s.replace(_anchor168,
                      '    move-result p2\n\n' + _hook168 +
                      '    .line 26\n    packed-switch v0, :pswitch_data_0\n'))
    LOG.append('OK 168-searchui tabTap hook in onNavItemClick/onRailItemClick')

LOG.append('OK 168-searchui done')
