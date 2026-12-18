package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NovarioN 1.22 (vc22) task 3 — "Driver NovarioN" (own USB DAC driver): pure rules, no Android types (unit-tested on the VM).
 * Parses the raw USB descriptors of a USB Audio Class 1 / 2 device (UsbDeviceConnection.getRawDescriptors()), finds the playback
 * AudioStreaming alt settings, the clock (UAC2) and the Feature Unit volume path, picks the alt for a stream and maps volume.
 */
public final class Nv151UsbPure {
    private Nv151UsbPure() {}

    // descriptor types / subtypes (USB 2.0, UAC 1.0 / 2.0)
    static final int DT_INTERFACE = 4, DT_ENDPOINT = 5, DT_CS_INTERFACE = 0x24, DT_CS_ENDPOINT = 0x25;
    static final int AC_HEADER = 1, AC_IT = 2, AC_OT = 3, AC_MIXER = 4, AC_SELECTOR = 5, AC_FEATURE = 6,
            AC2_EFFECT = 7, AC2_PROCESSING = 8, AC2_EXTENSION = 9, AC2_CLOCK_SOURCE = 0x0A, AC2_CLOCK_SELECTOR = 0x0B, AC2_CLOCK_MULT = 0x0C;
    static final int AS_GENERAL = 1, AS_FORMAT_TYPE = 2;
    static final int TT_USB_STREAMING = 0x0101;
    static final int SYNC_NONE = 0, SYNC_ASYNC = 1, SYNC_ADAPTIVE = 2, SYNC_SYNC = 3;
    static final long FMT2_PCM = 1L, FMT2_RAW = 0x80000000L;

    /** One playback alt setting of an AudioStreaming interface. */
    public static final class Alt {
        public int ifnum, alt, uac, ch, subslot, bits, terminal = -1;
        public long formats;                    // UAC2 bmFormats; UAC1: wFormatTag==1 -> FMT2_PCM, 0x2001 (DSD) -> FMT2_RAW
        public int formatType;
        public int epOut = -1, epMax, epAttr, epInterval;   // epMax incl. high-bandwidth multiplier
        public int fbEp = -1, fbMax, fbInterval, syncAddr;
        public int[] rates = new int[0];       // UAC1 discrete
        public int rmin, rmax;                  // UAC1 continuous (0 = none)
        public boolean freqCtl;                 // UAC1 endpoint sampling frequency control
        public int sync() { return (epAttr >> 2) & 3; }
        public boolean pcm() { return (formats & FMT2_PCM) != 0 && formatType == 1; }
        public boolean raw() { return (formats & FMT2_RAW) != 0; }
        public int frameBytes() { return ch * subslot; }
        @Override public String toString() { return "if" + ifnum + "/alt" + alt + " uac" + uac + " " + ch + "ch " + bits + "/" + (subslot * 8) + (raw() ? " RAW" : "") + " ep" + Integer.toHexString(epOut) + " max" + epMax + (fbEp >= 0 ? " fb" + Integer.toHexString(fbEp) : ""); }
    }

    /** AudioControl entity (terminal / unit / clock). */
    public static final class Ent {
        public int id, sub, termType, cs = -1;  // cs: UAC2 clock source id of a terminal
        public int[] src = new int[0];
        public int fuMaster;                    // FU: controls of channel 0 (UAC1 bitmap / UAC2 2-bit pairs)
        public int[] fuCh = new int[0];         // FU: controls per logical channel 1..n
        public int clockAttr, clockCtl;
    }

    public static final class Dev {
        public int uac;                         // 1 or 2 (from the AudioControl interface protocol)
        public int acIf = -1;
        public final List<Alt> alts = new ArrayList<>();
        public final Map<Integer, Ent> ents = new HashMap<>();
        public int vid, pid;
        public boolean ok() { return acIf >= 0 && !alts.isEmpty(); }
    }

    static int u8(byte[] b, int i) { return i < b.length ? b[i] & 0xFF : 0; }
    static int u16(byte[] b, int i) { return u8(b, i) | (u8(b, i + 1) << 8); }
    static int u24(byte[] b, int i) { return u16(b, i) | (u8(b, i + 2) << 16); }
    static long u32(byte[] b, int i) { return (u16(b, i) | ((long) u16(b, i + 2) << 16)) & 0xFFFFFFFFL; }

