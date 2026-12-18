


def _g153_fail(msg):
    raise Exception('patch153_gate: ' + msg)

_g153_p = smali('com/novarion/app/nv/NvGate')
_g153_s = rd(_g153_p)
_g153_anchor = '.method private static showMaint(Landroid/app/Activity;)V\n    .locals 12\n'
if _g153_s.count(_g153_anchor) != 1:
    _g153_fail('NvGate.showMaint anchor not found (count %d)' % _g153_s.count(_g153_anchor))
if 'Nv153Gate;->show(' in _g153_s:
    _g153_fail('NvGate already hooked')

_g153_hook = (_g153_anchor + '\n'
              '    invoke-static {p0}, Lcom/novarion/app/nv/Nv153Gate;->show(Landroid/app/Activity;)Z\n\n'
              '    move-result v0\n\n'
              '    if-eqz v0, :nv153_gate_old\n\n'
              '    return-void\n\n'
              '    :nv153_gate_old\n')
_g153_s = _g153_s.replace(_g153_anchor, _g153_hook)
wr(_g153_p, _g153_s)
LOG.append('OK 153-gate NvGate.showMaint -> Nv153Gate.show (exact-version block screen)')
