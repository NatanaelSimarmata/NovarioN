package com.novarion.app.nv;

import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * NovarioN 1.22 vc32 task 3: "Pilih dari lirik" — pick a song moment by tapping synced lyric lines
 * (Video lirik moment cards and every song card of Video gaya daftar putar).
 * 1st tap = start (snaps to that line's time), 2nd tap = end (snaps to the start of the line after the tapped one,
 * so the tapped line is included). Limits of the trimmer (5 s – 5 min in the video since 297, total limit, song length) are
 * honoured: too short / too long ranges are adjusted with a toast. The waveform trimmer keeps working as before;
 * the highlighted lines always follow the current moment (also after dragging the trimmer).
 */
final class Nv132Moment {
    private Nv132Moment() {}

    static {
        Nv105T.p("mo132_title", "Pick from lyrics", "Pilih dari lirik", "Choisir depuis les paroles", "Kiválasztás a dalszövegből", "歌詞から選ぶ", "從歌詞選擇");
        Nv105T.p("mo132_hint", "Tap the first line, then the last line", "Ketuk baris awal, lalu baris akhir",
                "Touchez la première ligne, puis la dernière", "Koppints az első, majd az utolsó sorra", "最初の行、次に最後の行をタップ", "先點第一行，再點最後一行");
        Nv105T.p("mo132_pick_end", "Start: %1$s — now tap the last line", "Awal: %1$s — sekarang ketuk baris akhir",
                "Début : %1$s — touchez la dernière ligne", "Kezdet: %1$s — most koppints az utolsó sorra", "開始: %1$s — 最後の行をタップ", "開始：%1$s — 再點最後一行");
        Nv105T.p("mo132_none", "No synced lyrics for this song — set the moment with the trimmer above.",
                "Lagu ini tidak punya lirik tersinkron — atur momen dengan trimmer di atas.",
                "Pas de paroles synchronisées — réglez le moment avec le curseur ci-dessus.",
                "Ehhez a dalhoz nincs szinkron dalszöveg — állítsd be a fenti vágóval.",
                "この曲には同期歌詞がありません — 上のトリマーで調整してください。", "此歌曲沒有同步歌詞 — 請用上方的剪輯條設定。");
        Nv105T.p("mo132_short", "Too short — extended to %1$d s (minimum)", "Terlalu pendek — diperpanjang jadi %1$d dtk (minimal)",
                "Trop court — allongé à %1$d s (minimum)", "Túl rövid — %1$d mp-re hosszabbítva (minimum)", "短すぎます — %1$d 秒に延長 (最小)", "太短 — 已延長為 %1$d 秒（最短）");
        Nv105T.p("mo132_long", "Too long — cut to %1$d s (maximum)", "Terlalu panjang — dipotong jadi %1$d dtk (maksimal)",
                "Trop long — coupé à %1$d s (maximum)", "Túl hosszú — %1$d mp-re vágva (maximum)", "長すぎます — %1$d 秒にカット (最大)", "太長 — 已裁為 %1$d 秒（最長）");
    }

    /** Pending first tap (line index) per clip; survives card rebuilds. */
    static final Map<Nv122.Clip, Integer> PEND = new WeakHashMap<Nv122.Clip, Integer>();

    static boolean usable(Nv121Lrc.Lyrics L) {
        return L != null && !L.empty() && !L.estimated;   // same rule as the card's "Lirik sinkron" label
    }

