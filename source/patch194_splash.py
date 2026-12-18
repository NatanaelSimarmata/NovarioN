


_NV194 = 'Lcom/novarion/app/nv/NvSplash;'

_p194 = smali('com/metrolist/music/MainActivity')
_s194 = rd(_p194)
_head194 = '.method public final onCreate(Landroid/os/Bundle;)V\n'
assert _s194.count(_head194) == 1, '194 onCreate head x%d' % _s194.count(_head194)
_i194 = _s194.index(_head194)
_j194 = _s194.index('\n.end method', _i194)
_b194 = _s194[_i194:_j194]
assert 'NvSplash' not in _b194, '194 already applied'


_a194 = '    invoke-static {p0}, Lcom/novarion/app/nv/NvCtx;->init(Landroid/content/Context;)V\n'
assert _b194.count(_a194) == 1, '194 NvCtx.init anchor x%d' % _b194.count(_a194)
assert _b194.index(_a194) < _b194.index('setContent$default'), '194 windowBg must precede setContent'
_b194 = _b194.replace(_a194,
    _a194 + '\n    invoke-static {p0}, ' + _NV194 + '->windowBg(Landroid/app/Activity;)V\n', 1)


assert _b194.rstrip().endswith('return-void'), '194 onCreate tail unexpected'
_k194 = _b194.rindex('    return-void')
_b194 = (_b194[:_k194]
         + '    invoke-static {p0}, ' + _NV194 + '->attach(Landroid/app/Activity;)V\n\n'
         + _b194[_k194:])

wr(_p194, _s194[:_i194] + _b194 + _s194[_j194:])
LOG.append('OK 194 MainActivity.onCreate: NvSplash.windowBg after NvCtx.init (pre-setContent)')
LOG.append('OK 194 MainActivity.onCreate: NvSplash.attach before return-void (topmost overlay)')
