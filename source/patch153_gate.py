# NovarioN 1.23 r2 (vc23 fix build) — worker "gate" (exec'd from patch137.py; helpers rd/wr/smali/rep/LOG/W from patch105.py)
# Task 13: exact-version gate (config/app3). NvGate.tick calls showMaint(activity) every second while ks_disabled is set;
# when Nv115 decided the exact-version block (prefs nv153_exact) the NEW 'Pembaruan Aplikasi' screen (Nv153Gate) is shown instead
# of the old maintenance dialog. Nv153Gate stores its dialog in NvGate.maint, so tick's own dismissal (block lifted) and
# pausePlayback keep working unchanged.

def _g153_fail(msg):
    raise Exception('patch153_gate: ' + msg)

_g153_p = smali('com/novarion/app/nv/NvGate')
_g153_s = rd(_g153_p)
_g153_anchor = '.method private static showMaint(Landroid/app/Activity;)V\n    .locals 12\n'
if _g153_s.count(_g153_anchor) != 1:
    _g153_fail('NvGate.showMaint anchor not found (count %d)' % _g153_s.count(_g153_anchor))
if 'Nv153Gate;->show(' in _g153_s:
    _g153_fail('NvGate already hooked')
# .locals 12 -> p0 is v12; v0 is free at method start (first instruction overwrites it)
_g153_hook = (_g153_anchor + '\n'
              '    invoke-static {p0}, Lcom/novarion/app/nv/Nv153Gate;->show(Landroid/app/Activity;)Z\n\n'
              '    move-result v0\n\n'
              '    if-eqz v0, :nv153_gate_old\n\n'
              '    return-void\n\n'
              '    :nv153_gate_old\n')
_g153_s = _g153_s.replace(_g153_anchor, _g153_hook)
wr(_g153_p, _g153_s)
LOG.append('OK 153-gate NvGate.showMaint -> Nv153Gate.show (exact-version block screen)')
