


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
