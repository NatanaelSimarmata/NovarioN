package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 264+270: Amura (Steam Audio) engine as a separate per-ABI download —
 * pure spec/logic, no Android (host-tested in qa264/qa270).
 *
 * libphonon.so (official Valve Steam Audio 4.8.1, Apache-2.0) used to ship
 * inside the APK for all four ABIs (28,899,500 B). It now downloads separately,
 * only the device ABI. Two legitimate sources, both SHA-256 pinned:
 *
 *  1. The "amura-1" GitHub release in Nova's repo (same pattern as nvai-pack /
 *     chord-btc-1): the stripped libphonon-<abi>.so that shipped in 1.37
 *     (SIZES/SHAS, computed from lib249/so/<abi>/libphonon.so).
 *  2. Fallback (270, because amura-1 was not published yet and answered 404):
 *     Valve's own official SDK release steamaudio_4.8.1.zip. The zip is
 *     181,171,027 B, so only the device ABI's entry is fetched with HTTP
 *     Range requests (tail + central directory + that one compressed entry,
 *     ~9.0-9.2 MB on the wire), inflated, verified against the pinned
 *     upstream size/CRC/SHA-256 (UP_*), then stripped of its debug/symbol
 *     sections exactly like llvm-strip --strip-all (stripPlan below) and
 *     verified again against STRIP_SIZES/STRIP_SHAS before it is installed.
 *     Nothing is uploaded anywhere and no login is needed: it is the same
 *     official file, from Valve's own release.
 *
 * The licence text ships inside the APK (assets nv249/steam-audio.LICENSE.txt,
 * also on the Lisensi page) and is copied next to the library; it is not
 * downloaded any more.
 *
 * Until the download is present and hash-verified, Amura is honestly
 * unavailable and Audio 3D falls back to Resonance; the user's saved engine
 * choice is never rewritten (see effectiveEngine).
 */
final class Nv264AmuraPure {
    private Nv264AmuraPure() {}

    static final String NAME = "Amura";
    static final String BASE =
            "https://github.com/NatanaelSimarmata/NovarioN/releases/download/amura-1/";
    /** Local file name must stay libphonon.so: that is its SONAME, and the
     *  native engine dlopen()s it by that name after System.load(). */
    static final String LIB_FILE = "libphonon.so";
    static final String LICENSE_FILE = "LICENSE-SteamAudio-Apache-2.0.txt";
    static final String LICENSE_ASSET = "nv249/steam-audio.LICENSE.txt";
    static final long LICENSE_SIZE = 11745L;
    static final String LICENSE_SHA =
            "d6069bc202f2eaf94ff0139832379a1f846a17ccc491d91da416b3321c43c7a3";
    static final String LICENSE_URL = BASE + LICENSE_FILE;

    static final String[] ABIS = {"arm64-v8a", "armeabi-v7a", "x86_64", "x86"};
    // source 1: stripped files of the amura-1 release (the 1.37 files)
    static final long[] SIZES = {7225896L, 6968328L, 7363504L, 7341772L};
    static final String[] SHAS = {
            "4e36347801d32cac210a40f194e93b145e8bd8e0de2c24139bbf1b107c2acb32",   // arm64-v8a
            "c1b7899cd1cd38e1f7d32a1baec67058e56b928ae4b7e7092e8632794b93536e",   // armeabi-v7a
            "f99aa375dfd98eed99e98b61993b897827e119ecd51a5c65891a1c34fede22d0",   // x86_64
            "69527e0ff93b6c5afc29f668599a3568501621eda4c4206edc3b59202ece5b70"};  // x86

