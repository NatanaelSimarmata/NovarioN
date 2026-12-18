package com.novarion.app.nv;

import android.util.Log;
import com.metrolist.innertube.models.Artist;
import com.metrolist.innertube.models.PlaylistItem;
import com.metrolist.innertube.models.YTItem;
import com.metrolist.innertube.pages.HomePage;
import com.metrolist.innertube.pages.HomePage;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * TUGAS 5: Home follows the content country.
 *  - blocklist (all countries): Today's Indonesian Hits, Indie Indo On Repeat, Lagu Untuk Bersantai, Rima Hujan, Indo Indie
 *  - content country != ID: drop every Indonesia-specific shelf / playlist and anything naming another country
 *  - removed playlists are replaced with the content country's own playlists (searched in its language)
 */
public final class Nv105Home {
    private Nv105Home() {}

    static final String[] BLOCK = {"today's indonesian hits", "todays indonesian hits", "today’s indonesian hits", "indie indo on repeat",
            "lagu untuk bersantai", "rima hujan", "indo indie"};
    /** Indonesian-language / Indonesia-specific words (whole word match) used when the content country is not Indonesia. */
    static final String[] ID_WORDS = {"indo", "indonesia", "indonesian", "lagu", "bersantai", "santai", "hujan", "galau", "terbaik", "terpopuler",
            "terbaru", "kenangan", "sendu", "patah hati", "nostalgia indo", "dangdut", "koplo", "campursari", "pop indo", "lagu indo", "untuk",
            "senja", "rindu", "cinta", "sedih", "tenang", "malam", "pagi", "teman", "perjalanan", "semangat", "ceria", "tidur", "hits indonesia",
            "jawa", "sunda", "melayu", "religi", "sholawat", "nasyid", "tiktok indo", "viral indo", "kpop indo"};

    static volatile String cacheGl;
    static final List<PlaylistItem> CACHE = new CopyOnWriteArrayList<PlaylistItem>();
    static volatile boolean fetching;
    static volatile long fetchedAt;

    static String norm(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replace('’', '\'').replace('‘', '\'');
        return n.trim();
    }

    static boolean word(String hay, String w) {
        int i = 0;
        while (true) {
            int at = hay.indexOf(w, i);
            if (at < 0) return false;
            int end = at + w.length();
            boolean a = at == 0 || !Character.isLetterOrDigit(hay.charAt(at - 1));
            boolean b = end >= hay.length() || !Character.isLetterOrDigit(hay.charAt(end));
            if (a && b) return true;
            i = at + 1;
        }
    }

    public static boolean blocked(String title) {
        String t = norm(title);
        if (t.isEmpty()) return false;
        for (String b : BLOCK) if (t.contains(b)) return true;
        return false;
    }

    static boolean indonesian(String title) {
        String t = norm(title);
        if (t.isEmpty()) return false;
        if (t.contains("indonesia") || t.contains("indonésie") || t.contains("インドネシア") || t.contains("印尼") || t.contains("印度尼西")) return true;
        for (String w : ID_WORDS) if (word(t, w)) return true;
        return false;
    }

    static volatile String lastGl;
    static volatile long glAt;

    /** Content country (2 letters). build 2: build 1 trusted one cached value and fell back to "ID" -> the filter never ran. */
    static String gl() {
        long now = System.currentTimeMillis();
        String c = lastGl;
        if (c != null && now - glAt < 3000) return c;
        String g = prefCountry();
        if (g == null) g = innertubeGl();
        if (g == null) { try { g = NvCtx.gl(); } catch (Throwable ignored) {} }
        g = g == null || g.length() != 2 ? "ID" : g.toUpperCase(Locale.ROOT);
        if (!g.equals(c)) Log.i(NvCtx.TAG, "home105 content country = " + g);
        lastGl = g; glAt = now;
        return g;
    }

    /** "contentCountry" from ANY DataStore preferences file (build 1 read only the largest file). */
    static String prefCountry() {
        try {
            android.content.Context ctx = NvCtx.ctx();
            if (ctx == null) return null;
            java.io.File[] fs = new java.io.File(ctx.getFilesDir(), "datastore").listFiles();
            if (fs == null) return null;
            byte[] key = "contentCountry".getBytes("UTF-8");
            for (java.io.File f : fs) {
                if (!f.getName().endsWith(".preferences_pb")) continue;
                byte[] d;
                java.io.FileInputStream in = new java.io.FileInputStream(f);
                try { d = NvUtil.readAll(in); } finally { in.close(); }
                String v = protoString(d, key);
                if (v != null && v.length() == 2 && Character.isLetter(v.charAt(0)) && Character.isLetter(v.charAt(1))) return v.toUpperCase(Locale.ROOT);
            }
        } catch (Throwable t) { Log.w(NvCtx.TAG, "home105 pref", t); }
        return null;
    }

    /** key bytes, then map value: 0x12 len [0x2a len utf8] (Preferences.Value.string = field 5). */
    static String protoString(byte[] d, byte[] key) {
        outer:
        for (int i = 0; i + key.length + 4 < d.length; i++) {
            for (int k = 0; k < key.length; k++) if (d[i + k] != key[k]) continue outer;
            if (i < 1 || (d[i - 1] & 0xff) != key.length) continue;
            int j = i + key.length;
            if ((d[j] & 0xff) != 0x12) continue;
            j += 2;
            if (j + 1 >= d.length || (d[j] & 0xff) != 0x2a) continue;
            int len = d[j + 1] & 0xff;
            if (len > 40 || j + 2 + len > d.length) continue;
            try { return new String(d, j + 2, len, "UTF-8"); } catch (Throwable e) { return null; }
        }
        return null;
    }

    /** gl actually sent by the app's YouTube client (YouTube.innerTube.innerTubeX.session.locale.gl). */
    static String innertubeGl() {
        try {
            Class<?> yt = Class.forName("com.metrolist.innertube.YouTube");
            Object it = field(yt, null, "innerTube");
            Object x = field(it.getClass(), it, "innerTubeX");
            Object ref = field(x.getClass(), x, "session");
            Object snap = ((java.util.concurrent.atomic.AtomicReference) ref).get();
            Object loc = field(snap.getClass(), snap, "locale");
            Object gl = field(loc.getClass(), loc, "gl");
            return gl instanceof String && ((String) gl).length() == 2 ? ((String) gl) : null;
        } catch (Throwable t) { return null; }
    }

