


_p165l = smali('com/metrolist/music/ui/screens/lockscreen/LockScreenLyricsActivity')
_s165l = rd(_p165l)
_hook165l = '    invoke-static {p0}, Lcom/novarion/app/nv/Nv165Lock;->attach(Landroid/app/Activity;)V\n'
_n165l = _s165l.count('Lcom/novarion/app/nv/Nv165Lock;->attach(')
assert _n165l <= 1, f'165-locklyr: Nv165Lock.attach hooked {_n165l}x (duplicate overlay)'

_i165l = _s165l.index('.method public final onCreate(Landroid/os/Bundle;)V')
_j165l = _s165l.index('.end method', _i165l)
_body165l = _s165l[_i165l:_j165l]

if _n165l == 1:
    assert _hook165l in _body165l, '165-locklyr: existing hook outside onCreate'
    LOG.append('OK 165-locklyr already hooked (idempotent)')
else:
    _anchor165l = ('    invoke-static {p0, v0}, Landroidx/activity/compose/ComponentActivityKt;'
                   '->setContent$default(Landroidx/activity/ComponentActivity;'
                   'Landroidx/compose/runtime/internal/ComposableLambdaImpl;)V\n')
    assert _body165l.count(_anchor165l) == 1, '165-locklyr: setContent anchor not unique in onCreate'
    _k165l = _body165l.index(_anchor165l) + len(_anchor165l)
    _r165l = _body165l.index('    return-void\n', _k165l)
    _new165l = _body165l[:_r165l] + _hook165l + _body165l[_r165l:]
    _s165l = _s165l[:_i165l] + _new165l + _s165l[_j165l:]
    wr(_p165l, _s165l)
    LOG.append('OK 165-locklyr Nv165Lock.attach at end of LockScreenLyricsActivity.onCreate')


_s165l = rd(_p165l)
_i165l = _s165l.index('.method public final onCreate(Landroid/os/Bundle;)V')
_body165l = _s165l[_i165l:_s165l.index('.end method', _i165l)]
assert _body165l.count('Lcom/novarion/app/nv/Nv165Lock;->attach(') == 1, '165-locklyr: hook count != 1'
assert _body165l.index('setContent$default') < _body165l.index(_hook165l) < _body165l.rindex('return-void'), \
    '165-locklyr: hook not between setContent and return-void'
