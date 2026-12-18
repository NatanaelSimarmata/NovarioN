package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.graphics.Rect;
import android.os.Build;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.ScrollView;

import com.metrolist.music.models.MediaMetadata;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * NovarioN 1.23 r8 worker "ai" — #3 AI input above the keyboard (robust), #10 YouTube-layer AI
 * collections, #11 voice language (tag only; intent in Nv142AiVoice), #12 quick chips.
 * Pure decisions in Nv159AiPure (qa159/ai). Music collections stay in Nv158Ai (r7).
 *
 * #3 root cause (evidence tasks/r7test-7-keyboard.mp4, frames 1-5): the sheet DID rise (top ~5% of the
 * screen, chips exactly at the keyboard's top edge) but the input row below the chips stayed entirely
 * behind the keyboard. So r7's kbFix ran and its padding was applied — the IME inset it trusted
 * under-reports the visible keyboard on Nova's phone by the Gboard translate toolbar ("Auto → French"
 * bar, ~55dp) sitting above the keys. Padding = ime inset is therefore not enough. r8 pads by
 * max(ime, nav, obscured-from-visible-frame, measured input shortfall after layout) and re-checks on
 * every layout while the keyboard is up, so the input row is lifted fully above whatever is actually
 * covering it; the window still grows so results stay visible. API <30 keeps ADJUST_RESIZE (as r7).
 *
 * #10: layer is captured when the sheet opens (Nv142AiUi.openMusic/openOverlay/openVideo) and carried
 * on the Reply. Favorit/liked + Riwayat/history resolve to YouTube liked videos / watch history in the
 * YouTube layer (Nv140YtApi.liked/history, first video opened in the watch page — the watch page has no
 * queue API, so following videos are its related list; noted in NOTES-159-ai). Watch later/subscriptions
 * and My Mix are reachable in either layer by their explicit names. Empty/error = honest message with
 * the real reason, never a title search.
 */
final class Nv159Ai {
    private Nv159Ai() {}

    static final String TAG = "Nv159Ai";

