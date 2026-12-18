


p = smali('com/novarion/app/nv/NvSound')
_s = rd(p)
_old = ('    invoke-static {p0}, Lcom/novarion/app/nv/NvSound;->volPage(Landroid/app/Activity;)Landroid/view/View;\n\n'
        '    move-result-object p0\n')
assert _s.count(_old) == 1, '147-aq NvSound.show volPage call'
assert 'Nv147Aq' not in _s, '147-aq already patched'
_i = _s.index(_old)
_m0 = _s.rfind('.method static show(Landroid/app/Activity;Ljava/lang/Object;)V', 0, _i)
assert _m0 >= 0 and _s.find('.end method', _m0) > _i, '147-aq volPage call not inside show()'
assert '    .locals 11\n' in _s[_m0:_m0 + 120], '147-aq show() locals changed'
_new = ('    invoke-static {p0}, Lcom/novarion/app/nv/NvSound;->volPage(Landroid/app/Activity;)Landroid/view/View;\n\n'
        '    move-result-object v8\n\n'
        '    invoke-static {p0, v8}, Lcom/novarion/app/nv/Nv147Aq;->vol(Landroid/app/Activity;Landroid/view/View;)Landroid/view/View;\n\n'
        '    move-result-object p0\n')
_s = _s.replace(_old, _new)
wr(p, _s)
LOG.append('OK 147-aq NvSound.show: volPage -> Nv147Aq.vol (Kualitas audio section in Volume tab)')
