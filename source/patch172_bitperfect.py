# NovarioN 1.23 r20 tasks 4-5 (worker B) — BitPerfect pipeline + libnvdsd DSD decoder.
# exec'd from patch137.py (coordinator: register after patch170_*; globals of patch105.py:
# smali, rd, rep, B, os). Idempotent: each smali hook checks its marker first.
#
# Task 4: while a bit-perfect path is really engaged (Nv172BitPerfectPipeline.dspBypass),
# Metrolist's own VolumeNormalizationAudioProcessor (normalisation/loudness gain) and
# CustomEqualizerAudioProcessor (EQ) pass samples through untouched, joining the existing
# bypasses (NvSound EQ/gain, Gaya suara/Suara Spasial/Audio 3D, tempo/pitch, crossfade +
# Smart AutoMix via Nv149Mix). Stored settings are never changed; fallback re-enables DSP.
# Task 5 is Java+native only (Nv172DsdDecoder + libnvdsd.so in lib149/so/<abi>/, copied by
# build105.sh); this patch only guards that wiring is present.

def _rd172(name):
    return open(os.path.join(B, 'java/com/novarion/app/nv/' + name), encoding='utf-8').read()

# ---- guards: clear BitPerfect* naming + public entry points called from smali/other packages
_pipe = _rd172('Nv172BitPerfectPipeline.java')
assert 'public final class Nv172BitPerfectPipeline' in _pipe, '172-bp pipeline must be public'
assert 'public static boolean dspBypass()' in _pipe, '172-bp dspBypass must stay public (smali calls it)'
assert 'public static int mode()' in _pipe and 'public static void setMode(int m)' in _pipe
_pure = _rd172('Nv172BitPerfectPure.java')
assert 'public final class Nv172BitPerfectPure' in _pure
for _n in ['MODE_AUTO', 'MODE_ANDROID14', 'MODE_DRIVER', 'PATH_FALLBACK', 'negotiate(', 'dspBypass(']:
    assert _n in _pure, '172-bp pure missing ' + _n
_dsd = _rd172('Nv172DsdDecoder.java')
assert 'public final class Nv172DsdDecoder' in _dsd
assert 'System.loadLibrary("nvdsd")' in _dsd, '172-dsd must load libnvdsd'
assert 'Nv172DsdDecoder.wav(ra)' in _rd172('Nv149LmDs.java'), '172-dsd playback wiring gone (Nv149LmDs)'
assert 'Nv172BitPerfectPipeline.dspBypass()' in _rd172('Nv148Bp.java'), '172-bp bypass gate gone'
for _abi in ('arm64-v8a', 'armeabi-v7a', 'x86', 'x86_64'):
    _so = os.path.join(B, 'lib149/so', _abi, 'libnvdsd.so')
    assert os.path.isfile(_so) and os.path.getsize(_so) > 4096, '172-dsd libnvdsd.so missing for ' + _abi

# ---- smali passthrough hooks
_HOOK = '''    invoke-static {}, Lcom/novarion/app/nv/Nv172BitPerfectPipeline;->dspBypass()Z  # 1.23 r20 BitPerfect: untouched

    move-result v0

    if-eqz v0, :nv172_dsp

    move-object/from16 v1, p0

    move-object/from16 v2, p1

    invoke-virtual {v2}, Ljava/nio/Buffer;->remaining()I

    move-result v0

    invoke-virtual {v1, v0}, Landroidx/media3/common/audio/BaseAudioProcessor;->replaceOutputBuffer(I)Ljava/nio/ByteBuffer;

    move-result-object v0

    invoke-virtual {v0, v2}, Ljava/nio/ByteBuffer;->put(Ljava/nio/ByteBuffer;)Ljava/nio/ByteBuffer;

    invoke-virtual {v0}, Ljava/nio/ByteBuffer;->flip()Ljava/nio/Buffer;

    return-void

    :nv172_dsp
'''

for _rel, _anchor in (
    ('com/metrolist/music/playback/audio/VolumeNormalizationAudioProcessor',
     '.method public final queueInput(Ljava/nio/ByteBuffer;)V\n    .locals 13\n'),
    ('com/metrolist/music/eq/audio/CustomEqualizerAudioProcessor',
     '.method public final queueInput(Ljava/nio/ByteBuffer;)V\n    .locals 37\n'),
):
    _p = smali(_rel)
    _s = rd(_p)
    if 'Nv172BitPerfectPipeline;->dspBypass' in _s:
        print('[172-bp] %s already hooked' % _rel)
        continue
    assert _s.count(_anchor) == 1, '172-bp anchor count %d in %s' % (_s.count(_anchor), _rel)
    rep(_p, _anchor, _anchor + '\n' + _HOOK, tag='172-bp ' + _rel.rsplit('/', 1)[-1] + '.queueInput bypass')
    print('[172-bp] %s queueInput bypass hooked' % _rel)
