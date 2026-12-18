package com.novarion.app.nv;

/**
 * NovarioN 1.23 r5 worker "acc" — pure logic (no android.*), unit-tested in qa156/acc.
 *
 * Item 1: the first-run screens (welcome "Make room for your sound.", the 'Masuk untuk melanjutkan' gate) follow the
 *   CURRENT theme mode instead of the fixed Krem palette. Mode ids mirror Nv105Theme (M_WHITE 0 .. M_HEX 6).
 * Item 3: decisions that keep the Google identity on every device: gate self-heal and backoff reset.
 */
public final class Nv156AccPure {
    private Nv156AccPure() {}

    // Nv105Theme mode ids (kept identical; Nv105Theme itself needs android.*)
    static final int M_WHITE = 0, M_BLACK = 1, M_CREAM = 2, M_FROST = 3, M_TEAL = 4, M_GALLERY = 5, M_HEX = 6;

    // palette slots
    static final int BG = 0, INK = 1, HL = 2, BAR = 3, SUB = 4, TEXT = 5, PILL0 = 6, PILL1 = 7, PILL2 = 8, ICON = 9, DIV = 10,
            NOTE = 11, GUEST = 12, SW1 = 13, SW2 = 14, LOGO_INK = 15, LOGO_ACC = 16, DARK = 17, N = 18;

    /** Krem = the original TUGAS 4 welcome (byte-identical colours). */
    static final int[] CREAM = {0xFFF7EBDF, 0xFF15110F, 0xFF7A0E1E, 0xFF9B1B2A, 0xFF4A433C, 0xFF2A2420, 0xFFF1E2D4, 0xFFF3E5D8, 0x00F5E8DC,
            0xFF5F0415, 0xFF7A1020, 0xFF5A5048, 0xFF7A0E1E, 0x26A0786A, 0x1E9A6E60, 0xFF15110F, 0xFF7A0E1E, 0};
    /** Blue Frost #B6D3EB (r4 default): deep navy ink, steel-blue accents taken from its wave (#1F2A48). */
    static final int[] FROST = {0xFFB6D3EB, 0xFF0F1B2E, 0xFF23497F, 0xFF2E5A8E, 0xFF2A3A50, 0xFF182434, 0xFFCCE0F1, 0xFFD2E4F3, 0x00D6E7F4,
            0xFF1F3F6E, 0xFF2E5A8E, 0xFF33465C, 0xFF1F3F6E, 0x262E4E7E, 0x1E2E4E7E, 0xFF0F1B2E, 0xFF2A4F86, 0};
    /** Putih: white page, its art keeps the NovarioN red wave -> Krem text colours on white. */
    static final int[] WHITE = {0xFFFFFFFF, 0xFF15110F, 0xFF7A0E1E, 0xFF9B1B2A, 0xFF4A433C, 0xFF2A2420, 0xFFF4F1EF, 0xFFF6F3F1, 0x00F8F6F4,
            0xFF5F0415, 0xFF7A1020, 0xFF5A5048, 0xFF7A0E1E, 0x26A0786A, 0x1E9A6E60, 0xFF15110F, 0xFF7A0E1E, 0};
    /** Hitam: black page, light text, rose accents from its wave (#9B4850). */
    static final int[] BLACK = {0xFF000000, 0xFFF3EEEE, 0xFFE58A95, 0xFFC0606C, 0xFFBFB5B5, 0xFFE9E3E3, 0xFF1E1B1C, 0xFF222020, 0x00242222,
            0xFFE58A95, 0xFFC0606C, 0xFFA99F9F, 0xFFE58A95, 0x30F0B8C0, 0x24F0B8C0, 0xFFF3EEEE, 0xFFE58A95, 1};
    /** Biru tua kehijauan #014D4E: light text, mint accents from its wave (#2E8E80). */
    static final int[] TEAL = {0xFF014D4E, 0xFFECF7F5, 0xFF8BE6D6, 0xFF4FBFAE, 0xFFBCD9D4, 0xFFE2F1EF, 0xFF0A5D5E, 0xFF0D6263, 0x00106667,
            0xFF8BE6D6, 0xFF4FBFAE, 0xFFA5CBC5, 0xFF8BE6D6, 0x30BFEDE4, 0x24BFEDE4, 0xFFECF7F5, 0xFF8BE6D6, 1};

    /** Which Nv110Bg art the screen uses: M_CREAM = the original welcome art (wl_top / wl_wave). */
    static int artMode(int mode, boolean hexDark) {
        switch (mode) {
            case M_WHITE: case M_BLACK: case M_CREAM: case M_FROST: case M_TEAL: return mode;
            case M_GALLERY: return M_BLACK;                       // photo / video / live themes: dark art (same as Nv120 fallback)
            case M_HEX: return hexDark ? M_BLACK : M_WHITE;              // same dark rule as Nv105Theme.isDarkMode(M_HEX)
            default: return M_FROST;                              // unknown -> r4 default
        }
    }

    static boolean legacy(int mode) { return mode == M_CREAM; }

