


_p160 = smali('com/novarion/app/nv/NvTheme')
_s160 = rd(_p160)
_a160 = 'invoke-static/range {p0 .. p0}, Lcom/novarion/app/nv/Nv105Theme;->adjust(Landroidx/compose/material3/ColorScheme;)Landroidx/compose/material3/ColorScheme;'
assert _s160.count(_a160) == 1, '160-set NvTheme.adjust -> Nv105Theme.adjust anchor count %d' % _s160.count(_a160)


_p160 = smali('com/novarion/app/nv/NvBg')
_s160 = rd(_p160)
_a160 = 'invoke-static {p0}, Lcom/novarion/app/nv/Nv110Bg;->apply(Landroid/app/Activity;)Z'
assert _s160.count(_a160) == 1, '160-set NvBg.apply -> Nv110Bg.apply anchor count %d' % _s160.count(_a160)


_mf160 = os.path.join(W, 'AndroidManifest.xml')
_n160 = rd(_mf160).count('<uses-permission')
assert _n160 == 19, '160-set permission count %d != 19' % _n160

LOG.append('OK 160-set theme anchors present (NvTheme->Nv105Theme.adjust, NvBg->Nv110Bg.apply), 19 permissions, no smali change')