    // source 2: Valve's official Steam Audio 4.8.1 SDK zip (Range-fetched entry)
    static final String UP_URL =
            "https://github.com/ValveSoftware/steam-audio/releases/download/v4.8.1/steamaudio_4.8.1.zip";
    static final long UP_ZIP_SIZE = 181171027L;
    static final long UP_TAIL = 65557L;        // EOCD search window fetched first
    static final long UP_CD_SIZE = 20688L;     // central directory of that zip
    static final String[] UP_DIRS = {"android-armv8", "android-armv7", "android-x64", "android-x86"};
    static final long[] UP_COMP = {9103047L, 8983299L, 9142661L, 9026976L};
    static final long[] UP_UNCOMP = {21522384L, 18911740L, 20969752L, 18696980L};
    static final long[] UP_CRC = {1672289695L, 4165309168L, 1151111661L, 2832506958L};
    static final String[] UP_SHAS = {
            "05b953634ad38fb6b1307cadd4d3be78e61c07205e38db958789ca14f4c70487",   // arm64-v8a
            "03751745cec1709055322f06efc9f69d3f6f605ff69aecfd30660b68933e106c",   // armeabi-v7a
            "35a3221019823541eb981f8c6a117b65218ffe5cb5232d56b4835984036d06c2",   // x86_64
            "b48fc4dc2759738df00bf4d378f50b039da623ae7dd3c4ea938e2abca84fe16e"};  // x86
    // source 2 after stripPlan(): same loadable content as source 1, only the
    // section-name table layout differs from llvm-strip's (hence own pins)
    static final long[] STRIP_SIZES = {7225904L, 6968220L, 7363512L, 7341780L};
    static final String[] STRIP_SHAS = {
            "f5f30dac18ee6ea8149be7cf045a26f9e56beaecd3462db1b5bfa6615fb4381e",   // arm64-v8a
            "9139596d48f9778f3cc6f47d3ca3c9ff93b22b33637108acdc7e8c021e54c4de",   // armeabi-v7a
            "3da2c3a295a0cc461e16dbc89f167a8e182d922fbb9ae85bd1ccafc51afcefe8",   // x86_64
            "731259e0412bd2eb8e7b8d9ae1c1cbf44a741f8c2ec4f48c2a84122d788a8049"};  // x86

    static String assetName(int idx) { return "libphonon-" + ABIS[idx] + ".so"; }
    static String libUrl(int idx) { return BASE + assetName(idx); }
    static String upEntry(int idx) { return "steamaudio/lib/" + UP_DIRS[idx] + "/libphonon.so"; }

    /** The pinned SHA-256 for an installed libphonon.so of this size (either
     *  source's variant), or null when the size matches neither pin. */
    static String shaForSize(int idx, long size) {
        if (idx < 0) return null;
        if (size == SIZES[idx]) return SHAS[idx];
        if (size == STRIP_SIZES[idx]) return STRIP_SHAS[idx];
        return null;
    }

    /** Index of the first device ABI we have a libphonon for, or -1. The
     *  order is the device's own preference (Build.SUPPORTED_ABIS), so a
     *  64-bit phone gets the 64-bit library its process actually runs. */
    static int pickAbi(String[] supported) {
        if (supported == null) return -1;
        for (String a : supported)
            for (int i = 0; i < ABIS.length; i++)
                if (ABIS[i].equals(a)) return i;
        return -1;
    }

    /** Bytes one download pass puts on the wire via the Valve fallback
     *  (tail + central directory + local header + compressed entry). The
     *  amura-1 source is smaller; the UI therefore shows this as "±". */
    static long upstreamBytes(int idx) {
        if (idx < 0) return 0;
        return UP_TAIL + UP_CD_SIZE + 30 + UP_COMP[idx];   // local header fetched = 30 B
    }

    /** Approximate bytes still to download for this ABI (licence comes from
     *  the APK assets, so it costs no traffic). */
    static long needBytes(int idx, boolean libVerified, boolean licenseOk) {
        if (idx < 0 || libVerified) return 0;
        return upstreamBytes(idx);
    }