    /** Full palette for a theme mode (hex = Nv105Theme.hex(), hexDark = Nv105Theme.isDarkMode(M_HEX)). Text colours are contrast-checked. */
    static int[] palette(int mode, int hex, boolean hexDark) {
        int art = artMode(mode, hexDark);
        int[] base;
        switch (art) {
            case M_WHITE: base = WHITE; break;
            case M_BLACK: base = BLACK; break;
            case M_CREAM: base = CREAM; break;
            case M_TEAL: base = TEAL; break;
            default: base = FROST;
        }
        int[] p = base.clone();
        if (mode == M_CREAM) return p;                            // byte-identical original look
        if (mode == M_GALLERY) p[BG] = 0xFF101018;                // Nv105Theme MODE_BG[M_GALLERY]
        if (mode == M_HEX) p[BG] = hex | 0xFF000000;
        int bg = p[BG];
        p[INK] = ensure(p[INK], bg, 7.0);
        p[TEXT] = ensure(p[TEXT], bg, 4.5);
        if (mode == M_HEX) {   // pills step AWAY from the (final) text colour, so the text stays readable on them
            int ext = rl(p[TEXT]) > rl(bg) ? 0xFF000000 : 0xFFFFFFFF;
            p[PILL0] = mix(bg, ext, 0.07f); p[PILL1] = mix(bg, ext, 0.05f); p[PILL2] = mix(bg, ext, 0.04f) & 0x00FFFFFF;
        }
        p[SUB] = ensure(p[SUB], bg, 4.5);
        p[NOTE] = ensure(p[NOTE], bg, 4.5);
        p[GUEST] = ensure(p[GUEST], bg, 4.5);
        p[HL] = ensure(p[HL], bg, 3.0);                          // large serif headline word
        p[ICON] = ensure(p[ICON], bg, 3.0);
        p[BAR] = ensure(p[BAR], bg, 3.0);
        p[DIV] = ensure(p[DIV], bg, 3.0);
        p[LOGO_INK] = ensure(p[LOGO_INK], bg, 4.5);
        p[LOGO_ACC] = ensure(p[LOGO_ACC], bg, 3.0);
        p[DARK] = rl(p[INK]) > rl(bg) ? 1 : 0;   // 1 = light text on a dark page (light status-bar icons, dark Google pill)
        return p;
    }

    /** Colour of the area behind the navigation bar: the wave's bottom pixel drawn with alpha a over bg. */
    static int over(int fg, int bg, int a) {
        float f = ((fg >>> 24) / 255f) * (a / 255f);
        return mix(bg | 0xFF000000, fg | 0xFF000000, f);
    }

    // ------------------------------------------------------------------ colour helpers (same maths as Nv120)
    static int mix(int a, int b, float f) {
        f = Math.max(0f, Math.min(1f, f));
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255, aa = (a >>> 24);
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255, ba = (b >>> 24);
        return (Math.round(aa + (ba - aa) * f) << 24) | (Math.round(ar + (br - ar) * f) << 16)
                | (Math.round(ag + (bg - ag) * f) << 8) | Math.round(ab + (bb - ab) * f);
    }

    static double ch(int v) { double c = v / 255.0; return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4); }

    /** WCAG relative luminance. */
    static double rl(int c) { return 0.2126 * ch((c >> 16) & 255) + 0.7152 * ch((c >> 8) & 255) + 0.0722 * ch(c & 255); }

    static double contrast(int a, int b) {
        double x = rl(a | 0xFF000000), y = rl(b | 0xFF000000);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    /** c moved toward black or white (whichever contrasts more with bg) until the ratio is reached. */
    static int ensure(int c, int bg, double min) {
        c |= 0xFF000000;
        if (contrast(c, bg) >= min) return c;
        int ext = contrast(0xFFFFFFFF, bg) >= contrast(0xFF000000, bg) ? 0xFFFFFFFF : 0xFF000000;
        for (float f = 0.05f; f <= 1.0001f; f += 0.05f) { int m = mix(c, ext, f) | 0xFF000000; if (contrast(m, bg) >= min) return m; }
        return ext;
    }

    // ------------------------------------------------------------------ item 3
    static boolean has(String s) { return s != null && s.length() > 0; }
    static boolean eq(String a, String b) { return has(a) && a.equals(b); }

    /**
     * Gate self-heal: nv113_gmail is missing (gate would show) although the Firebase session on this phone is
     * provably the Google one -> put nv113_gmail back instead of showing 'Masuk untuk melanjutkan'.
     * Never for a guest, never without a uid, never on a guess (needs the token of THIS uid with a Google identity /
     * e-mail, or the uid saved at Google link / in the Google session backup).
     */
    static boolean heal(String gmail, boolean guest, String uid, String sub, boolean tokGoogle, String tokEmail, String guid, String backupUid) {
        if (has(gmail) || guest || !has(uid)) return false;
        if (eq(sub, uid) && (tokGoogle || has(tokEmail))) return true;
        return eq(guid, uid) || eq(backupUid, uid);
    }

    /** Value written back to nv113_gmail by heal (same rule as Nv143Ac.onGoogle). */
    static String healMail(String tokEmail) { return has(tokEmail) ? tokEmail : "Google"; }

    /**
     * Transient-failure backoff (Nv154Acct.nextTry) is cleared when the network comes back or the user starts a
     * Google sign-in, so a phone that was offline / in airplane mode refreshes at once instead of waiting up to 60 s.
     * Never clears a "lost" (dead token) wait: that one is 10 min on purpose (no hammering securetoken).
     */
    static boolean resetBackoff(int fails, boolean reauth) { return fails > 0 && !reauth; }
}