    static Object field(Class<?> c, Object o, String n) throws Exception {
        java.lang.reflect.Field f = c.getDeclaredField(n);
        f.setAccessible(true);
        return f.get(o);
    }

    /** UI language: YouTube translates playlist + shelf titles into it, so Indonesian UI words don't mean Indonesian music. */
    static boolean idUi() {
        try { String l = NvCtx.lang(); return l != null && l.startsWith("id"); } catch (Throwable t) { return false; }
    }

    /** true = this (translated) shelf / playlist title must not be shown for the current content country. */
    public static boolean reject(String title) {
        if (title == null) return false;
        if (blocked(title)) return true;
        String gl = gl();
        if ("ID".equals(gl)) return false;
        if (idUi() ? explicitIndo(title) : indonesian(title)) return true;
        try { if (NvDiscover.countryScore(title, gl) < 0) return true; } catch (Throwable ignored) {}
        return false;
    }

    static boolean explicitIndo(String title) {
        String t = norm(title);
        return t.contains("indonesia") || word(t, "indo") || t.contains("dangdut") || t.contains("koplo") || t.contains("campursari")
                || t.contains("indonésie") || t.contains("インドネシア") || t.contains("印尼");
    }

    /** Well-known Indonesian artists (lower case). Used only when the content country is not Indonesia. */
    static final String[] ID_ARTISTS = {
        "judika", "cleo mora", "arief", "ajeng febria", "fourtwnty", "mahalini", "tulus", "raisa", "isyana sarasvati", "afgan",
        "rizky febian", "lyodra", "tiara andini", "ziva magnolya", "nadin amizah", "hindia", ".feast", "bernadya", "sal priadi",
        "pamungkas", "juicy luicy", "noah", "peterpan", "sheila on 7", "dewa 19", "dewa", "ungu", "armada", "kangen band", "wali",
        "d'masiv", "dmasiv", "geisha", "rossa", "agnez mo", "anggun", "via vallen", "nella kharisma", "denny caknan", "happy asmara",
        "guyon waton", "ndarboy genk", "lesti", "rizky billar", "feby putri", "yura yunita", "andmesh", "ari lasso", "glenn fredly",
        "iwan fals", "slank", "padi", "padi reborn", "letto", "last child", "seventeen", "kotak", "hivi!", "hivi", "kunto aji",
        "danilla", "banda neira", "fiersa besari", "virgoun", "anji", "vidi aldiano", "rendy pandugo", "brisia jodie", "mahen",
        "arsy widianto", "ghea indrawari", "nabila taqiyyah", "salma salsabil", "keisya levronka", "raim laode", "aziz hedra",
        "idgitaf", "dere", "rahmania astrini", "wika salim", "tri suaka", "thomas arya", "ilux id", "yollanda", "dyrga dadali",
        "setia band", "charly van houten", "rhoma irama", "ridho rhoma", "inul daratista", "ayu ting ting", "cita citata",
        "siti badriah", "jkt48", "for revenge", "nidji", "d'bagindas", "naff", "st12", "hijau daun", "repvblik", "zivilia",
        "element", "radja", "samsons", "kerispatih", "marcell", "bunga citra lestari", "bcl", "krisdayanti", "titi dj", "ruth sahanaya",
        "chrisye", "ebiet g. ade", "broery marantika", "nike ardilla", "poppy mercury", "melly goeslaw", "once mekel", "ahmad dhani",
        "maia estianty", "mulan jameela", "rizky d'bagindas", "yovie widianto", "kahitna", "yovie & nuno", "lyla", "drive",
        "andra and the backbone", "gigi", "cokelat", "/rif", "jamrud", "boomerang", "superman is dead", "endank soekamti",
        "shaggydog", "efek rumah kaca", "white shoes & the couples company", "barasuara", "the panturas", "reality club",
        "lomba sihir", "perunggu", "sore", "payung teduh", "dialog dini hari", "senar senja", "dikta", "yovie", "anneth",
        "ziva", "mawar de jongh", "prilly latuconsina", "maudy ayunda", "sheryl sheinafia", "marion jola", "lyodra ginting",
        "tiara", "rizky", "betrand peto", "mitty zasia", "nona ria", "near", "keisya", "kaleb j", "the overtunes", "diskoria",
        "laleilmanino", "eclat", "ardhito pramono", "kunto", "tulus", "batas senja", "nuca", "ilir7", "jaz", "bilal indrajaya",
        "lavora", "aruma", "rony parulian", "putri ariani", "mahalini raharja", "nadhif basalamah", "petra sihombing",
        "viky sianipar", "trio ambisi", "arvindo simatupang", "lolo sinaga", "omega trio", "trio lamtama", "the boy's trio",
        "ajeng", "febria", "denny caknan", "dory harsa", "shinta arsinta", "ndx aka", "wali band", "kangen", "hello band",
        "aldi taher", "rizky febian", "ari lasso", "anang hermansyah", "ashanty", "aurel hermansyah", "lesti kejora",
        "fildan", "danang", "weird genius", "rich chigga", "eva celia", "kallula", "dipha barus", "rayi putra", "joeniar arief",
        "rendy pandugo", "rafi sudirman", "daniel caesar indo", "andien", "glenn", "vierratale", "kangen band", "budi doremi",
        "wizzy", "mario g. klau", "tri suaka", "jirayut", "brisia", "sammy simorangkir", "ari", "ungu band", "tipe-x", "souljah",
        "gac", "gamaliel", "audrey", "cantika", "tantri kotak", "nissa sabyan", "sabyan", "veve zulfikar", "aisyah istiqomah",
        "maher zain indo", "wafiq azizah", "opick", "gita gutawa", "sherina", "sherina munaf", "bimbo"};
    static volatile Set<String> artistSet;

    static Set<String> artists() {
        Set<String> s = artistSet;
        if (s != null) return s;
        s = new HashSet<String>();
        // ambiguous one-word names that are also international artists are left out of the strict set
        Set<String> amb = new HashSet<String>(java.util.Arrays.asList("drive", "element", "near", "sore", "gigi", "ari", "dere", "glenn",
                "tiara", "rizky", "ziva", "audrey", "kunto", "ajeng", "febria", "danang", "jaz", "dewa", "padi", "kangen", "yovie", "keisya"));
        for (String a : ID_ARTISTS) if (!amb.contains(a)) s.add(a);
        artistSet = s;
        return s;
    }