    static {
        try {
            Nv105T.p("ai159_chip_mix", "Play My Mix", "Putar My Mix", "Jouer My Mix", "My Mix lejátszása",
                    "My Mix を再生", "播放 My Mix");
            Nv105T.p("ai159_chip_fav", "Favorites", "Favorit", "Favoris", "Kedvencek", "お気に入り", "最愛");
            Nv105T.p("ai159_chip_top", "Top 70", "Top 70", "Top 70", "Top 70", "Top 70", "Top 70");
            Nv105T.p("ai159_chip_style", "≈ Sound Style & Ambient Mode", "≈ Gaya Suara & Mode Ambient",
                    "≈ Style sonore & mode ambiance", "≈ Hangstílus & Ambient mód",
                    "≈ サウンドスタイル & アンビエント", "≈ 音效風格 & 氛圍模式");
            Nv105T.p("ai159_subs", "Subscriptions", "Langganan", "Abonnements", "Feliratkozások", "登録チャンネル", "訂閱內容");
            Nv105T.p("ai159_yt_empty", "%1$s is still empty on YouTube, so there is nothing to play yet.",
                    "%1$s di YouTube masih kosong, jadi belum ada yang bisa diputar.",
                    "%1$s est encore vide sur YouTube, rien à lire pour le moment.",
                    "A(z) %1$s még üres a YouTube-on, nincs mit lejátszani.",
                    "YouTube の %1$s はまだ空なので、再生できるものがありません。",
                    "YouTube 的 %1$s 還是空的,目前沒有可播放的內容。");
            Nv105T.p("ai159_yt_noact", "Open NovarioN first, then I can play %1$s for you.",
                    "Buka NovarioN dulu ya, baru aku bisa memutar %1$s untukmu.",
                    "Ouvrez d'abord NovarioN, ensuite je pourrai lire %1$s.",
                    "Előbb nyisd meg a NovarioN-t, utána lejátszom: %1$s.",
                    "まず NovarioN を開いてください。%1$s を再生します。",
                    "請先開啟 NovarioN,我再播放 %1$s。");
            Nv105T.p("ai159_mix_none", "Your My Mix isn't ready yet — open Beranda or Perpustakaan once so NovarioN can find your mixes, then ask again.",
                    "My Mix kamu belum siap — buka Beranda atau Perpustakaan sekali biar NovarioN menemukan mix kamu, lalu minta lagi ya.",
                    "Votre My Mix n'est pas encore prêt — ouvrez Beranda ou Perpustakaan une fois, puis redemandez.",
                    "A My Mix még nem áll készen — nyisd meg egyszer a Beranda-t vagy a Perpustakaan-t, majd kérd újra.",
                    "My Mix はまだ準備できていません。Beranda か Perpustakaan を一度開いてから、もう一度頼んでください。",
                    "你的 My Mix 還沒準備好——先開啟一次 Beranda 或 Perpustakaan,讓 NovarioN 找到你的混音,再試一次。");
            Nv105T.p("ai159_ambient_on", "✦ Sound style: %1$s · Ambient Mode on (tap anywhere to exit)",
                    "✦ Gaya suara: %1$s · Mode Ambient menyala (ketuk di mana saja untuk keluar)",
                    "✦ Style sonore : %1$s · mode ambiance activé (touchez pour sortir)",
                    "✦ Hangstílus: %1$s · Ambient mód be (koppints a kilépéshez)",
                    "✦ サウンドスタイル:%1$s · アンビエントモード オン(タップで終了)",
                    "✦ 音效風格:%1$s · 氛圍模式開啟(點任意處離開)");
            Nv105T.p("ai159_ambient_app", "✦ Sound style: %1$s · Ambient Mode opens inside NovarioN (nothing is playing / you're in another app)",
                    "✦ Gaya suara: %1$s · Mode Ambient dibuka di dalam NovarioN (belum ada lagu diputar / kamu di aplikasi lain)",
                    "✦ Style sonore : %1$s · le mode ambiance s'ouvre dans NovarioN",
                    "✦ Hangstílus: %1$s · az Ambient mód a NovarioN-ban nyílik meg",
                    "✦ サウンドスタイル:%1$s · アンビエントモードは NovarioN 内で開きます",
                    "✦ 音效風格:%1$s · 氛圍模式在 NovarioN 內開啟");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }

    // ================================================================== #11 voice language
    /** Recogniser tag following the app language (id-ID when the app is Indonesian). */
    static String speechTag() {
        String l = null;
        try { l = NvCtx.lang(); } catch (Throwable ignored) {}
        return Nv159AiPure.speechTag(l);
    }

    // ================================================================== #3 keyboard
    /** r9-ai A: superseded by Nv160Ai.kbFix (ADJUST_PAN + live visible frame; r8 ADJUST_NOTHING
     *  blinded its own obscured/shortfall measurement — see Nv160AiPure). Kept as a delegate so
     *  there is exactly one keyboard implementation. */
    static void kbFix(final View root, final Window w, final ScrollView sc, final View input) {
        Nv160Ai.kbFix(root, w, sc, input);
    }

    // ================================================================== #10/#12 collections per layer
    /**
     * Local collection command, checked BEFORE Nv143AiCmd/AI (bg thread). YouTube/My Mix decisions are
     * handled here; music decisions delegate to r7 (Nv158Ai.tryLocal). true = handled, no AI/quota.
     */
    static boolean tryLocal(String userText, Nv142Ai.Reply rep) {
        try {
            Nv159AiPure.Dec d = Nv159AiPure.decide(userText, rep.ytLayer, null);
            if (d != null && d.target != Nv159AiPure.T_MUSIC) { playDec(d, rep); return true; }
            return Nv158Ai.tryLocal(userText, rep);
        } catch (Throwable t) { Log.w(TAG, "tryLocal", t); return false; }
    }

    /** AI playSong query redirect, layer-aware (exact collection names only, as r7). */
    static boolean tryQuery(String query, Nv142Ai.Reply rep) {
        try {
            Nv159AiPure.Dec d = Nv159AiPure.decideQuery(query, rep.ytLayer, null);
            if (d != null && d.target != Nv159AiPure.T_MUSIC) { playDec(d, rep); return true; }
            return Nv158Ai.tryQuery(query, rep);
        } catch (Throwable t) { Log.w(TAG, "tryQuery", t); return false; }
    }

    /** playCollection function call, layer-aware. Unknown kind/name = false (caller reports, never searches). */
    static boolean tryKind(String kind, String name, boolean shuffle, Nv142Ai.Reply rep) {
        try {
            Nv159AiPure.Dec d = Nv159AiPure.decideKind(kind, shuffle, rep.ytLayer);
            if (d != null && d.target != Nv159AiPure.T_MUSIC) { playDec(d, rep); return true; }
            return Nv158Ai.tryKind(kind, name, shuffle, rep);
        } catch (Throwable t) { Log.w(TAG, "tryKind", t); return false; }
    }

    static void playDec(Nv159AiPure.Dec d, Nv142Ai.Reply rep) {
        if (d.target == Nv159AiPure.T_YT) playYt(d.kind, d.shuffle, rep);
        else if (d.target == Nv159AiPure.T_MIX) playMix(d.mixName, d.shuffle, rep);
        else if (d.target == Nv159AiPure.T_MUSIC)
            Nv158Ai.playHit(new Nv158AiPure.Hit(d.kind, d.shuffle, d.mixName), null, rep);
    }

    static String ytTitle(int yk) {
        switch (yk) {
            case Nv159AiPure.YK_WL: return t("yt140_wl");
            case Nv159AiPure.YK_HIST: return t("lb110_hist");
            case Nv159AiPure.YK_SUBS: return t("ai159_subs");
            default: return t("yt140_liked");
        }
    }

    /** YouTube collection: fetch first page (bg), open the first (or a shuffled) video in the watch page. */
    static void playYt(final int yk, boolean shuffle, final Nv142Ai.Reply rep) {
        final String title = ytTitle(yk);
        Context c = rep.ctx != null ? rep.ctx : NvCtx.ctx();
        Nv140Yt.Res<Nv140Yt.Page<Nv140Yt.Video>> r;
        try {
            switch (yk) {
                case Nv159AiPure.YK_WL: r = Nv140YtApi.watchLater(c, null); break;
                case Nv159AiPure.YK_HIST: r = Nv140YtApi.history(c, null); break;
                case Nv159AiPure.YK_SUBS: r = Nv140YtApi.subscriptionsFeed(c, null); break;
                default: r = Nv140YtApi.liked(c, null); break;
            }
        } catch (Throwable t) { Log.w(TAG, "yt " + yk, t); r = null; }
        List<Nv140Yt.Video> vids = new ArrayList<Nv140Yt.Video>();
        if (r != null && r.ok && r.v != null)
            for (Nv140Yt.Video v : r.v.items) if (v != null && v.id != null) vids.add(v);
        if (vids.isEmpty()) {
            // honest: real error (sign-in/network) or genuinely empty — never a title search
            rep.did.add(r != null && !r.ok && r.err != null ? r.err : Nv105T.f("ai159_yt_empty", title));
            return;
        }
        final Nv140Yt.Video first = shuffle ? vids.get(new Random().nextInt(vids.size())) : vids.get(0);
        final Activity a = rep.ctx instanceof Activity ? (Activity) rep.ctx : NvCtx.activity();
        if (a == null || a.isFinishing()) { rep.did.add(Nv105T.f("ai159_yt_noact", title)); return; }
        final boolean[] ok = {false};
        Nv142Ai.runMain(new Runnable() { public void run() {
            try { Nv140YtWatch.open(a, first.id, first); ok[0] = true; } catch (Throwable t) { Log.w(TAG, "yt open", t); }
        }});
        if (!ok[0]) { rep.did.add(Nv105T.f("ai159_yt_noact", title)); return; }
        rep.changedPlayback = true;
        String label = first.title != null && first.title.length() > 0 ? title + " · " + first.title : title;
        rep.did.add(Nv105T.f("ai143_c_play", label + " (" + vids.size() + ")"));
    }

    /** My Mix: remembered account mixes (Nv110Lib, from Home) -> tracks -> real queue. No search fallback. */
    static void playMix(String fragment, boolean shuffle, Nv142Ai.Reply rep) {
        List<Nv110Lib.Mix> mixes;
        try { mixes = Nv110Lib.mixes(); } catch (Throwable t) { mixes = null; }
        if (mixes == null || mixes.isEmpty()) { rep.did.add(t("ai159_mix_none")); return; }
        List<String> titles = new ArrayList<String>();
        for (Nv110Lib.Mix m : mixes) titles.add(m.title);
        int k = Nv159AiPure.pickMix(titles, fragment);
        if (k < 0) { rep.did.add(t("ai159_mix_none")); return; }
        Nv110Lib.Mix mix = mixes.get(k);
        List<NvYtm.Item> items = null;
        try { items = NvYtm.tracks(mix.id); } catch (Throwable t) { Log.w(TAG, "mix tracks", t); }
        List<MediaMetadata> mds = new ArrayList<MediaMetadata>();
        if (items != null) for (NvYtm.Item it : items)
            if (it != null && it.id != null && mds.size() < Nv158Ai.MAX_Q) mds.add(Nv120.md(it));
        String title = mix.title != null && mix.title.length() > 0 ? mix.title : "My Mix";
        if (mds.isEmpty()) { rep.did.add(Nv105T.f("ai158_empty", title)); return; }
        final List<MediaMetadata> queue = mds;
        final String qTitle = title;
        final boolean shuf = shuffle;
        final boolean[] ok = {false};
        Nv142Ai.runMain(new Runnable() { public void run() {
            if (Nv120.pc() == null) return;
            Nv120.playAll(qTitle, queue, 0, shuf);
            ok[0] = true;
        }});
        if (!ok[0]) { rep.did.add(t("ai143_c_noplayer")); return; }
        rep.changedPlayback = true;
        rep.did.add(Nv105T.f("ai143_c_play", title + " (" + mds.size() + ")"));
    }

    // ================================================================== #12 quick chips
    static String chipLabel(int chip) {
        switch (chip) {
            case Nv159AiPure.CHIP_MIX: return t("ai159_chip_mix");
            case Nv159AiPure.CHIP_FAV: return t("ai159_chip_fav");
            case Nv159AiPure.CHIP_TOP: return t("ai159_chip_top");
            default: return t("ai159_chip_style");
        }
    }

    /** r9-ai B/C: superseded by Nv160Ai.addChips (style/ambient split, YouTube chips differ). */
    static void addChips(final Nv142AiUi.Sheet s) { Nv160Ai.addChips(s); }

    /** Chip tap = a local turn (no AI/quota): bubble the label, run it, confirm like a typed command. */
    static void chipTap(final Nv142AiUi.Sheet s, final String label, final int chip) {
        if (s.busy) return;
        s.turnNo++;
        s.hideKb();
        s.chips.setVisibility(View.GONE);
        s.bubble(label, true);
        s.setBusy(true);
        Nv142Ai.bg(new Runnable() { public void run() {
            final Nv142Ai.Reply rep = new Nv142Ai.Reply();
            rep.ctx = s.a;
            rep.ytLayer = s.ytLayer;
            try {
                if (chip == Nv159AiPure.CHIP_STYLE) styleAmbient(s, rep);
                else {
                    Nv159AiPure.Dec d = Nv159AiPure.chipDec(chip, s.ytLayer);
                    if (d != null) playDec(d, rep);
                }
            } catch (Throwable t) { Log.w(TAG, "chip " + chip, t); }
            rep.local = true;
            rep.text = rep.did.isEmpty() ? null : Nv142AiCore.join(rep.did);
            if (rep.text == null) rep.err = t("ai142_err_empty");
            Nv142Ai.remember(s.history, label, rep.text);
            Nv142Ai.ui(new Runnable() { public void run() {
                s.setBusy(false);
                s.refreshQuota();
                if (rep.text != null) s.ai(rep.text);
                if (rep.err != null) s.err(rep.err);
                s.afterTurn(rep);
            }});
        }});
    }

    /** ≈ chip: random sound style (never the current one) + Ambient Mode as labelled. Bg thread. */
    static void styleAmbient(final Nv142AiUi.Sheet s, Nv142Ai.Reply rep) {
        final int cur = Nv119Fx.style();
        final int k = Nv159AiPure.pickStyle(cur, Nv142AiCore.STYLES.length, Math.random());
        final boolean[] ambient = {false};
        Nv142Ai.runMain(new Runnable() { public void run() {
            try {
                Nv119Fx.style = k;
                NvCtx.prefs().edit().putInt("fx119_style", k).apply();
                Nv119Menu.applyParams();
            } catch (Throwable t) { Log.w(TAG, "style", t); }
            // Ambient Mode is a full-screen in-app view: only over a playing song, inside NovarioN
            // (the Dynamic Island overlay surface gets the style + an honest note, like Nv154DiFx).
            try {
                if (!s.ov && s.a instanceof Activity && Nv119Ambient.now() != null) {
                    Nv119Ambient.show((Activity) s.a);
                    ambient[0] = Nv119Ambient.cur != null && Nv119Ambient.cur.isShowing();
                }
            } catch (Throwable t) { Log.w(TAG, "ambient", t); }
        }});
        rep.did.add(Nv105T.f(ambient[0] ? "ai159_ambient_on" : "ai159_ambient_app", Nv119Menu.ST_T[k]));
    }

    /** Prompt line so the model also knows the layer (local parsing already covers the common cases). */
    static String systemLine(boolean ytLayer) {
        if (ytLayer)
            return "The user is in the YouTube layer of NovarioN: Favorit/liked and Riwayat/history mean their "
                    + "YouTube liked videos / watch history, and Tonton nanti/watch later + Langganan/subscriptions "
                    + "are YouTube collections too — call playCollection (kind favorites/history/watchlater/"
                    + "subscriptions), NEVER playSong with those names. Teratas 70, Mingguan, Bulanan, My Mix "
                    + "(kind mymix) and their own playlists are music collections.\n";
        return "Tonton nanti/watch later and Langganan/subscriptions are the user's YouTube collections "
                + "(playCollection kind watchlater/subscriptions); My Mix is kind mymix.\n";
    }
}
