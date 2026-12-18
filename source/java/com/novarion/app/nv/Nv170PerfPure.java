package com.novarion.app.nv;

/**
 * NovarioN 1.23 r19-perf (worker B, NOTES-170-perf.md): pure decisions for the
 * thorough lag pass after Nova's r18 verdict ("kadang-kadang mau juga tetap
 * lag"). No android.* — VM-tested in qa170/perf.
 *
 * Rule (same as r14-r18): nothing visible is slowed. Every throttle below is
 * either invisible work (screen off / window hidden / no video / no song),
 * an exact-match cache, or allocation removal with identical maths. Efisien
 * half-rate is applied by callers via Nv157Mode.frameDelay where a frame
 * period is involved.
 */
public final class Nv170PerfPure {
    private Nv170PerfPure() {}

    // ------------------------------------------------------------ poll delays
    /**
     * PiP params sync loop (Nv158Pip): 900 ms while a watch/mini video exists
     * (unchanged — eligibility must be honest before a leave gesture).
     * No video page at all, or screen off: 4500 ms heartbeat. The watch page
     * opening / mini appearing also calls sync() directly (Nv140YtWatch,
     * Nv140WtMini 400 ms poll, onResume), so params are fresh long before a
     * leave gesture in the normal flow; the heartbeat only bounds the
     * pathological case.
     */
    public static long pipSyncDelayMs(boolean hasVideoPage, boolean screenOn) {
        return hasVideoPage && screenOn ? 900L : 4500L;
    }

    /**
     * Listen-together room monitor (Nv132Chat): 5000 ms with the screen on
     * (unchanged — host room-doc creation / auto-join / cleanup latency is
     * user-visible). Screen off: 30000 ms heartbeat; the work still runs,
     * just at heartbeat cadence, and the first tick after wake is at most
     * one heartbeat late (the loop re-checks the screen every tick).
     */
    public static long roomTickMs(boolean screenOn) {
        return screenOn ? 5000L : 30000L;
    }

    /**
     * YouTube return tile (Nv140UiTile): 250 ms while its window is visible
     * (unchanged — header measure + show/hide must track scrolling/sheets).
     * Window hidden (app backgrounded): skip the update work entirely and
     * heartbeat at 1000 ms; onWindowVisibilityChanged wakes it immediately
     * on return, so nothing is stale on screen.
     */
    public static long tileTickMs(boolean windowVisible) {
        return windowVisible ? 250L : 1000L;
    }

    /**
     * Floating mini-player poll (Nv140WtMini): 400 ms visible (unchanged —
     * play/pause icon + PiP params). Window hidden: skip refresh (the PiP
     * sync loop still heartbeats) and wake at 1500 ms; visibility change
     * re-posts the poll at once.
     */
    public static long miniPollMs(boolean windowVisible) {
        return windowVisible ? 400L : 1500L;
    }

    /**
     * Lyrics background-upgrade watch (Nv121Lrc): 4000 ms while a song is
     * loaded and not yet checked (unchanged — the 10 s play gate depends on
     * it). No song / already checked this session: 10000 ms heartbeat; a new
     * song is then noticed at most 6 s later than before and its upgrade
     * check still waits the same 10 s of play after detection. The upgrade
     * itself is invisible background work.
     */
    public static long lrcTickMs(boolean songPending) {
        return songPending ? 4000L : 10000L;
    }

    /**
     * Beranda greeting flame (Nv134.greetView): 66 ms while a flame is
     * actually drawn (unchanged; caller wraps with Efisien frameDelay).
     * No flame / no greeting layout yet: 1000 ms heartbeat instead of
     * redrawing nothing 15x/s forever. The greeting text-layout hook
     * invalidates the view the moment a flame position appears.
     */
    public static long greetFrameMs(boolean flameDrawn) {
        return flameDrawn ? 66L : 1000L;
    }

    // ------------------------------------------------------------ write/stat gates
    /**
     * Nv112.streakDays() persisted the day count to SharedPreferences on
     * EVERY call, and the greeting flame + Beranda chip call it per draw /
     * per poll — a prefs edit+apply up to 15x/s on Beranda for a value that
     * changes once a day. Write only when the value actually changed
     * (lastWritten starts at a sentinel no real count can equal).
     */
    public static final int STREAK_UNWRITTEN = Integer.MIN_VALUE;
    public static boolean streakWriteDue(int lastWritten, int days) {
        return lastWritten != days;
    }