    // Engine ids mirror Nv152A3dPure (0 Resonance, 1 OpenAL, 2 Steam/Amura).
    /** The engine that really renders: Amura only when its library is ready,
     *  otherwise Resonance — the saved choice itself is left untouched. */
    static int effectiveEngine(int chosen, boolean amuraReady) {
        return chosen == 2 && !amuraReady ? 0 : chosen;
    }

    /** One-time download permission prompt: only when Audio 3D is on, Amura
     *  is the chosen engine, the library is missing, no download is running
     *  and the user has not been asked before. Never download silently. */
    static boolean shouldAsk(boolean asked, boolean on, int chosen,
                             boolean amuraReady, boolean downloading) {
        return !asked && on && chosen == 2 && !amuraReady && !downloading;
    }

    // ------------------------------------------------------------ error kinds
    // 270: the old failure toast said "check the connection" even when the
    // server had answered 404 (release not published). Errors are now
    // classified so the message can say what really happened.
    static final int ERR_NONE = 0, ERR_NOT_PUBLISHED = 1, ERR_HTTP = 2,
            ERR_NETWORK = 3, ERR_VERIFY = 4, ERR_STORAGE = 5;

    static int classifyHttp(int code) {
        if (code == 404) return ERR_NOT_PUBLISHED;
        if (code >= 400) return ERR_HTTP;
        return ERR_NONE;
    }

    /** Transient failures worth an automatic retry (same source). A 404 is
     *  not transient: it switches to the other source instead. */
    static boolean retryable(int err, int httpCode) {
        return err == ERR_NETWORK || (err == ERR_HTTP && httpCode >= 500);
    }

    // ------------------------------------------------------------ zip (Range)
    static int u16(byte[] b, int o) { return (b[o] & 0xff) | ((b[o + 1] & 0xff) << 8); }
    static long u32(byte[] b, int o) {
        return (b[o] & 0xffL) | ((b[o + 1] & 0xffL) << 8)
                | ((b[o + 2] & 0xffL) << 16) | ((b[o + 3] & 0xffL) << 24);
    }

    /** Parse the End Of Central Directory from the zip tail.
     *  Returns {cdOffset, cdSize, entryCount} or null when not a plain zip. */
    static long[] parseEocd(byte[] tail, long zipSize) {
        if (tail == null || tail.length < 22) return null;
        for (int i = tail.length - 22; i >= 0; i--) {
            if (tail[i] == 'P' && tail[i + 1] == 'K' && tail[i + 2] == 5 && tail[i + 3] == 6) {
                int comment = u16(tail, i + 20);
                if (i + 22 + comment != tail.length) continue;
                long count = u16(tail, i + 10), cdSize = u32(tail, i + 12), cdOff = u32(tail, i + 16);
                if (count == 0xffff || cdSize == 0xffffffffL || cdOff == 0xffffffffL) return null;   // zip64: not this file
                if (cdOff < 0 || cdSize <= 0 || cdOff + cdSize > zipSize) return null;
                return new long[]{cdOff, cdSize, count};
            }
        }
        return null;
    }

    static final class ZipEntry {
        int method; long crc, comp, uncomp, localOff;
    }

    /** Find one entry in the central directory bytes, or null. */
    static ZipEntry findEntry(byte[] cd, String name) {
        if (cd == null) return null;
        int pos = 0;
        while (pos + 46 <= cd.length) {
            if (cd[pos] != 'P' || cd[pos + 1] != 'K' || cd[pos + 2] != 1 || cd[pos + 3] != 2) return null;
            int nl = u16(cd, pos + 28), xl = u16(cd, pos + 30), cl = u16(cd, pos + 32);
            if (pos + 46 + nl + xl + cl > cd.length) return null;
            String n;
            try { n = new String(cd, pos + 46, nl, "UTF-8"); }
            catch (Exception e) { return null; }
            if (name.equals(n)) {
                ZipEntry e = new ZipEntry();
                e.method = u16(cd, pos + 10);
                e.crc = u32(cd, pos + 16);
                e.comp = u32(cd, pos + 20);
                e.uncomp = u32(cd, pos + 24);
                e.localOff = u32(cd, pos + 42);
                return e;
            }
            pos += 46 + nl + xl + cl;
        }
        return null;
    }

