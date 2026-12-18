# NovarioN 1.23 (vc23) C15 — "Dol by Amura" › Audio 3D processor. exec'd from patch137.py (globals: smali, rd, wr, rep, W, LOG, os, re).
# MusicService audio chain: array 8 -> 9, Nv152A3dTap inserted at index 7 (after NvVis$Proc), Nv151UsbTap moves to index 8 (stays last).
_p = smali('com/metrolist/music/playback/MusicService$createRenderersFactory$1')
_s = rd(_p)
assert 'Nv152A3dTap' not in _s, 'a3d152 already patched'
assert _s.count('    const/16 v2, 0x8\n\n    new-array v2, v2, [Landroidx/media3/common/audio/BaseAudioProcessor;\n') == 1, 'a3d152 chain size anchor (expects usb151 8)'
rep(_p, '    const/16 v2, 0x8\n\n    new-array v2, v2, [Landroidx/media3/common/audio/BaseAudioProcessor;\n',
        '    const/16 v2, 0x9\n\n    new-array v2, v2, [Landroidx/media3/common/audio/BaseAudioProcessor;\n', tag='a3d152 chain size 8->9')
_old = ('    const/4 v1, 0x7\n\n'
        '    new-instance p0, Lcom/novarion/app/nv/Nv151UsbTap;\n\n'
        '    invoke-direct {p0}, Lcom/novarion/app/nv/Nv151UsbTap;-><init>()V\n\n'
        '    aput-object p0, v2, v1\n')
assert rd(_p).count(_old) == 1, 'a3d152 usb151 tap anchor'
rep(_p, _old,
    '    const/4 v1, 0x7\n\n'
    '    new-instance p0, Lcom/novarion/app/nv/Nv152A3dTap;\n\n'
    '    invoke-direct {p0}, Lcom/novarion/app/nv/Nv152A3dTap;-><init>()V\n\n'
    '    aput-object p0, v2, v1\n\n'
    '    const/16 v1, 0x8\n\n'
    '    new-instance p0, Lcom/novarion/app/nv/Nv151UsbTap;\n\n'
    '    invoke-direct {p0}, Lcom/novarion/app/nv/Nv151UsbTap;-><init>()V\n\n'
    '    aput-object p0, v2, v1\n',
    tag='a3d152 tap at 7, usb151 at 8')
_s = rd(_p)
assert _s.index('Nv152A3dTap') < _s.index('Nv151UsbTap') and _s.count('aput-object p0, v2, v1') >= 5, 'a3d152 order check'
LOG.append('OK a3d152 MusicService chain: Nv152A3dTap index 7, Nv151UsbTap index 8 (array 9)')
