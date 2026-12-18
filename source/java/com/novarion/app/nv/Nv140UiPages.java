package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import com.novarion.app.nv.Nv140Yt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 1.03 vc40 worker "ui": the pages of the YouTube mode — tab bodies (Beranda, Subscriber, Account), the shared top
 * bar, inner pages (search, channel, Histori / Tonton nanti / Disukai lists, Download) built as plain Views.
 */
final class Nv140UiPages {
    private Nv140UiPages() {}

    static String t(String k) { return Nv140UiKit.t(k); }
    static int dp(Context c, float v) { return Nv140UiKit.dp(c, v); }

    /** Host the pages are pushed into (the mode shell, or a standalone page dialog). */
    interface Host {
        Activity act();
        Nv140UiKit.Pal pal();
        void push(View page);
        void pop();
        void openSearch();
        void showTab(int i);
    }

    // ================================================================== top bars
    /** Tab top bar: YouTube logo, search, account avatar. */
    static View tabBar(final Host h, final ImageView[] avatarOut) {
        Activity a = h.act(); Nv140UiKit.Pal p = h.pal();
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(p.bar);
        bar.setElevation(dp(a, 2));
        bar.setPadding(dp(a, 14), 0, dp(a, 4), 0);
        Nv140UiKit.Logo logo = new Nv140UiKit.Logo(a, p.text);
        bar.addView(logo, new LinearLayout.LayoutParams(-2, dp(a, 30)));
        bar.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        Nv140UiKit.Ic s = Nv140UiKit.icon(a, "search", p.text);
        s.pad = 0.25f;
        s.setContentDescription(t("yt140_search"));
        Nv140UiKit.press(s, p, 0, dp(a, 24));
        s.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { h.openSearch(); } });
        bar.addView(s, new LinearLayout.LayoutParams(dp(a, 48), dp(a, 48)));
        try { bar.addView(Nv142AiUi.ytStar(a), new LinearLayout.LayoutParams(dp(a, 40), dp(a, 48))); } catch (Throwable t142) { Log.w("Nv140UiPages", "142 ai star", t142); }   // 1.05 vc42 AI ✦ beside the account circle
        try { bar.addView(Nv152Yt.gearButton(h), new LinearLayout.LayoutParams(dp(a, 44), dp(a, 48))); } catch (Throwable t152) { Log.w("Nv140UiPages", "152 gear", t152); }   // 1.23 vc23 C3: ⚙ next to ✦ -> NovarioN settings
        ImageView av = Nv140UiKit.circle(a, p.ph);
        av.setContentDescription(t("yt140_account"));
        av.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { h.showTab(Nv140YtMode.TAB_ACCOUNT); } });
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(dp(a, 28), dp(a, 28)); al.leftMargin = dp(a, 6); al.rightMargin = dp(a, 12);
        bar.addView(av, al);
        if (avatarOut != null) avatarOut[0] = av;
        bar.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(a, 48)));
        return bar;
    }

    static final String TITLE_TAG = "nv140_title";

    /** Inner page: back arrow + title over content. Opaque, swallows touches. */
    static View page(final Host h, String title, View content) {
        Activity a = h.act(); Nv140UiKit.Pal p = h.pal();
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        Nv177YtTheme.apply(col, p.bg, p.dark);   // r22 task 10: full theme imagery
        col.setClickable(true);
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(p.bar);
        bar.setElevation(dp(a, 2));
        Nv140UiKit.Ic b = Nv140UiKit.icon(a, "back", p.text);
        b.pad = 0.25f;
        b.setContentDescription(t("yt140_back"));
        Nv140UiKit.press(b, p, 0, dp(a, 24));
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { h.pop(); } });
        bar.addView(b, new LinearLayout.LayoutParams(dp(a, 56), dp(a, 48)));
        TextView tt = Nv140UiKit.lines(Nv140UiKit.tv(a, title, 18f, p.text, true), 1);
        tt.setTag(TITLE_TAG);
        bar.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
        Nv140UiKit.Ic s = Nv140UiKit.icon(a, "search", p.text);
        s.pad = 0.25f;
        Nv140UiKit.press(s, p, 0, dp(a, 24));
        s.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { h.openSearch(); } });
        bar.addView(s, new LinearLayout.LayoutParams(dp(a, 48), dp(a, 48)));
        col.addView(bar, new LinearLayout.LayoutParams(-1, dp(a, 48)));
        col.addView(content, new LinearLayout.LayoutParams(-1, 0, 1f));
        return col;
    }

    // ================================================================== Beranda (chips + feed)
    static Nv140UiList home(final Host h) {
        final Activity a = h.act(); final Nv140UiKit.Pal p = h.pal();
        final Context c = a.getApplicationContext();
        final Nv140UiList list = new Nv140UiList(a, p, false, new Nv140UiList.Loader() {
            public Res<Page<Video>> load(String cont) { return Nv140YtApi.home(c, cont); }
        });
        final HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setBackgroundColor(0);   // r22 task 10: chips over theme imagery
        final LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(a, 8), dp(a, 8), dp(a, 8), dp(a, 8));
        hs.addView(row);
        hs.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
        list.header(hs);
        Nv157YtUi.attach(list);   // r6-yt pull-to-refresh + reload after Negara konten change
        final List<TextView> chips = new ArrayList<TextView>();
        final int[] sel = {0};
        final Runnable restyle = new Runnable() { public void run() {
            for (int i = 0; i < chips.size(); i++) {
                TextView cv = chips.get(i);
                boolean on = i == sel[0];
                cv.setBackground(Nv140UiKit.round(on ? p.chipOn : p.chip, dp(a, 16)));
                cv.setTextColor(on ? p.chipOnText : p.text);
            }
        }};
        final Nv140UiKit.Done<String> pick = new Nv140UiKit.Done<String>() { public void on(final String chip) {
            if (chip == null) list.loader = new Nv140UiList.Loader() { public Res<Page<Video>> load(String cont) { return Nv140YtApi.home(c, cont); } };
            else {   // coordinator vc40: real home-chip feed via Page.chipConts (fallback: search the topic)
                final String cc = list.chipContFor(chip);
                if (cc != null) list.loader = new Nv140UiList.Loader() { public Res<Page<Video>> load(String cont) { return Nv140YtApi.home(c, cont != null ? cont : cc); } };
                else list.loader = new Nv140UiList.Loader() { public Res<Page<Video>> load(String cont) { return Nv140YtApi.search(c, chip, cont); } };
            }
            list.reload();
        }};
        list.chipsCb = new Nv140UiKit.Done<List<String>>() { public void on(List<String> in) {
            if (sel[0] != 0 || !chips.isEmpty() || in == null || in.isEmpty()) return;
            List<String> names = new ArrayList<String>();
            names.add(t("yt140_all"));
            for (String s : in) {
                if (s == null || s.trim().length() == 0) continue;
                String l = s.trim().toLowerCase(java.util.Locale.ROOT);
                if (l.equals("semua") || l.equals("all") || names.contains(s.trim())) continue;
                names.add(s.trim());
            }
            for (int i = 0; i < names.size(); i++) {
                final int idx = i; final String nm = names.get(i);
                TextView cv = Nv140UiKit.tv(a, nm, 14f, p.text, false);
                cv.setPadding(dp(a, 12), dp(a, 7), dp(a, 12), dp(a, 7));
                cv.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    if (sel[0] == idx) return;
                    sel[0] = idx; restyle.run();
                    pick.on(idx == 0 ? null : nm);
                }});
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.leftMargin = dp(a, 4); lp.rightMargin = dp(a, 4);
                row.addView(cv, lp);
                chips.add(cv);
            }
            restyle.run();
        }};
        return list;
    }

    // ================================================================== Subscriber (channel avatars + feed)
    static Nv140UiList subs(final Host h) {
        final Activity a = h.act(); final Nv140UiKit.Pal p = h.pal();
        final Context c = a.getApplicationContext();
        final Nv140UiList list = new Nv140UiList(a, p, false, new Nv140UiList.Loader() {
            public Res<Page<Video>> load(String cont) { return Nv140YtApi.subscriptionsFeed(c, cont); }
        });
        list.emptyText = t("yt140_subs_none");
        final LinearLayout hd = new LinearLayout(a);
        hd.setOrientation(LinearLayout.VERTICAL);
        hd.setBackgroundColor(p.bar);
        final HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        final LinearLayout row = new LinearLayout(a);
        row.setPadding(dp(a, 6), dp(a, 10), dp(a, 6), dp(a, 8));
        hs.addView(row);
        hd.addView(hs);
        View line = new View(a); line.setBackgroundColor(p.line);
        hd.addView(line, new LinearLayout.LayoutParams(-1, 1));
        hd.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
        list.header(hd);
        final Runnable loadChannels = new Runnable() { public void run() {
            Nv140UiKit.bg(new Nv140UiKit.Job<Res<Page<Channel>>>() { public Res<Page<Channel>> run() { return Nv140YtApi.subscribedChannels(c, null); } },
                    new Nv140UiKit.Done<Res<Page<Channel>>>() { public void on(Res<Page<Channel>> r) {
                        row.removeAllViews();
                        if (r == null || !r.ok || r.v == null || r.v.items.isEmpty()) { hs.setVisibility(View.GONE); return; }
                        hs.setVisibility(View.VISIBLE);
                        for (final Channel ch : r.v.items) {
                            if (ch == null || ch.id == null) continue;
                            LinearLayout cell = new LinearLayout(a);
                            cell.setOrientation(LinearLayout.VERTICAL);
                            cell.setGravity(Gravity.CENTER_HORIZONTAL);
                            Nv140UiKit.press(cell, p, 0, dp(a, 8));
                            cell.setPadding(dp(a, 2), dp(a, 2), dp(a, 2), dp(a, 2));
                            ImageView av = Nv140UiKit.circle(a, p.ph);
                            cell.addView(av, new LinearLayout.LayoutParams(dp(a, 48), dp(a, 48)));
                            TextView nm = Nv140UiKit.lines(Nv140UiKit.tv(a, ch.name, 11f, p.text2, false), 1);
                            nm.setGravity(Gravity.CENTER);
                            LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(dp(a, 60), -2); nl.topMargin = dp(a, 6);
                            cell.addView(nm, nl);
                            cell.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv140YtUi.openChannel(a, ch.id); } });
                            row.addView(cell, new LinearLayout.LayoutParams(dp(a, 66), -2));
                            Nv140UiKit.img(av, ch.thumb, dp(a, 48));
                        }
                    }});
        }};
        list.onStart = loadChannels;   // channel row (re)loads with the feed, independent of the feed result
        return list;
    }

    // ================================================================== Account
    static Account ACCOUNT;

    /** 1.23 vc23 (yt, C3/C4): Account tab = official-YouTube "Anda" layout (Nv152YtAccount). "Sign out of YouTube" row +
     *  its confirmation dialog are DELETED (Nova's explicit C4 deletion); signedOut is kept for the shell's signature only. */
    static View account(final Host h, final Runnable signedOut) {
        return Nv152YtAccount.build(h);
    }

    static View line(Context a, Nv140UiKit.Pal p) {
        View l = new View(a); l.setBackgroundColor(p.line);
        l.setLayoutParams(new LinearLayout.LayoutParams(-1, 1));
        return l;
    }

    static View accRow(Activity a, Nv140UiKit.Pal p, String icon, String label, View.OnClickListener l) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(a, 16), 0, dp(a, 16), 0);
        Nv140UiKit.press(r, p, 0, 0);
        Nv140UiKit.Ic ic = Nv140UiKit.icon(a, icon, p.text2);
        r.addView(ic, new LinearLayout.LayoutParams(dp(a, 24), dp(a, 24)));
        TextView tv = Nv140UiKit.tv(a, label, 15f, p.text, false);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(a, 32);
        r.addView(tv, tl);
        r.setOnClickListener(l);
        r.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(a, 52)));
        return r;
    }

    static Nv140UiList listOf(Host h, Nv140UiList.Loader l, Nv140UiList.Remover rm) {
        Nv140UiList list = new Nv140UiList(h.act(), h.pal(), true, l);
        list.remover = rm;
        list.start();
        return list;
    }

    // 247 riwayat pencarian YouTube mode (tersimpan lokal, maks 20)
    static java.util.List<String> ytHist() {
        java.util.List<String> out = new ArrayList<String>();
        try {
            String raw = NvCtx.prefs().getString("nv247_yt_search_hist", "");
            if (raw != null) for (String x : raw.split("\n")) if (x.trim().length() > 0) out.add(x);
        } catch (Throwable ignored) {}
        return out;
    }
    static void ytHistSave(java.util.List<String> l) {
        try {
            StringBuilder b = new StringBuilder();
            for (String x : l) { if (b.length() > 0) b.append("\n"); b.append(x.replace("\n", " ")); }
            NvCtx.prefs().edit().putString("nv247_yt_search_hist", b.toString()).apply();
        } catch (Throwable ignored) {}
    }
    static void ytHistAdd(String q) {
        java.util.List<String> l = ytHist(); l.remove(q); l.add(0, q);
        while (l.size() > 20) l.remove(l.size() - 1);
        ytHistSave(l);
    }

    // ================================================================== Search
    static View search(final Host h) {
        final Activity a = h.act(); final Nv140UiKit.Pal p = h.pal();
        final Context c = a.getApplicationContext();
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        Nv177YtTheme.apply(col, p.bg, p.dark);   // r22 task 10: full theme imagery
        col.setClickable(true);
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(p.bar);
        bar.setElevation(dp(a, 2));
        Nv140UiKit.Ic b = Nv140UiKit.icon(a, "back", p.text);
        b.pad = 0.25f;
        Nv140UiKit.press(b, p, 0, dp(a, 24));
        bar.addView(b, new LinearLayout.LayoutParams(dp(a, 56), dp(a, 48)));
        final EditText et = new EditText(a);
        et.setHint(t("yt140_search_hint"));
        et.setHintTextColor(p.text2);
        et.setTextColor(p.text);
        et.setTextSize(16f);
        et.setSingleLine(true);
        et.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        et.setBackground(Nv140UiKit.round(p.chip, dp(a, 2)));
        et.setPadding(dp(a, 10), 0, dp(a, 10), 0);
        bar.addView(et, new LinearLayout.LayoutParams(0, dp(a, 36), 1f));
        final Nv140UiKit.Ic clr = Nv140UiKit.icon(a, "close", p.text);
        clr.pad = 0.28f;
        clr.setContentDescription(t("yt140_clear"));
        Nv140UiKit.press(clr, p, 0, dp(a, 24));
        bar.addView(clr, new LinearLayout.LayoutParams(dp(a, 48), dp(a, 48)));
        col.addView(bar, new LinearLayout.LayoutParams(-1, dp(a, 48)));

        final FrameLayout body = new FrameLayout(a);
        col.addView(body, new LinearLayout.LayoutParams(-1, 0, 1f));
        final String[] q = {null};
        final Nv140UiList results = new Nv140UiList(a, p, false, new Nv140UiList.Loader() {
            public Res<Page<Video>> load(String cont) { return Nv140YtApi.search(c, q[0], cont); }
        });
        results.setVisibility(View.GONE);
        body.addView(results, new FrameLayout.LayoutParams(-1, -1));
        final ListView sug = new ListView(a);
        sug.setBackgroundColor(0);   // r22 task 10: suggestions over theme imagery
        sug.setDivider(null);
        final List<String> items = new ArrayList<String>();
        final Runnable[] submitRef = new Runnable[1];
        final BaseAdapter ad = new BaseAdapter() {
            public int getCount() { return items.size(); }
            public Object getItem(int i) { return items.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View cv, ViewGroup parent) {
                final String s = items.get(i);
                LinearLayout r = new LinearLayout(a);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(dp(a, 16), 0, dp(a, 4), 0);
                Nv140UiKit.press(r, p, 0, 0);
                r.addView(Nv140UiKit.icon(a, "search", p.text2), new LinearLayout.LayoutParams(dp(a, 20), dp(a, 20)));
                TextView tv = Nv140UiKit.lines(Nv140UiKit.tv(a, s, 15f, p.text, false), 1);
                LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(a, 20);
                r.addView(tv, tl);
                boolean histMode = et.getText().toString().trim().length() == 0;
                Nv140UiKit.Ic up = Nv140UiKit.icon(a, histMode ? "close" : "arrow_ul", p.text2);
                up.pad = 0.3f;
                Nv140UiKit.press(up, p, 0, dp(a, 22));
                up.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    if (et.getText().toString().trim().length() == 0) {
                        java.util.List<String> l = ytHist(); l.remove(s); ytHistSave(l);
                        items.clear(); items.addAll(l); ((BaseAdapter) sug.getAdapter()).notifyDataSetChanged();
                    } else { et.setText(s + " "); et.setSelection(et.length()); }
                } });
                r.addView(up, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
                r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { et.setText(s); submitRef[0].run(); } });
                r.setLayoutParams(new AbsListView.LayoutParams(-1, dp(a, 48)));
                return r;
            }
        };
        sug.setAdapter(ad);
        body.addView(sug, new FrameLayout.LayoutParams(-1, -1));

        final Runnable submit = new Runnable() { public void run() {
            String s = et.getText().toString().trim();
            if (s.length() == 0) return;
            ytHistAdd(s);
            q[0] = s;
            hideKb(et);
            et.clearFocus();
            sug.setVisibility(View.GONE);
            results.setVisibility(View.VISIBLE);
            results.reload();
        }};
        submitRef[0] = submit;
        final int[] sgen = {0};
        final Runnable fetch = new Runnable() { public void run() {
            final String s = et.getText().toString().trim();
            final int g = ++sgen[0];
            if (s.length() == 0) { items.clear(); items.addAll(ytHist()); ad.notifyDataSetChanged(); return; }
            Nv140UiKit.bg(new Nv140UiKit.Job<Res<List<String>>>() { public Res<List<String>> run() { return Nv140YtApi.suggest(c, s); } },
                    new Nv140UiKit.Done<Res<List<String>>>() { public void on(Res<List<String>> r) {
                        if (g != sgen[0]) return;
                        items.clear();
                        if (r != null && r.ok && r.v != null) for (String x : r.v) if (x != null && items.size() < 12) items.add(x);
                        ad.notifyDataSetChanged();
                    }});
        }};
        et.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int cn, int af) {}
            public void onTextChanged(CharSequence s, int st, int bf, int cn) {}
            public void afterTextChanged(Editable e) {
                et.removeCallbacks(fetch);
                et.postDelayed(fetch, 250);
                clr.setVisibility(e.length() > 0 ? View.VISIBLE : View.INVISIBLE);
            }
        });
        clr.setVisibility(View.INVISIBLE);
        et.setOnFocusChangeListener(new View.OnFocusChangeListener() { public void onFocusChange(View v, boolean f) {
            if (f) { sug.setVisibility(View.VISIBLE); results.setVisibility(q[0] == null ? View.GONE : View.INVISIBLE); }
            else if (q[0] != null) { sug.setVisibility(View.GONE); results.setVisibility(View.VISIBLE); }
        }});
        et.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int id, KeyEvent e) {
                if (id == EditorInfo.IME_ACTION_SEARCH || (e != null && e.getKeyCode() == KeyEvent.KEYCODE_ENTER && e.getAction() == KeyEvent.ACTION_DOWN)) { submit.run(); return true; }
                return false;
            }
        });
        clr.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { et.setText(""); et.requestFocus(); showKb(et); } });
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { hideKb(et); h.pop(); } });
        items.addAll(ytHist()); ad.notifyDataSetChanged();
        et.post(new Runnable() { public void run() { et.requestFocus(); showKb(et); } });
        return col;
    }

    static void showKb(View v) {
        try { ((InputMethodManager) v.getContext().getSystemService(Context.INPUT_METHOD_SERVICE)).showSoftInput(v, InputMethodManager.SHOW_IMPLICIT); } catch (Throwable ignored) {}
    }
    static void hideKb(View v) {
        try { ((InputMethodManager) v.getContext().getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(v.getWindowToken(), 0); } catch (Throwable ignored) {}
    }

    // ================================================================== Channel page (returns the full page incl. back bar)
    // 1.04 vc41 (worker chan): real-YouTube style channel page lives in Nv140ChPage (header, tabs, chips, sheets).
    static View channel(final Host h, final String channelId) {
        return Nv140ChPage.build(h, channelId);
    }

    static void toggleSub(final Activity a, final Channel ch, final boolean on, final Runnable style) {
        final Context c = a.getApplicationContext();
        final boolean old = ch.subscribed;
        ch.subscribed = on;
        style.run();
        Nv140UiKit.bg(new Nv140UiKit.Job<Res<Boolean>>() { public Res<Boolean> run() { return Nv140YtApi.subscribe(c, ch.id, on); } },
                new Nv140UiKit.Done<Res<Boolean>>() { public void on(Res<Boolean> r) {
                    if (r == null || !r.ok) { ch.subscribed = old; style.run(); Nv140UiKit.toast(Nv140UiKit.f("yt140_failed", Nv140UiKit.errText(r))); }
                }});
    }

    // ================================================================== sign-in gate
    static View gate(final Host h, final Runnable signIn) {
        Activity a = h.act(); Nv140UiKit.Pal p = h.pal();
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        Nv177YtTheme.apply(col, p.bg, p.dark);   // r22 task 10: full theme imagery
        col.setClickable(true);
        col.setPadding(dp(a, 32), dp(a, 32), dp(a, 32), dp(a, 32));
        Nv140UiKit.Ic ic = Nv140UiKit.icon(a, "acct_o", p.text2);
        col.addView(ic, new LinearLayout.LayoutParams(dp(a, 72), dp(a, 72)));
        TextView tt = Nv140UiKit.tv(a, t("yt140_signin_t"), 20f, p.text, true);
        tt.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2); tl.topMargin = dp(a, 16);
        col.addView(tt, tl);
        TextView d = Nv140UiKit.tv(a, t("yt140_signin_d"), 14f, p.text2, false);
        d.setGravity(Gravity.CENTER);
        d.setLineSpacing(dp(a, 3), 1f);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-2, -2); dl.topMargin = dp(a, 10);
        col.addView(d, dl);
        TextView b = Nv140UiKit.tv(a, t("yt140_signin_b").toUpperCase(), 14f, p.dark ? 0xFF3EA6FF : 0xFF065FD4, true);
        b.setPadding(dp(a, 18), dp(a, 10), dp(a, 18), dp(a, 10));
        GradientDrawable_border(b, p.dark ? 0xFF3EA6FF : 0xFF065FD4, dp(a, 2));
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { signIn.run(); } });
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2); bl.topMargin = dp(a, 20);
        col.addView(b, bl);
        return col;
    }

    static void GradientDrawable_border(View v, int col, int r) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0x00000000);
        g.setStroke(Math.max(1, r / 2), col);
        g.setCornerRadius(r);
        v.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x22000000 | (col & 0xFFFFFF)), g, null));
        v.setClickable(true);
    }
}