    /** Bytes from a local file header start to its compressed data, or -1. */
    static int localDataSkip(byte[] lh) {
        if (lh == null || lh.length < 30) return -1;
        if (lh[0] != 'P' || lh[1] != 'K' || lh[2] != 3 || lh[3] != 4) return -1;
        return 30 + u16(lh, 26) + u16(lh, 28);
    }

    // ------------------------------------------------------------ ELF strip
    // llvm-strip --strip-all equivalent for these libraries: keep the NULL
    // section and every SHF_ALLOC section (the loadable content, byte for
    // byte), drop .comment/.debug_*/.symtab/.strtab, regenerate .shstrtab
    // and the section headers after the loadable prefix. The output is
    // SHA-256 pinned (STRIP_SHAS); anything unexpected aborts the install.
    static boolean elf64(byte[] eh) { return eh != null && eh.length >= 64 && eh[4] == 2; }
    static long elfShOff(byte[] eh) {
        if (eh == null || eh.length < 64 || eh[0] != 0x7f || eh[1] != 'E' || eh[2] != 'L' || eh[3] != 'F')
            return -1;
        if (eh[5] != 1) return -1;   // little-endian only (all four ABIs)
        return elf64(eh) ? u32(eh, 0x28) | (u32(eh, 0x2c) << 32) : u32(eh, 0x20);
    }
    static int elfShEntSize(byte[] eh) { return elf64(eh) ? u16(eh, 0x3a) : u16(eh, 0x2e); }
    static int elfShNum(byte[] eh) { return elf64(eh) ? u16(eh, 0x3c) : u16(eh, 0x30); }
    static int elfShStrNdx(byte[] eh) { return elf64(eh) ? u16(eh, 0x3e) : u16(eh, 0x32); }

    /** {offset,size} of the section-name string table, from the section
     *  header block, or null. */
    static long[] shstrRange(byte[] eh, byte[] sh) {
        int ndx = elfShStrNdx(eh), ent = elfShEntSize(eh);
        if (ndx <= 0 || ent <= 0 || sh == null || (long) (ndx + 1) * ent > sh.length) return null;
        int o = ndx * ent;
        long off = elf64(eh) ? u32(sh, o + 24) | (u32(sh, o + 28) << 32) : u32(sh, o + 16);
        long size = elf64(eh) ? u32(sh, o + 32) | (u32(sh, o + 36) << 32) : u32(sh, o + 20);
        return new long[]{off, size};
    }

    static final class StripPlan {
        long prefixEnd;      // loadable bytes kept verbatim from the start
        byte[] tail;         // new .shstrtab + padding + section headers
        long shoff; int shnum, shstrndx;
    }

    private static long rd(byte[] b, int o, boolean is64) {
        return is64 ? u32(b, o) | (u32(b, o + 4) << 32) : u32(b, o);
    }
    private static void wr(byte[] b, int o, long v, boolean is64) {
        b[o] = (byte) v; b[o + 1] = (byte) (v >> 8); b[o + 2] = (byte) (v >> 16); b[o + 3] = (byte) (v >> 24);
        if (is64) {
            b[o + 4] = (byte) (v >> 32); b[o + 5] = (byte) (v >> 40);
            b[o + 6] = (byte) (v >> 48); b[o + 7] = (byte) (v >> 56);
        }
    }
    private static void wr16(byte[] b, int o, int v) { b[o] = (byte) v; b[o + 1] = (byte) (v >> 8); }

