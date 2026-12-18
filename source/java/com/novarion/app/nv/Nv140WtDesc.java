package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.text.util.Linkify;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 1.04 vc41 worker "watch": the "Deskripsi" bottom sheet (ref screenshot image/85/8531ccb8…): header Deskripsi + ✕,
 * bold title, three tiles (Suka / Penayangan / date), description box with links, channel row.
 * Same sheet for the online watch page (Details) and the offline page (saved Nv140Yt.DlMeta).
 */
final class Nv140WtDesc {
    private Nv140WtDesc() {}

    static final class Data {
        String title, likes, views, dateText, description, channel, channelThumb, channelSubs, note;
        boolean live;
        Runnable onChannel;
    }

    static Data of(Nv140Yt.Details d, String fallbackTitle) {
        Data x = new Data();
        if (d == null) { x.title = fallbackTitle; return x; }
        x.title = d.video != null && d.video.title != null ? d.video.title : fallbackTitle;
        x.likes = d.likes; x.views = d.viewsFull != null ? d.viewsFull : d.video != null ? d.video.views : null;
        x.dateText = d.dateText != null ? d.dateText : d.video != null ? d.video.published : null;
        x.description = d.description; x.live = d.live;
        if (d.channel != null) { x.channel = d.channel.name; x.channelThumb = d.channel.thumb; x.channelSubs = d.channel.subs; }
        return x;
    }

    static Data of(Nv140Yt.DlMeta m, String fallbackTitle) {
        Data x = new Data();
        if (m == null) { x.title = fallbackTitle; x.note = Nv140PlKit.t("wt141_no_meta"); return x; }
        x.title = m.title != null ? m.title : fallbackTitle;
        x.likes = m.likes; x.views = m.viewsFull != null ? m.viewsFull : m.views;
        x.dateText = m.dateText != null ? m.dateText : m.published;
        x.description = m.description; x.channel = m.channel; x.channelThumb = m.channelThumb; x.channelSubs = m.channelSubs;
        return x;
    }

