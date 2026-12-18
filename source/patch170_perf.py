


def _rd170(name):
    return open(os.path.join(B, 'java/com/novarion/app/nv/' + name),
                encoding='utf-8').read()

_pure170 = _rd170('Nv170PerfPure.java')
assert 'public final class Nv170PerfPure' in _pure170, '170-perf: Nv170PerfPure must be public'
for _n170 in ['public static long pipSyncDelayMs(boolean hasVideoPage, boolean screenOn)',
              'public static long roomTickMs(boolean screenOn)',
              'public static long tileTickMs(boolean windowVisible)',
              'public static long miniPollMs(boolean windowVisible)',
              'public static long lrcTickMs(boolean songPending)',
              'public static long greetFrameMs(boolean flameDrawn)',
              'public static boolean streakWriteDue(int lastWritten, int days)',
              'public static boolean avatarStatDue(long lastCheckMs, long nowMs, boolean forced)',
              'public static int wrapNext(int p, int len)',
              'public static int xorshift32(int state)',
              'public static boolean shaderKeyEq(']:
    assert _n170 in _pure170, '170-perf: Nv170PerfPure missing ' + _n170


_n112 = _rd170('Nv112.java')
assert 'Nv170PerfPure.streakWriteDue(streakWritten, d)' in _n112, '170-perf: streak write gate gone'
assert _n112.count('putInt("nv112_streak"') == 1, '170-perf: streak write sites changed'
assert 'Nv170PerfPure.avatarStatDue(avatarCheckedAt, now, avatarStamp == -1)' in _n112, \
    '170-perf: avatar stat gate gone'
assert 'shCache' in _n112, '170-perf: avatar shader cache gone'


_n134 = _rd170('Nv134.java')
assert 'Nv170PerfPure.greetFrameMs(false)' in _n134, '170-perf: greet idle heartbeat gone'
assert 'Nv157Mode.frameDelay(Nv170PerfPure.greetFrameMs(true))' in _n134, \
    '170-perf: greet Efisien half-rate gone'
assert 'postInvalidateDelayed(66)' not in _n134, '170-perf: flat 66 ms greet loop back'
assert 'Nv170PerfPure.frameSlot(name, i, FR_SLOTS)' in _n134, '170-perf: frame cache gone'
assert 'lastPackName' in _n134, '170-perf: pack cache gone'


_pip = _rd170('Nv158Pip.java')
assert 'Nv170PerfPure.pipSyncDelayMs(syncHasVideo, Nv166Perf.screenOn(act))' in _pip, \
    '170-perf: PiP sync heartbeat gone'
assert 'NO_VIDEO_SIG.equals(lastSyncSig)' in _pip, '170-perf: PiP no-video early-out gone'
assert 'manualEnterOnLeave' in _pip, '170-perf: PiP manual-enter path touched'


assert 'Nv170PerfPure.roomTickMs(Nv166Perf.screenOn(null))' in _rd170('Nv132Chat.java'), \
    '170-perf: room tick heartbeat gone'
_tile = _rd170('Nv140UiTile.java')
assert 'Nv170PerfPure.tileTickMs(vis)' in _tile and 'onWindowVisibilityChanged' in _tile, \
    '170-perf: tile hidden gate gone'
_mini = _rd170('Nv140WtMini.java')
assert 'Nv170PerfPure.miniPollMs(vis)' in _mini and 'onWindowVisibilityChanged' in _mini, \
    '170-perf: mini hidden gate gone'
assert 'Nv170PerfPure.lrcTickMs(pending)' in _rd170('Nv121Lrc.java'), \
    '170-perf: lyrics watch heartbeat gone'


_fx = _rd170('Nv119Fx.java')
assert 'import java.util.Random' not in _fx and 'rnd.' not in _fx and 'new Random' not in _fx, '170-perf: Random back on playback thread'
assert _fx.count('Nv170PerfPure.wrapNext') == 3, '170-perf: DSP ring wrap sites changed'
assert 'Nv170PerfPure.D3_TRIG_STEP' in _fx, '170-perf: D3 trig step gone'
assert 'float[] v = v2; v[0] = l; v[1] = r;' in _fx, '170-perf: r18 DSP scratch regressed'


_plv = _rd170('Nv145PlView.java')
assert 'Nv145PlPure.spinInto(spinOut' in _plv, '170-perf: spinInto gone'
assert 'labCache = Nv147Pt.nativeLabels(getContext(), kind)' in _plv, \
    '170-perf: mode-pill label cache gone'
assert 'artCacheId' in _plv, '170-perf: artist string cache gone'
assert 'hit("chord161"' in _plv, '170-perf: Chord marker hit target touched'
_plpure = _rd170('Nv145PlPure.java')
assert 'public static void spinInto(' in _plpure and 'public static void pointInto(' in _plpure, \
    '170-perf: PlPure Into variants gone'


_canvas = _rd170('Nv145DiCanvas.java')
assert 'Nv170PerfPure.shaderKeyEq(' in _canvas and 'SH_SLOTS' in _canvas, \
    '170-perf: DI shader cache gone'
assert 'PRESETS = {RUNTUTAN, YINYANG, OMBAK, DINAMIS, NEON}' in _rd170('Nv145DiPure.java'), \
    '170-perf: DI presets changed'
_view = _rd170('Nv137DiView.java')
assert _view.count('Nv169Perf.SPRING') == 3, '170-perf: DI spring regressed'
assert 'Nv166Perf.screenOn(getContext())' in _view, '170-perf: DI screen gate gone'


for _f170, _s170 in [('Nv145Di.java', 'frameDelay(sel ? 40 : 120)'),
                     ('Nv145FxCard.java', 'frameDelay(33)'),
                     ('Nv154DiFx.java', 'frameDelay(33)'),
                     ('Nv137Recap.java', 'frameDelay(50)'),
                     ('Nv137RecapStory.java', 'frameDelay(33)'),
                     ('Nv139Peer.java', 'frameDelay(50)'),
                     ('Nv112Akun.java', 'frameDelay(50)')]:
    assert _s170 in _rd170(_f170), '170-perf: Efisien wrap gone in ' + _f170


assert 'RES_IDS' in _rd170('Nv152Tx.java'), '170-perf: res id cache gone'
assert 'badgeCacheW' in _rd170('Nv158Pl.java'), '170-perf: badge measure cache gone'
assert 'quickAnimCache' in _rd170('Nv151Ly.java'), '170-perf: quickAnim cache gone'
assert 'POSTERS[k]' in _rd170('Nv147ThLive.java'), '170-perf: poster cache gone'


_p137 = open(os.path.join(B, 'patch137.py'), encoding='utf-8').read()
for _p170 in ['patch166_perf.py', 'patch168_perf.py', 'patch169_perf.py']:
    assert _p170 in _p137, '170-perf: ' + _p170 + ' unregistered'
_sync = _rd170('Nv139Sync.java')
for _s170 in ['Nv167Data.libraryEmptyForForce()', '|| Nv167Data.libraryEmpty() || artistsMissing(me))',
              'Nv168PerfPure.retryDelayMs(++failStreak)', 'refusedParts(locN, srvN)',
              'public static Fetch fetchVerified']:
    assert _s170 in _sync, '170-perf: data-safety invariant gone: ' + _s170


assert 'fabPollDelayMs' in _rd170('Nv163SearchPure.java'), '170-perf: FAB poll gate gone'

LOG.append('OK 170-perf thorough lag pass guards (data safety/DI/FAB intact, no smali)')