    /** Parses getRawDescriptors(). Never throws; unknown / truncated descriptors are skipped. */
    public static Dev parse(byte[] raw) {
        Dev d = new Dev();
        if (raw == null) return d;
        int i = 0, curIf = -1, curAlt = 0, curCls = -1, curSub = -1, curProto = 0;
        Alt cur = null;
        boolean inPlaybackEp = false;
        int fbCand = -1, fbCandMax = 0, fbCandInt = 0;
        while (i + 2 <= raw.length) {
            int len = u8(raw, i), type = u8(raw, i + 1);
            if (len < 2 || i + len > raw.length) break;
            byte[] b = new byte[len];
            System.arraycopy(raw, i, b, 0, len);
            if (type == 1 && len >= 12) { d.vid = u16(b, 8); d.pid = u16(b, 10); }
            if (type == DT_INTERFACE && len >= 9) {
                curIf = u8(b, 2); curAlt = u8(b, 3); curCls = u8(b, 5); curSub = u8(b, 6); curProto = u8(b, 7);
                cur = null; inPlaybackEp = false;
                if (curCls == 1 && curSub == 1 && d.acIf < 0) { d.acIf = curIf; d.uac = curProto == 0x20 ? 2 : 1; }
                if (curCls == 1 && curSub == 2 && u8(b, 4) > 0) {
                    cur = new Alt(); cur.ifnum = curIf; cur.alt = curAlt; cur.uac = curProto == 0x20 ? 2 : 1;
                }
            } else if (type == DT_CS_INTERFACE && len >= 3 && curCls == 1) {
                int sub = u8(b, 2);
                if (curSub == 1 && curIf == d.acIf) acEntity(d, b, sub);
                else if (curSub == 2 && cur != null) asDesc(cur, b, sub);
            } else if (type == DT_ENDPOINT && len >= 7 && cur != null) {
                int addr = u8(b, 2), attr = u8(b, 3), wmax = u16(b, 4), ival = u8(b, 6);
                int max = (wmax & 0x7FF) * (1 + ((wmax >> 11) & 3));
                boolean iso = (attr & 3) == 1, in = (addr & 0x80) != 0;
                int usage = (attr >> 4) & 3;
                inPlaybackEp = false;
                if (iso && !in && usage != 1 && cur.epOut < 0) {
                    cur.epOut = addr; cur.epAttr = attr; cur.epMax = max; cur.epInterval = ival;
                    if (len >= 9) cur.syncAddr = u8(b, 8);
                    inPlaybackEp = true;
                } else if (iso && in && usage == 1) {
                    cur.fbEp = addr; cur.fbMax = max; cur.fbInterval = ival;
                } else if (iso && in && usage == 0 && cur.epOut >= 0 && len >= 9 && cur.syncAddr == addr) {
                    cur.fbEp = addr; cur.fbMax = max; cur.fbInterval = ival;   // UAC1 sync endpoint named by bSynchAddress
                }
                if (in && iso && cur.epOut < 0) { cur = null; }            // capture interface: ignore
                if (cur != null && cur.epOut >= 0 && !d.alts.contains(cur)) d.alts.add(cur);
            } else if (type == DT_CS_ENDPOINT && len >= 3 && cur != null && inPlaybackEp) {
                if (cur.uac == 1 && u8(b, 2) == 1) cur.freqCtl = (u8(b, 3) & 1) != 0;
            }
            i += len;
        }
        // drop non-audio / incomplete alts
        for (int k = d.alts.size() - 1; k >= 0; k--) {
            Alt a = d.alts.get(k);
            if (a.ch <= 0 || a.subslot < 1 || a.epOut < 0 || a.epMax <= 0) d.alts.remove(k);
        }
        return d;
    }

