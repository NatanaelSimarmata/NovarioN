# NovarioN 1.11 vc48 task 9 — bit-perfect USB DAC: NvSound$Proc (EQ / bass / virtualizer / gain) passes audio through
# untouched while Nv148Bp.bypass() is true. exec'd from patch137.py (globals of patch105.py: smali, rd, rep, ...).
_p = smali('com/novarion/app/nv/NvSound$Proc')
_a = '''    move-result v2

    if-nez v2, :cond_0

    return-void

    .line 216
    :cond_0
'''
assert rd(_p).count(_a) == 1, '148-bp NvSound$Proc anchor count %d' % rd(_p).count(_a)
_ins = _a + '''    invoke-static {}, Lcom/novarion/app/nv/Nv148Bp;->bypass()Z  # 1.11 vc48 bit-perfect: untouched

    move-result v3

    if-eqz v3, :nv148_dsp

    invoke-virtual {v0, v2}, Lcom/novarion/app/nv/NvSound$Proc;->replaceOutputBuffer(I)Ljava/nio/ByteBuffer;

    move-result-object v3

    invoke-virtual {v3, v1}, Ljava/nio/ByteBuffer;->put(Ljava/nio/ByteBuffer;)Ljava/nio/ByteBuffer;

    invoke-virtual {v3}, Ljava/nio/ByteBuffer;->flip()Ljava/nio/Buffer;

    return-void

    :nv148_dsp
'''
rep(_p, _a, _ins, tag='148-bp NvSound$Proc.queueInput bypass')

# 1.11 vc48 task 8 — ListenBrainz token file never leaves the phone through Android backup / device transfer either.
for _x in ('backup_rules.xml', 'data_extraction_rules.xml'):
    _xp = os.path.join(W, 'res', 'xml', _x)
    _s = rd(_xp)
    _old = '<exclude domain="sharedpref" path="novarion_spotify_auth.xml" />'
    _n = _s.count(_old)
    assert _n >= 1, '148-lb %s anchor count %d' % (_x, _n)
    _s = _s.replace(_old, _old + '\n        <exclude domain="sharedpref" path="nv148_lb.xml" />')
    wr(_xp, _s)
    print('[148-lb] %s: token file excluded (%d places)' % (_x, _n))
