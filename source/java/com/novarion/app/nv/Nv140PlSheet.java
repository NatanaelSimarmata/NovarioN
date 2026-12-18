package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;

/** 1.03 vc40 worker "player": bottom sheets (quality picker, Simpan, comments host) as Dialogs over the watch layer. */
final class Nv140PlSheet {
    private Nv140PlSheet() {}
    interface Pick { void on(String s); }

    /** ScrollView that wraps its content up to maxPx. */
    static final class MaxScroll extends ScrollView {
        final int max;
        MaxScroll(android.content.Context c, int maxPx) { super(c); max = maxPx; }
        @Override protected void onMeasure(int ws, int hs) {
            super.onMeasure(ws, MeasureSpec.makeMeasureSpec(max, MeasureSpec.AT_MOST));
        }
    }

    /** Bottom sheet dialog with rounded top; heightFrac 0 = wrap content. */
    static Dialog sheet(Activity a, View content, float heightFrac) {
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Nv140PlKit.Pal p = Nv140PlKit.Pal.of(a);
        GradientDrawable bg = new Nv225Gd();
        bg.setColor(p.sheet);
        float r = Nv140PlKit.dp(a, 14);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        content.setBackground(bg);
        d.setContentView(content);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int h = heightFrac > 0 ? Math.round(a.getResources().getDisplayMetrics().heightPixels * heightFrac) : ViewGroup.LayoutParams.WRAP_CONTENT;
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, h);
            w.setGravity(Gravity.BOTTOM);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0.45f);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        d.setCanceledOnTouchOutside(true);
        try { d.show(); } catch (Throwable ignored) {}
        return d;
    }

    static TextView title(Activity a, String s) {
        Nv140PlKit.Pal p = Nv140PlKit.Pal.of(a);
        TextView t = Nv140PlKit.tv(a, s, 16, p.text, true);
        int d = Nv140PlKit.dp(a, 16);
        t.setPadding(d, d, d, d / 2);
        return t;
    }

    static void choice(final Activity a, String title, List<String> items, String selected, final Pick pick) {
        Nv140PlKit.Pal p = Nv140PlKit.Pal.of(a);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(title(a, title));
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new MaxScroll(a, Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.6f));
        sv.addView(list);
        col.addView(sv, new LinearLayout.LayoutParams(-1, -2));
        final Dialog[] dd = new Dialog[1];
        int pad = Nv140PlKit.dp(a, 16);
        for (final String s : items) {
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(pad, Nv140PlKit.dp(a, 12), pad, Nv140PlKit.dp(a, 12));
            Nv140PlKit.Ic ck = Nv140PlKit.icon(a, "check", s.equals(selected) ? p.text : 0);
            row.addView(ck, new LinearLayout.LayoutParams(Nv140PlKit.dp(a, 22), Nv140PlKit.dp(a, 22)));
            TextView t = Nv140PlKit.tv(a, s, 15, p.text, s.equals(selected));
            t.setPadding(pad, 0, 0, 0);
            row.addView(t);
            Nv140PlKit.press(row, p.press, 0, 0);
            row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                try { if (dd[0] != null) dd[0].dismiss(); } catch (Throwable ignored) {}
                try { pick.on(s); } catch (Throwable ignored) {}
            }});
            list.addView(row);
        }
        View sp = new View(a); col.addView(sp, new LinearLayout.LayoutParams(1, pad / 2));
        dd[0] = sheet(a, col, 0);
    }
}