    /** Strong Indonesian title words (original song / album titles are not translated by YouTube). */
    static final String[] TW_STRONG = {"aku", "kamu", "cinta", "cintaku", "sayang", "rindu", "hati", "hatiku", "jangan", "selamanya", "kau",
            "untukmu", "tanganku", "genggam", "dirimu", "kekasih", "sendiri", "bahagia", "kenangan", "pulang", "lagu", "kisah", "takdir",
            "bidadari", "seandainya", "mungkin", "terlalu", "tanpamu", "bersamamu", "denganmu", "padamu", "milikmu", "bukan", "pergi",
            "kembali", "janji", "luka", "sakit", "maafkan", "tolong", "semesta", "hujan", "senja", "cahaya", "bulan", "matahari", "pelangi",
            "malam", "rasa", "sampai", "jadi", "sudah", "ingin", "bersama", "tetap", "cintamu", "mantan", "pacar", "sahabat", "galau",
            "terbaik", "abadi", "nona", "kaka", "jalan", "rumah", "rumahku", "ujung", "usai", "hidup", "kasih", "indah", "selalu", "menunggu", "melupakan", "terakhir", "kekasihku", "sayangku", "boru", "mamak", "inang", "nusantara", "dangdut", "koplo", "remix koplo", "versi"};
    static final String[] TW_WEAK = {"dia", "tak", "yang", "lagi", "dan", "di", "ke", "ini", "itu", "tapi", "saja", "ada", "tidak", "akan",
            "dari", "untuk", "dengan", "pada", "kita", "kami", "mereka", "atau", "juga", "biar", "lah", "pun", "erat", "satu", "dua"};

    static int count(String t, String[] ws) { int n = 0; for (String w : ws) if (word(t, w)) n++; return n; }

    /** original (untranslated) song / album / video title looks Indonesian */
    static boolean indoTitle(String title) {
        String t = norm(title);
        if (t.isEmpty()) return false;
        if (explicitIndo(t)) return true;
        int st = count(t, TW_STRONG), wk = count(t, TW_WEAK);
        return st >= 2 || (st >= 1 && wk >= 1) || (st == 1 && t.split(" ").length <= 2 && t.length() >= 4 && wordOnlyStrong(t));
    }

    static boolean wordOnlyStrong(String t) {
        // a one/two word title made only of Indonesian words ("Rindu", "Nona Kaka")
        for (String w : t.split(" ")) {
            boolean ok = false;
            for (String s : TW_STRONG) if (s.equals(w)) { ok = true; break; }
            if (!ok) for (String s : TW_WEAK) if (s.equals(w)) { ok = true; break; }
            if (!ok) return false;
        }
        return true;
    }

    static boolean indoArtist(String name) {
        String n = norm(name);
        if (n.isEmpty()) return false;
        Set<String> s = artists();
        if (s.contains(n)) return true;
        // "Judika & Cleo Mora", "Mahalini, Rizky Febian", "Arief feat. Yollanda"
        for (String part : n.split("\\s*(,|&|\\+|\\bx\\b|\\bfeat\\.?|\\bft\\.?|\\bdan\\b|\\band\\b|•|·)\\s*")) {
            String p = part.trim();
            if (p.length() >= 3 && s.contains(p)) return true;
        }
        return false;
    }

    @SuppressWarnings("rawtypes")
    static List<String> artistNames(Object o) {
        List<String> r = new ArrayList<String>();
        try {
            Object a = null;
            try { a = o.getClass().getField("artists").get(o); } catch (NoSuchFieldException ignored) {}
            if (a instanceof List) for (Object x : (List) a) if (x instanceof Artist && ((Artist) x).name != null) r.add(((Artist) x).name);
            if (o instanceof PlaylistItem && ((PlaylistItem) o).author != null && ((PlaylistItem) o).author.name != null) r.add(((PlaylistItem) o).author.name);
        } catch (Throwable ignored) {}
        return r;
    }

    /** Any home item (song, album, video, playlist, artist): true = hide it for the current content country. */
    public static boolean rejectItem(Object o) {
        if (o == null) return false;
        String t = title(o);
        if (t != null && blocked(t)) return true;
        String gl = gl();
        if ("ID".equals(gl)) return false;
        if (o instanceof PlaylistItem) {
            if (reject(t)) return true;
            for (String a : artistNames(o)) if (indoArtist(a)) return true;
            return false;
        }
        boolean isArtist = o.getClass().getSimpleName().equals("ArtistItem");
        if (isArtist) return t != null && indoArtist(t);
        for (String a : artistNames(o)) if (indoArtist(a)) return true;
        return t != null && indoTitle(t);
    }

    static String title(Object o) {
        try {
            if (o instanceof YTItem) return ((YTItem) o).getTitle();
            if (o instanceof HomePage.Section) return ((HomePage.Section) o).title;
            try {
                Object pl = o.getClass().getField("playlist").get(o);
                if (pl instanceof YTItem) return ((YTItem) pl).getTitle();
            } catch (NoSuchFieldException ignored) {}
        } catch (Throwable ignored) {}
        return null;
    }

    // ===================================================================== vc8: country Home engine
    // Modelled on how YouTube Music / Spotify build Home: a large pool of candidate shelves (personal shelves from the
    // account feed + market shelves: charts, trending songs, top artists, new music, time-of-day / mood / classics
    // playlists for the market), every shelf filled from that market's content, and a shelf is only shown when it can be
    // filled completely. The market is the app's content country (like Spotify's account country), NOT the IP country.

    static final int MIN_SHELF = 4;

    static final class Pool {
        String gl; String hl; long at;
        final List<YTItem> songs = new ArrayList<YTItem>();
        final List<YTItem> playlists = new ArrayList<YTItem>();
        final List<YTItem> artists = new ArrayList<YTItem>();
        final List<HomePage.Section> cand = new ArrayList<HomePage.Section>();
        final Set<String> countryArtists = new HashSet<String>();
        String netCountry;
    }
    static volatile Pool POOL;
    static final Object POOL_LOCK = new Object();
    static volatile boolean poolLoading;
    /** sections objects created by this class: input that already contains them was processed (HomePage.copy) */
    static final Set<Object> OURS = Collections.newSetFromMap(new java.util.WeakHashMap<Object, Boolean>());

    // ---- learned Indonesian artists (charts of Indonesia minus artists that chart elsewhere + artists of clearly Indonesian titles)
    static volatile Set<String> learned;