    static void acEntity(Dev d, byte[] b, int sub) {
        Ent e = new Ent();
        e.sub = sub;
        boolean v2 = d.uac == 2;
        switch (sub) {
            case AC_IT:
                e.id = u8(b, 3); e.termType = u16(b, 4);
                if (v2) e.cs = u8(b, 7);
                break;
            case AC_OT:
                e.id = u8(b, 3); e.termType = u16(b, 4);
                e.src = new int[]{u8(b, 7)};
                if (v2) e.cs = u8(b, 8);
                break;
            case AC_FEATURE:
                e.id = u8(b, 3); e.src = new int[]{u8(b, 4)};
                if (v2) {
                    int n = (b.length - 6) / 4;
                    if (n >= 1) e.fuMaster = (int) u32(b, 5);
                    e.fuCh = new int[Math.max(0, n - 1)];
                    for (int c = 1; c < n; c++) e.fuCh[c - 1] = (int) u32(b, 5 + 4 * c);
                } else {
                    int cs = u8(b, 5);
                    if (cs <= 0) break;
                    int n = (b.length - 7) / cs;
                    if (n >= 1) e.fuMaster = cs == 1 ? u8(b, 6) : u16(b, 6);
                    e.fuCh = new int[Math.max(0, n - 1)];
                    for (int c = 1; c < n; c++) e.fuCh[c - 1] = cs == 1 ? u8(b, 6 + c) : u16(b, 6 + cs * c);
                }
                break;
            case AC_MIXER: case AC_SELECTOR: {
                e.id = u8(b, 3);
                int n = u8(b, 4);
                e.src = new int[Math.max(0, Math.min(n, b.length - 5))];
                for (int k = 0; k < e.src.length; k++) e.src[k] = u8(b, 5 + k);
                break;
            }
            case AC2_EFFECT:   // UAC2 effect unit: bUnitID, wEffectType, bSourceID; UAC1 subtype 7 = processing unit (pins at 6)
                e.id = u8(b, 3);
                if (v2) e.src = new int[]{u8(b, 6)};
                else e.src = pins(b, 6);
                break;
            case AC2_PROCESSING: case AC2_EXTENSION:   // UAC2 PU / XU, UAC1 XU (8): bUnitID, 2-byte code, bNrInPins, baSourceID...
                e.id = u8(b, 3);
                e.src = pins(b, 6);
                break;
            case AC2_CLOCK_SOURCE:
                if (!v2) return;   // UAC1 extension unit has subtype 8; 0x0A+ are UAC2 only
                e.id = u8(b, 3); e.clockAttr = u8(b, 4); e.clockCtl = u8(b, 5);
                break;
            case AC2_CLOCK_SELECTOR: {
                if (!v2) return;
                e.id = u8(b, 3);
                int n = u8(b, 4);
                e.src = new int[Math.max(0, Math.min(n, b.length - 5))];
                for (int k = 0; k < e.src.length; k++) e.src[k] = u8(b, 5 + k);
                break;
            }
            case AC2_CLOCK_MULT:
                if (!v2) return;
                e.id = u8(b, 3); e.src = new int[]{u8(b, 4)};
                break;
            default:
                return;
        }
        if (e.id > 0) d.ents.put(e.id, e);
    }

    static int[] pins(byte[] b, int at) {
        int n = u8(b, at);
        int[] r = new int[Math.max(0, Math.min(n, b.length - at - 1))];
        for (int k = 0; k < r.length; k++) r[k] = u8(b, at + 1 + k);
        return r;
    }

    static void asDesc(Alt a, byte[] b, int sub) {
        if (sub == AS_GENERAL) {
            a.terminal = u8(b, 3);
            if (a.uac == 2 && b.length >= 16) {
                a.formatType = u8(b, 5);
                a.formats = u32(b, 6);
                a.ch = u8(b, 10);
            } else if (a.uac == 1 && b.length >= 7) {
                int tag = u16(b, 5);
                a.formats = tag == 1 ? FMT2_PCM : (tag == 0x2001 || tag == 0x2002) ? FMT2_RAW : 0;
                if (tag == 3) a.formats = 0;   // IEEE float: not used
            }
        } else if (sub == AS_FORMAT_TYPE && b.length >= 4) {
            int ft = u8(b, 3);
            if (a.uac == 2) {
                if (ft == 1 && b.length >= 6) { a.formatType = 1; a.subslot = u8(b, 4); a.bits = u8(b, 5); }
            } else if (ft == 1 && b.length >= 8) {
                a.formatType = 1;
                a.ch = u8(b, 4); a.subslot = u8(b, 5); a.bits = u8(b, 6);
                int n = u8(b, 7);
                if (n == 0 && b.length >= 14) { a.rmin = u24(b, 8); a.rmax = u24(b, 11); }
                else {
                    int m = Math.max(0, Math.min(n, (b.length - 8) / 3));
                    a.rates = new int[m];
                    for (int k = 0; k < m; k++) a.rates[k] = u24(b, 8 + 3 * k);
                }
            }
        }
    }

    // ------------------------------------------------------------------ clocks (UAC2)

    /** UAC2: clock source ids reachable from the alt's input terminal (selector inputs in order, multipliers followed). */
    public static List<Integer> clockSources(Dev d, Alt a) {
        List<Integer> out = new ArrayList<>();
        Ent it = d.ents.get(a.terminal);
        if (it == null || it.cs < 0) return out;
        walkClock(d, it.cs, out, 0);
        return out;
    }

