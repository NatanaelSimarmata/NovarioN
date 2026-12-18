#!/usr/bin/env python3
"""211 (Nova 2026-12-15 15:17): text stays readable on any song theme —
thin black edge, white/colour fill inside ("pinggiran warna hitam
dalamnya putih"), e.g. white/bright covers. Player text() draws a black
stroke pass under the fill (Kartu/Piringan/Clasic/landscape title, artist,
lyric line, times, labels); lyrics panel paint gets a black halo; song
menu sheet TextViews (tv) get a black shadow edge. Thin, not coarse."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if old not in s and new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK211', name)

edit('Nv145PlView.java', [
("""        void text(Canvas c, String s, float x, float y, float size, int col, boolean bold, Paint.Align al) {
            tp.setTextSize(size);
            tp.setTypeface(bold ? BOLD : Typeface.DEFAULT);   // r19-perf
            tp.setColor(col);
            tp.setTextAlign(al);
            c.drawText(s, x, y, tp);
            tp.setTextAlign(Paint.Align.LEFT);
        }""",
 """        void text(Canvas c, String s, float x, float y, float size, int col, boolean bold, Paint.Align al) {
            tp.setTextSize(size);
            tp.setTypeface(bold ? BOLD : Typeface.DEFAULT);   // r19-perf
            tp.setTextAlign(al);
            // 211 thin black edge under the fill: readable on white/bright
            // song themes, still clean on dark ones
            tp.setStyle(Paint.Style.STROKE);
            tp.setStrokeWidth(Math.max(1.6f, size * 0.14f));
            tp.setStrokeJoin(Paint.Join.ROUND);
            tp.setColor(0xB3000000);
            c.drawText(s, x, y, tp);
            tp.setStyle(Paint.Style.FILL);
            tp.setColor(col);
            c.drawText(s, x, y, tp);
            tp.setTextAlign(Paint.Align.LEFT);
        }"""),
("""            lp.setTypeface(BOLD);   // r19-perf
            lp.setColor(Color.WHITE);""",
 """            lp.setTypeface(BOLD);   // r19-perf
            lp.setColor(Color.WHITE);
            lp.setShadowLayer(dp(3), 0, 0, 0xCC000000);   // 211 black edge halo"""),
])
edit('Nv119Menu.java', [
("""    static TextView tv(Context c, String s, float sz, int col, boolean bold) {
        TextView v = new TextView(c);
        v.setText(s); v.setTextSize(sz); v.setTextColor(col);""",
 """    static TextView tv(Context c, String s, float sz, int col, boolean bold) {
        TextView v = new TextView(c);
        v.setText(s); v.setTextSize(sz); v.setTextColor(col);
        v.setShadowLayer(dp(c, 2.5f), 0, 0, 0xCC000000);   // 211 black edge, readable on bright song themes"""),
])
print('patch211 done')
