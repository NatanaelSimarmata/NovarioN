#!/usr/bin/env python3
"""219 (Nova 17:18): menu Jumlah kaca Tinggi|Normal|Rendah.
Normal = persis jumlah kaca saat ini, tidak diubah sedikit pun (default).
Tinggi = permukaan kaca lebih banyak/jelas, Rendah = tanpa kaca (solid).
Pola mode: Efisien Rendah terkunci rata kanan, Netral Normal, Turbo
Tinggi, Netral/Turbo tidak terkunci. Rincian pasti menyusul dari Nova."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK219', name)

edit('Nv174Ui.java', [
('    static final String K_FXV = "nv213_fxvinyl";     // 213 Efek piringan',
 '''    static final String K_FXV = "nv213_fxvinyl";     // 213 Efek piringan
    static final String K_GLASSAMT = "nv219_glass_amt";   // 219 Jumlah kaca'''),
('        Nv105T.p("ui213_nonaktif", "Off", "Nonaktif", "Désactivé", "Ki", "オフ", "關閉");',
 '''        Nv105T.p("ui213_nonaktif", "Off", "Nonaktif", "Désactivé", "Ki", "オフ", "關閉");
        Nv105T.p("ui219_glass_amt", "Glass amount", "Jumlah kaca", "Quantité de verre", "Üvegmennyiség", "ガラスの量", "玻璃量");
        Nv105T.p("ui219_glass_amt_d", "High: more glass surfaces. Normal: exactly as now. Low: no glass at all, solid surfaces", "Tinggi: permukaan kaca lebih banyak. Normal: persis seperti sekarang. Rendah: tidak ada kaca sama sekali, permukaan solid", "Élevée : plus de verre. Normal : comme maintenant. Faible : aucun verre", "Magas: több üveg. Normál: mint most. Alacsony: nincs üveg", "高：ガラス面が多い。通常：今のまま。低：ガラスなし", "高：玻璃面更多。一般：與現在相同。低：完全沒有玻璃");
        Nv105T.p("ui219_tinggi", "High", "Tinggi", "Élevée", "Magas", "高", "高");
        Nv105T.p("ui219_rendah", "Low", "Rendah", "Faible", "Alacsony", "低", "低");'''),
('    static volatile int cGlow=0,cFx3d=0,cFxV=0;   // 213',
 '    static volatile int cGlow=0,cFx3d=0,cFxV=0,cGlassAmt=1;   // 213/219 Normal default'),
('        cGlow=getInt(K_GLOW,0); cFx3d=getInt(K_FX3D,0); cFxV=getInt(K_FXV,0);   // 213 default Penuh/3D',
 '''        cGlow=getInt(K_GLOW,0); cFx3d=getInt(K_FX3D,0); cFxV=getInt(K_FXV,0);   // 213 default Penuh/3D
        cGlassAmt=getInt(K_GLASSAMT,1);   // 219 Normal = saat ini'''),
('    public static int fxVinylMode() { if(!fresh()) fill(); return cFxV; }',
 '''    public static int fxVinylMode() { if(!fresh()) fill(); return cFxV; }
    /** 219 Jumlah kaca: 0 Tinggi, 1 Normal (persis sekarang), 2 Rendah tanpa kaca. */
    public static int glassAmtMode() { if(!fresh()) fill(); return cGlassAmt; }'''),
('                 .putInt(K_GLOW, 2).putInt(K_FX3D, 2).putInt(K_FXV, 2);   // 213',
 '                 .putInt(K_GLOW, 2).putInt(K_FX3D, 2).putInt(K_FXV, 2)\n                 .putInt(K_GLASSAMT, 2);   // 219 Efisien Rendah terkunci'),
('                 .putInt(K_GLOW, 0).putInt(K_FX3D, 0).putInt(K_FXV, 0);   // 213',
 '                 .putInt(K_GLOW, 0).putInt(K_FX3D, 0).putInt(K_FXV, 0)\n                 .putInt(K_GLASSAMT, 0);   // 219 Turbo Tinggi'),
('                 .putInt(K_GLOW, 1).putInt(K_FX3D, 1).putInt(K_FXV, 1);   // 213',
 '                 .putInt(K_GLOW, 1).putInt(K_FX3D, 1).putInt(K_FXV, 1)\n                 .putInt(K_GLASSAMT, 1);   // 219 Netral Normal'),
('''        col.addView(choiceCard(a, th, t("ui213_glow"), t("ui213_glow_d"),   // 213''',
 '''        col.addView(choiceCard(a, th, t("ui219_glass_amt"), t("ui219_glass_amt_d"),   // 219
                new String[]{t("ui219_tinggi"), t("ui213_normal"), t("ui219_rendah")}, glassAmtMode(),
                new Setter() { public void set(int v) { putInt(K_GLASSAMT, v); } }));
        col.addView(choiceCard(a, th, t("ui213_glow"), t("ui213_glow_d"),   // 213'''),
])

edit('Nv145PlView.java', [
('''        void glassCircle(Canvas c, float x, float y, float r) {
            p.setShader(null);
            p.setColor(0x33000000);
            c.drawCircle(x, y, r, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1)); p.setColor(0x26FFFFFF);
            c.drawCircle(x, y, r, p);
            p.setStyle(Paint.Style.FILL);
        }''',
 '''        void glassCircle(Canvas c, float x, float y, float r) {
            // 219 Jumlah kaca: Normal persis seperti sebelumnya; Tinggi
            // kaca lebih jelas, Rendah solid tanpa kaca sama sekali
            int amt = Nv174Ui.glassAmtMode();
            p.setShader(null);
            if (amt == 2) {
                p.setColor(0xE61A1C22);
                c.drawCircle(x, y, r, p);
                return;
            }
            p.setColor(amt == 0 ? 0x1F000000 : 0x33000000);
            c.drawCircle(x, y, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(amt == 0 ? 1.8f : 1));
            p.setColor(amt == 0 ? 0x66FFFFFF : 0x26FFFFFF);
            c.drawCircle(x, y, r, p);
            if (amt == 0) {   // kilau kaca tambahan
                p.setStrokeWidth(dp(2.2f)); p.setColor(0x59FFFFFF);
                tmpR.set(x - r * 0.72f, y - r * 0.72f, x + r * 0.72f, y + r * 0.72f);
                c.drawArc(tmpR, 200f, 90f, false, p);
            }
            p.setStyle(Paint.Style.FILL);
        }'''),
])

edit('Nv107Lock.java', [
('''            if (Nv157Mode.efisien() || !Nv174UiPure.glassBlur(glass174)) off(ctx, m, "glassBlur"); else bool(ctx, m, "glassBlur");
            if (Nv157Mode.efisien() || !Nv174UiPure.glassLens(glass174)) off(ctx, m, "glassLens"); else bool(ctx, m, "glassLens");''',
 '''            int glassAmt = 1; try { glassAmt = Nv174Ui.glassAmtMode(); } catch (Throwable ignored) {}   // 219
            if (Nv157Mode.efisien() || glassAmt == 2 || !Nv174UiPure.glassBlur(glass174)) off(ctx, m, "glassBlur"); else bool(ctx, m, "glassBlur");
            if (Nv157Mode.efisien() || glassAmt == 2 || !Nv174UiPure.glassLens(glass174)) off(ctx, m, "glassLens"); else bool(ctx, m, "glassLens");'''),
])
print('patch219 done')