    /**
     * Adds the section to a moment card. Returns a refresh runnable (or null when nothing interactive was added).
     * 1.22 vc33 task 1: the button opens the full-screen lyrics view (Nv134Lyr, like the player lyrics screen);
     * the card shows the chosen lines.
     */
    static Runnable attach(final Nv122Ed ed, LinearLayout box, final Nv122.Clip c) {
        if (!c.lyrDone) return null;   // still loading: the card already says so
        final Nv121Lrc.Lyrics L = c.L;
        final Nv122Ui ui = ed.ui;
        final Nv120.Th th = ed.th;
        if (!usable(L)) {
            box.addView(ui.note(Nv105T.t("mo132_none")));
            return null;
        }
        final TextView sel = Nv120.tv(ed.a, "", 13, Nv120.on2(th.card), false);
        sel.setPadding(0, ed.dp(8), 0, ed.dp(6));
        sel.setMaxLines(3);
        box.addView(sel);
        final Runnable[] refresh = new Runnable[1];
        TextView bt = ui.button("\u266A  " + Nv105T.t("mo132_title"), false);
        bt.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try { Nv134Lyr.open(ed, c, new Runnable() { public void run() { try { ed.momentChanged(c); } catch (Throwable ignored) {} refresh[0].run(); } }); }
            catch (Throwable t) { android.util.Log.w(NvCtx.TAG, "134 lyr open", t); }
        } });
        box.addView(bt, new LinearLayout.LayoutParams(-1, -2));
        refresh[0] = new Runnable() { public void run() {
            Nv121Lrc.Lyrics l = c.L;
            if (!usable(l)) { sel.setText(Nv105T.t("mo132_none")); return; }
            long s = c.start, e = c.start + c.len;
            StringBuilder b = new StringBuilder();
            List<Nv121Lrc.Line> lines = l.lines;
            int n = lines.size(), cnt = 0;
            for (int i = 0; i < n; i++) {
                Nv121Lrc.Line ln = lines.get(i);
                long le = i + 1 < n ? lines.get(i + 1).t : ln.end;
                if (ln.t < e && le > s && ln.t >= s - 400 && ln.text != null && ln.text.trim().length() > 0) {
                    if (cnt < 2) { if (b.length() > 0) b.append(" / "); b.append(ln.text.trim()); }
                    cnt++;
                }
            }
            if (cnt > 2) b.append(" \u2026");
            sel.setText(Nv122Ui.mmss(s) + " \u2013 " + Nv122Ui.mmss(e) + (b.length() > 0 ? "   \u201C" + b + "\u201D" : ""));
        } };
        refresh[0].run();
        return refresh[0];
    }

    static void tap(Nv122Ed ed, Nv122.Clip c, int i) {
        Nv121Lrc.Lyrics L = c.L;
        if (!usable(L) || i < 0 || i >= L.lines.size()) return;
        List<Nv121Lrc.Line> lines = L.lines;
        int n = lines.size();
        int d = c.durMs();
        long mn = ed.segLim.min(c), mx = Math.max(mn, ed.segLim.max(c));
        if (d > 0) { mn = Math.min(mn, d); mx = Math.min(mx, d); }
        Integer pend = PEND.get(c);
        if (pend == null || pend < 0 || pend >= n) {
            // first tap: the moment starts at this line (length kept, within the limits)
            PEND.put(c, i);
            long s = lines.get(i).t;
            long len = Math.max(mn, Math.min(mx, c.len));
            if (d > 0 && s + len > d) len = Math.max(mn, d - s);
            if (d > 0 && s + len > d) s = Math.max(0, d - len);
            c.start = Math.max(0, s); c.len = len; c.userStart = true;
            ed.momentChanged(c);
            return;
        }
        PEND.remove(c);
        int a = pend, b = i;
        if (b < a) { int x = a; a = b; b = x; }
        long s = lines.get(a).t;
        Nv121Lrc.Line lb = lines.get(b);
        long e = b + 1 < n ? lines.get(b + 1).t : (lb.end > lb.t && lb.end < Long.MAX_VALUE / 8 ? lb.end : (d > 0 ? d : lb.t + 4000));
        if (d > 0 && e > d) e = d;
        long len = e - s;
        if (len < mn) { len = mn; NvUtil.toast(Nv105T.f("mo132_short", (int) Math.round(len / 1000.0 / c.snd.speed()))); }
        else if (len > mx) { len = mx; NvUtil.toast(Nv105T.f("mo132_long", (int) Math.round(len / 1000.0 / c.snd.speed()))); }
        if (d > 0 && s + len > d) s = Math.max(0, d - len);
        c.start = Math.max(0, s); c.len = len; c.userStart = true;
        c.clamp();
        ed.momentChanged(c);
    }
}
