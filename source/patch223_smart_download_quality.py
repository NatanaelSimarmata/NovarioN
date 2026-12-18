#!/usr/bin/env python3
"""223 (Nova 18:09 foto Unduhan Pintar): tampilan Smart Download semirip
foto (sudah neon kaca gelap biru: heksagon, toggle, 3 kartu mode, Alamat
Unduhan, Berapa Banyak 1-300 slider -/+, catatan, BATAL/SIMPAN) + bagian
baru Kualitas download Medium|High|Ultra yang pas (3 ubin sejajar),
tersimpan (ad_quality, default High) dan benar-benar dipakai unduhan
berikutnya: Nv146Aq.pick mendeteksi jalur DownloadUtil dari stack dan
memakai tier unduhan, bukan tier jaringan pemutaran. Jumlah kaca
mengikuti pengaturan: Tinggi bening, Normal sekarang, Rendah polos solid.
Fungsi lama tidak hilang. Back tidak diubah. Run once on 1.15j."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK223', name)

edit('Nv105T.java', [
('        p("sd_how", "How Much", "Berapa Banyak", "Combien", "Mennyit", "曲数", "數量");',
 '''        p("sd_quality", "Download quality", "Kualitas download", "Qualité de téléchargement", "Letöltési minőség", "ダウンロード品質", "下載品質");
        p("sd_quality_d", "Used for the next downloads", "Dipakai untuk unduhan berikutnya", "Utilisée pour les prochains téléchargements", "A következő letöltésekhez", "次のダウンロードに使用", "用於下一次下載");
        p("sd_how", "How Much", "Berapa Banyak", "Combien", "Mennyit", "曲数", "數量");'''),
])

edit('Nv105Dl.java', [
('    public static int loc() {',
 '''    /** 223 Kualitas download: 0 Medium, 1 High (default), 2 Ultra. */
    public static int dlQuality() { return Math.max(0, Math.min(2, p().getInt("ad_quality", 1))); }
    public static int loc() {'''),
# glass amount on cards/panel: Tinggi bening, Rendah solid polos
('''    static LinearLayout card(Context c, boolean strong) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        l.setBackground(new Nv105Draw.Neon(c, 16, strong ? 0xFF0E2238 : 0xFF0B1A2C, 0xFF081322, strong ? 0xEE27D8FF : 0x9927D8FF, 1.1f, strong ? 4 : 2.5f));''',
 '''    static int glassCol(int col) {   // 223 Jumlah kaca
        int amt = Nv174Ui.glassAmtMode();
        if (amt == 0) return (col & 0x00FFFFFF) | 0x40000000;   // Tinggi bening
        if (amt == 2) return (col & 0x00FFFFFF) | 0xFF000000;   // Rendah solid
        return col;                                              // Normal sekarang
    }

    static LinearLayout card(Context c, boolean strong) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        l.setBackground(new Nv105Draw.Neon(c, 16, glassCol(strong ? 0xFF0E2238 : 0xFF0B1A2C), glassCol(0xFF081322), strong ? 0xEE27D8FF : 0x9927D8FF, 1.1f, Nv174Ui.glassAmtMode() == 2 ? 0 : strong ? 4 : 2.5f));'''),
('        panel.setBackground(new Nv105Draw.Neon(c, 26, 0xFF0A1728, 0xFF050C17, 0xFF27D8FF, 1.4f, 6));',
 '        panel.setBackground(new Nv105Draw.Neon(c, 26, glassCol(0xFF0A1728), glassCol(0xFF050C17), 0xFF27D8FF, 1.4f, Nv174Ui.glassAmtMode() == 2 ? 0 : 6));   // 223'),
('        final int[] cnt = {count()};',
 '        final int[] cnt = {count()};\n        final int[] qual = {dlQuality()};   // 223'),
# quality section before How Much
('        // How Much (replaces estimated storage)',
 '''        // 223 Kualitas download Medium | High | Ultra (3 ubin sejajar, pas)
        LinearLayout ql = new LinearLayout(c);
        ql.setOrientation(LinearLayout.HORIZONTAL);
        ql.setGravity(Gravity.CENTER_VERTICAL);
        TextView qt = text(c, Nv105T.t("sd_quality"), 15, Nv105Draw.CYAN, true);
        qt.setShadowLayer(dp(c, 5), 0, 0, 0x8827D8FF);
        ql.addView(qt);
        TextView qd = text(c, Nv105T.t("sd_quality_d"), 12, 0xFF8FB4CF, false);
        LinearLayout.LayoutParams qdlp = new LinearLayout.LayoutParams(0, -2, 1f);
        qdlp.leftMargin = dp(c, 10);
        ql.addView(qd, qdlp);
        panel.addView(ql, mp(c, 18));
        LinearLayout qtiles = new LinearLayout(c);
        qtiles.setOrientation(LinearLayout.HORIZONTAL);
        final String[] qk = {"Medium", "High", "Ultra"};
        final LinearLayout[] qv = new LinearLayout[3];
        final TextView[] qlab = new TextView[3];
        final Runnable[] paintQual = new Runnable[1];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            LinearLayout t = new LinearLayout(c);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setGravity(Gravity.CENTER);
            t.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            t.setPadding(dp(c, 6), dp(c, 12), dp(c, 6), dp(c, 12));
            qlab[i] = text(c, qk[i], 14, Color.WHITE, false);
            qlab[i].setGravity(Gravity.CENTER);
            t.addView(qlab[i]);
            t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { qual[0] = idx; paintQual[0].run(); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i > 0) lp.leftMargin = dp(c, 10);
            t.setMinimumHeight(dp(c, 54));
            qtiles.addView(t, lp);
            qv[i] = t;
        }
        paintQual[0] = new Runnable() { public void run() {
            for (int i = 0; i < 3; i++) {
                boolean sel = qual[0] == i;
                qv[i].setBackground(new Nv105Draw.Neon(c, 14, glassCol(sel ? 0xFF0F3550 : 0xFF0B1A2C), glassCol(sel ? 0xFF0A2238 : 0xFF081322), sel ? 0xFF35E6FF : 0x6627D8FF, sel ? 1.6f : 1f, Nv174Ui.glassAmtMode() == 2 ? 0 : sel ? 5 : 2));
                qlab[i].setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                qlab[i].setTextColor(sel ? Color.WHITE : 0xFFC9D6E6);
            }
        }};
        paintQual[0].run();
        panel.addView(qtiles, mp(c, 10));

        // How Much (replaces estimated storage)'''),
# save quality
('''            p().edit().putBoolean("dl_wifi", wifi.on).putBoolean("ad_on", auto.on).putInt("ad_src5", src[0])
                    .putInt("ad_count", cnt[0]).putInt("ad_loc", loc[0]).putBoolean("ad_hold", false).commit();''',
 '''            p().edit().putBoolean("dl_wifi", wifi.on).putBoolean("ad_on", auto.on).putInt("ad_src5", src[0])
                    .putInt("ad_count", cnt[0]).putInt("ad_loc", loc[0]).putInt("ad_quality", qual[0])   // 223
                    .putBoolean("ad_hold", false).commit();'''),
])

edit('Nv146Aq.java', [
('            int tier = currentTier();',
 '''            // 223: unduhan memakai Kualitas download pilihan Nova
            // (Medium/High/Ultra), pemutaran tetap tier per jaringan
            int tier = currentTier();
            try {
                for (StackTraceElement e : Thread.currentThread().getStackTrace()) {
                    String cn = e.getClassName();
                    if (cn.contains("DownloadUtil") || cn.contains("offline.Download")) { tier = Nv105Dl.dlQuality(); break; }
                }
            } catch (Throwable ignored) {}'''),
])
print('patch223 done')
