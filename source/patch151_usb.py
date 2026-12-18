# NovarioN 1.22 (vc22) task 3 — Driver NovarioN (own USB DAC driver). exec'd from patch137.py (globals: smali, rd, wr, rep, prepend, W, LOG, os, re).

# 1) manifest: USB host is optional (no permission; USB device access is the system dialog)
_mf = os.path.join(W, 'AndroidManifest.xml')
_s = rd(_mf)
if 'android.hardware.usb.host' not in _s:
    _a = '    <uses-feature android:name="android.hardware.camera" android:required="false"/>\n'
    assert _s.count(_a) == 1, 'usb151 manifest anchor'
    _s = _s.replace(_a, _a + '    <uses-feature android:name="android.hardware.usb.host" android:required="false"/>\n')
    wr(_mf, _s)
LOG.append('OK usb151 manifest usb.host required=false')

# 2) audio chain: append Nv151UsbTap as 8th processor after NvVis$Proc
_p = smali('com/metrolist/music/playback/MusicService$createRenderersFactory$1')
rep(_p, '    const/4 v2, 0x7\n', '    const/16 v2, 0x8\n', tag='usb151 chain size 7->8')
rep(_p,
    '    invoke-direct {p0}, Lcom/novarion/app/nv/NvVis$Proc;-><init>()V\n\n    aput-object p0, v2, v1\n',
    '    invoke-direct {p0}, Lcom/novarion/app/nv/NvVis$Proc;-><init>()V\n\n    aput-object p0, v2, v1\n\n'
    '    const/4 v1, 0x7\n\n'
    '    new-instance p0, Lcom/novarion/app/nv/Nv151UsbTap;\n\n'
    '    invoke-direct {p0}, Lcom/novarion/app/nv/Nv151UsbTap;-><init>()V\n\n'
    '    aput-object p0, v2, v1\n',
    tag='usb151 tap')

# 3) AUDIO_BECOMING_NOISY caused by our own claim/release of the DAC is not a real unplug
_p = smali('androidx/media3/common/audio/AudioBecomingNoisyManager$AudioBecomingNoisyReceiver')
prepend(_p, 'public final onReceive(Landroid/content/Context;Landroid/content/Intent;)V',
        '    invoke-static {}, Lcom/novarion/app/nv/Nv151Usb;->muteNoisy()Z\n'
        '    move-result p1\n'
        '    if-eqz p1, :nv151_go\n'
        '    return-void\n'
        '    :nv151_go\n',
        tag='usb151 noisy')
