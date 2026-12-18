package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.23 C10: "Chat Global" — one public room inside Obrolan for every Google-linked NovarioN account.
 * Firestore REST on Spark (no listeners, no Cloud Functions, no TTL), reusing Nv132Chat.req/commit/upd (unchanged).
 *   gchat/{id}     from (NovarioN id), nid (ID shown), name, text (<= 300), at (server time)
 *   gmeta/{uid}    last (id of my last message), at — written in the SAME commit as the message (rules: 3 s slow mode)
 *   greports/{msgId_uid}  by, msg, from, nid, name, text, why, at — create only; read by Studio / THE CREATORS
 *   admin/{id}.gmute      set by Studio ("Bisukan di Chat Global"); admin/{id}.disabled = existing account ban
 * Rules: firestore-rules-1.25.txt (section "NovarioN 1.25: Chat Global"). Name + ID must equal the sender's public profile.
 * Moderation: Nv152GcPure (client, full lists) + a core regex in the rules.
 */
public final class Nv152Gc {
    private Nv152Gc() {}

    static final String TAG = NvCtx.TAG;
    static final ExecutorService EX = Executors.newSingleThreadExecutor();
    static final int KEEP = 200;
    static final long WEEK = 7L * 24 * 3600 * 1000;
    static final String K_MUTE = "nv152_gc_mute", K_MUTEN = "nv152_gc_mute_n", K_REP = "nv152_gc_rep", K_CLEAN = "nv152_gc_clean",
            K_LAST = "nv152_gc_last";

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }

    static {
        Nv105T.p("gc152_title", "Global Chat", "Chat Global", "Chat global", "Globális csevegés", "グローバルチャット", "全球聊天");
        Nv105T.p("gc152_sub", "Chat with every NovarioN user", "Ngobrol dengan semua pengguna NovarioN", "Discutez avec tous les utilisateurs de NovarioN",
                "Csevegj minden NovarioN-felhasználóval", "NovarioN の全ユーザーとチャット", "同所有 NovarioN 用戶傾偈");
        Nv105T.p("gc152_type", "Message everyone…", "Tulis pesan untuk semua…", "Écrire à tout le monde…", "Üzenet mindenkinek…", "みんなにメッセージ…", "傳訊息畀所有人…");
        Nv105T.p("gc152_empty", "No messages yet. Be the first to say hi 👋", "Belum ada pesan. Jadilah yang pertama menyapa 👋",
                "Pas encore de message. Soyez le premier à dire bonjour 👋", "Még nincs üzenet. Köszönj elsőként 👋",
                "まだメッセージはありません。最初にあいさつしよう 👋", "仲未有訊息，做第一個打招呼嘅人 👋");
        Nv105T.p("gc152_load", "Loading messages…", "Memuat pesan…", "Chargement des messages…", "Üzenetek betöltése…", "メッセージを読み込み中…", "載入緊訊息…");
        Nv105T.p("gc152_live", "%d messages • public room", "%d pesan • ruang publik", "%d messages • salon public", "%d üzenet • nyilvános szoba",
                "%d 件のメッセージ • 公開ルーム", "%d 則訊息 • 公開房間");
        Nv105T.p("gc152_off", "Global Chat isn't active yet (server not updated). Trying again…",
                "Chat Global belum aktif (server belum diperbarui). Mencoba lagi…",
                "Le chat global n'est pas encore actif (serveur pas à jour). Nouvel essai…",
                "A globális csevegés még nem aktív (a szerver nincs frissítve). Újra…",
                "グローバルチャットはまだ有効ではありません（サーバー未更新）。再試行中…",
                "全球聊天未啟用（伺服器未更新），重試緊…");
        Nv105T.p("gc152_net", "No connection. Trying again…", "Tidak ada koneksi. Mencoba lagi…", "Pas de connexion. Nouvel essai…",
                "Nincs kapcsolat. Újra…", "接続なし。再試行中…", "冇網絡，重試緊…");
        // send problems (shown as toast, text stays in the box)
        Nv105T.p("gc152_bad", "Your message contains a rude word. Please change it.", "Pesanmu berisi kata kasar. Ubah dulu ya.",
                "Votre message contient un mot grossier. Modifiez-le.", "Az üzeneted durva szót tartalmaz. Kérlek, javítsd.",
                "メッセージに不適切な言葉が含まれています。書き直してください。", "你嘅訊息有粗口，請改一改。");
        Nv105T.p("gc152_link", "Links can't be sent in Global Chat.", "Link tidak boleh dikirim di Chat Global.",
                "Les liens ne sont pas autorisés dans le chat global.", "Linket nem lehet küldeni a globális csevegésben.",
                "グローバルチャットではリンクを送信できません。", "全球聊天唔可以傳連結。");
        Nv105T.p("gc152_long", "Max. 300 characters (now %d).", "Maks. 300 karakter (sekarang %d).", "300 caractères max. (actuellement %d).",
                "Legfeljebb 300 karakter (most %d).", "最大 300 文字（現在 %d）。", "最多 300 字（而家 %d）。");
        Nv105T.p("gc152_caps", "Too many CAPITAL letters. Please write normally.", "Terlalu banyak HURUF KAPITAL. Tulis biasa saja ya.",
                "Trop de MAJUSCULES. Écrivez normalement.", "Túl sok NAGYBETŰ. Írj normálisan.", "大文字が多すぎます。普通に書いてください。",
                "太多大楷字母，請正常咁寫。");
        Nv105T.p("gc152_slow", "Wait %d s before the next message.", "Tunggu %d detik sebelum pesan berikutnya.",
                "Attendez %d s avant le prochain message.", "Várj %d mp-et a következő üzenetig.", "次のメッセージまで %d 秒お待ちください。",
                "等 %d 秒先再傳下一則。");
        Nv105T.p("gc152_repeat", "You already sent that twice in a row.", "Pesan yang sama sudah kamu kirim 2 kali berturut-turut.",
                "Vous avez déjà envoyé ce message deux fois de suite.", "Ezt már kétszer elküldted egymás után.",
                "同じメッセージを続けて 2 回送信済みです。", "你已經連續傳咗兩次同一句。");
        Nv105T.p("gc152_muted", "The developer muted you in Global Chat.", "Kamu dibisukan dari Chat Global oleh pengembang.",
                "Le développeur vous a rendu muet dans le chat global.", "A fejlesztő elnémított a globális csevegésben.",
                "開発者によりグローバルチャットでミュートされています。", "開發者喺全球聊天將你禁言咗。");
        Nv105T.p("gc152_banned", "Your account is disabled by the NovarioN developer.", "Akunmu dinonaktifkan oleh pengembang NovarioN.",
                "Votre compte a été désactivé par le développeur de NovarioN.", "A fiókodat a NovarioN fejlesztője letiltotta.",
                "アカウントは NovarioN 開発者により無効化されています。", "你個帳戶已被 NovarioN 開發者停用。");
        Nv105T.p("gc152_noprof", "Your profile isn't on the server yet. Open your account page once, then try again.",
                "Profilmu belum ada di server. Buka halaman akun sekali, lalu coba lagi.",
                "Votre profil n'est pas encore sur le serveur. Ouvrez votre page de compte, puis réessayez.",
                "A profilod még nincs a szerveren. Nyisd meg egyszer a fiókoldalt, majd próbáld újra.",
                "プロフィールがまだサーバーにありません。アカウント画面を一度開いてから再試行してください。",
                "你嘅個人檔案未上到伺服器。開一次帳戶頁再試。");
        Nv105T.p("gc152_reject", "The server refused this message (filter). Please change it.", "Server menolak pesan ini (filter). Ubah dulu ya.",
                "Le serveur a refusé ce message (filtre). Modifiez-le.", "A szerver elutasította az üzenetet (szűrő). Kérlek, módosítsd.",
                "サーバーがこのメッセージを拒否しました（フィルター）。書き直してください。", "伺服器拒絕咗呢則訊息（過濾），請改一改。");
        Nv105T.p("gc152_fail", "Couldn't send", "Gagal mengirim", "Échec de l'envoi", "Nem sikerült elküldeni", "送信できませんでした", "傳送失敗");
        // long-press sheet
        Nv105T.p("gc152_copy", "Copy text", "Salin teks", "Copier le texte", "Szöveg másolása", "テキストをコピー", "複製文字");
        Nv105T.p("gc152_copied", "Copied", "Disalin", "Copié", "Kimásolva", "コピーしました", "已複製");
        Nv105T.p("gc152_report", "Report", "Laporkan", "Signaler", "Jelentés", "報告", "舉報");
        Nv105T.p("gc152_mute", "Mute %s", "Bisukan %s", "Masquer %s", "%s némítása", "%s をミュート", "隱藏 %s");
        Nv105T.p("gc152_unmute", "Unmute", "Batalkan bisu", "Réafficher", "Némítás feloldása", "ミュート解除", "取消隱藏");
        Nv105T.p("gc152_del", "Delete for everyone", "Hapus untuk semua", "Supprimer pour tous", "Törlés mindenkinek", "全員から削除", "為所有人刪除");
        Nv105T.p("gc152_del_q", "Delete this message for everyone?", "Hapus pesan ini untuk semua orang?", "Supprimer ce message pour tout le monde ?",
                "Törlöd ezt az üzenetet mindenkinek?", "このメッセージを全員から削除しますか？", "為所有人刪除呢則訊息？");
        Nv105T.p("gc152_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("gc152_why_t", "Why are you reporting this?", "Kenapa pesan ini dilaporkan?", "Pourquoi signalez-vous ce message ?",
                "Miért jelented ezt?", "報告する理由は？", "點解舉報呢則訊息？");
        Nv105T.p("gc152_why_bad", "Rude / insulting", "Kasar / menghina", "Grossier / insultant", "Durva / sértő", "暴言・侮辱", "粗口 / 侮辱");
        Nv105T.p("gc152_why_spam", "Spam", "Spam", "Spam", "Spam", "スパム", "垃圾訊息");
        Nv105T.p("gc152_why_link", "Link / promotion", "Link / promosi", "Lien / publicité", "Link / reklám", "リンク・宣伝", "連結 / 宣傳");
        Nv105T.p("gc152_why_other", "Something else", "Lainnya", "Autre chose", "Egyéb", "その他", "其他");
        Nv105T.p("gc152_rep_ok", "Report sent to the developer. Thanks!", "Laporan terkirim ke pengembang. Terima kasih!",
                "Signalement envoyé au développeur. Merci !", "A jelentés elküldve a fejlesztőnek. Köszönjük!",
                "開発者に報告しました。ありがとう！", "已將舉報傳畀開發者，多謝！");
        Nv105T.p("gc152_rep_dup", "You already reported this message.", "Pesan ini sudah kamu laporkan.", "Vous avez déjà signalé ce message.",
                "Ezt az üzenetet már jelentetted.", "このメッセージは報告済みです。", "你已經舉報過呢則訊息。");
        Nv105T.p("gc152_muted_ok", "%s is muted. Their messages are hidden on this phone.", "%s dibisukan. Pesannya disembunyikan di HP ini.",
                "%s est masqué. Ses messages sont cachés sur ce téléphone.", "%s némítva. Az üzenetei rejtve ezen a telefonon.",
                "%s をミュートしました。このスマホでは非表示になります。", "已隱藏 %s，佢嘅訊息喺呢部手機唔會顯示。");
        // header menu
        Nv105T.p("gc152_mutes", "Muted users (%d)", "Pengguna dibisukan (%d)", "Utilisateurs masqués (%d)", "Némított felhasználók (%d)",
                "ミュート中のユーザー (%d)", "已隱藏用戶 (%d)");
        Nv105T.p("gc152_nomutes", "No muted users", "Tidak ada pengguna yang dibisukan", "Aucun utilisateur masqué", "Nincs némított felhasználó",
                "ミュート中のユーザーはいません", "冇隱藏用戶");
        Nv105T.p("gc152_rules_t", "Global Chat rules", "Aturan Chat Global", "Règles du chat global", "A globális csevegés szabályai",
                "グローバルチャットのルール", "全球聊天規則");
        Nv105T.p("gc152_rules", "• Everyone with a Google-linked account can read and write here.\n• No rude words, no links, no spam, no shouting in CAPS.\n• Max. 300 characters, one message every 3 seconds.\n• Long-press a message to report it or to mute that person (only on your phone).\n• Messages are deleted automatically after 7 days.",
                "• Semua akun yang tertaut Google bisa membaca dan menulis di sini.\n• Tanpa kata kasar, link, spam, atau teriak pakai HURUF KAPITAL.\n• Maks. 300 karakter, 1 pesan tiap 3 detik.\n• Tekan lama pesan untuk melaporkan atau membisukan orang itu (hanya di HP-mu).\n• Pesan otomatis terhapus setelah 7 hari.",
                "• Tout compte lié à Google peut lire et écrire ici.\n• Pas de grossièretés, de liens, de spam ni de MAJUSCULES criées.\n• 300 caractères max., un message toutes les 3 secondes.\n• Appui long sur un message pour le signaler ou masquer cette personne (sur votre téléphone uniquement).\n• Les messages sont supprimés automatiquement après 7 jours.",
                "• Minden Google-fiókkal összekapcsolt felhasználó olvashat és írhat itt.\n• Nincs durva szó, link, spam vagy NAGYBETŰS kiabálás.\n• Legfeljebb 300 karakter, 3 másodpercenként egy üzenet.\n• Nyomd hosszan az üzenetet a jelentéshez vagy a küldő némításához (csak a telefonodon).\n• Az üzenetek 7 nap után automatikusan törlődnek.",
                "• Google 連携アカウントなら誰でも読み書きできます。\n• 暴言・リンク・スパム・大文字の連続は禁止。\n• 最大 300 文字、3 秒に 1 件まで。\n• メッセージを長押しで報告、または相手をミュート（自分のスマホのみ）。\n• メッセージは 7 日後に自動削除されます。",
                "• 所有連結咗 Google 嘅帳戶都可以喺度睇同寫。\n• 唔准粗口、連結、垃圾訊息或者全大楷叫囂。\n• 最多 300 字，每 3 秒一則。\n• 長按訊息可以舉報或者隱藏嗰個人（只限你部手機）。\n• 訊息 7 日後會自動刪除。");
        Nv105T.p("gc152_ok", "OK", "OK", "OK", "OK", "OK", "OK");
        Nv105T.p("gc152_id", "ID %s", "ID %s", "ID %s", "ID %s", "ID %s", "ID %s");
        Nv105T.p("gc246_attach","Attach","Lampirkan","Joindre","Csatolás","添付","附件");
        Nv105T.p("gc246_photo","Photo","Foto","Photo","Fotó","写真","相片");
        Nv105T.p("gc246_video","Video (max 600 KB)","Video (maks 600 KB)","Vidéo (max 600 Ko)","Videó (max 600 KB)","動画（最大600KB）","影片（最大600KB）");
        Nv105T.p("gc246_song","Current song","Lagu saat ini","Titre actuel","Jelenlegi dal","再生中の曲","目前歌曲");
        Nv105T.p("gc246_nosong","No song is playing","Tidak ada lagu yang diputar","Aucun titre en lecture","Nem szól dal","再生中の曲はありません","冇歌曲播放緊");
        Nv105T.p("gc246_big","File too big for Global Chat (max 600 KB)","File terlalu besar untuk Chat Global (maks 600 KB)","Fichier trop grand (max 600 Ko)","Túl nagy fájl (max 600 KB)","ファイルが大きすぎます（最大600KB）","檔案太大（最大600KB）");
        Nv105T.p("gc246_pin","Pin message","Pin pesan","Épingler","Rögzítés","ピン留め","置頂訊息");
        Nv105T.p("gc246_unpin","Unpin","Lepas pin","Désépingler","Rögzítés feloldása","ピン解除","取消置頂");
        Nv105T.p("gc246_pinned","Pinned","Terpin","Épinglé","Rögzítve","ピン留め済み","已置頂");
        Nv105T.p("gc246_poll","Create poll (Nova only)","Buat voting (khusus Nova)","Créer un sondage","Szavazás létrehozása","投票を作成","建立投票");
        Nv105T.p("gc246_react","React","Reaksi","Réagir","Reakció","リアクション","反應");
        Nv105T.p("gc152_new", "New messages ↓", "Pesan baru ↓", "Nouveaux messages ↓", "Új üzenetek ↓", "新しいメッセージ ↓", "新訊息 ↓");
    }

    // ================================================================== identity
    static String me() { try { return Nv112Friends.me(); } catch (Throwable t) { return null; } }
    static String uid() { try { return NvFb.p().getString("uid", null); } catch (Throwable t) { return null; } }
    /** THE CREATORS: creator token / admin uid, or my own server profile has ID ∞ (rules: gBoss = isCreator or member of ids/∞.uid). */
    static boolean admin() {
        try { if (Nv143Ac.isAdmin()) return true; } catch (Throwable ignored) {}
        String m = me();
        return m != null && m.equals(pFor) && "\u221E".equals(pNid);
    }
    static boolean guest() { try { return Nv137Guest.isGuest(); } catch (Throwable t) { return true; } }

    /** My public profile name + nid exactly as on the server (the rules compare them). Cached 10 min. */
    static volatile String pName, pNid, pFor; static volatile long pAt;

    /** 0 ok, 404 no profile, other = HTTP / -1 network. Background thread. */
    static int profile(boolean force) {
        String m = me();
        if (m == null) return -1;
        if (!force && m.equals(pFor) && pName != null && System.currentTimeMillis() - pAt < 10 * 60000L) return 0;
        try {
            Nv132Chat.Res r = Nv132Chat.req("GET", Nv132Chat.FS() + "/profiles/" + m + "?mask.fieldPaths=name&mask.fieldPaths=nid", null);
            if (r.code >= 300) return r.code;
            JSONObject d = r.obj();
            String n = Nv112Friends.fs(d, "name"), id = Nv112Friends.fs(d, "nid");
            if (n == null || n.length() == 0) return 404;
            pName = n; pNid = id == null ? "" : id; pFor = m; pAt = System.currentTimeMillis();
            return 0;
        } catch (Throwable t) { return -1; }
    }

    // ================================================================== messages
    static final class Msg {
        String id, from, nid, name, text, kind, extra, media, mime; long ms; boolean mine, local;
    }
    // 1.23 media/pin/poll/react state (rules 1.28 draft, not published without Nova)
    static volatile String pinId="", pinText="";
    static final java.util.Map<String,java.util.Map<String,Integer>> REACTS=new java.util.HashMap<String,java.util.Map<String,Integer>>();
    static final java.util.Map<String,String> MYREACT=new java.util.HashMap<String,String>();
    static final java.util.Map<String,int[]> VOTES=new java.util.HashMap<String,int[]>();
    static final java.util.Map<String,Integer> MYVOTE=new java.util.HashMap<String,Integer>();
    static final int MAX_MEDIA_B64=850000;

    static Msg parse(JSONObject d, String me) {
        Msg m = new Msg();
        m.id = Nv132Chat.seg(d.optString("name"));
        m.from = Nv132Chat.fs(d, "from"); m.nid = Nv132Chat.fs(d, "nid"); m.name = Nv132Chat.fs(d, "name"); m.text = Nv132Chat.fs(d, "text"); m.kind=Nv132Chat.fs(d,"kind"); m.extra=Nv132Chat.fs(d,"extra"); m.media=Nv132Chat.fs(d,"media"); m.mime=Nv132Chat.fs(d,"mime");
        m.ms = Nv132Chat.parseIso(Nv132Chat.fs(d, "at"));
        m.mine = me != null && me.equals(m.from);
        return m;
    }

    static final class Err extends Exception { final int code; Err(int c) { super("152 gc " + c); code = c; } }

    /** sinceMs <= 0: newest KEEP (returned oldest first). Otherwise at >= sinceMs, oldest first, max 100. */
    static List<Msg> fetch(long sinceMs) throws Exception {
        JSONObject q = new JSONObject().put("from", new JSONArray().put(new JSONObject().put("collectionId", "gchat")));
        JSONObject at = new JSONObject().put("fieldPath", "at");
        if (sinceMs > 0) q.put("where", new JSONObject().put("fieldFilter", new JSONObject().put("field", at)
                .put("op", "GREATER_THAN_OR_EQUAL").put("value", new JSONObject().put("timestampValue", NvFb.iso(sinceMs)))));
        q.put("orderBy", new JSONArray().put(new JSONObject().put("field", at).put("direction", sinceMs > 0 ? "ASCENDING" : "DESCENDING")));
        q.put("limit", sinceMs > 0 ? 100 : KEEP);
        Nv132Chat.Res r = Nv132Chat.req("POST", Nv132Chat.FS() + ":runQuery", new JSONObject().put("structuredQuery", q).toString());
        if (r.code >= 300) throw new Err(r.code);
        List<Msg> out = new ArrayList<Msg>();
        String me = me();
        JSONArray a = new JSONArray(r.body.trim().startsWith("[") ? r.body : "[]");
        for (int i = 0; i < a.length(); i++) {
            JSONObject d = a.optJSONObject(i) == null ? null : a.optJSONObject(i).optJSONObject("document");
            if (d != null) out.add(parse(d, me));
        }
        if (sinceMs <= 0) Collections.reverse(out);
        return out;
    }

    static final Nv152GcPure.Gate GATE = new Nv152GcPure.Gate();

    /** Local checks only (main thread): null = ok, else the text to show. */
    static String precheck(String text) {
        int c = Nv152GcPure.check(text);
        switch (c) {
            case Nv152GcPure.EMPTY: return "";
            case Nv152GcPure.LONG: return f("gc152_long", text.length());
            case Nv152GcPure.LINK: return t("gc152_link");
            case Nv152GcPure.BAD: return t("gc152_bad");
            case Nv152GcPure.CAPS: return t("gc152_caps");
            default: break;
        }
        long now = System.currentTimeMillis();
        int g = GATE.check(text, now);
        if (g == Nv152GcPure.SLOW) return f("gc152_slow", Math.max(1, GATE.waitSec(now)));
        if (g == Nv152GcPure.REPEAT) return t("gc152_repeat");
        return null;
    }

    static final class Sent { String err; Msg msg; }

    static String curKind="text",curExtra="",curMedia="",curMime="";
    static JSONObject commitMsg(String id, String me, String text) throws Exception {
        JSONObject fm = new JSONObject().put("from", Nv132Chat.sv(me)).put("nid", Nv132Chat.sv(pNid)).put("name", Nv132Chat.sv(pName))
                .put("text", Nv132Chat.sv(text)).put("kind",Nv132Chat.sv(curKind)).put("extra",Nv132Chat.sv(curExtra)).put("media",Nv132Chat.sv(curMedia)).put("mime",Nv132Chat.sv(curMime));
        JSONObject fmeta = new JSONObject().put("last", Nv132Chat.sv(id));
        JSONArray w = new JSONArray()
                .put(Nv132Chat.upd("/gchat/" + id, fm, Boolean.FALSE, true))
                .put(Nv132Chat.upd("/gmeta/" + uid(), fmeta, null, true));
        Nv132Chat.Res r = Nv132Chat.commit(w);
        return new JSONObject().put("code", r.code);
    }

    /** Background thread. text already passed precheck(). */
    static Sent send(String text) {
        Sent s = new Sent();
        try {
            if (NvFb.disabled()) { s.err = t("gc152_off"); return s; }
            String me = me(), u = uid();
            if (me == null || u == null) { s.err = t("gc152_net"); return s; }
            int p = profile(false);
            if (p == 404) { s.err = t("gc152_noprof"); return s; }
            if (p != 0) { s.err = t(p == 403 || p == 401 ? "gc152_off" : "gc152_net"); return s; }
            for (int attempt = 0; attempt < 2; attempt++) {
                long now = System.currentTimeMillis();
                String id = Nv152GcPure.newId(now, Double.doubleToLongBits(Math.random()) ^ System.nanoTime());
                int code = commitMsg(id, me, text).optInt("code");
                if (code < 300) {
                    long done = System.currentTimeMillis();
                    GATE.sent(text, done);
                    Msg m = new Msg(); m.id = id; m.from = me; m.nid = pNid; m.name = pName; m.text = text; m.kind=curKind; m.extra=curExtra; m.media=curMedia; m.mime=curMime; m.ms = done; m.mine = true; m.local = true;
                    s.msg = m;
                    return s;
                }
                if (code != 403 && code != 400) { s.err = t(code == 401 ? "gc152_off" : "gc152_fail") + " (" + code + ")"; return s; }
                // 403: muted / banned / name or ID changed / filter / rules not published
                String why = adminWhy(me);
                if (why != null) { s.err = why; return s; }
                if (attempt == 0) {
                    String oldN = pName, oldId = pNid;
                    int p2 = profile(true);
                    if (p2 == 0 && (!eq(oldN, pName) || !eq(oldId, pNid))) continue;   // profile changed -> send again with the server values
                }
                s.err = rulesLive() ? t("gc152_reject") : t("gc152_off");
                return s;
            }
            s.err = t("gc152_reject");
        } catch (Throwable t) { Log.w(TAG, "152 gc send", t); s.err = t("gc152_net"); }
        return s;
    }

    static boolean eq(String a, String b) { return a == null ? b == null : a.equals(b); }

    /** admin/{me}: disabled -> banned text, gmute -> muted text, else null. */
    static String adminWhy(String me) {
        try {
            Nv132Chat.Res r = Nv132Chat.req("GET", Nv132Chat.FS() + "/admin/" + me, null);
            if (r.code >= 300) return null;
            JSONObject fl = r.obj().optJSONObject("fields");
            if (fl == null) { Nv157Am.why(null); return null; }   // r6-am
            if (bool(fl, "disabled")) return t("gc152_banned");
            String am157 = Nv157Am.why(fl); if (am157 != null) return am157;   // r6-am: mute (all messages)
            if (bool(fl, "gmute")) return t("gc152_muted");
        } catch (Throwable ignored) {}
        return null;
    }

    static boolean bool(JSONObject fields, String k) {
        JSONObject v = fields.optJSONObject(k);
        return v != null && v.optBoolean("booleanValue", false);
    }

    /** Rules 1.25 published? (reading gchat is allowed only from 1.25.) */
    static boolean rulesLive() {
        try {
            JSONObject q = new JSONObject().put("from", new JSONArray().put(new JSONObject().put("collectionId", "gchat"))).put("limit", 1);
            Nv132Chat.Res r = Nv132Chat.req("POST", Nv132Chat.FS() + ":runQuery", new JSONObject().put("structuredQuery", q).toString());
            return r.code < 300;
        } catch (Throwable t) { return true; }
    }


    static synchronized Sent sendKind(String kind,String text,String extra,String media,String mime){
        curKind=kind;curExtra=extra==null?"":extra;curMedia=media==null?"":media;curMime=mime==null?"":mime;
        try{return send(text);}finally{curKind="text";curExtra="";curMedia="";curMime="";}
    }
    static boolean pin(Msg m,boolean on){
        if(!admin())return false;
        try{
            if(!on){Nv132Chat.Res r=Nv132Chat.req("DELETE",Nv132Chat.FS()+"/gpin/current",null);if(r.code<300||r.code==404){pinId="";pinText="";return true;}return false;}
            JSONObject fl=new JSONObject().put("msg",Nv132Chat.sv(m.id)).put("text",Nv132Chat.sv(m.text==null?"":(m.text.length()>120?m.text.substring(0,120):m.text))).put("by",Nv132Chat.sv(me()));
            Nv132Chat.Res r=Nv132Chat.commit(new JSONArray().put(Nv132Chat.upd("/gpin/current",fl,null,true)));
            if(r.code<300){pinId=m.id;pinText=m.text;return true;}return false;
        }catch(Throwable t){return false;}
    }
    static boolean react(Msg m,String emoji){
        String u=uid();if(u==null)return false;
        try{
            if(emoji==null||emoji.length()==0){Nv132Chat.Res r=Nv132Chat.req("DELETE",Nv132Chat.FS()+"/greact/"+m.id+"_"+u,null);if(r.code<300||r.code==404){MYREACT.remove(m.id);return true;}return false;}
            JSONObject fl=new JSONObject().put("msg",Nv132Chat.sv(m.id)).put("emoji",Nv132Chat.sv(emoji)).put("uid",Nv132Chat.sv(u));
            Nv132Chat.Res r=Nv132Chat.commit(new JSONArray().put(Nv132Chat.upd("/greact/"+m.id+"_"+u,fl,null,true)));
            if(r.code<300){MYREACT.put(m.id,emoji);return true;}return false;
        }catch(Throwable t){return false;}
    }
    /** Vote once, locked: create-only doc, no update/delete in rules. */
    static boolean vote(Msg m,int choice){
        String u=uid();if(u==null||MYVOTE.containsKey(m.id))return false;
        try{
            JSONObject fl=new JSONObject().put("poll",Nv132Chat.sv(m.id)).put("choice",Nv132Chat.sv(String.valueOf(choice))).put("uid",Nv132Chat.sv(u));
            Nv132Chat.Res r=Nv132Chat.commit(new JSONArray().put(Nv132Chat.upd("/gvote/"+m.id+"_"+u,fl,Boolean.FALSE,true)));
            if(r.code<300){MYVOTE.put(m.id,choice);return true;}
            return false;
        }catch(Throwable t){return false;}
    }
    static void fetchExtras(){
        try{
            Nv132Chat.Res r=Nv132Chat.req("GET",Nv132Chat.FS()+"/gpin/current",null);
            if(r.code<300){JSONObject d=r.obj();pinId=Nv132Chat.fs(d,"msg");pinText=Nv132Chat.fs(d,"text");}
            else if(r.code==404){pinId="";pinText="";}
        }catch(Throwable ignored){}
        fetchColl("greact",true);fetchColl("gvote",false);
    }
    static void fetchColl(String coll,boolean isReact){
        try{
            Nv132Chat.Res r=Nv132Chat.req("GET",Nv132Chat.FS()+"/"+coll+"?pageSize=300",null);
            if(r.code>=300)return;
            JSONArray a=r.obj().optJSONArray("documents");String u=uid();
            if(isReact){REACTS.clear();MYREACT.clear();}else{VOTES.clear();MYVOTE.clear();}
            if(a==null)return;
            for(int i=0;i<a.length();i++){JSONObject d=a.optJSONObject(i);if(d==null)continue;
                if(isReact){String msg=Nv132Chat.fs(d,"msg"),e=Nv132Chat.fs(d,"emoji"),uu=Nv132Chat.fs(d,"uid");
                    java.util.Map<String,Integer> mm=REACTS.get(msg);if(mm==null){mm=new java.util.HashMap<String,Integer>();REACTS.put(msg,mm);}
                    mm.put(e,(mm.containsKey(e)?mm.get(e):0)+1);if(u!=null&&u.equals(uu))MYREACT.put(msg,e);
                }else{String poll=Nv132Chat.fs(d,"poll"),uu=Nv132Chat.fs(d,"uid");int ch=0;try{ch=Integer.parseInt(Nv132Chat.fs(d,"choice"));}catch(Throwable ignored){}
                    int[] arr=VOTES.get(poll);if(arr==null){arr=new int[5];VOTES.put(poll,arr);}if(ch>=0&&ch<5)arr[ch]++;
                    if(u!=null&&u.equals(uu))MYVOTE.put(poll,ch);
                }
            }
        }catch(Throwable ignored){}
    }
    static boolean delete(Msg m) {
        try { Nv132Chat.Res r = Nv132Chat.req("DELETE", Nv132Chat.FS() + "/gchat/" + m.id, null); return r.code < 300 || r.code == 404; }
        catch (Throwable t) { return false; }
    }

    /** 0 ok, 1 already reported, -1 failed. why: bad / spam / link / other. */
    static int report(Msg m, String why) {
        String u = uid();
        if (u == null || m == null || m.id == null) return -1;
        if (reported().contains(m.id)) return 1;
        try {
            String txt = m.text == null ? "" : (m.text.length() > 300 ? m.text.substring(0, 300) : m.text);
            String nm = m.name == null ? "" : (m.name.length() > 30 ? m.name.substring(0, 30) : m.name);
            String nid = m.nid == null ? "" : (m.nid.length() > 12 ? m.nid.substring(0, 12) : m.nid);
            JSONObject fl = new JSONObject().put("by", Nv132Chat.sv(u)).put("msg", Nv132Chat.sv(m.id)).put("from", Nv132Chat.sv(m.from))
                    .put("nid", Nv132Chat.sv(nid)).put("name", Nv132Chat.sv(nm)).put("text", Nv132Chat.sv(txt)).put("why", Nv132Chat.sv(why));
            Nv132Chat.Res r = Nv132Chat.commit(new JSONArray().put(Nv132Chat.upd("/greports/" + m.id + "_" + u, fl, Boolean.FALSE, true)));
            if (r.code < 300) { addReported(m.id); return 0; }
            if (r.code == 409 || (r.code == 400 && (r.body.contains("ALREADY_EXISTS") || r.body.contains("FAILED_PRECONDITION")))) { addReported(m.id); return 1; }
            if (r.code == 403 && r.body.contains("PERMISSION")) {
                // an existing report doc of mine is "update" for the rules -> denied: treat as already reported only if it exists
                Nv132Chat.Res g = Nv132Chat.req("GET", Nv132Chat.FS() + "/greports/" + m.id + "_" + u, null);
                if (g.code < 300) { addReported(m.id); return 1; }
            }
            return -1;
        } catch (Throwable t) { Log.w(TAG, "152 report", t); return -1; }
    }

    /** Opportunistic cleanup (any Google user, max once / 6 h / phone): messages older than 7 days. */
    static void cleanup() {
        try {
            SharedPreferences p = NvCtx.prefs();
            long now = System.currentTimeMillis();
            if (now - p.getLong(K_CLEAN, 0) < 6 * 3600000L) return;
            p.edit().putLong(K_CLEAN, now).apply();
            long cut = now - WEEK - 15 * 60000L;   // 15 min margin for the phone clock (rules use server time)
            JSONObject at = new JSONObject().put("fieldPath", "at");
            JSONObject q = new JSONObject().put("from", new JSONArray().put(new JSONObject().put("collectionId", "gchat")))
                    .put("where", new JSONObject().put("fieldFilter", new JSONObject().put("field", at).put("op", "LESS_THAN")
                            .put("value", new JSONObject().put("timestampValue", NvFb.iso(cut)))))
                    .put("orderBy", new JSONArray().put(new JSONObject().put("field", at).put("direction", "ASCENDING")))
                    .put("select", new JSONObject().put("fields", new JSONArray().put(at)))
                    .put("limit", 100);
            Nv132Chat.Res r = Nv132Chat.req("POST", Nv132Chat.FS() + ":runQuery", new JSONObject().put("structuredQuery", q).toString());
            if (r.code >= 300) return;
            JSONArray a = new JSONArray(r.body.trim().startsWith("[") ? r.body : "[]");
            JSONArray w = new JSONArray();
            for (int i = 0; i < a.length(); i++) {
                JSONObject d = a.optJSONObject(i) == null ? null : a.optJSONObject(i).optJSONObject("document");
                if (d != null) w.put(new JSONObject().put("delete", d.optString("name")));
            }
            if (w.length() > 0) { Nv132Chat.Res c = Nv132Chat.commit(w); Log.i(TAG, "152 gc cleanup " + w.length() + " -> " + c.code); }
        } catch (Throwable t) { Log.w(TAG, "152 gc cleanup " + t); }
    }

    // ================================================================== local mute / reported (this phone only)
    static Set<String> muted() { try { return new HashSet<String>(NvCtx.prefs().getStringSet(K_MUTE, new HashSet<String>())); } catch (Throwable t) { return new HashSet<String>(); } }

    static void setMuted(String id, String name, boolean on) {
        if (id == null) return;
        Set<String> s = muted();
        Set<String> n = new HashSet<String>(NvCtx.prefs().getStringSet(K_MUTEN, new HashSet<String>()));
        for (String x : new ArrayList<String>(n)) if (x.startsWith(id + "\t")) n.remove(x);
        if (on) { s.add(id); n.add(id + "\t" + (name == null ? "?" : name)); } else s.remove(id);
        NvCtx.prefs().edit().putStringSet(K_MUTE, s).putStringSet(K_MUTEN, n).apply();
    }

    /** [id, name] of muted users. */
    static List<String[]> mutedList() {
        List<String[]> out = new ArrayList<String[]>();
        Set<String> s = muted();
        Set<String> n = new HashSet<String>(NvCtx.prefs().getStringSet(K_MUTEN, new HashSet<String>()));
        for (String id : s) {
            String nm = "?";
            for (String x : n) if (x.startsWith(id + "\t")) nm = x.substring(id.length() + 1);
            out.add(new String[]{id, nm});
        }
        return out;
    }

    static Set<String> reported() { try { return new HashSet<String>(NvCtx.prefs().getStringSet(K_REP, new HashSet<String>())); } catch (Throwable t) { return new HashSet<String>(); } }

    static void addReported(String id) {
        Set<String> s = reported();
        if (s.size() > 300) s.clear();
        s.add(id);
        NvCtx.prefs().edit().putStringSet(K_REP, s).apply();
    }

    /** Last message preview for the Obrolan entry (no network). */
    static void saveLast(Msg m) {
        try { if (m != null && m.text != null) NvCtx.prefs().edit().putString(K_LAST, (m.name == null ? "" : m.name) + ": " + m.text).apply(); } catch (Throwable ignored) {}
    }

    // ================================================================== Obrolan entry (pinned card at the top of the list)
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    /** Hook (Nv113Page.PageView.build, right after the header): the pinned "Chat Global" card. Never null. */
    public static View entry(final Context c) {
        try {
            int card = Nv110Lib.cardC(c), cfg = Nv111.on(card), cfg2 = Nv111.onV(card), acc = Nv110Lib.acc() | 0xFF000000;
            LinearLayout r = new LinearLayout(c);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10));
            r.setBackground(Nv110Lib.box(c, card, 18, acc & 0x66FFFFFF));
            Globe g = new Globe(c, acc);
            r.addView(g, new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48)));
            LinearLayout tx = new LinearLayout(c);
            tx.setOrientation(LinearLayout.VERTICAL);
            TextView n = new TextView(c); n.setText(t("gc152_title")); n.setTextSize(16f); n.setTypeface(Typeface.DEFAULT_BOLD); n.setTextColor(cfg); n.setSingleLine(true);
            tx.addView(n);
            String last = null;
            try { last = NvCtx.prefs().getString(K_LAST, null); } catch (Throwable ignored) {}
            TextView s = new TextView(c); s.setText(last != null && last.length() > 0 ? last : t("gc152_sub")); s.setTextSize(13.5f); s.setTextColor(cfg2);
            s.setSingleLine(true); s.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tx.addView(s);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(c, 12);
            r.addView(tx, tl);
            TextView arrow = new TextView(c); arrow.setText("\u203A"); arrow.setTextSize(26f); arrow.setTextColor(acc); arrow.setPadding(dp(c, 8), 0, dp(c, 4), dp(c, 3));
            r.addView(arrow);
            r.setContentDescription(t("gc152_title"));
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv152GcUi.open(v.getContext()); } });
            LinearLayout wrap = new LinearLayout(c);
            wrap.setOrientation(LinearLayout.VERTICAL);
            wrap.setPadding(0, dp(c, 16), 0, 0);
            wrap.addView(r, new LinearLayout.LayoutParams(-1, -2));
            return wrap;
        } catch (Throwable t) { Log.w(TAG, "152 gc entry", t); return new View(c); }
    }

    /** Small globe icon (accent circle + meridians), drawn — no new resources. */
    static final class Globe extends View {
        final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        final int acc;
        Globe(Context c, int acc) { super(c); this.acc = acc; }
        @Override protected void onDraw(android.graphics.Canvas cv) {
            float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f, cx = w / 2f, cy = h / 2f;
            p.setStyle(android.graphics.Paint.Style.FILL); p.setColor(acc);
            cv.drawCircle(cx, cy, r, p);
            int on = Nv111.on(acc);
            p.setStyle(android.graphics.Paint.Style.STROKE); p.setStrokeWidth(r * 0.075f); p.setColor(on);
            float g = r * 0.55f;
            cv.drawCircle(cx, cy, g, p);
            cv.drawOval(new android.graphics.RectF(cx - g * 0.45f, cy - g, cx + g * 0.45f, cy + g), p);
            cv.drawLine(cx - g, cy, cx + g, cy, p);
            cv.drawLine(cx, cy - g, cx, cy + g, p);
        }
    }

}