    static void walkClock(Dev d, int id, List<Integer> out, int depth) {
        if (depth > 8) return;
        Ent e = d.ents.get(id);
        if (e == null) return;
        if (e.sub == AC2_CLOCK_SOURCE) { if (!out.contains(id)) out.add(id); return; }
        for (int s : e.src) walkClock(d, s, out, depth + 1);
    }

    /** UAC2: the entity the rate request goes to = the terminal's direct clock entity if it is a source, else the first source. */
    public static int clockSelector(Dev d, Alt a) {
        Ent it = d.ents.get(a.terminal);
        if (it == null) return -1;
        Ent c = d.ents.get(it.cs);
        return c != null && c.sub == AC2_CLOCK_SELECTOR ? c.id : -1;
    }

    /** UAC2 RANGE reply (wNumSubRanges + n × {dMIN, dMAX, dRES}) -> flat triplets. */
    public static int[] parseRange(byte[] r, int len) {
        if (r == null || len < 2) return new int[0];
        int n = u16(r, 0);
        int m = Math.max(0, Math.min(n, (Math.min(len, r.length) - 2) / 12));
        int[] t = new int[m * 3];
        for (int k = 0; k < m; k++) {
            t[3 * k] = (int) u32(r, 2 + 12 * k);
            t[3 * k + 1] = (int) u32(r, 6 + 12 * k);
            t[3 * k + 2] = (int) u32(r, 10 + 12 * k);
        }
        return t;
    }

    public static boolean inRanges(int[] trip, int rate) {
        if (trip == null) return false;
        for (int k = 0; k + 2 < trip.length; k += 3) {
            long lo = trip[k] & 0xFFFFFFFFL, hi = trip[k + 1] & 0xFFFFFFFFL, res = trip[k + 2] & 0xFFFFFFFFL;
            if (rate < lo || rate > hi) continue;
            if (res == 0 || lo == hi || (rate - lo) % res == 0) return true;
        }
        return false;
    }

    public static boolean uac1Rate(Alt a, int rate) {
        for (int r : a.rates) if (r == rate) return true;
        return a.rmin > 0 && rate >= a.rmin && rate <= a.rmax;
    }

    // ------------------------------------------------------------------ choosing the alt setting

    /** Packet interval in µs. speed: 2 full, 3 high, 5+ super (from USBDEVFS_GET_SPEED); <=0 unknown -> guess from UAC version. */
    public static int intervalUs(int speed, int uac, int bInterval) {
        boolean hs = isHs(speed, uac);
        int b = Math.max(1, Math.min(16, bInterval <= 0 ? 1 : bInterval));
        int units = 1 << (b - 1);
        if (!hs) return 1000 * Math.min(units, 32);   // full-speed iso: 2^(b-1) frames (UAC1 DACs use 1)
        return 125 * Math.min(units, 64);
    }

    public static boolean isHs(int speed, int uac) { return speed >= 3 || (speed <= 0 && uac == 2); }

    /** True if the alt's endpoint can carry rate: ceil(frames per packet) slots fit wMaxPacketSize (feedback asking for more is capped). */
    public static boolean fits(Alt a, int rate, int intervalUs) {
        long frames = ((long) rate * intervalUs + 999999L) / 1000000L;
        return frames * a.frameBytes() <= a.epMax;
    }

    /**
     * Best PCM alt for a stream. srcBits: 16 (16-bit), 24 (float / 24-bit), 32 (32-bit int). uac2Rates: flat RANGE triplets of the
     * alt's clock (UAC2; null = assume supported). Rules: PCM type I, rate supported and fits the endpoint, >= 2 channels (or mono
     * for a mono source), prefer valid bits >= source (smallest such = no wasted bandwidth), else the deepest; stereo preferred.
     * Returns null when nothing matches (the caller falls back to Android audio).
     */
    public static Alt choose(Dev d, int rate, int srcBits, int srcCh, int speed, int[] uac2Rates) {
        Alt best = null; int bestScore = Integer.MIN_VALUE;
        for (Alt a : d.alts) {
            if (!a.pcm() || a.subslot < 2 || a.subslot > 4 || a.bits < 16) continue;
            if (a.ch < 1 || (a.ch < 2 && srcCh > 1)) continue;
            boolean rateOk = a.uac == 2 ? (uac2Rates == null || inRanges(uac2Rates, rate)) : uac1Rate(a, rate);
            if (!rateOk) continue;
            if (!fits(a, rate, intervalUs(speed, a.uac, a.epInterval))) continue;
            int s = 0;
            if (a.bits >= srcBits) s += 1000 - (a.bits - srcBits) * 4 - (a.subslot * 8 - a.bits);
            else s += a.bits * 4;
            if (a.ch == 2) s += 50; else if (a.ch == srcCh) s += 40;
            if (a.sync() == SYNC_ASYNC && a.fbEp >= 0) s += 5;
            if (s > bestScore) { bestScore = s; best = a; }
        }
        return best;
    }