    /**
     * Nv112.avatar() stat'ed the avatar file (exists + lastModified) on
     * every Round.onDraw. The app's own photo-change path calls
     * avatarChanged() (stamp forced to -1 = recheck now); an external file
     * change is picked up within the 1000 ms stat window.
     */
    public static boolean avatarStatDue(long lastCheckMs, long nowMs, boolean forced) {
        if (forced) return true;
        return lastCheckMs == 0L || nowMs < lastCheckMs || nowMs - lastCheckMs >= 1000L;
    }

    // ------------------------------------------------------------ DSP helpers
    /** Ring-buffer index wrap, identical to (p + 1) % len for 0 <= p < len. */
    public static int wrapNext(int p, int len) {
        int n = p + 1;
        return n >= len ? 0 : n;
    }

    /**
     * Xorshift32 step for the Vinyl crackle noise (Nv119Fx). Replaces
     * java.util.Random on the playback thread: Random.nextInt/nextFloat do
     * an AtomicLong CAS per call, 2-3 per sample frame (~100k CAS/s).
     * Same distributions: uniform int in [0, bound) via modulo of a
     * non-negative value (bound is rate/5, bias negligible and inaudible),
     * uniform float in [0, 1). The noise sequence differs from Random's —
     * it is crackle; character and levels are unchanged. State must be
     * non-zero; a zero state is reseeded.
     */
    public static int xorshift32(int state) {
        int x = state == 0 ? 0x2545F491 : state;
        x ^= x << 13;
        x ^= x >>> 17;
        x ^= x << 5;
        return x == 0 ? 0x2545F491 : x;
    }

    /** Uniform [0, bound) from a xorshift state (bound > 0). */
    public static int rngBelow(int state, int bound) {
        if (bound <= 0) return 0;
        return (state >>> 1) % bound;
    }

    /** Uniform [0, 1) float from a xorshift state (24-bit mantissa step). */
    public static float rngFloat(int state) {
        return (state >>> 8) * (1.0f / 16777216.0f);
    }

    /**
     * D3 style pan LFO (0.15 Hz): sin/cos were computed per sample frame
     * (3 trig calls/sample). The pan gains change by < 0.001 over this many
     * frames, so recomputing every D3_TRIG_STEP frames and holding between
     * is inaudible; the LFO phase still advances every frame.
     */
    public static final int D3_TRIG_STEP = 16;

    // ------------------------------------------------------------ shader cache key
    /**
     * Exact-match key for the Nv145DiCanvas gradient cache. A cached Shader
     * is reused only when type, geometry, every colour and every position
     * match exactly, so the drawn result is identical by construction.
     * type: 0 linear (x0,y0,x1,y1), 1 radial (cx,cy,r,-), 2 sweep
     * (cx,cy,rot,-). Positions may be null (evenly spaced).
     */
    public static int shaderHash(int type, float a, float b, float c, float d,
                                 int[] colours, float[] pos) {
        int h = type * 31 + 17;
        h = h * 31 + Float.floatToIntBits(a);
        h = h * 31 + Float.floatToIntBits(b);
        h = h * 31 + Float.floatToIntBits(c);
        h = h * 31 + Float.floatToIntBits(d);
        if (colours != null) for (int i = 0; i < colours.length; i++) h = h * 31 + colours[i];
        h = h * 31 + (pos == null ? -1 : pos.length);
        if (pos != null) for (int i = 0; i < pos.length; i++) h = h * 31 + Float.floatToIntBits(pos[i]);
        return h;
    }

    public static boolean shaderKeyEq(int typeA, float aA, float bA, float cA, float dA,
                                      int[] colA, float[] posA,
                                      int typeB, float aB, float bB, float cB, float dB,
                                      int[] colB, float[] posB) {
        if (typeA != typeB) return false;
        if (Float.floatToIntBits(aA) != Float.floatToIntBits(aB)
                || Float.floatToIntBits(bA) != Float.floatToIntBits(bB)
                || Float.floatToIntBits(cA) != Float.floatToIntBits(cB)
                || Float.floatToIntBits(dA) != Float.floatToIntBits(dB)) return false;
        if (colA == null || colB == null) return colA == colB;
        if (colA.length != colB.length) return false;
        for (int i = 0; i < colA.length; i++) if (colA[i] != colB[i]) return false;
        if (posA == null || posB == null) return posA == posB;
        if (posA.length != posB.length) return false;
        for (int i = 0; i < posA.length; i++)
            if (Float.floatToIntBits(posA[i]) != Float.floatToIntBits(posB[i])) return false;
        return true;
    }

    /** Slot in the direct-mapped flame-frame cache (Nv134.frame). */
    public static int frameSlot(String name, int index, int slots) {
        int h = (name == null ? 0 : name.hashCode()) * 31 + index;
        return (h & 0x7fffffff) % slots;
    }
}
