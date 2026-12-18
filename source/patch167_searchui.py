# NovarioN 1.23 r16 worker C: sticky Search menu over Beranda after tab
# navigation (unbind logic in Nv163Search.java/Nv163SearchPure.java).
# exec'd from patch137.py after the patch166/167 entries (globals: smali, rd,
# wr, LOG, W, B, os, re). Idempotent: second run is a logged no-op.
#
# Root cause: navigateToTab (popUpTo(start){saveState} + launchSingleTop +
# restoreState) saves the bound Search-menu entry into a tab's back stack
# instead of destroying it, and boundOwner was never cleared. Returning to
# that tab restored the saved stack with the bound entry on top, so the
# black Search menu (field/tabs/"Pencarian terbaru"/history) stuck over
# Beranda; Pengaturan/Obrolan/Pustaka stacks never held it, so they were
# clean, and Jelajahi was clean only when Back had popped the entry first
# (r15 filter). Fix needs the tab-tap intent (which tab, before
# navigateToTab runs) to unbind + pop a restored stale entry.
#
# Hook: MainActivity$$ExternalSyntheticLambda50.invoke(Screens, Boolean) is
# onNavItemClick (default case) + onRailItemClick (pswitch_0); p1 = tapped
# Screens, p2 = selected. Insert tabTap(route, selected) right after
# move-result p2, before packed-switch, covering both cases. v8 is dead
# there (first written by the isExpanded move-result in the default case).
# No composition emission (plain click handler), no scope-block lambda
# touched (qa162), entry point public (javap-checked in qa167).

_N167 = 'Lcom/novarion/app/nv/Nv163Search;'
_p = smali('com/metrolist/music/MainActivity$$ExternalSyntheticLambda50')
_s = rd(_p)
_hook167 = ('    iget-object v8, p1, Lcom/metrolist/music/ui/screens/Screens;->route:Ljava/lang/String;\n'
            '\n'
            '    invoke-static {v8, p2}, ' + _N167 + '->tabTap(Ljava/lang/String;Z)V\n'
            '\n')
_anchor167 = ('    move-result p2\n'
              '\n'
              '    .line 26\n'
              '    packed-switch v0, :pswitch_data_0\n')
if _hook167 in _s:
    assert _s.count(_hook167) == 1, '167-searchui tabTap hook count %d' % _s.count(_hook167)
    LOG.append('OK 167-searchui tabTap hook (idempotent skip)')
else:
    assert _s.count(_anchor167) == 1, \
        '167-searchui tabTap anchor %d != 1 in %s' % (_s.count(_anchor167), _p)
    wr(_p, _s.replace(_anchor167,
                      '    move-result p2\n\n' + _hook167 +
                      '    .line 26\n    packed-switch v0, :pswitch_data_0\n'))
    LOG.append('OK 167-searchui tabTap hook in onNavItemClick/onRailItemClick')

LOG.append('OK 167-searchui done')