    /** Raw-DSD capable alt (UAC2 bmFormats bit 31 / UAC1 0x2001), for information (native DSD is not fed in 1.22). */
    public static Alt rawDsd(Dev d) {
        for (Alt a : d.alts) if (a.raw() && a.subslot >= 1) return a;
        return null;
    }

    // ------------------------------------------------------------------ Feature Unit (DAC hardware volume)

    /** Feature unit with a host-programmable volume on the path IT(alt terminal) -> output terminal; null = none. */
    public static Ent volumeUnit(Dev d, Alt a) {
        for (Ent ot : d.ents.values()) {
            if (ot.sub != AC_OT || ot.termType == TT_USB_STREAMING) continue;
            List<Ent> path = new ArrayList<>();
            if (path(d, ot.src.length > 0 ? ot.src[0] : -1, a.terminal, path, 0)) {
                for (Ent e : path) if (e.sub == AC_FEATURE && hasVolume(d, e)) return e;
            }
        }
        return null;
    }

    static boolean path(Dev d, int id, int target, List<Ent> acc, int depth) {
        if (depth > 12 || id <= 0) return false;
        Ent e = d.ents.get(id);
        if (e == null) return false;
        if (e.sub == AC_IT) return e.id == target;
        acc.add(e);
        for (int s : e.src) if (path(d, s, target, acc, depth + 1)) return true;
        acc.remove(acc.size() - 1);
        return false;
    }

    /** Channels to address for volume: {0} = master, else {1..n} logical channels that have a volume control. */
    public static int[] volumeChannels(Dev d, Ent fu) {
        if (fu == null) return new int[0];
        if (vol(d, fu.fuMaster)) return new int[]{0};
        List<Integer> l = new ArrayList<>();
        for (int c = 0; c < fu.fuCh.length; c++) if (vol(d, fu.fuCh[c])) l.add(c + 1);
        int[] r = new int[l.size()];
        for (int k = 0; k < r.length; k++) r[k] = l.get(k);
        return r;
    }

    public static boolean hasVolume(Dev d, Ent fu) { return volumeChannels(d, fu).length > 0; }

    public static boolean hasMute(Dev d, Ent fu) {
        if (fu == null) return false;
        return d.uac == 2 ? (fu.fuMaster & 3) == 3 : (fu.fuMaster & 1) != 0;
    }

    static boolean vol(Dev d, int ctl) { return d.uac == 2 ? ((ctl >> 2) & 3) == 3 : (ctl & 2) != 0; }

    /**
     * Android media volume (index / max) -> DAC volume in 1/256 dB, inside [min, max] of the Feature Unit. Top index = DAC maximum;
     * each step lowers linearly in dB over at most 60 dB. Index 0 -> Integer.MIN_VALUE (= mute / minimum).
     */
    public static int volume256(int index, int maxIndex, int min256, int max256) {
        if (maxIndex <= 0 || index >= maxIndex) return max256;
        if (index <= 0) return Integer.MIN_VALUE;
        int span = Math.min(max256 - min256, 60 * 256);
        int v = max256 - (int) ((long) span * (maxIndex - index) / maxIndex);
        return Math.max(min256, Math.min(max256, v));
    }

    /** Software gain (Q16, 65536 = unity = bit-perfect) for DACs without a volume control, same curve over 60 dB. */
    public static int gainQ16(int index, int maxIndex) {
        if (maxIndex <= 0 || index >= maxIndex) return 65536;
        if (index <= 0) return 0;
        double db = -60.0 * (maxIndex - index) / maxIndex;
        return (int) Math.round(65536 * Math.pow(10, db / 20));
    }

    /** media3 encoding -> source bit depth used to pick the alt (float carries up to 24-bit decoded content). */
    public static int srcBits(int enc) {
        switch (enc) {
            case 2: return 16;
            case 4: return 24;
            case 21: return 24;
            case 22: return 32;
            default: return 0;
        }
    }

    /** "96 kHz / 24-bit" */
    public static String label(int rate, Alt a) {
        String k = rate % 1000 == 0 ? (rate / 1000) + " kHz" : String.format(java.util.Locale.ROOT, "%.1f kHz", rate / 1000f);
        return a == null ? k : k + " / " + a.bits + "-bit";
    }
}