    /** Plan the strip from the ELF header, section header block and the
     *  section-name table. Null when the layout is anything unexpected. */
    static StripPlan stripPlan(byte[] eh, byte[] sh, byte[] shstr) {
        try {
            long shoff0 = elfShOff(eh);
            int ent = elfShEntSize(eh), num = elfShNum(eh), strNdx = elfShStrNdx(eh);
            boolean is64 = elf64(eh);
            if (shoff0 <= 0 || ent != (is64 ? 64 : 40) || num <= 0 || strNdx <= 0 || strNdx >= num)
                return null;
            if (sh == null || sh.length < num * ent || shstr == null) return null;
            // section fields: name,type,flags,addr,offset,size,link,info,align,entsize
            long[][] sec = new long[num][10];
            String[] names = new String[num];
            for (int i = 0; i < num; i++) {
                int o = i * ent;
                sec[i][0] = u32(sh, o); sec[i][1] = u32(sh, o + 4);
                if (is64) {
                    sec[i][2] = rd(sh, o + 8, true); sec[i][3] = rd(sh, o + 16, true);
                    sec[i][4] = rd(sh, o + 24, true); sec[i][5] = rd(sh, o + 32, true);
                    sec[i][6] = u32(sh, o + 40); sec[i][7] = u32(sh, o + 44);
                    sec[i][8] = rd(sh, o + 48, true); sec[i][9] = rd(sh, o + 56, true);
                } else {
                    for (int k = 0; k < 8; k++) sec[i][2 + k] = u32(sh, o + 8 + 4 * k);
                }
                int no = (int) sec[i][0];
                if (no < 0 || no >= shstr.length) return null;
                int e = no;
                while (e < shstr.length && shstr[e] != 0) e++;
                names[i] = new String(shstr, no, e - no, "UTF-8");
            }
            List<Integer> kept = new ArrayList<Integer>();
            int[] remap = new int[num];
            for (int i = 0; i < num; i++) remap[i] = -1;
            long prefixEnd = 0;
            for (int i = 0; i < num; i++) {
                if (i != 0 && (sec[i][2] & 0x2) == 0) continue;   // only SHF_ALLOC (+ NULL)
                remap[i] = kept.size();
                kept.add(i);
                if (sec[i][1] != 8)   // not NOBITS: occupies file bytes
                    prefixEnd = Math.max(prefixEnd, sec[i][4] + sec[i][5]);
            }
            if (kept.size() < 2 || prefixEnd <= 0 || prefixEnd > shoff0) return null;
            // new section-name table, in kept order
            List<String> strNames = new ArrayList<String>();
            List<Integer> strOffs = new ArrayList<Integer>();
            java.io.ByteArrayOutputStream ns = new java.io.ByteArrayOutputStream();
            ns.write(0);
            for (int k = 1; k < kept.size(); k++) {
                String n = names[kept.get(k)];
                if (!strNames.contains(n)) {
                    strNames.add(n); strOffs.add(ns.size());
                    ns.write(n.getBytes("UTF-8")); ns.write(0);
                }
            }
            if (!strNames.contains(".shstrtab")) {
                strNames.add(".shstrtab"); strOffs.add(ns.size());
                ns.write(".shstrtab".getBytes("UTF-8")); ns.write(0);
            }
            byte[] newStr = ns.toByteArray();
            int align = is64 ? 8 : 4;
            long shstrOff = prefixEnd;
            long newShoff = shstrOff + newStr.length;
            int pad = (int) ((align - (newShoff % align)) % align);
            newShoff += pad;
            int shnum = kept.size() + 1;
            byte[] tail = new byte[newStr.length + pad + shnum * ent];
            System.arraycopy(newStr, 0, tail, 0, newStr.length);
            int tp = newStr.length + pad;
            for (int k = 0; k < kept.size(); k++) {
                int i = kept.get(k), o = tp + k * ent;
                long[] s = sec[i];
                wr(tail, o, k == 0 ? 0 : strOffs.get(strNames.indexOf(names[i])), false);
                wr(tail, o + 4, s[1], false);
                if (is64) {
                    wr(tail, o + 8, s[2], true); wr(tail, o + 16, s[3], true);
                    wr(tail, o + 24, s[4], true); wr(tail, o + 32, s[5], true);
                    wr(tail, o + 40, s[6] < num && remap[(int) s[6]] >= 0 ? remap[(int) s[6]] : s[6], false);
                    long info = s[7];
                    if ((s[1] == 4 || s[1] == 9) && info < num && remap[(int) info] >= 0) info = remap[(int) info];
                    wr(tail, o + 44, info, false);
                    wr(tail, o + 48, s[8], true); wr(tail, o + 56, s[9], true);
                } else {
                    for (int f = 0; f < 8; f++) {
                        long v = s[2 + f];
                        if (f == 4 && v < num && remap[(int) v] >= 0) v = remap[(int) v];          // link
                        if (f == 5 && (s[1] == 4 || s[1] == 9) && v < num && remap[(int) v] >= 0) v = remap[(int) v];   // info (reloc target)
                        wr(tail, o + 8 + 4 * f, v, false);
                    }
                }
            }
            int o = tp + kept.size() * ent;   // .shstrtab header
            wr(tail, o, strOffs.get(strNames.indexOf(".shstrtab")), false);
            wr(tail, o + 4, 3, false);         // SHT_STRTAB
            if (is64) {
                wr(tail, o + 24, shstrOff, true); wr(tail, o + 32, newStr.length, true);
                wr(tail, o + 48, 1, true);
            } else {
                wr(tail, o + 16, shstrOff, false); wr(tail, o + 20, newStr.length, false);
                wr(tail, o + 32, 1, false);
            }
            StripPlan p = new StripPlan();
            p.prefixEnd = prefixEnd; p.tail = tail;
            p.shoff = newShoff; p.shnum = shnum; p.shstrndx = kept.size();
            return p;
        } catch (Exception e) {
            return null;
        }
    }