    static Set<String> learnedSet() {
        Set<String> s = learned;
        if (s != null) return s;
        s = Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<String, Boolean>());
        try { s.addAll(NvCtx.prefs().getStringSet("nv105_id_artists", new HashSet<String>())); } catch (Throwable ignored) {}
        learned = s;
        return s;
    }

    static volatile long learnSavedAt;
    static void learn(String artist) {
        String a = norm(artist);
        if (a.length() < 3) return;
        Pool p = POOL;
        if (p != null && p.countryArtists.contains(a)) return;
        Set<String> s = learnedSet();
        if (s.add(a) && s.size() < 3000) {
            long now = System.currentTimeMillis();
            if (now - learnSavedAt > 5000) {
                learnSavedAt = now;
                try { NvCtx.prefs().edit().putStringSet("nv105_id_artists", new HashSet<String>(s)).apply(); } catch (Throwable ignored) {}
            }
        }
    }

    static volatile boolean wordsTried;
    static void ensureWords() {
        if (Nv105IdText.ready() || wordsTried) return;
        wordsTried = true;
        try {
            android.content.res.AssetManager am = NvCtx.ctx().getAssets();
            Nv105IdText.load(am.open("nv105/id_dist.txt"), am.open("nv105/id_all.txt"));
        } catch (Throwable t) { Log.w(NvCtx.TAG, "home105 words", t); }
    }

    static boolean indoArtistAny(String name) {
        if (name == null) return false;
        if (indoArtist(name)) return true;
        String n = norm(name);
        Set<String> l = learnedSet();
        if (l.contains(n)) return true;
        for (String part : n.split("\\s*(,|&|\\+|\\bx\\b|\\bfeat\\.?|\\bft\\.?|\\bdan\\b|\\band\\b|•|·)\\s*")) {
            String q = part.trim();
            if (q.length() >= 3 && l.contains(q)) return true;
        }
        Pool p = POOL;
        if (p != null && p.countryArtists.contains(n)) return false;
        return Nv105IdText.artist(name);
    }

    /** vc8 item test for a non-Indonesia content country. Learns the artists of clearly Indonesian titles. */
    static boolean indoItem(Object o) {
        ensureWords();
        String t = title(o);
        List<String> arts = artistNames(o);
        boolean isArtist = o.getClass().getSimpleName().equals("ArtistItem");
        if (isArtist) return t != null && indoArtistAny(t);
        for (String a : arts) if (indoArtistAny(a)) return true;
        if (o instanceof PlaylistItem) {
            if (t != null && (idUi() ? explicitIndo(t) : (indonesian(t) || Nv105IdText.title(t)))) return true;
            return false;
        }
        if (t != null && (indoTitle(t) || Nv105IdText.title(t))) {
            for (String a : arts) learn(a);
            return true;
        }
        return false;
    }

    // ---- NvYtm item -> innertube model
    static YTItem toModel(NvYtm.Item it) {
        try {
            if (it == null || it.id == null || it.id.isEmpty() || it.title == null) return null;
            String thumb = it.thumb == null ? "" : it.thumb;
            if ("song".equals(it.kind)) {
                if (thumb.isEmpty()) return null;
                List<Artist> as = new ArrayList<Artist>();
                String an = it.artistName != null ? it.artistName : firstPart(it.subtitle);
                if (an != null && !an.isEmpty()) as.add(new Artist(an, it.artistId));
                com.metrolist.innertube.models.Album al = it.albumId != null && it.albumName != null
                        ? new com.metrolist.innertube.models.Album(it.albumName, it.albumId) : null;
                return new com.metrolist.innertube.models.SongItem(it.id, it.title, as, al, it.duration > 0 ? Integer.valueOf(it.duration) : null,
                        null, null, null, thumb, false, null, null, null, null, null, false, null, false, false);
            }
            if ("playlist".equals(it.kind)) {
                String id = it.id.startsWith("VL") ? it.id.substring(2) : it.id;
                String an = it.artistName != null ? it.artistName : firstPart(it.subtitle);
                Artist a = an != null && !an.isEmpty() ? new Artist(an, it.artistId) : null;
                return new PlaylistItem(id, it.title, a, null, thumb, null, null, null, false, false, null, null);
            }
            if ("artist".equals(it.kind)) {
                return new com.metrolist.innertube.models.ArtistItem(it.id, it.title, thumb, it.id, null, null, null, false);
            }
        } catch (Throwable t) { Log.w(NvCtx.TAG, "home105 model " + it.kind, t); }
        return null;
    }

    static String firstPart(String sub) {
        if (sub == null) return null;
        String s = sub.split(" • ")[0].split(" \\| ")[0].trim();
        return s.isEmpty() ? null : s;
    }

    static String kind(Object o) {
        String n = o.getClass().getSimpleName();
        if (n.equals("SongItem")) return "song";
        if (n.equals("PlaylistItem")) return "playlist";
        if (n.equals("ArtistItem")) return "artist";
        if (n.equals("AlbumItem")) return "album";
        return n;
    }

    // ---- market queries
    static String hl() { try { return NvCtx.hl(); } catch (Throwable t) { return "en"; } }

    static String countryName(String gl) {
        try {
            String l = NvCtx.lang();
            return new Locale("", gl).getDisplayCountry(new Locale(l == null ? "en" : l));
        } catch (Throwable t) { return gl; }
    }

    /** theme key -> query in the market's language */
    static String[][] themes(String gl) {
        int h = java.util.Calendar.getInstance(java.util.TimeZone.getDefault()).get(java.util.Calendar.HOUR_OF_DAY);
        String tod = h >= 5 && h < 11 ? "hm_morning" : (h >= 11 && h < 18 ? "hm_evening" : "hm_night");
        switch (gl) {
            case "FR": return new String[][]{{"hm_top", "top hits france"}, {"hm_new", "nouveautés france"},
                    {tod, tod.equals("hm_morning") ? "réveil matin chansons françaises" : tod.equals("hm_evening") ? "soirée chill français" : "nuit chanson française douce"},
                    {"hm_chill", "chill français"}, {"hm_party", "soirée hits français"}, {"hm_classic", "chanson française classiques"},
                    {"hm_trend", "rap français hits"}};
            case "JP": return new String[][]{{"hm_top", "J-POP 最新ヒット"}, {"hm_new", "邦楽 新曲"},
                    {tod, tod.equals("hm_morning") ? "朝 J-POP" : tod.equals("hm_evening") ? "夕方 邦楽 チル" : "夜 邦楽 しっとり"},
                    {"hm_chill", "J-POP チル"}, {"hm_party", "J-POP パーティー"}, {"hm_classic", "邦楽 名曲 90年代"}, {"hm_trend", "アニソン 人気"}};
            case "GB": return new String[][]{{"hm_top", "UK top hits"}, {"hm_new", "new music UK"},
                    {tod, tod.equals("hm_morning") ? "morning UK pop" : tod.equals("hm_evening") ? "evening chill UK" : "late night UK"},
                    {"hm_chill", "chill UK"}, {"hm_party", "UK party anthems"}, {"hm_classic", "britpop classics"}, {"hm_trend", "UK rap hits"}};
            case "US": return new String[][]{{"hm_top", "top hits USA"}, {"hm_new", "new music friday USA"},
                    {tod, tod.equals("hm_morning") ? "morning pop hits" : tod.equals("hm_evening") ? "evening chill hits" : "late night r&b"},
                    {"hm_chill", "chill hits"}, {"hm_party", "party hits USA"}, {"hm_classic", "american classics"}, {"hm_trend", "hip hop hits USA"}};
            case "HU": return new String[][]{{"hm_top", "magyar slágerek"}, {"hm_new", "új magyar zenék"},
                    {tod, tod.equals("hm_morning") ? "reggeli magyar zene" : tod.equals("hm_evening") ? "esti magyar chill" : "éjszakai magyar zene"},
                    {"hm_chill", "magyar chill"}, {"hm_party", "magyar buli zene"}, {"hm_classic", "magyar retro slágerek"}, {"hm_trend", "magyar rap"}};
            case "HK": return new String[][]{{"hm_top", "廣東歌 熱門"}, {"hm_new", "廣東歌 新歌"},
                    {tod, tod.equals("hm_morning") ? "早晨 廣東歌" : tod.equals("hm_evening") ? "傍晚 廣東歌 放鬆" : "深夜 廣東歌"},
                    {"hm_chill", "廣東歌 放鬆"}, {"hm_party", "廣東歌 派對"}, {"hm_classic", "經典 廣東歌"}, {"hm_trend", "香港 流行曲"}};
            case "ID": return new String[][]{{"hm_top", "lagu pop indonesia terpopuler"}, {"hm_new", "lagu indonesia terbaru"},
                    {"hm_chill", "lagu santai indonesia"}, {"hm_classic", "lagu indonesia 2000an"}};
            default: {
                String n = NvDiscover.countryQueryName(gl);
                return new String[][]{{"hm_top", "top hits " + n}, {"hm_new", "new music " + n},
                        {tod, (tod.equals("hm_morning") ? "morning " : tod.equals("hm_evening") ? "evening " : "late night ") + n + " music"},
                        {"hm_chill", "chill " + n}, {"hm_party", "party " + n}, {"hm_classic", "classic " + n + " songs"}, {"hm_trend", n + " pop hits"}};
            }
        }
    }

    // ---- network (explicit gl; the account feed's IP country is ignored)
    static List<NvYtm.Shelf> browseGl(String id, String gl, org.json.JSONObject extra) throws Exception {
        org.json.JSONObject b = extra != null ? extra : new org.json.JSONObject();
        b.put("browseId", id);
        return NvYtm.shelves(NvYtm.call("browse", b, gl, hl()));
    }

    static List<NvYtm.Item> searchGl(String q, String params, String gl) throws Exception {
        org.json.JSONObject b = new org.json.JSONObject();
        b.put("query", q);
        b.put("params", params);
        List<NvYtm.Item> out = new ArrayList<NvYtm.Item>();
        for (NvYtm.Shelf s : NvYtm.shelves(NvYtm.call("search", b, gl, hl()))) out.addAll(s.items);
        return out;
    }

    static List<YTItem> clean(List<NvYtm.Item> in, String gl, String onlyKind, Set<String> seen) {
        List<YTItem> out = new ArrayList<YTItem>();
        for (NvYtm.Item it : in) {
            if (it == null || (onlyKind != null && !onlyKind.equals(it.kind))) continue;
            if (it.title != null && blocked(it.title)) continue;
            YTItem m = toModel(it);
            if (m == null) continue;
            if (!"ID".equals(gl)) {
                if (indoItem(m)) continue;
                if ("playlist".equals(it.kind) && NvDiscover.countryScore(it.title, gl) < 0) continue;
            }
            if (seen != null && !seen.add(kind(m) + ":" + m.getId())) continue;
            out.add(m);
        }
        return out;
    }

    /** 239 Nova 21:22: rak "Hujan + Terasa" diganti persis
     *  "Perasaan yg aneh \u2602". Isi rak tetap. */
    static String shelfTitle(String title) {
        if (title == null) return null;
        String n = norm(title);
        // 240 Nova 21:54 masih sama: semua varian judul rak lama
        // (server/cache/chip) diganti persis, isi tetap
        if ((n.contains("hujan") && n.contains("terasa"))
                || n.startsWith("hujan +") || n.startsWith("hujan+")
                || (n.contains("rain") && n.contains("feel")))
            return "Perasaan yg aneh \u2602";
        return title;
    }

    static HomePage.Section ours(String title, List<? extends YTItem> items) {
        title = shelfTitle(title);
        HomePage.Section s = new HomePage.Section(title, null, null, null, new ArrayList<Object>(items));
        synchronized (OURS) { OURS.add(s); }
        return s;
    }

    /** Build the market pool. Network; never on the main thread. ~10 small requests, cached 3 h per country. */
    static Pool buildPool(final String gl) {
        final Pool p = new Pool();
        p.gl = gl;
        final String cname = countryName(gl);
        final Set<String> seen = Collections.synchronizedSet(new HashSet<String>());
        java.util.concurrent.ExecutorService ex = java.util.concurrent.Executors.newFixedThreadPool(4);
        final List<java.util.concurrent.Future<?>> fs = new ArrayList<java.util.concurrent.Future<?>>();
        final List<Object[]> shelfOut = Collections.synchronizedList(new ArrayList<Object[]>());
        // 1. charts of the market (explicit country form value -> IP independent): chart playlists, top artists, trending songs
        fs.add(ex.submit(new Runnable() { public void run() {
            try {
                org.json.JSONObject b = new org.json.JSONObject();
                b.put("formData", new org.json.JSONObject().put("selectedValues", new org.json.JSONArray().put(gl)));
                String chartPl = null;
                for (NvYtm.Shelf s : browseGl("FEmusic_charts", gl, b)) {
                    for (NvYtm.Item it : s.items) {
                        if ("artist".equals(it.kind) && it.title != null) p.countryArtists.add(norm(it.title));
                        if ("playlist".equals(it.kind) && chartPl == null) chartPl = it.id;
                    }
                    List<YTItem> arts = clean(s.items, gl, "artist", null);
                    if (arts.size() >= 6) { synchronized (p) { p.artists.addAll(arts); } shelfOut.add(new Object[]{2, Nv105T.f("hm_artists", cname), arts}); }
                    List<YTItem> pls = clean(s.items, gl, "playlist", null);
                    synchronized (p) { p.playlists.addAll(pls); }
                }
                if (chartPl != null) {
                    String id = chartPl.startsWith("VL") ? chartPl : "VL" + chartPl;
                    List<NvYtm.Item> tr = new ArrayList<NvYtm.Item>();
                    for (NvYtm.Shelf s : browseGl(id, gl, null)) tr.addAll(s.items);
                    List<YTItem> songs = clean(tr, gl, "song", null);
                    synchronized (p) { p.songs.addAll(songs); }
                    if (songs.size() >= 8) shelfOut.add(new Object[]{1, Nv105T.f("hm_songs", cname), songs.subList(0, Math.min(20, songs.size()))});
                }
            } catch (Throwable t) { Log.w(NvCtx.TAG, "home105 charts " + gl, t); }
        }}));
        // 2. market playlists by theme (searches in the market's language)
        String[][] th = themes(gl);
        for (int i = 0; i < th.length; i++) {
            final String key = th[i][0], q = th[i][1];
            final int order = 3 + i;
            fs.add(ex.submit(new Runnable() { public void run() {
                try {
                    List<YTItem> pls = clean(searchGl(q, NvYtm.FEATURED_PLAYLISTS, gl), gl, "playlist", null);
                    if (pls.size() < MIN_SHELF) pls.addAll(clean(searchGl(q, NvYtm.COMMUNITY_PLAYLISTS, gl), gl, "playlist", null));
                    synchronized (p) { p.playlists.addAll(pls); }
                    if (pls.size() >= MIN_SHELF) shelfOut.add(new Object[]{order, Nv105T.f(key, cname), pls.subList(0, Math.min(12, pls.size()))});
                } catch (Throwable t) { Log.w(NvCtx.TAG, "home105 theme " + q, t); }
            }}));
        }
        // 3. market songs (new + popular)
        fs.add(ex.submit(new Runnable() { public void run() {
            try {
                List<YTItem> s = clean(searchGl(th[0][1], NvYtm.SONGS_FILTER, gl), gl, "song", null);
                synchronized (p) { p.songs.addAll(s); }
            } catch (Throwable t) { Log.w(NvCtx.TAG, "home105 songs " + gl, t); }
        }}));
        // 4. learn Indonesian artists from Indonesia's charts (only artists that do not chart in the market / US)
        if (!"ID".equals(gl)) fs.add(ex.submit(new Runnable() { public void run() {
            try {
                Set<String> idA = new HashSet<String>(), us = new HashSet<String>();
                org.json.JSONObject b = new org.json.JSONObject();
                b.put("formData", new org.json.JSONObject().put("selectedValues", new org.json.JSONArray().put("ID")));
                for (NvYtm.Shelf s : NvYtm.shelves(NvYtm.call("browse", b.put("browseId", "FEmusic_charts"), "ID", "en")))
                    for (NvYtm.Item it : s.items) if ("artist".equals(it.kind) && it.title != null) idA.add(norm(it.title));
                if (!"US".equals(gl)) {
                    org.json.JSONObject b2 = new org.json.JSONObject();
                    b2.put("formData", new org.json.JSONObject().put("selectedValues", new org.json.JSONArray().put("US")));
                    for (NvYtm.Shelf s : NvYtm.shelves(NvYtm.call("browse", b2.put("browseId", "FEmusic_charts"), "US", "en")))
                        for (NvYtm.Item it : s.items) if ("artist".equals(it.kind) && it.title != null) us.add(norm(it.title));
                }
                synchronized (p) { p.netCountry = NvYtm.netCountry; }
                for (String a : idA) if (!us.contains(a)) learnLater.add(a);
            } catch (Throwable t) { Log.w(NvCtx.TAG, "home105 learn", t); }
        }}));
        // 5. the market's own Home (only trusted when YouTube answered for that country, i.e. not IP-locked)
        fs.add(ex.submit(new Runnable() { public void run() {
            try {
                List<NvYtm.Shelf> hs = browseGl("FEmusic_home", gl, null);
                String nc = NvYtm.netCountry;
                if (nc != null && !nc.equals(gl)) { Log.i(NvCtx.TAG, "home105 market home answered for " + nc + ", skipped"); return; }
                int o = 20;
                for (NvYtm.Shelf s : hs) {
                    List<YTItem> items = clean(s.items, gl, null, null);
                    if (items.size() >= MIN_SHELF && items.size() * 10 >= s.items.size() * 8 && s.title != null && !reject(s.title))
                        shelfOut.add(new Object[]{o++, s.title, items});
                    for (YTItem m : items) {
                        String k = kind(m);
                        synchronized (p) { if (k.equals("song")) p.songs.add(m); else if (k.equals("playlist")) p.playlists.add(m); }
                    }
                }
            } catch (Throwable t) { Log.w(NvCtx.TAG, "home105 market home " + gl, t); }
        }}));
        long deadline = System.currentTimeMillis() + 9000;
        for (java.util.concurrent.Future<?> f : fs) {
            try { f.get(Math.max(1, deadline - System.currentTimeMillis()), java.util.concurrent.TimeUnit.MILLISECONDS); } catch (Throwable ignored) {}
        }
        ex.shutdownNow();
        synchronized (learnLater) { for (String a : learnLater) if (!p.countryArtists.contains(a)) learn(a); }
        learnLater.clear();
        // dedupe pools
        dedupe(p.songs); dedupe(p.playlists); dedupe(p.artists);
        List<Object[]> so = new ArrayList<Object[]>(shelfOut);
        Collections.sort(so, new java.util.Comparator<Object[]>() { public int compare(Object[] a, Object[] b) { return ((Integer) a[0]) - ((Integer) b[0]); } });
        Set<String> titles = new HashSet<String>();
        for (Object[] o : so) {
            String t = (String) o[1];
            if (!titles.add(norm(t))) continue;
            @SuppressWarnings("unchecked") List<YTItem> items = (List<YTItem>) o[2];
            p.cand.add(ours(t, items));
        }
        p.at = System.currentTimeMillis();
        Log.i(NvCtx.TAG, "home105 pool " + gl + " net=" + p.netCountry + " songs=" + p.songs.size() + " playlists=" + p.playlists.size()
                + " artists=" + p.artists.size() + " shelves=" + p.cand.size() + " learned=" + learnedSet().size());
        return p;
    }

    static final Set<String> learnLater = Collections.synchronizedSet(new HashSet<String>());

    static void dedupe(List<YTItem> l) {
        Set<String> ids = new HashSet<String>();
        for (java.util.Iterator<YTItem> it = l.iterator(); it.hasNext(); ) { YTItem m = it.next(); if (!ids.add(m.getId())) it.remove(); }
    }

    static boolean mainThread() { return android.os.Looper.myLooper() == android.os.Looper.getMainLooper(); }

    /** Current market pool; builds it synchronously when called off the main thread (Home loads on an IO coroutine). */
    static Pool pool() {
        final String gl = gl();
        final String hlNow = hl();
        Pool p = POOL;
        if (p != null && gl.equals(p.gl) && hlNow.equals(p.hl) && System.currentTimeMillis() - p.at < 3 * 3600_000L) return p;
        if (mainThread()) { prefetch(); return p != null && gl.equals(p.gl) && hlNow.equals(p.hl) ? p : null; }
        synchronized (POOL_LOCK) {
            p = POOL;
            if (p != null && gl.equals(p.gl) && hlNow.equals(p.hl) && System.currentTimeMillis() - p.at < 3 * 3600_000L) return p;
            Pool n = buildPool(gl);
            n.hl = hlNow;
            if (!n.cand.isEmpty() || !n.playlists.isEmpty()) POOL = n;
            return n;
        }
    }

    public static void prefetch() {
        if (poolLoading) return;
        poolLoading = true;
        try {
            NvUtil.NET.execute(new Runnable() { public void run() { try { pool(); } finally { poolLoading = false; } } });
        } catch (Throwable t) { poolLoading = false; }
    }

    /** take n unused items of a kind from the pool */
    static List<YTItem> take(Pool p, String kind, Set<String> used, int n) {
        List<YTItem> src = kind.equals("song") ? p.songs : kind.equals("artist") ? p.artists : kind.equals("playlist") ? p.playlists : null;
        List<YTItem> r = new ArrayList<YTItem>();
        if (src == null || n <= 0) return r;
        synchronized (p) {
            for (YTItem m : src) {
                if (r.size() >= n) break;
                String k = kind + ":" + m.getId();
                if (used.contains(k)) continue;
                used.add(k);
                r.add(m);
            }
        }
        return r;
    }

    /** adapt a shelf whose content was Indonesian: search the shelf's theme in the market */
    static List<YTItem> adapt(String title, String kind, int n, String gl, Set<String> used) {
        if (title == null || title.trim().isEmpty() || mainThread()) return new ArrayList<YTItem>();
        try {
            String q = title.replaceAll("[\\p{So}\\p{Cn}]", " ").trim();
            if (q.isEmpty()) return new ArrayList<YTItem>();
            String n2 = NvDiscover.countryQueryName(gl);
            String params = "song".equals(kind) ? NvYtm.SONGS_FILTER : NvYtm.FEATURED_PLAYLISTS;
            List<YTItem> got = clean(searchGl(q + " " + n2, params, gl), gl, "song".equals(kind) ? "song" : "playlist", null);
            List<YTItem> r = new ArrayList<YTItem>();
            for (YTItem m : got) {
                if (r.size() >= n) break;
                if (used.add(kind(m) + ":" + m.getId())) r.add(m);
            }
            return r;
        } catch (Throwable t) { Log.w(NvCtx.TAG, "home105 adapt " + title, t); return new ArrayList<YTItem>(); }
    }

    // --------------------------------------------------------------------- hooks
    /** HomePage constructor hook (vc8: also gets chips; chips == null -> continuation page). */
    public static List sections2(List chips, List in) { return process(in, chips != null); }

    /** kept for old call sites */
    public static List sections(List in) { return process(in, true); }

    static List process(List in, boolean firstPage) {
        if (in == null) return null;
        try { Nv110Lib.noteHome(in); } catch (Throwable ignored) {} // 1.10: remember account mixes for Perpustakaan
        try {
            // 240: ganti nama rak SEBELUM jalan pintas salinan/cache,
            // salinan lama tidak boleh lolos dengan nama lama
            {
                List<Object> rn = null;
                for (int i = 0; i < in.size(); i++) {
                    Object o = in.get(i);
                    if (!(o instanceof HomePage.Section)) continue;
                    HomePage.Section sec = (HomePage.Section) o;
                    String rt = shelfTitle(sec.title);
                    if (rt != null && !rt.equals(sec.title)) {
                        if (rn == null) rn = new ArrayList<Object>(in);
                        HomePage.Section ns = new HomePage.Section(rt, sec.label,
                                sec.thumbnail, sec.endpoint, sec.items);
                        synchronized (OURS) { OURS.add(ns); }
                        rn.set(i, ns);
                    }
                }
                if (rn != null) in = rn;
            }
            synchronized (OURS) { for (Object o : in) if (OURS.contains(o)) return in; } // already processed (HomePage.copy)
            final String gl = gl();
            boolean id = "ID".equals(gl);
            Pool p = id ? null : pool();
            if (id) { prefetchId(); }
            Set<String> used = new HashSet<String>();
            for (Object o : in) {
                if (!(o instanceof HomePage.Section)) continue;
                List items = ((HomePage.Section) o).items;
                if (items != null) for (Object it : items) if (it instanceof YTItem) used.add(kind(it) + ":" + ((YTItem) it).getId());
            }
            List<Object> out = new ArrayList<Object>();
            int dropped = 0, adapted = 0, refilled = 0;
            for (Object o : in) {
                if (!(o instanceof HomePage.Section)) { out.add(o); continue; }
                HomePage.Section s = (HomePage.Section) o;
                String rt239 = shelfTitle(s.title);
                if (rt239 != null && !rt239.equals(s.title)) {
                    s = new HomePage.Section(rt239, s.label, s.thumbnail, s.endpoint, s.items);
                    synchronized (OURS) { OURS.add(s); }
                }
                boolean badTitle = blocked(s.title) || (!id && (reject(s.title) || reject(s.label)));
                List src = s.items == null ? new ArrayList() : s.items;
                int orig = src.size();
                List<Object> keep = new ArrayList<Object>();
                Map<String, Integer> lostKinds = new LinkedHashMap<String, Integer>();
                for (Object it : src) {
                    boolean bad = it == null || (title(it) != null && blocked(title(it))) || (!id && indoItem(it));
                    if (bad) { String k = it == null ? "?" : kind(it); lostKinds.put(k, lostKinds.containsKey(k) ? lostKinds.get(k) + 1 : 1); }
                    else keep.add(it);
                }
                int lost = orig - keep.size();
                if (!badTitle && lost == 0) { out.add(s); continue; }
                // Indonesian-centric shelf (title, or >= 40% Indonesian items): its other items are suspect too -> rebuild fully
                boolean centric = badTitle || (!id && orig > 0 && lost * 10 >= orig * 4);
                if (centric && !id) {
                    String mainKind = mainKind(src);
                    List<YTItem> fresh = badTitle ? new ArrayList<YTItem>() : adapt(s.title, mainKind, Math.max(orig, MIN_SHELF), gl, used);
                    if (fresh.size() >= Math.max(MIN_SHELF, Math.min(orig, 10))) {
                        out.add(ours(s.title, fresh)); adapted++;
                    } else dropped++;
                    continue;
                }
                // a few bad items: refill each with the same kind from the market pool, else drop the whole shelf
                List<Object> items = new ArrayList<Object>(keep);
                boolean full = true;
                for (Map.Entry<String, Integer> e : lostKinds.entrySet()) {
                    List<YTItem> add = id ? refillId(e.getKey(), used, e.getValue()) : (p == null ? new ArrayList<YTItem>() : take(p, e.getKey(), used, e.getValue()));
                    items.addAll(add);
                    if (add.size() < e.getValue()) full = false;
                }
                if (!full || items.size() < Math.min(orig, MIN_SHELF)) { dropped++; continue; }
                HomePage.Section ns = new HomePage.Section(s.title, s.label, s.thumbnail, s.endpoint, items);
                synchronized (OURS) { OURS.add(ns); }
                out.add(ns); refilled++;
            }
            // market shelves: always on the first page for a non-Indonesian market (charts, trending, top artists, themes),
            // interleaved after the first personal shelf so Home looks like the market's Home
            int addedMarket = 0;
            if (!id && firstPage && p != null) {
                Set<String> titles = new HashSet<String>();
                for (Object o : out) if (o instanceof HomePage.Section) titles.add(norm(((HomePage.Section) o).title));
                int pos = Math.min(out.size(), 1);
                for (HomePage.Section c : p.cand) {
                    if (titles.contains(norm(c.title))) continue;
                    out.add(Math.min(pos, out.size()), c);
                    pos += 2;
                    addedMarket++;
                }
            }
            Log.i(NvCtx.TAG, "home105 gl=" + gl + " first=" + firstPage + " in=" + in.size() + " out=" + out.size() + " dropped=" + dropped
                    + " adapted=" + adapted + " refilled=" + refilled + " market=" + addedMarket + " pool=" + (p == null ? "none" : p.netCountry));
            return out;
        } catch (Throwable t) {
            Log.w(NvCtx.TAG, "home105 filter", t);
            return in;
        }
    }

    static String mainKind(List src) {
        Map<String, Integer> c = new LinkedHashMap<String, Integer>();
        String best = "playlist"; int bn = 0;
        for (Object o : src) if (o != null) { String k = kind(o); int v = (c.containsKey(k) ? c.get(k) : 0) + 1; c.put(k, v); if (v > bn) { bn = v; best = k; } }
        return best.equals("song") ? "song" : "playlist";
    }

    // ---- Indonesia content country: only the 5 blocked playlists are replaced (with other Indonesian playlists)
    static final List<YTItem> ID_CACHE = new CopyOnWriteArrayList<YTItem>();
    static volatile boolean idLoading;
    static void prefetchId() {
        if (!ID_CACHE.isEmpty() || idLoading) return;
        if (!mainThread()) { loadId(); return; }
        idLoading = true;
        try { NvUtil.NET.execute(new Runnable() { public void run() { try { loadId(); } finally { idLoading = false; } } }); } catch (Throwable t) { idLoading = false; }
    }
    static void loadId() {
        Set<String> seen = new HashSet<String>();
        for (String[] t : themes("ID")) {
            try { ID_CACHE.addAll(clean(searchGl(t[1], NvYtm.FEATURED_PLAYLISTS, "ID"), "ID", "playlist", seen)); } catch (Throwable e) { Log.w(NvCtx.TAG, "home105 id " + t[1], e); }
            if (ID_CACHE.size() >= 30) break;
        }
    }
    static List<YTItem> refillId(String kind, Set<String> used, int n) {
        List<YTItem> r = new ArrayList<YTItem>();
        if (!"playlist".equals(kind)) return r;
        for (YTItem m : ID_CACHE) {
            if (r.size() >= n) break;
            if (used.add("playlist:" + m.getId())) r.add(m);
        }
        return r;
    }

    /** ExplorePage constructor hook: New releases ("Rilis baru") on Home + Explore. New releases is a global list
     *  (checked: FEmusic_new_releases is identical for FR/JP/US), so for a non-Indonesian market Indonesian albums are hidden. */
    public static List newReleases(List in) {
        if (in == null) return null;
        try {
            if ("ID".equals(gl())) return in;
            List<Object> out = new ArrayList<Object>(in.size());
            int drop = 0;
            for (Object o : in) { if (o != null && indoItem(o)) { drop++; continue; } out.add(o); }
            if (drop > 0) Log.i(NvCtx.TAG, "home105 new releases: hid " + drop + " for " + gl());
            return drop > 0 ? out : in;
        } catch (Throwable t) { Log.w(NvCtx.TAG, "home105 releases", t); return in; }
    }

    /** Community playlists / daily discover lists on Home: drop rejected entries. */
    public static List filterList(List in) {
        if (in == null) return null;
        try {
            boolean id = "ID".equals(gl());
            List<Object> out = new ArrayList<Object>(in.size());
            boolean changed = false;
            for (Object o : in) {
                if (o == null) { out.add(o); continue; }
                String t = title(o);
                if ((t != null && blocked(t)) || (!id && indoItem(o))) { changed = true; continue; }
                out.add(o);
            }
            return changed ? out : in;
        } catch (Throwable t) { return in; }
    }
}