    static void show(final Activity a, final Data x) {
        final Nv140PlKit.Pal p = Nv140PlKit.Pal.of(a);
        final Dialog[] holder = new Dialog[1];
        int d16 = Nv140PlKit.dp(a, 16), d12 = Nv140PlKit.dp(a, 12);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        // grab handle
        View grab = new View(a);
        grab.setBackground(Nv140PlKit.round(p.line, 999));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(Nv140PlKit.dp(a, 36), Nv140PlKit.dp(a, 4));
        glp.gravity = Gravity.CENTER_HORIZONTAL; glp.topMargin = Nv140PlKit.dp(a, 8);
        col.addView(grab, glp);
        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(d16, d12, Nv140PlKit.dp(a, 6), d12);
        head.addView(Nv140PlKit.tv(a, Nv140PlKit.t("wt141_desc"), 20, p.text, true), new LinearLayout.LayoutParams(0, -2, 1));
        Nv140PlKit.Ic close = Nv140PlKit.icon(a, "close", p.text);
        head.addView(close, new LinearLayout.LayoutParams(Nv140PlKit.dp(a, 44), Nv140PlKit.dp(a, 44)));
        col.addView(head);
        View div = new View(a); div.setBackgroundColor(p.line);
        col.addView(div, new LinearLayout.LayoutParams(-1, Math.max(1, Nv140PlKit.dp(a, 0.7f))));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(d16, d16, d16, d16 * 2);
        TextView title = Nv140PlKit.tv(a, x.title, 18, p.text, true);
        title.setLineSpacing(0, 1.1f);
        body.addView(title);

        // tiles: Suka / Penayangan / date
        LinearLayout tiles = new LinearLayout(a);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = d16;
        String[] dp = dateParts(x.dateText);
        tiles.addView(tile(a, p, has(x.likes) ? x.likes : "–", Nv140PlKit.t("wt141_likes")), tileLp(a, true));
        tiles.addView(tile(a, p, number(x.views), x.live && x.views != null && x.views.toLowerCase().contains("menonton") ? Nv140PlKit.t("wt141_watching") : Nv140PlKit.t("wt141_views")), tileLp(a, true));
        tiles.addView(tile(a, p, dp[0], dp[1]), tileLp(a, false));
        body.addView(tiles, tlp);

        // description / note
        String txt = x.note != null ? x.note : x.description;
        if (has(txt)) {
            TextView dt = Nv140PlKit.tv(a, txt, 15, x.note != null ? p.text2 : p.text, false);
            dt.setLineSpacing(0, 1.2f);
            dt.setTextIsSelectable(x.note == null);
            try { if (x.note == null) { Linkify.addLinks(dt, Linkify.WEB_URLS); dt.setLinkTextColor(0xFF3EA6FF); } } catch (Throwable ignored) {}
            dt.setBackground(Nv140PlKit.round(p.chip, Nv140PlKit.dp(a, 12)));
            dt.setPadding(d16, d16, d16, d16);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
            dlp.topMargin = d16;
            body.addView(dt, dlp);
        }

        // channel row
        if (has(x.channel)) {
            LinearLayout cr = new LinearLayout(a);
            cr.setGravity(Gravity.CENTER_VERTICAL);
            cr.setPadding(0, d16, 0, 0);
            ImageView av = Nv140PlKit.circle(a, p.ph);
            int s = Nv140PlKit.dp(a, 40);
            cr.addView(av, new LinearLayout.LayoutParams(s, s));
            Nv140PlKit.img(av, x.channelThumb, s);
            LinearLayout tx = new LinearLayout(a);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(d12, 0, 0, 0);
            tx.addView(Nv140PlKit.lines(Nv140PlKit.tv(a, x.channel, 15, p.text, true), 1));
            if (has(x.channelSubs)) { TextView st = Nv140PlKit.lines(Nv140PlKit.tv(a, x.channelSubs, 12, p.text2, false), 1); st.setPadding(0, Nv140PlKit.dp(a, 3), 0, 0); tx.addView(st); }
            cr.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
            body.addView(cr);
            if (x.onChannel != null) {
                final Runnable oc = x.onChannel;
                Nv140PlKit.press(cr, p.press, 0, Nv140PlKit.dp(a, 8));
                cr.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    try { if (holder[0] != null) holder[0].dismiss(); } catch (Throwable ignored) {}
                    oc.run();
                }});
            }
        }

        ScrollView sv = new ScrollView(a);
        sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        final Dialog dlg = Nv140PlSheet.sheet(a, col, 0.78f);
        holder[0] = dlg;
        close.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { try { dlg.dismiss(); } catch (Throwable ignored) {} } });
    }

    static LinearLayout.LayoutParams tileLp(Activity a, boolean gap) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        if (gap) lp.rightMargin = Nv140PlKit.dp(a, 8);
        return lp;
    }

    static View tile(Activity a, Nv140PlKit.Pal p, String big, String small) {
        LinearLayout t = new LinearLayout(a);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        int d = Nv140PlKit.dp(a, 12);
        t.setPadding(Nv140PlKit.dp(a, 6), d, Nv140PlKit.dp(a, 6), d);
        t.setBackground(Nv140PlKit.round(p.chip, Nv140PlKit.dp(a, 12)));
        TextView b = Nv140PlKit.lines(Nv140PlKit.tv(a, big, 17, p.text, true), 1);
        b.setGravity(Gravity.CENTER);
        t.addView(b);
        TextView s = Nv140PlKit.lines(Nv140PlKit.tv(a, small == null ? "" : small, 13, p.text2, false), 1);
        s.setGravity(Gravity.CENTER);
        s.setPadding(0, Nv140PlKit.dp(a, 5), 0, 0);
        t.addView(s);
        return t;
    }

    static boolean has(String s) { return s != null && s.trim().length() > 0; }

    /** "3.872.661 x ditonton" -> "3.872.661"; null -> "–". */
    static String number(String views) {
        if (!has(views)) return "–";
        Matcher m = Pattern.compile("\\d[\\d.,]*(\\s?(rb|jt|M|K|mlyr))?").matcher(views);
        return m.find() ? m.group().trim() : views;
    }

    static final String[] MON = {"jan", "feb", "mar", "apr", "mei", "jun", "jul", "agu", "sep", "okt", "nov", "des"};
    static final String[] MON_UP = {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};

    /** "6 Mei 2026" / "Telah tayang perdana pada 7 Sep 2026" -> {"Mei 06","2026"}; relative / unknown -> {text, ""}. */
    static String[] dateParts(String s) {
        if (!has(s)) return new String[]{"–", ""};
        Matcher m = Pattern.compile("(\\d{1,2})\\s+(\\p{L}+)\\.?\\s+(\\d{4})").matcher(s);
        if (m.find()) {
            String mo = m.group(2).toLowerCase();
            for (int i = 0; i < 12; i++) if (mo.startsWith(MON[i]) || i == 4 && mo.startsWith("may") || i == 7 && mo.startsWith("aug") || i == 9 && mo.startsWith("oct") || i == 11 && mo.startsWith("dec")) {
                String dd = m.group(1).length() == 1 ? "0" + m.group(1) : m.group(1);
                return new String[]{MON_UP[i] + " " + dd, m.group(3)};
            }
            return new String[]{m.group(2) + " " + m.group(1), m.group(3)};
        }
        return new String[]{s, ""};
    }
}