    /** ELF header copy with e_shoff/e_shnum/e_shstrndx pointing at the plan. */
    static byte[] patchedHeader(byte[] eh, StripPlan p) {
        byte[] h = new byte[eh.length];
        System.arraycopy(eh, 0, h, 0, eh.length);
        if (elf64(eh)) {
            wr(h, 0x28, p.shoff, true); wr16(h, 0x3c, p.shnum); wr16(h, 0x3e, p.shstrndx);
        } else {
            wr(h, 0x20, p.shoff, false); wr16(h, 0x30, p.shnum); wr16(h, 0x32, p.shstrndx);
        }
        return h;
    }

    /** Whole-file strip (host tests; the app streams the same plan). */
    static byte[] stripElf(byte[] raw) {
        if (raw == null || raw.length < 64) return null;
        byte[] eh = new byte[64];
        System.arraycopy(raw, 0, eh, 0, 64);
        long shoff = elfShOff(eh);
        int ent = elfShEntSize(eh), num = elfShNum(eh);
        if (shoff <= 0 || ent <= 0 || num <= 0 || shoff + (long) num * ent > raw.length) return null;
        byte[] sh = new byte[num * ent];
        System.arraycopy(raw, (int) shoff, sh, 0, sh.length);
        long[] r = shstrRange(eh, sh);
        if (r == null || r[0] < 0 || r[1] <= 0 || r[0] + r[1] > raw.length) return null;
        byte[] shstr = new byte[(int) r[1]];
        System.arraycopy(raw, (int) r[0], shstr, 0, shstr.length);
        StripPlan p = stripPlan(eh, sh, shstr);
        if (p == null || p.prefixEnd > raw.length) return null;
        byte[] out = new byte[(int) p.prefixEnd + p.tail.length];
        System.arraycopy(raw, 0, out, 0, (int) p.prefixEnd);
        System.arraycopy(p.tail, 0, out, (int) p.prefixEnd, p.tail.length);
        byte[] h = patchedHeader(eh, p);
        System.arraycopy(h, 0, out, 0, 64);
        return out;
    }
}
