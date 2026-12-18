package com.novarion.app.nv;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import org.json.JSONObject;

/**
 * NovarioN 1.13 item 10 + 1.23 r22 task 13: 1-on-1 chat, IG DM style.
 * Header: avatar, name, active status, flag = pin chat, face = Listen Together room. No camera button.
 * Composer: + (song/photo/video/location), input, sticker, mic (voice), gallery; send replaces mic/gallery while typing.
 * History is local; polls every 5 s while open. Media/reactions ride the existing mailbox (Nv178ChatPure).
 */
public final class Nv113ChatAct extends Activity {
    static volatile String OPEN;

    static void open(Context c, String id, String name) {
        if (Nv137Guest.block(c, Nv137Guest.chat())) return;   // 1.00 vc37 guest
        Nv178Chat.captureLtMgr();   // r22 task 13: MainActivity is in front now; remember its LT manager
        try {
            Intent i = new Intent(c, Nv113ChatAct.class).putExtra("id", id).putExtra("name", name);
            if (!(c instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Throwable t) { Log.w(NvCtx.TAG, "113 open chat", t); }
    }

    static String t(String k) { return Nv105T.t(k); }

    static final int REQ_GALLERY = 1781, REQ_PHOTO = 1782, REQ_VIDEO = 1783, REQ_MIC = 1784;

    String peer, peerName;
    LinearLayout list;
    ScrollView sv;
    TextView status, flagBtn, micBtn, galBtn, sendBtn, recLabel;
    LinearLayout recBar;
    Nv112.Round face;
    EditText input;
    int page, card, fg, fg2, acc;
    int lastCount = -1, pollTick;
    MediaRecorder recorder;
    File recFile;
    long recStart;
    MediaPlayer player;
    String playingId;
    final Runnable listener = new Runnable() { public void run() { render(); } };
    final Runnable poll = new Runnable() { public void run() {
        NvUtil.MAIN.removeCallbacks(this);
        NvUtil.MAIN.postDelayed(this, 5000);
        if (++pollTick % 6 == 0) loadPeer();   // active status refresh ~30 s
        Nv114.SOC.execute(new Runnable() { public void run() { Nv113Chat.sync(); } });
    }};
    final Runnable recTick = new Runnable() { public void run() {
        if (recorder == null) return;
        int sec = (int) ((System.currentTimeMillis() - recStart) / 1000);
        recLabel.setText(Nv105T.f("ch178_rec", Nv178ChatPure.fmtDur(sec)));
        if (sec >= Nv178ChatPure.MAX_VOICE_SEC) { stopRec(true); return; }
        NvUtil.MAIN.postDelayed(this, 500);
    }};

    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Nv178Chat.init();
        try { NvCtx.init(this); } catch (Throwable ignored) {}
        peer = getIntent().getStringExtra("id");
        peerName = getIntent().getStringExtra("name");
        if (peer == null) { finish(); return; }
        if (peerName == null) peerName = "?";
        try { Nv113Chat.ensurePeer(peer, peerName); } catch (Throwable ignored) {}
        page = Nv110Lib.pageC(this); card = Nv110Lib.cardC(this); fg = Nv111.on(page); fg2 = Nv111.onV(page); acc = Nv110Lib.acc() | 0xFF000000;
        try {
            getWindow().setStatusBarColor(page); getWindow().setNavigationBarColor(page);
            getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            if (Nv111.lum(page) > 0.5f) getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        } catch (Throwable ignored) {}
        setContentView(build());
        render();
        loadPeer();
    }

    View build() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(page);
        root.setFitsSystemWindows(true);

        // ---- header: back, avatar, name + active status, flag (pin), face (Listen Together)
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(6), dp(8), dp(10), dp(8));
        TextView back = new TextView(this); back.setText("\u2039"); back.setTextSize(32f); back.setTextColor(fg); back.setPadding(dp(10), 0, dp(10), dp(4));
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        bar.addView(back);
        face = new Nv112.Round(this, false);
        face.forName = peerName;
        bar.addView(face, new LinearLayout.LayoutParams(dp(42), dp(42)));
        LinearLayout tx = new LinearLayout(this); tx.setOrientation(LinearLayout.VERTICAL);
        TextView n = new TextView(this); n.setText(peerName); n.setTextSize(17f); n.setTypeface(Typeface.DEFAULT_BOLD); n.setTextColor(fg); n.setSingleLine(true);
        tx.addView(n);
        status = new TextView(this); status.setTextSize(12.5f); status.setTextColor(fg2); status.setSingleLine(true); status.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tx.addView(status);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(10);
        bar.addView(tx, tl);
        View.OnClickListener prof153 = new View.OnClickListener() { public void onClick(View v) { Nv153AcctProf.open(Nv113ChatAct.this, peer, peerName); } };
        face.setOnClickListener(prof153); n.setOnClickListener(prof153);
        flagBtn = headerBtn("\u2691", t("ch178_pin"));
        flagBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { togglePin(); } });
        bar.addView(flagBtn);
        // r23 task 11: header icon = Dengar Bersama logo (group/headphones), not a smiley
        android.widget.ImageView lt = new android.widget.ImageView(this);
        lt.setContentDescription(t("ch178_lt"));
        lt.setPadding(dp(9), dp(9), dp(9), dp(9));
        try {
            int ic = getResources().getIdentifier("cx_group", "drawable", getPackageName());
            if (ic == 0) ic = getResources().getIdentifier("group", "drawable", getPackageName());
            if (ic != 0) { android.graphics.drawable.Drawable d = getDrawable(ic); if (d != null) { d = d.mutate(); d.setTint(fg); lt.setImageDrawable(d); } }
        } catch (Throwable ignored) {}
        lt.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { listenTogether(); } });
        bar.addView(lt, new LinearLayout.LayoutParams(dp(44), dp(44)));
        root.addView(bar);
        refreshFlag();

        sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(12), dp(8), dp(12), dp(8));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        // ---- composer: + , input, sticker, mic, gallery (send while typing)
        LinearLayout composer = new LinearLayout(this);
        composer.setOrientation(LinearLayout.VERTICAL);
        recBar = new LinearLayout(this);
        recBar.setGravity(Gravity.CENTER_VERTICAL);
        recBar.setPadding(dp(14), dp(8), dp(14), dp(2));
        recBar.setVisibility(View.GONE);
        recLabel = new TextView(this); recLabel.setTextColor(0xFFE53935); recLabel.setTextSize(14f); recLabel.setTypeface(Typeface.DEFAULT_BOLD);
        recBar.addView(recLabel, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView recCancel = new TextView(this); recCancel.setText("\u2715"); recCancel.setTextSize(18f); recCancel.setTextColor(fg2); recCancel.setPadding(dp(12), dp(4), dp(12), dp(4));
        recCancel.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { stopRec(false); } });
        recBar.addView(recCancel);
        TextView recSend = round("\u27A4", acc, Nv111.on(acc));
        recSend.setContentDescription(t("ch178_rec_send"));
        recSend.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { stopRec(true); } });
        recBar.addView(recSend, new LinearLayout.LayoutParams(dp(40), dp(40)));
        composer.addView(recBar);

        LinearLayout in = new LinearLayout(this);
        in.setGravity(Gravity.CENTER_VERTICAL);
        in.setPadding(dp(10), dp(8), dp(10), dp(10));
        TextView plus = round("+", card, acc);
        plus.setTextSize(24f);
        plus.setContentDescription(t("ch178_attach"));
        plus.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { attachSheet(); } });
        in.addView(plus, new LinearLayout.LayoutParams(dp(42), dp(42)));
        input = new EditText(this);
        input.setHint(t("ch113_type")); input.setTextColor(Nv111.on(card)); input.setHintTextColor(Nv111.onV(card));
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setMaxLines(5);
        input.setBackground(Nv110Lib.box(this, card, 22, Nv110Lib.lineC(this)));
        input.setPadding(dp(16), dp(10), dp(16), dp(10));
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(0, -2, 1f); il.leftMargin = dp(8); il.rightMargin = dp(4);
        in.addView(input, il);
        // r23 task 11: composer smiley removed -> location pin (sticker stays in the + picker chips)
        TextView sticker = iconBtn("\uD83D\uDCCD", t("ch178_loc"));
        sticker.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { locationSheet(); } });
        in.addView(sticker, new LinearLayout.LayoutParams(dp(40), dp(42)));
        micBtn = iconBtn("\uD83C\uDFA4", t("ch178_voice"));
        micBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { startRec(); } });
        in.addView(micBtn, new LinearLayout.LayoutParams(dp(40), dp(42)));
        galBtn = iconBtn("\uD83D\uDDBC\uFE0F", t("ch178_gallery"));
        galBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { pick(REQ_GALLERY, new String[]{"image/*", "video/*"}); } });
        in.addView(galBtn, new LinearLayout.LayoutParams(dp(40), dp(42)));
        sendBtn = round("\u27A4", acc, Nv111.on(acc));
        sendBtn.setVisibility(View.GONE);
        sendBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { sendText(); } });
        in.addView(sendBtn, new LinearLayout.LayoutParams(dp(42), dp(42)));
        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) {
                boolean has = s.toString().trim().length() > 0;
                sendBtn.setVisibility(has ? View.VISIBLE : View.GONE);
                micBtn.setVisibility(has ? View.GONE : View.VISIBLE);
                galBtn.setVisibility(has ? View.GONE : View.VISIBLE);
            }
        });
        composer.addView(in);
        root.addView(composer);
        Nv157Am.guard(this, root, composer);   // r6-am: muted -> notice instead of the composer
        return root;
    }

    TextView headerBtn(String s, String desc) {
        TextView b = new TextView(this); b.setText(s); b.setTextSize(23f); b.setTextColor(fg);
        b.setGravity(Gravity.CENTER); b.setPadding(dp(9), dp(6), dp(9), dp(6));
        b.setContentDescription(desc);
        return b;
    }

    TextView iconBtn(String s, String desc) {
        TextView b = new TextView(this); b.setText(s); b.setTextSize(20f); b.setTextColor(fg);
        b.setGravity(Gravity.CENTER); b.setContentDescription(desc);
        return b;
    }

    TextView round(String s, int bg, int col) {
        TextView b = new TextView(this); b.setText(s); b.setTextSize(18f); b.setTextColor(col); b.setGravity(Gravity.CENTER);
        GradientDrawable g = new Nv225Gd(); g.setShape(GradientDrawable.OVAL); g.setColor(bg); b.setBackground(g);
        return b;
    }

    void refreshFlag() {
        boolean pinned = false;
        try { pinned = Nv113Chat.isPinned(peer); } catch (Throwable ignored) {}
        flagBtn.setTextColor(pinned ? acc : fg2);
        flagBtn.setContentDescription(t(pinned ? "ch178_unpin" : "ch178_pin"));
    }

    void togglePin() {
        try {
            boolean now = Nv113Chat.togglePin(peer);
            refreshFlag();
            Toast.makeText(this, t(now ? "ch178_pinned" : "ch178_unpin"), Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {}
    }

    void loadPeer() {
        Nv114.SOC.execute(new Runnable() { public void run() {
            try {
                final Nv113Social.Prof p = Nv113Social.prof(peer);
                if (p == null) return;
                runOnUiThread(new Runnable() { public void run() {
                    face.bmp = p.bmp(); face.gold = "gold".equals(p.frame); face.online = p.online(); face.invalidate();
                    String s;
                    if (p.playing != null && p.playing.length() > 0 && p.online()) s = Nv105T.f("ch113_playing", p.playing);
                    else if (p.online()) s = t("ch113_online");
                    else if (p.seen > 0) s = Nv105T.f("ch178_active", ago(p.seen));
                    else s = t("ch178_offline");
                    status.setText(s);
                    status.setVisibility(View.VISIBLE);
                }});
            } catch (Throwable ignored) {}
        }});
    }

    static String ago(long at) {
        long m = Math.max(1, (System.currentTimeMillis() - at) / 60000L);
        if (m < 60) return m + "m";
        if (m < 1440) return (m / 60) + "h";
        return (m / 1440) + "d";
    }

    boolean nearBottom() {
        try {
            View child = sv.getChildAt(0);
            return child == null || sv.getScrollY() + sv.getHeight() >= child.getHeight() - dp(120);
        } catch (Throwable t) { return true; }
    }

    void render() {
        if (list == null) return;
        List<Nv113Chat.Msg> ms;
        try { ms = Nv113Chat.messages(peer); Nv113Chat.markRead(peer); Nv113.unread = Nv113.safeUnread() > 0; } catch (Throwable t) { return; }
        boolean scroll = nearBottom() || ms.size() != lastCount;
        lastCount = ms.size();
        list.removeAllViews();
        long lastDay = -1;
        for (final Nv113Chat.Msg m : ms) {
            long day = m.at / 86400000L;
            if (day != lastDay) {
                lastDay = day;
                TextView d = new TextView(this); d.setText(DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(m.at)));
                d.setTextSize(12f); d.setTextColor(fg2); d.setGravity(Gravity.CENTER); d.setPadding(0, dp(10), 0, dp(6));
                list.addView(d, new LinearLayout.LayoutParams(-1, -2));
            }
            View b = bubbleWrap(m);
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2);
            bl.gravity = m.mine ? Gravity.END : Gravity.START;
            bl.topMargin = dp(3); bl.bottomMargin = dp(3);
            if (m.mine) bl.leftMargin = dp(48); else bl.rightMargin = dp(48);
            list.addView(b, bl);
        }
        if (scroll) sv.post(new Runnable() { public void run() { sv.fullScroll(View.FOCUS_DOWN); } });
    }

    /** Bubble + reaction pill under its corner. Long-press = react sheet, double-tap = heart. */
    View bubbleWrap(final Nv113Chat.Msg m) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        // r24 task 7: fixed bubble width per kind — interaction/reaction/render can
        // never re-measure and squash (gepeng) photo/video/song/message bubbles.
        String kind0 = Nv178ChatPure.envKind(m.song);
        boolean song0 = m.song != null && m.song.length() > 0 && kind0.length() == 0;
        int screenDp = Math.round(getResources().getDisplayMetrics().widthPixels
                / getResources().getDisplayMetrics().density);
        int bw = dp(Nv180Pure.chatBubbleDp(kind0, song0, screenDp));
        View b = bubble(m);
        boolean fixedW = song0 || Nv178ChatPure.isMediaKind(kind0) || "loc".equals(kind0);
        wrap.addView(b, new LinearLayout.LayoutParams(fixedW ? bw : -2, -2));
        if (!fixedW) b.setMinimumWidth(dp(72));
        String reacts = (m.reactMine == null ? "" : m.reactMine) + (m.reactPeer == null ? "" : m.reactPeer);
        if (reacts.length() > 0) {
            TextView pill = new TextView(this);
            pill.setText(reacts); pill.setTextSize(13f);
            pill.setPadding(dp(7), dp(1), dp(7), dp(2));
            GradientDrawable g = new Nv225Gd(); g.setColor(card); g.setCornerRadius(dp(11));
            g.setStroke(dp(1), Nv110Lib.lineC(this));
            pill.setBackground(g);
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-2, -2);
            pl.gravity = m.mine ? Gravity.END : Gravity.START;
            pl.topMargin = dp(2);   // r23: no negative overlap squashing media bubbles
            if (m.mine) pl.rightMargin = dp(8); else pl.leftMargin = dp(8);
            wrap.addView(pill, pl);
        } else {
            // reserve the reaction row height always: adding a reaction must not
            // change the bubble's measured size (gepeng on interaction)
            View spacer = new View(this);
            wrap.addView(spacer, new LinearLayout.LayoutParams(1, dp(4)));
        }
        View.OnLongClickListener hold = new View.OnLongClickListener() {
            public boolean onLongClick(View v) { reactSheet(m); return true; }
        };
        setHold(b, hold);
        final long[] lastTap = {0};
        // r24 task 7: ONE tap handler for the whole bubble (children no longer compete):
        // song card tap anywhere = play immediately; photo/video = fullscreen preview;
        // voice = toggle; location = maps; text double-tap = heart.
        View.OnClickListener tapAll = new View.OnClickListener() {
            public void onClick(View v) {
                String kind = Nv178ChatPure.envKind(m.song);
                if (m.song != null && m.song.length() > 0 && kind.length() == 0) { Nv113Chat.play(m.song); return; }
                if (Nv178ChatPure.isMediaKind(kind) && !"voice".equals(kind)) { openMedia(m, kind); return; }
                if ("voice".equals(kind)) { toggleVoice(m, Nv178Chat.findMedia(Nv113ChatAct.this, m.id), null); return; }
                if ("loc".equals(kind)) { openLoc(m); return; }
                long now = System.currentTimeMillis();
                if (now - lastTap[0] < 350) doReact(m, "\u2764\uFE0F");
                lastTap[0] = now;
            }
        };
        setTap(b, tapAll);
        return wrap;
    }

    void setTap(View v, View.OnClickListener l) {
        v.setClickable(true);
        v.setOnClickListener(l);
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) setTap(g.getChildAt(i), l);
        }
    }

    void openMedia(Nv113Chat.Msg m, String kind) {
        try {
            org.json.JSONObject e = new org.json.JSONObject(m.song);
            String lp = e.optString("lp");
            java.io.File localOrig = lp != null && lp.length() > 0 ? new java.io.File(lp) : null;
            if (localOrig != null && localOrig.exists() && m.mine) { viewVideo(localOrig, m); return; }
            java.io.File f = Nv178Chat.findMedia(this, m.id);
            if (f == null) return;
            if ("img".equals(kind) || "vidprev".equals(kind)) viewPhoto(f, "vidprev".equals(kind) && !m.mine, m);
            else viewVideo(f, m);
        } catch (Throwable ignored) {}
    }

    void openLoc(Nv113Chat.Msg m) {
        try {
            org.json.JSONObject e = new org.json.JSONObject(m.song);
            double lat = e.optDouble("lat"), lng = e.optDouble("lng");
            String q = Nv178ChatPure.latLngOk(lat, lng) ? lat + "," + lng : Uri.encode(e.optString("t"));
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + q))); }
            catch (Throwable t) { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=" + q))); }
        } catch (Throwable ignored) {}
    }

    void setHold(View v, View.OnLongClickListener l) {
        v.setOnLongClickListener(l);
        if (v instanceof LinearLayout || v instanceof FrameLayout) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) setHold(g.getChildAt(i), l);
        }
    }

    View bubble(final Nv113Chat.Msg m) {
        String kind = Nv178ChatPure.envKind(m.song);
        boolean sticker = kind.length() == 0 && (m.song == null || m.song.length() == 0) && Nv178ChatPure.isStickerText(m.text);
        int bg = m.mine ? acc : card, col = Nv111.on(bg), col2 = Nv111.onV(bg);
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        boolean media = Nv178ChatPure.isMediaKind(kind);
        b.setPadding(media ? dp(4) : dp(12), media ? dp(4) : dp(8), media ? dp(4) : dp(12), dp(6));
        if (!sticker) {
            GradientDrawable g = new Nv225Gd(); g.setColor(bg); g.setCornerRadius(dp(18));
            b.setBackground(g);
        }
        if (media) mediaBubble(b, m, kind, col, col2);
        else if ("loc".equals(kind)) locBubble(b, m, col, col2);
        else if (m.song != null && m.song.length() > 0 && kind.length() == 0) songBubble(b, m, col, col2);
        if (m.text != null && m.text.length() > 0 && !"loc".equals(kind)) {
            TextView tx = new TextView(this);
            tx.setText(m.text);
            tx.setTextSize(sticker ? 44f : 15.5f);
            tx.setTextColor(col);
            if (media) tx.setPadding(dp(8), dp(5), dp(8), 0);
            b.addView(tx);
        }
        TextView tm = new TextView(this);
        tm.setText(DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(m.at)) + (m.mine ? "  \u2713" : ""));
        tm.setTextSize(10.5f); tm.setTextColor(sticker ? fg2 : col2); tm.setGravity(Gravity.END);
        if (media) tm.setPadding(0, dp(2), dp(8), 0);
        b.addView(tm, new LinearLayout.LayoutParams(-1, -2));
        return b;
    }

    void songBubble(LinearLayout b, final Nv113Chat.Msg m, int col, int col2) {
        try {
            JSONObject s = new JSONObject(m.song);
            LinearLayout sc = new LinearLayout(this);
            sc.setGravity(Gravity.CENTER_VERTICAL);
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setClipToOutline(true);
            GradientDrawable ig = new Nv225Gd(); ig.setCornerRadius(dp(10)); ig.setColor(0x33000000); iv.setBackground(ig);
            String th = s.optString("th");
            NvUtil.image(iv, th.length() > 0 ? th : "https://i.ytimg.com/vi/" + s.optString("i") + "/hqdefault.jpg", dp(80));
            sc.addView(iv, new LinearLayout.LayoutParams(dp(72), dp(72)));
            LinearLayout st = new LinearLayout(this); st.setOrientation(LinearLayout.VERTICAL);
            TextView ti = new TextView(this); ti.setText(s.optString("t")); ti.setTextSize(15f); ti.setTypeface(Typeface.DEFAULT_BOLD); ti.setTextColor(col); ti.setMaxLines(2);
            st.addView(ti);
            TextView ar = new TextView(this); ar.setText(s.optString("a")); ar.setTextSize(12.5f); ar.setTextColor(col2); ar.setSingleLine(true);
            st.addView(ar);
            TextView pl = new TextView(this); pl.setText("\u25B6  " + t("ch113_play")); pl.setTextSize(12f); pl.setTextColor(col); pl.setPadding(0, dp(3), 0, 0);
            st.addView(pl);
            LinearLayout.LayoutParams stl = new LinearLayout.LayoutParams(dp(170), -2); stl.leftMargin = dp(10);
            sc.addView(st, stl);
            b.addView(sc);   // r24: tap anywhere on bubble plays (bubbleWrap tapAll)
        } catch (Throwable ignored) {}
    }

    void mediaBubble(LinearLayout b, final Nv113Chat.Msg m, String kind, int col, int col2) {
        JSONObject e;
        try { e = new JSONObject(m.song); } catch (Throwable t) { return; }
        final int dur = e.optInt("dur");
        final File f = Nv178Chat.findMedia(this, m.id);
        if ("voice".equals(kind)) {
            // r23 task 11: redesigned voice bubble — round play button, waveform, duration
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(4), dp(4), dp(10), dp(4));
            row.setMinimumWidth(dp(190));
            final TextView play = new TextView(this);
            play.setText(m.id.equals(playingId) ? "\u23F8" : "\u25B6");
            play.setTextSize(17f); play.setTextColor(Nv111.on(acc)); play.setGravity(Gravity.CENTER);
            GradientDrawable pg = new Nv225Gd(); pg.setShape(GradientDrawable.OVAL); pg.setColor(acc);
            play.setBackground(pg);
            row.addView(play, new LinearLayout.LayoutParams(dp(40), dp(40)));
            TextView bars = new TextView(this);
            bars.setText(waveform(m.id)); bars.setTextSize(14f); bars.setTextColor(col);
            bars.setPadding(dp(10), 0, dp(6), 0);
            row.addView(bars, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView d = new TextView(this);
            d.setText(Nv178ChatPure.fmtDur(dur)); d.setTextSize(12.5f); d.setTextColor(col2);
            row.addView(d);
            b.addView(row);   // r24: unified bubble tap toggles voice
            return;
        }
        // photo / video / video preview: thumbnail, tap opens
        FrameLayout fr = new FrameLayout(this);
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        int w = e.optInt("w"), h = e.optInt("h");
        // r24 task 7: real bitmap aspect wins over envelope w/h (mismatch = gepeng)
        if (f != null && ("img".equals(kind) || "vidprev".equals(kind))) {
            try {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(f.getAbsolutePath(), o);
                if (o.outWidth > 0 && o.outHeight > 0) { w = o.outWidth; h = o.outHeight; }
            } catch (Throwable ignored) {}
        }
        int[] psz = Nv180Pure.mediaSize(w, h, dp(220), dp(300));
        int vw = psz[0], vh = psz[1];
        if (f != null && ("img".equals(kind) || "vidprev".equals(kind))) {
            Bitmap bm = BitmapFactory.decodeFile(f.getAbsolutePath());
            if (bm != null) iv.setImageBitmap(bm);
        } else if (f != null && "vid".equals(kind)) {
            try {
                MediaMetadataRetriever r = new MediaMetadataRetriever();
                r.setDataSource(f.getAbsolutePath());
                Bitmap bm = r.getFrameAtTime(0);
                if (bm != null) iv.setImageBitmap(bm);
                r.release();
            } catch (Throwable ignored) {}
        }
        GradientDrawable ig = new Nv225Gd(); ig.setCornerRadius(dp(14)); ig.setColor(0x33000000); iv.setBackground(ig);
        iv.setClipToOutline(true);
        fr.addView(iv, new FrameLayout.LayoutParams(vw, vh));
        if (!"img".equals(kind)) {
            TextView play = new TextView(this);
            play.setText("\u25B6"); play.setTextSize(30f); play.setTextColor(0xFFFFFFFF); play.setGravity(Gravity.CENTER);
            GradientDrawable pg = new Nv225Gd(); pg.setShape(GradientDrawable.OVAL); pg.setColor(0x66000000);
            play.setBackground(pg);
            FrameLayout.LayoutParams pl = new FrameLayout.LayoutParams(dp(56), dp(56), Gravity.CENTER);
            fr.addView(play, pl);
            TextView d = new TextView(this);
            d.setText(Nv178ChatPure.fmtDur(dur)); d.setTextSize(12f); d.setTextColor(0xFFFFFFFF);
            d.setPadding(dp(8), dp(2), dp(8), dp(2));
            GradientDrawable dg = new Nv225Gd(); dg.setColor(0x66000000); dg.setCornerRadius(dp(9));
            d.setBackground(dg);
            FrameLayout.LayoutParams dl = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
            dl.rightMargin = dp(8); dl.bottomMargin = dp(8);
            fr.addView(d, dl);
        }
        final String lp = e.optString("lp");
        final java.io.File localOrig = lp != null && lp.length() > 0 ? new java.io.File(lp) : null;
        final boolean hasLocal = localOrig != null && localOrig.exists();
        b.addView(fr);   // r24: tap anywhere = fullscreen preview (bubbleWrap tapAll)
        if ("vidprev".equals(kind) && Nv179Pure.vidPreviewNote(m.mine, hasLocal)) {
            TextView note = new TextView(this);
            note.setText(t("ch178_vid_prev")); note.setTextSize(11.5f); note.setTextColor(col2);
            note.setPadding(dp(8), dp(5), dp(8), 0); note.setMaxWidth(vw);
            b.addView(note);
        }
    }

    static String waveform(String seed) {
        String[] bars = {"\u2581", "\u2582", "\u2583", "\u2585", "\u2587", "\u2585", "\u2583"};
        StringBuilder sb = new StringBuilder();
        int x = seed == null ? 7 : seed.hashCode();
        for (int i = 0; i < 18; i++) { x = x * 31 + i; sb.append(bars[Math.abs(x) % bars.length]); }
        return sb.toString();
    }

    void locBubble(LinearLayout b, final Nv113Chat.Msg m, int col, int col2) {
        try {
            final JSONObject e = new JSONObject(m.song);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView pin = new TextView(this); pin.setText("\uD83D\uDCCD"); pin.setTextSize(26f);
            row.addView(pin);
            LinearLayout st = new LinearLayout(this); st.setOrientation(LinearLayout.VERTICAL);
            TextView lab = new TextView(this);
            lab.setText(e.optString("t")); lab.setTextSize(15f); lab.setTypeface(Typeface.DEFAULT_BOLD); lab.setTextColor(col); lab.setMaxLines(2);
            st.addView(lab);
            TextView sub = new TextView(this);
            double lat = e.optDouble("lat"), lng = e.optDouble("lng");
            sub.setText(Nv178ChatPure.latLngOk(lat, lng)
                    ? String.format(java.util.Locale.US, "%.5f, %.5f", lat, lng) : t("ch178_loc_open"));
            sub.setTextSize(12.5f); sub.setTextColor(col2);
            st.addView(sub);
            LinearLayout.LayoutParams stl = new LinearLayout.LayoutParams(dp(180), -2); stl.leftMargin = dp(8);
            row.addView(st, stl);
            // r24: unified bubble tap opens maps
            b.addView(row);
        } catch (Throwable ignored) {}
    }

    // r26: WhatsApp-style preview header (back, avatar, sender + time) with ONE
    // round download button at the top-right. Replaces the r25 big bottom pill.
    View downloadBtn(final File f, final boolean video) {
        TextView b = new TextView(this);
        b.setText("\u2193");
        b.setTextColor(0xFFFFFFFF); b.setTextSize(21f);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        b.setGravity(Gravity.CENTER);
        GradientDrawable g = new Nv225Gd();
        g.setShape(GradientDrawable.OVAL); g.setColor(0x33FFFFFF);
        b.setBackground(g);
        b.setContentDescription(Nv181Dl.t("ch181_save"));
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            new Thread(new Runnable() { public void run() {
                String msg;
                try { Nv181Dl.saveFileToGallery(Nv113ChatAct.this, f, video); msg = Nv181Dl.t("dl181_saved"); }
                catch (Throwable e) { Log.w(NvCtx.TAG, "182 chat save", e); msg = Nv181Dl.t("dl181_fail"); }
                final String m = msg;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    Toast.makeText(Nv113ChatAct.this, m, Toast.LENGTH_SHORT).show();
                }});
            }}, "nv182-chatsave").start();
        }});
        return b;
    }

    String previewWhen(long at) {
        String time = DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(at));
        int k = Nv182Pure.dayKind(at, System.currentTimeMillis());
        if (k == 0) return Nv181Dl.t("ch182_today") + " " + time;
        if (k == 1) return Nv181Dl.t("ch182_yesterday") + " " + time;
        return DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(at)) + " " + time;
    }

    /** Header overlay: back arrow, avatar, sender name + sent time, download top-right. */
    View previewHeader(final Nv113Chat.Msg m, final File f, final boolean video,
                       final Dialog[] dlg) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(4), dp(10), dp(12), dp(10));
        bar.setBackgroundColor(0x66000000);
        bar.setClickable(true);   // taps on the header must not reach the media zoom layer
        TextView back = new TextView(this);
        back.setText("\u2039"); back.setTextSize(32f); back.setTextColor(0xFFFFFFFF);
        back.setGravity(Gravity.CENTER);
        back.setContentDescription(t("sd_close"));
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            if (dlg[0] != null) dlg[0].dismiss();
        }});
        bar.addView(back, new LinearLayout.LayoutParams(dp(44), dp(44)));
        Nv112.Round av = new Nv112.Round(this, false);
        if (m == null || !m.mine) av.forName = peerName;
        bar.addView(av, new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout tx = new LinearLayout(this); tx.setOrientation(LinearLayout.VERTICAL);
        TextView n = new TextView(this);
        n.setText(Nv182Pure.senderName(m != null && m.mine, peerName, Nv181Dl.t("ch182_you")));
        n.setTextSize(16.5f); n.setTypeface(Typeface.DEFAULT_BOLD); n.setTextColor(0xFFFFFFFF);
        n.setSingleLine(true); n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tx.addView(n);
        TextView w = new TextView(this);
        w.setText(m != null ? previewWhen(m.at) : "");
        w.setTextSize(12.5f); w.setTextColor(0xCCFFFFFF); w.setSingleLine(true);
        tx.addView(w);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
        tl.leftMargin = dp(10);
        bar.addView(tx, tl);
        if (Nv182Pure.downloadVisible(f != null && f.exists(), f != null ? f.length() : 0)) {
            bar.addView(downloadBtn(f, video), new LinearLayout.LayoutParams(dp(44), dp(44)));
        }
        return bar;
    }

    /** r27 root cause of the top-quarter preview (r26): AlertDialog.setView puts the
     *  custom root inside its panel with wrap-content height, so the MATCH_PARENT media
     *  measured to its intrinsic size and floated at the top. Fix: plain Dialog (no
     *  panel), root + window sized explicitly in REAL display px (Nv183Pure.previewSize;
     *  display-size % changes density only, never px, so 85/100/125/150% all match),
     *  gravity TOP|LEFT at 0,0, re-applied after show and on the next frame. */
    void showFullscreen(Dialog d, final FrameLayout root) {
        try {
            android.view.Window win = d.getWindow();
            if (win != null) {
                win.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xFF000000));
                win.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                win.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
                if (android.os.Build.VERSION.SDK_INT >= 28)
                    win.getAttributes().layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            }
        } catch (Throwable e) { Log.w(NvCtx.TAG, "183 fullscreen pre", e); }
        d.show();
        applyPreviewSize(d, root);
        root.post(new Runnable() { public void run() { applyPreviewSize(d, root); } });
    }
    void applyPreviewSize(Dialog d, FrameLayout root) {
        try {
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            android.graphics.Point real = new android.graphics.Point();
            try {
                android.view.WindowManager wm = (android.view.WindowManager) getSystemService(WINDOW_SERVICE);
                if (wm != null) wm.getDefaultDisplay().getRealSize(real);
            } catch (Throwable ignored) {}
            int[] sz = Nv183Pure.previewSize(real.x, real.y, dm.widthPixels, dm.heightPixels);
            root.setLayoutParams(new FrameLayout.LayoutParams(sz[0], sz[1]));
            android.view.Window win = d.getWindow();
            if (win != null) {
                WindowManager.LayoutParams lp = win.getAttributes();
                lp.width = sz[0]; lp.height = sz[1]; lp.x = 0; lp.y = 0;
                lp.gravity = Gravity.TOP | Gravity.LEFT;
                win.setAttributes(lp);
                win.setLayout(sz[0], sz[1]);
            }
            root.requestLayout();
        } catch (Throwable e) { Log.w(NvCtx.TAG, "183 fullscreen", e); }
    }
    Dialog previewDialog(FrameLayout root) {
        Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        d.setContentView(root, new FrameLayout.LayoutParams(-1, -1));
        return d;
    }

    /** Pinch/pan/double-tap zoom applied as scale+translation on the media view. */
    View.OnTouchListener zoomTouch(final View media, final Runnable singleTap) {
        final float[] zoom = {1f}, panX = {0f}, panY = {0f}, lastX = {0f}, lastY = {0f};
        final long[] lastTap = {0};
        final android.view.ScaleGestureDetector sgd = new android.view.ScaleGestureDetector(this,
                new android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override public boolean onScale(android.view.ScaleGestureDetector d) {
                        zoom[0] = Nv181Pure.zoomClamp(zoom[0] * d.getScaleFactor());   // r29: r27 sensitivity restored (r28 +10% was jumpy)
                        applyZoom(media, zoom, panX, panY);
                        return true;
                    }
                });
        return new View.OnTouchListener() {
            public boolean onTouch(View v, android.view.MotionEvent e) {
                sgd.onTouchEvent(e);
                switch (e.getActionMasked()) {
                    case android.view.MotionEvent.ACTION_DOWN:
                        lastX[0] = e.getX(); lastY[0] = e.getY();
                        break;
                    case android.view.MotionEvent.ACTION_MOVE:
                        if (e.getPointerCount() == 1 && zoom[0] > 1.01f && !sgd.isInProgress()) {
                            panX[0] += e.getX() - lastX[0];
                            panY[0] += e.getY() - lastY[0];
                            applyZoom(media, zoom, panX, panY);
                        }
                        lastX[0] = e.getX(); lastY[0] = e.getY();
                        break;
                    case android.view.MotionEvent.ACTION_UP: {
                        long now = android.os.SystemClock.uptimeMillis();
                        if (now - lastTap[0] < 320) {
                            zoom[0] = Nv181Pure.doubleTapZoom(zoom[0]);
                            if (zoom[0] == 1f) { panX[0] = 0f; panY[0] = 0f; }
                            applyZoom(media, zoom, panX, panY);
                            lastTap[0] = 0;
                        } else {
                            lastTap[0] = now;
                            if (zoom[0] <= 1.01f && singleTap != null) {
                                final long tapAt = now;
                                NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                                    if (lastTap[0] == tapAt && zoom[0] <= 1.01f) singleTap.run();
                                }}, 340);
                            }
                        }
                        break;
                    }
                }
                return true;
            }
        };
    }
    void applyZoom(View media, float[] zoom, float[] panX, float[] panY) {
        panX[0] = Nv181Pure.panClamp(panX[0], zoom[0], Math.max(1, media.getWidth()));
        panY[0] = Nv181Pure.panClamp(panY[0], zoom[0], Math.max(1, media.getHeight()));
        media.setScaleX(zoom[0]); media.setScaleY(zoom[0]);
        media.setTranslationX(panX[0]); media.setTranslationY(panY[0]);
    }

    void viewPhoto(final File f, boolean vidPreview, final Nv113Chat.Msg m) {
        // r26: fullscreen like WhatsApp — black, photo centred full width, header
        // (sender + time) on top, one download button top-right; pinch zoom kept.
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Bitmap bm = BitmapFactory.decodeFile(f.getAbsolutePath());
        if (bm != null) iv.setImageBitmap(bm);
        root.addView(iv, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        if (vidPreview) {
            TextView note = new TextView(this);
            note.setText(t("ch178_vid_prev")); note.setTextColor(0xFFFFFFFF); note.setTextSize(13f);
            note.setGravity(Gravity.CENTER); note.setPadding(dp(16), dp(10), dp(16), dp(10));
            note.setBackgroundColor(0x88000000);
            FrameLayout.LayoutParams nl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
            nl.bottomMargin = dp(28);
            root.addView(note, nl);
        }
        final Dialog[] dlg = new Dialog[1];
        final View header = previewHeader(m, f, false, dlg);
        root.addView(header, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        final Dialog d = previewDialog(root);
        dlg[0] = d;
        root.setOnTouchListener(zoomTouch(iv, new Runnable() { public void run() {
            header.setVisibility(header.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
        }}));
        showFullscreen(d, root);
    }

    void viewVideo(final File f, final Nv113Chat.Msg m) {
        // r26: fullscreen like WhatsApp — black, video centred full width, header
        // (sender + time) on top, one download button top-right; pinch zoom kept.
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        final VideoView vv = new VideoView(this);
        // r29: capture the real MediaPlayer for exact seeking (VideoView.seekTo
        // alone restarted from the beginning on tap-to-middle for Nova).
        final android.media.MediaPlayer[] mpRef = new android.media.MediaPlayer[1];
        vv.setOnPreparedListener(new android.media.MediaPlayer.OnPreparedListener() {
            public void onPrepared(android.media.MediaPlayer mp) { mpRef[0] = mp; }
        });
        vv.setVideoPath(f.getAbsolutePath());
        root.addView(vv, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        final Dialog[] dlg = new Dialog[1];
        final View header = previewHeader(m, f, true, dlg);
        root.addView(header, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        final Dialog d = previewDialog(root);
        dlg[0] = d;
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface di) { vv.stopPlayback(); }
        });
        // r28 S2: own seek bar (the MediaController never showed: zoomTouch eats the
        // touches). Bottom overlay: play/pause, current time, scrub bar, duration.
        // It is clickable itself, so scrubbing never reaches the zoom layer.
        final View seekBar = videoSeekBar(vv, mpRef);
        FrameLayout.LayoutParams sbl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        sbl.bottomMargin = dp(18); sbl.leftMargin = dp(10); sbl.rightMargin = dp(10);
        root.addView(seekBar, sbl);
        // r25 task 3 kept: pinch zoom on the video surface, tap = play/pause
        vv.setOnTouchListener(zoomTouch(vv, new Runnable() { public void run() {
            try { if (vv.isPlaying()) vv.pause(); else vv.start(); } catch (Throwable ignored) {}
        }}));
        showFullscreen(d, root);
        vv.start();
    }

    /** r28 S2 + r29: fullscreen video seek bar — tap/drag anywhere on the track
     *  seeks to exactly that position (middle = middle), live while scrubbing. */
    View videoSeekBar(final VideoView vv, final android.media.MediaPlayer[] mpRef) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(10), dp(6), dp(12), dp(6));
        GradientDrawable bg = new Nv225Gd();
        bg.setCornerRadius(dp(24)); bg.setColor(0x99000000);
        bar.setBackground(bg);
        bar.setClickable(true);   // scrub touches must not reach the zoom layer
        final TextView pp = new TextView(this);
        pp.setText("\u23F8"); pp.setTextColor(0xFFFFFFFF); pp.setTextSize(19f);
        pp.setGravity(Gravity.CENTER);
        bar.addView(pp, new LinearLayout.LayoutParams(dp(42), dp(42)));
        final TextView cur = new TextView(this);
        cur.setText("0:00"); cur.setTextColor(0xFFFFFFFF); cur.setTextSize(12.5f);
        bar.addView(cur, new LinearLayout.LayoutParams(-2, -2));
        final SeekBar sb = new SeekBar(this);
        sb.setMax(1000);
        sb.setPadding(dp(8), dp(16), dp(8), dp(16));   // r29: fat touch target
        try {
            sb.setProgressTintList(android.content.res.ColorStateList.valueOf(0xFF3DF5C4));
            sb.setThumbTintList(android.content.res.ColorStateList.valueOf(0xFF3DF5C4));
        } catch (Throwable ignored) {}
        LinearLayout.LayoutParams sbl2 = new LinearLayout.LayoutParams(0, -2, 1f);
        sbl2.leftMargin = dp(6); sbl2.rightMargin = dp(6);
        bar.addView(sb, sbl2);
        final TextView tot = new TextView(this);
        tot.setText("0:00"); tot.setTextColor(0xCCFFFFFF); tot.setTextSize(12.5f);
        bar.addView(tot, new LinearLayout.LayoutParams(-2, -2));
        final boolean[] scrubbing = {false}, wasPlaying = {false};
        final long[] lastScrubSeek = {0}, seekGuardUntil = {0};
        // r29 exact seek: MediaPlayer.SEEK_CLOSEST lands on the requested ms
        // (sync-sample seeking could snap back toward the start).
        pp.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try { if (vv.isPlaying()) vv.pause(); else vv.start(); } catch (Throwable ignored) {}
        }});
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            void seekNow(int p) {
                try {
                    int dur = mpRef[0] != null ? mpRef[0].getDuration() : vv.getDuration();
                    if (dur <= 0) return;
                    int ms = Nv185Pure.seekTargetMs(p, dur);
                    seekGuardUntil[0] = android.os.SystemClock.uptimeMillis() + 700;
                    if (mpRef[0] != null) mpRef[0].seekTo(ms, android.media.MediaPlayer.SEEK_CLOSEST);
                    else vv.seekTo(ms);
                    cur.setText(Nv184Pure.mmss(ms));
                } catch (Throwable ignored) {}
            }
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                if (!fromUser) return;
                int dur = 0;
                try { dur = mpRef[0] != null ? mpRef[0].getDuration() : vv.getDuration(); } catch (Throwable ignored) {}
                cur.setText(Nv184Pure.mmss(Nv185Pure.seekTargetMs(p, dur)));
                // live scrub: the frame follows the finger (throttled)
                long now = android.os.SystemClock.uptimeMillis();
                if (scrubbing[0] && Nv185Pure.scrubSeekDue(lastScrubSeek[0], now)) {
                    lastScrubSeek[0] = now;
                    seekNow(p);
                }
            }
            public void onStartTrackingTouch(SeekBar s) {
                scrubbing[0] = true;
                try { wasPlaying[0] = vv.isPlaying(); if (wasPlaying[0]) vv.pause(); } catch (Throwable ignored) {}
            }
            public void onStopTrackingTouch(SeekBar s) {
                scrubbing[0] = false;
                seekNow(s.getProgress());   // tap-to-middle lands in the middle
                if (wasPlaying[0]) { try { vv.start(); } catch (Throwable ignored) {} }
                wasPlaying[0] = false;
            }
        });
        final Runnable tick = new Runnable() {
            public void run() {
                try {
                    if (!bar.isShown()) return;   // dialog dismissed: stop updating
                    int dur = vv.getDuration(), pos = vv.getCurrentPosition();
                    if (dur > 0) {
                        tot.setText(Nv184Pure.mmss(dur));
                        if (!scrubbing[0] && android.os.SystemClock.uptimeMillis() >= seekGuardUntil[0]) {
                            sb.setProgress(Nv184Pure.seekProgress(pos, dur));
                            cur.setText(Nv184Pure.mmss(pos));
                        }
                    }
                    pp.setText(vv.isPlaying() ? "\u23F8" : "\u25B6");
                } catch (Throwable ignored) {}
                NvUtil.MAIN.postDelayed(this, 250);
            }
        };
        NvUtil.MAIN.postDelayed(tick, 250);
        return bar;
    }

    void toggleVoice(final Nv113Chat.Msg m, File f, final TextView play) {
        try {
            if (m.id.equals(playingId) && player != null) { stopPlayer(); if (play != null) play.setText("\u25B6"); render(); return; }
            stopPlayer();
            if (f == null || !f.exists() || f.length() == 0) {
                Toast.makeText(this, t("ch178_media_fail"), Toast.LENGTH_SHORT).show(); return;
            }
            player = new MediaPlayer();
            try { player.setAudioAttributes(new android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH).build()); } catch (Throwable ignored) {}
            java.io.FileInputStream fis = new java.io.FileInputStream(f);
            try { player.setDataSource(fis.getFD()); } finally { try { fis.close(); } catch (Throwable ignored) {} }
            playingId = m.id;
            if (play != null) play.setText("\u23F8");
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                public void onCompletion(MediaPlayer mp) { stopPlayer(); render(); }
            });
            player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                public boolean onError(MediaPlayer mp, int what, int extra) {
                    Log.w(NvCtx.TAG, "179 voice err " + what + "/" + extra);
                    stopPlayer(); if (play != null) play.setText("\u25B6");
                    Toast.makeText(Nv113ChatAct.this, t("ch178_media_fail"), Toast.LENGTH_SHORT).show();
                    return true;
                }
            });
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                public void onPrepared(MediaPlayer mp) { try { mp.start(); } catch (Throwable ignored) {} }
            });
            player.prepareAsync();
        } catch (Throwable t) {
            Log.w(NvCtx.TAG, "178 voice play", t); stopPlayer(); if (play != null) play.setText("\u25B6");
            Toast.makeText(this, t("ch178_media_fail"), Toast.LENGTH_SHORT).show();
        }
    }

    void stopPlayer() {
        if (player != null) try { player.stop(); player.release(); } catch (Throwable ignored) {}
        player = null; playingId = null;
    }

    // ------------------------------------------------------------------ sheets
    void reactSheet(final Nv113Chat.Msg m) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setPadding(dp(8), dp(12), dp(8), dp(4));
        final AlertDialog[] dlg = new AlertDialog[1];
        for (final String e : Nv178ChatPure.REACTIONS) {
            TextView b = new TextView(this);
            b.setText(e); b.setTextSize(28f); b.setGravity(Gravity.CENTER); b.setPadding(dp(7), dp(4), dp(7), dp(4));
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { if (dlg[0] != null) dlg[0].dismiss(); doReact(m, e); }
            });
            row.addView(b);
        }
        col.addView(row);
        if (m.text != null && m.text.length() > 0) col.addView(sheetItem(t("ch178_copy"), new View.OnClickListener() {
            public void onClick(View v) {
                if (dlg[0] != null) dlg[0].dismiss();
                try {
                    ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("NovarioN", m.text));
                } catch (Throwable ignored) {}
            }
        }));
        if (m.mine) col.addView(sheetItem(t("ch113_del"), new View.OnClickListener() {
            public void onClick(View v) { if (dlg[0] != null) dlg[0].dismiss(); askDelete(m); }
        }));
        dlg[0] = new AlertDialog.Builder(this).setView(col).show();
    }

    TextView sheetItem(String s, View.OnClickListener l) {
        TextView b = new TextView(this);
        b.setText(s); b.setTextSize(16f); b.setPadding(dp(22), dp(13), dp(22), dp(13));
        b.setOnClickListener(l);
        return b;
    }

    void doReact(final Nv113Chat.Msg m, final String emoji) {
        Nv114.SOC.execute(new Runnable() { public void run() {
            final String err = Nv113Chat.sendReaction(peer, m.id, emoji);
            if (err != null) runOnUiThread(new Runnable() { public void run() {
                Toast.makeText(Nv113ChatAct.this, t(err) + Nv113.code(), Toast.LENGTH_LONG).show();
            }});
        }});
    }

    void stickerSheet() {
        ScrollView sc = new ScrollView(this);
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(6);
        grid.setPadding(dp(12), dp(8), dp(12), dp(8));
        final AlertDialog[] dlg = new AlertDialog[1];
        for (final String e : Nv178ChatPure.STICKERS) {
            TextView b = new TextView(this);
            b.setText(e); b.setTextSize(32f); b.setGravity(Gravity.CENTER); b.setPadding(dp(8), dp(8), dp(8), dp(8));
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (dlg[0] != null) dlg[0].dismiss();
                    doSend(e, null);
                }
            });
            grid.addView(b);
        }
        sc.addView(grid);
        dlg[0] = new AlertDialog.Builder(this).setTitle(t("ch178_sticker")).setView(sc).show();
    }

    void attachSheet() {
        // r23 task 12: "+" = multi-song picker (tabs + search + multi-select);
        // photo/video/location/sticker remain as chips inside the picker.
        final String caption = input.getText().toString().trim();
        Nv179Pick.show(this, new Nv179Pick.Sender() {
            public void send(final List<String> jsons) {
                input.setText("");
                Nv114.SOC.execute(new Runnable() { public void run() {
                    String err = null;
                    for (int i = 0; i < jsons.size(); i++) {
                        err = Nv113Chat.send(peer, peerName, i == 0 && caption.length() > 0 ? caption : null, jsons.get(i));
                        if (err != null) break;
                    }
                    if (err != null) {
                        final String fe = err;
                        runOnUiThread(new Runnable() { public void run() {
                            Toast.makeText(Nv113ChatAct.this, t(fe) + Nv113.code(), Toast.LENGTH_LONG).show();
                        }});
                    }
                }});
            }
        }, new Nv179Pick.Attach() {
            public void attach(int which) {
                if (which == 0) pick(REQ_PHOTO, new String[]{"image/*"});
                else if (which == 1) pick(REQ_VIDEO, new String[]{"video/*"});
                else if (which == 2) locationSheet();
                else stickerSheet();
            }
        });
    }

    void locationSheet() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(22), dp(8), dp(22), 0);
        TextView note = new TextView(this);
        note.setText(t("ch178_loc_note")); note.setTextSize(13.5f);
        col.addView(note);
        final EditText et = new EditText(this);
        et.setHint(t("ch178_loc_hint"));
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        et.setSingleLine(true);
        col.addView(et);
        new AlertDialog.Builder(this).setTitle("\uD83D\uDCCD " + t("ch178_loc")).setView(col)
                .setNegativeButton(t("ak112_cancel"), null)
                .setPositiveButton(t("ch178_loc_send"), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        final String s = et.getText().toString().trim();
                        if (s.length() == 0) return;
                        double[] ll = Nv178ChatPure.parseLatLng(s);
                        final double lat = ll == null ? 0 : ll[0], lng = ll == null ? 0 : ll[1];
                        final String label = ll == null ? s : s;
                        Nv114.SOC.execute(new Runnable() { public void run() {
                            final String err = Nv113Chat.sendLocation(peer, peerName, lat, lng, label);
                            if (err != null) runOnUiThread(new Runnable() { public void run() {
                                Toast.makeText(Nv113ChatAct.this, t(err) + Nv113.code(), Toast.LENGTH_LONG).show();
                            }});
                        }});
                    }
                }).show();
    }

    // ------------------------------------------------------------------ picking + sending media
    void pick(int req, String[] types) {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType(types.length == 1 ? types[0] : "*/*");
            if (types.length > 1) i.putExtra(Intent.EXTRA_MIME_TYPES, types);
            startActivityForResult(i, req);   // gallery/document picker only, never the camera
        } catch (Throwable t) { Toast.makeText(this, t("ch178_media_fail"), Toast.LENGTH_SHORT).show(); }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        final String caption = input.getText().toString().trim();
        input.setText("");
        Toast.makeText(this, t("ch178_sending"), Toast.LENGTH_SHORT).show();
        Nv114.SOC.execute(new Runnable() { public void run() {
            String err;
            try {
                String mime = getContentResolver().getType(uri);
                if (mime != null && mime.startsWith("video/")) err = sendVideo(uri, mime, caption);
                else err = sendPhoto(uri, caption);
            } catch (Throwable t) { Log.w(NvCtx.TAG, "178 pick", t); err = "ch178_media_fail"; }
            if (err != null) {
                final String fe = err;
                runOnUiThread(new Runnable() { public void run() {
                    Toast.makeText(Nv113ChatAct.this, t(fe) + Nv113.code(), Toast.LENGTH_LONG).show();
                }});
            }
        }});
    }

    String sendPhoto(Uri uri, String caption) {
        int[] wh = new int[2];
        byte[] jpg = Nv178Chat.compressPhoto(this, uri, wh);
        if (jpg == null) return "ch178_media_fail";
        return Nv113Chat.sendMedia(peer, peerName, "img", "image/jpeg", jpg, 0, wh[0], wh[1], caption);
    }

    String sendVideo(Uri uri, String mime, String caption) {
        int dur = 0; Bitmap frame = null;
        try {
            MediaMetadataRetriever r = new MediaMetadataRetriever();
            r.setDataSource(this, uri);
            String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (d != null) dur = (int) (Long.parseLong(d) / 1000);
            frame = r.getFrameAtTime(0);
            r.release();
        } catch (Throwable ignored) {}
        // full video only when it honestly fits the mailbox cap; otherwise a thumbnail preview
        if (Nv178ChatPure.mimeOk("vid", mime)) {
            try {
                InputStream in = getContentResolver().openInputStream(uri);
                byte[] data = in == null ? null : Nv178Chat.readAll(in, Nv178ChatPure.MAX_MEDIA_BYTES);
                if (in != null) in.close();
                if (data != null && data.length > 0)
                    return Nv113Chat.sendMedia(peer, peerName, "vid", mime, data, dur, 0, 0, caption);
            } catch (Throwable ignored) {}
        }
        if (frame == null) return "ch178_media_fail";
        int[] wh = new int[2];
        byte[] jpg = Nv178Chat.shrinkJpeg(frame, wh);
        if (jpg == null) return "ch178_media_fail";
        // r23 task 11: keep the sender's original video locally so own video plays in full;
        // receiver still gets the honest preview (mailbox cap unchanged).
        String lp = null;
        try {
            java.io.File dir = new java.io.File(getFilesDir(), "nv178media"); dir.mkdirs();
            java.io.File dst = new java.io.File(dir, "orig_" + System.currentTimeMillis() + ".mp4");
            InputStream in = getContentResolver().openInputStream(uri);
            if (in != null) {
                java.io.FileOutputStream out = new java.io.FileOutputStream(dst);
                byte[] buf = new byte[65536]; int n; long total = 0;
                while ((n = in.read(buf)) > 0) { out.write(buf, 0, n); total += n; if (total > 300L*1024*1024) break; }
                out.close(); in.close();
                if (dst.length() > 0 && total <= 300L*1024*1024) lp = dst.getAbsolutePath(); else dst.delete();
            }
        } catch (Throwable t) { Log.w(NvCtx.TAG, "179 own video copy", t); }
        return Nv113Chat.sendMedia(peer, peerName, "vidprev", "image/jpeg", jpg, dur, wh[0], wh[1], caption, lp);
    }

    // ------------------------------------------------------------------ voice recording
    void startRec() {
        if (recorder != null) return;
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            return;
        }
        try {
            boolean opus = Build.VERSION.SDK_INT >= 29;
            recFile = new File(getCacheDir(), "nv178voice." + (opus ? "ogg" : "amr"));
            recorder = new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            if (opus) {
                recorder.setOutputFormat(MediaRecorder.OutputFormat.OGG);
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.OPUS);
                recorder.setAudioEncodingBitRate(10000);
                recorder.setAudioSamplingRate(16000);
            } else {
                recorder.setOutputFormat(MediaRecorder.OutputFormat.AMR_NB);
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB);
            }
            recorder.setAudioChannels(1);
            recorder.setMaxDuration(Nv178ChatPure.MAX_VOICE_SEC * 1000);
            recorder.setOutputFile(recFile.getAbsolutePath());
            recorder.prepare();
            recorder.start();
            recStart = System.currentTimeMillis();
            recBar.setVisibility(View.VISIBLE);
            recLabel.setText(Nv105T.f("ch178_rec", "0:00"));
            NvUtil.MAIN.postDelayed(recTick, 500);
        } catch (Throwable t) {
            Log.w(NvCtx.TAG, "178 rec", t);
            stopRec(false);
            Toast.makeText(this, t("ch178_media_fail"), Toast.LENGTH_SHORT).show();
        }
    }

    void stopRec(boolean send) {
        NvUtil.MAIN.removeCallbacks(recTick);
        recBar.setVisibility(View.GONE);
        if (recorder == null) return;
        int sec = (int) Math.max(1, (System.currentTimeMillis() - recStart) / 1000);
        boolean ok = true;
        try { recorder.stop(); } catch (Throwable t) { ok = false; }
        try { recorder.release(); } catch (Throwable ignored) {}
        recorder = null;
        final File f = recFile; recFile = null;
        if (!send || !ok || f == null) { if (f != null) f.delete(); return; }
        final int dur = sec;
        final String mime = f.getName().endsWith(".ogg") ? "audio/ogg" : "audio/amr";
        Toast.makeText(this, t("ch178_sending"), Toast.LENGTH_SHORT).show();
        Nv114.SOC.execute(new Runnable() { public void run() {
            String err = "ch178_media_fail";
            try {
                InputStream in = new FileInputStream(f);
                byte[] data = Nv178Chat.readAll(in, Nv178ChatPure.MAX_MEDIA_BYTES);
                in.close();
                if (data != null && data.length > 0) err = Nv113Chat.sendMedia(peer, peerName, "voice", mime, data, dur, 0, 0, "");
            } catch (Throwable t) { Log.w(NvCtx.TAG, "178 voice send", t); }
            f.delete();
            if (err != null) {
                final String fe = err;
                runOnUiThread(new Runnable() { public void run() {
                    Toast.makeText(Nv113ChatAct.this, t(fe) + Nv113.code(), Toast.LENGTH_LONG).show();
                }});
            }
        }});
    }

    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        super.onRequestPermissionsResult(req, perms, grants);
        if (req == REQ_MIC) {
            if (grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) startRec();
            else Toast.makeText(this, t("ch178_mic_denied"), Toast.LENGTH_LONG).show();
        }
    }

    // ------------------------------------------------------------------ text / song / LT
    void askDelete(final Nv113Chat.Msg m) {
        new AlertDialog.Builder(this).setTitle(t("ch113_del"))
                .setNegativeButton(t("ak112_cancel"), null)
                .setPositiveButton(t("ak112_ok"), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Nv114.SOC.execute(new Runnable() { public void run() { Nv113Chat.deleteMine(m); } });
                    }
                }).show();
    }

    void sendText() {
        final String s = input.getText().toString().trim();
        if (s.length() == 0) return;
        input.setText("");
        doSend(s.length() > 2000 ? s.substring(0, 2000) : s, null);
    }

    void sendSong() {
        String j = Nv113Chat.currentSongJson();
        if (j == null) { Toast.makeText(this, t("ch113_nosong"), Toast.LENGTH_SHORT).show(); return; }
        String caption = input.getText().toString().trim();   // sender message rides with the song card
        input.setText("");
        doSend(caption.length() > 0 ? caption : null, j);
    }

    void doSend(final String text, final String song) {
        Nv114.SOC.execute(new Runnable() { public void run() {
            final String err = Nv113Chat.send(peer, peerName, text, song);
            if (err != null) runOnUiThread(new Runnable() { public void run() {
                Toast.makeText(Nv113ChatAct.this, t(err) + Nv113.code(), Toast.LENGTH_LONG).show();
                if (text != null && input.getText().length() == 0) input.setText(text);
            }});
        }});
    }

    /** Face button: create a Listen Together room (or reuse the current one) and invite this friend. */
    void listenTogether() {
        if (Nv113.roomCode() != null) { inviteHere(); return; }
        if (!Nv178Chat.createRoom()) { Toast.makeText(this, t("ch178_lt_fail"), Toast.LENGTH_LONG).show(); return; }
        Toast.makeText(this, t("ch178_lt_making"), Toast.LENGTH_SHORT).show();
        Nv114.SOC.execute(new Runnable() { public void run() {
            for (int i = 0; i < 40; i++) {
                if (Nv113.roomCode() != null) { inviteHere(); return; }
                try { Thread.sleep(500); } catch (Throwable ignored) {}
            }
            runOnUiThread(new Runnable() { public void run() {
                Toast.makeText(Nv113ChatAct.this, t("ch178_lt_fail"), Toast.LENGTH_LONG).show();
            }});
        }});
    }

    void inviteHere() {
        final String room = Nv113.roomCode();
        if (room == null) { Toast.makeText(this, t("lt113_noroom"), Toast.LENGTH_SHORT).show(); return; }
        Nv114.SOC.execute(new Runnable() { public void run() {
            boolean ok = false;
            try { ok = Nv113Social.invite(peer, room); } catch (Throwable t) { Log.w(NvCtx.TAG, "113 invite", t); }
            if (ok) synchronized (Nv113.INVITED) { Nv113.INVITED.put(peerName.trim().toLowerCase(java.util.Locale.ROOT), System.currentTimeMillis()); }
            final boolean fok = ok;
            runOnUiThread(new Runnable() { public void run() { Toast.makeText(Nv113ChatAct.this, t(fok ? "lt113_invited" : "ch113_fail"), Toast.LENGTH_SHORT).show(); } });
        }});
    }

    @Override protected void onResume() {
        super.onResume();
        OPEN = peer;
        Nv157Am.refreshAsync();   // r6-am
        Nv113Chat.LISTENERS.add(listener);
        NvUtil.MAIN.post(poll);
    }

    @Override protected void onPause() {
        super.onPause();
        OPEN = null;
        Nv113Chat.LISTENERS.remove(listener);
        NvUtil.MAIN.removeCallbacks(poll);
        stopRec(false);
        stopPlayer();
    }
}
