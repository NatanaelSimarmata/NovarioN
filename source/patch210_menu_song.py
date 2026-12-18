#!/usr/bin/env python3
"""210 (Nova 2026-12-15 15:15, foto sheet menu lagu): song menu sheet was
purple app-theme; make it follow the PLAYING SONG's cover palette (not app
theme): dark cover-colour gradient background, selected tab / accents /
sliders / toggles glowing cover colour, text readable. Blinding Lights
dark orange/gold, STAY dark teal. Palette taken from the player view's
gamA/gamB/gamTint at open() time, so Kartu/Piringan/Clasic and song
changes all follow. Menu contents/order unchanged."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if old not in s and new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK210', name)

edit('Nv119Menu.java', [
("""    // palette: dark violet / indigo, opaque; text contrast >= 7:1 on every surface used
    static final int BG_TOP = 0xFF221846, BG_BOT = 0xFF130D2C, CARD = 0xFF2C2258, CARD_LINE = 0x33FFFFFF,
            TXT = 0xFFF5F2FF, SUB = 0xFFC9C0EC, ACC = 0xFF8B5CF6, ACC_ON = 0xFFFFFFFF, PILL = 0xFF34296A;""",
 """    // 210 palette follows the PLAYING SONG's cover (Nova: bukan tema
    // aplikasi, jangan ungu). Defaults only until first open() reads the
    // player palette; applySongPalette() re-derives every surface.
    static int BG_TOP = 0xFF221846, BG_BOT = 0xFF130D2C, CARD = 0xFF2C2258,
            SUB = 0xFFC9C0EC, ACC = 0xFF8B5CF6, PILL = 0xFF34296A,
            SHEET2 = 0xFF1A1238, OFF = 0xFF5A5185, SEEK_BG = 0xFF6A60A0,
            STYLE_ON = 0xFF4A35A0, ACC_HI = 0xFFC4A8FF;
    static final int CARD_LINE = 0x33FFFFFF, TXT = 0xFFFFFFFF, ACC_ON = 0xFFFFFFFF;

    static int mixBlack(int c, float keep) {
        return Color.rgb((int) (Color.red(c) * keep), (int) (Color.green(c) * keep),
                (int) (Color.blue(c) * keep));
    }
    /** 210: derive the whole sheet palette from the current song cover. */
    static void applySongPalette() {
        try {
            Nv145PlView v = Nv145Pl.view();
            if (v == null) return;
            int a = v.gamA, b = v.gamB, tint = v.gamTint;
            BG_TOP = mixBlack(a, 0.34f);
            BG_BOT = mixBlack(a, 0.16f);
            CARD = mixBlack(a, 0.42f);
            PILL = mixBlack(a, 0.50f);
            SHEET2 = mixBlack(a, 0.26f);
            STYLE_ON = mixBlack(a, 0.62f);
            OFF = mixBlack(tint, 0.45f);
            SEEK_BG = mixBlack(tint, 0.55f);
            SUB = tint;
            ACC = a;
            ACC_HI = b;
        } catch (Throwable t) { Log.w(TAG, "song palette", t); }
    }"""),
("""    static final int ACC_HI = 0xFFC4A8FF;
""", ""),
("""        sheet2.setBackground(box(0xFF1A1238, dp(a, 24), CARD_LINE, a));""",
 """        sheet2.setBackground(box(SHEET2, dp(a, 24), CARD_LINE, a));   // 210"""),
("""            sw.setTrackTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{ACC, 0xFF5A5185}));""",
 """            sw.setTrackTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{ACC, OFF}));   // 210"""),
("""            sb.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF6A60A0));""",
 """            sb.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(SEEK_BG));   // 210"""),
("""            GradientDrawable g = box(on ? 0xFF4A35A0 : CARD, dp(a, 18), on ? ACC_HI : CARD_LINE, a);""",
 """            GradientDrawable g = box(on ? STYLE_ON : CARD, dp(a, 18), on ? ACC_HI : CARD_LINE, a);   // 210"""),
("""        final Ico play = new Ico(a, "pause", 0xFF1B1238);""",
 """        final Ico play = new Ico(a, "pause", BG_BOT);   // 210"""),
("""            sw.setThumbTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{0xFFFFFFFF, 0xFFD8D2F0}));""",
 """            sw.setThumbTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{0xFFFFFFFF, SUB}));   // 210"""),
])

# call applySongPalette at open() start (and any other BG entry)
p = os.path.join(NV, 'Nv119Menu.java'); s = open(p).read()
i = s.index('public static boolean open(')
j = s.index('{', i) + 1
if 'applySongPalette();   // 210' not in s[j:j+200]:
    s = s[:j] + '\n        applySongPalette();   // 210 song colours, not app theme' + s[j:]
open(p, 'w').write(s); print('OK210 open() palette')
print('patch210 done')
