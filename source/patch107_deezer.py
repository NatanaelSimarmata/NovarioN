#!/usr/bin/env python3
"""1.07: Spotify tab content from Deezer's free public API (no key). Edits java/.../Nv106Sp.java in place (idempotent guard)."""
import re, sys, pathlib
P = pathlib.Path(__file__).parent / 'java/com/novarion/app/nv/Nv106Sp.java'
s = P.read_text(encoding='utf-8')
if 'DEEZER_107' in s:
    print('already patched'); sys.exit(0)

def rep(old, new, count=1):
    global s
    n = s.count(old)
    if n < 1:
        raise SystemExit('NOT FOUND: ' + old[:80])
    s = s.replace(old, new, count if count else n)

# ---- texts: neutral wording (data comes from Deezer; tab label stays the one string resource)
def setp(key, *vals):
    global s
    m = re.search(r'        Nv105T\.p\("' + key + r'",.*?\);\n', s)
    if not m: raise SystemExit('no text ' + key)
    s = s[:m.start()] + '        Nv105T.p("%s", %s);\n' % (key, ', '.join('"%s"' % v for v in vals)) + s[m.end():]

setp('sp_tab_hint', "Search a worldwide music catalog: songs, albums, artists and playlists.", "Cari di katalog musik seluruh dunia: lagu, album, artis, dan playlist.", "Recherchez dans un catalogue musical mondial : titres, albums, artistes et playlists.", "Keress egy világméretű zenei katalógusban: dalok, albumok, előadók és lejátszási listák.", "世界中の音楽カタログを検索：曲、アルバム、アーティスト、プレイリスト。", "搜尋全球音樂曲庫：歌曲、專輯、藝人和播放清單。")
setp('sp_net', "Can't reach the music catalog. Check your connection.", "Tidak bisa terhubung ke katalog musik. Cek koneksimu.", "Impossible de joindre le catalogue musical. Vérifiez votre connexion.", "A zenei katalógus nem érhető el. Ellenőrizd a kapcsolatot.", "音楽カタログに接続できません。接続を確認してください。", "無法連線到音樂曲庫，請檢查網絡。")
setp('sp_rate', "Search is busy. Try again in %d s.", "Pencarian sedang sibuk. Coba lagi dalam %d detik.", "La recherche est occupée. Réessayez dans %d s.", "A keresés foglalt. Próbáld újra %d mp múlva.", "検索が混雑しています。%d秒後に再試行してください。", "搜尋繁忙，請於 %d 秒後再試。")
setp('sp_fail', "Search unavailable, try later", "Pencarian tidak tersedia, coba lagi nanti", "Recherche indisponible, réessayez plus tard", "A keresés nem érhető el, próbáld később", "検索は利用できません。後でお試しください", "搜尋暫時無法使用，請稍後再試")
setp('sp_none', "No results", "Tidak ada hasil", "Aucun résultat", "Nincs találat", "結果がありません", "沒有結果")
setp('sp_empty_list', "No songs here.", "Tidak ada lagu di sini.", "Aucun titre ici.", "Itt nincs dal.", "曲がありません。", "這裡沒有歌曲。")
rep('        Nv105T.p("sp_lib_search",',
    '        Nv105T.p("sp_attr", "Data by Deezer", "Data dari Deezer", "Données fournies par Deezer", "Adatok: Deezer", "データ提供：Deezer", "資料由 Deezer 提供");\n'
    '        Nv105T.p("sp_lib_search",')

# ---- tab always usable (no key needed); key card hidden
rep('public static boolean usable() { return hasKey() || workerOn(); }',
    'public static boolean usable() { return true; } // 1.07: Deezer public API, no key')
rep('    public static void keyCard(Composer c) {\n',
    '    public static void keyCard(Composer c) {\n        if (true) return; // 1.07: tab uses Deezer, no Spotify key card\n')

# ---- model: large image
rep('        public int total = -1;\n', '        public int total = -1;\n        public String imgL, isrc;\n')

# ---- replace Spotify search/load with Deezer
a = s.index('    static Res search(String q) throws SpErr {')
b = s.index('    // =================================================================== YouTube Music matching')
DZ = r'''    // =================================================================== DEEZER_107: catalog from api.deezer.com (free, no key, no login)
    static final ExecutorService DZP = Executors.newFixedThreadPool(4);
    static final String DZ = "https://api.deezer.com/";

    /** GET api.deezer.com; Deezer reports errors as HTTP 200 + {"error":{code,...}}. code 4 = quota (50 req / 5 s). */
    static JSONObject dz(String pathAndQuery) throws SpErr {
        long now = System.currentTimeMillis();
        if (now < blockedUntil) throw new SpErr(3, (int) ((blockedUntil - now + 999) / 1000), "blocked");
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(DZ + pathAndQuery).openConnection();
            h.setConnectTimeout(12000); h.setReadTimeout(15000);
            h.setRequestProperty("Accept", "application/json");
            int code = h.getResponseCode();
            if (code == 429) throw rate(h);
            if (code != 200) throw new SpErr(code >= 500 ? 7 : 5, 0, "dz " + code);
            JSONObject j = new JSONObject(readAll(h.getInputStream()));
            JSONObject e = j.optJSONObject("error");
            if (e != null) {
                int ec = e.optInt("code", 0);
                if (ec == 4) { blockedUntil = System.currentTimeMillis() + 5000L; throw new SpErr(3, 5, "dz quota"); }
                if (ec == 800 || ec == 801 || ec == 802) throw new SpErr(4, 0, "dz no data");
                throw new SpErr(5, 0, "dz err " + ec);
            }
            return j;
        } catch (SpErr e) {
            throw e;
        } catch (java.io.IOException e) {
            throw new SpErr(2, 0, "network");
        } catch (Throwable e) {
            throw new SpErr(5, 0, "parse");
        } finally {
            if (h != null) try { h.disconnect(); } catch (Throwable ignored) {}
        }
    }

    static String s(JSONObject o, String k) { if (o == null || o.isNull(k)) return ""; return o.optString(k, ""); }
    static String id(JSONObject o) { if (o == null) return ""; Object v = o.opt("id"); return v == null || o.isNull("id") ? "" : String.valueOf(v); }

    public static It dzTrack(JSONObject o, String albumImg, String albumImgL, String albumName) {
        if (o == null || id(o).length() == 0) return null;
        if (o.has("readable") && !o.optBoolean("readable", true) && o.optString("title", "").length() == 0) return null;
        It t = new It();
        t.kind = "track"; t.id = "dz" + id(o);
        t.name = s(o, "title");
        if (t.name.length() == 0) return null;
        JSONObject ar = o.optJSONObject("artist");
        if (ar != null && s(ar, "name").length() > 0) t.artists.add(s(ar, "name"));
        JSONArray contrib = o.optJSONArray("contributors");
        if (contrib != null) for (int i = 0; i < contrib.length(); i++) { String n = s(contrib.optJSONObject(i), "name"); if (n.length() > 0 && !t.artists.contains(n)) t.artists.add(n); }
        t.durMs = o.optInt("duration", 0) * 1000;
        t.isrc = s(o, "isrc");
        JSONObject al = o.optJSONObject("album");
        t.album = al != null ? s(al, "title") : (albumName == null ? "" : albumName);
        t.img = al != null ? s(al, "cover_medium") : "";
        t.imgL = al != null ? s(al, "cover_xl") : "";
        if (t.img.length() == 0) t.img = albumImg;
        if (t.imgL == null || t.imgL.length() == 0) t.imgL = albumImgL != null ? albumImgL : t.img;
        t.sub = TextUtils.join(", ", t.artists);
        return t;
    }

    public static List<It> dzTracks(JSONObject j, String albumImg, String albumImgL, String albumName) {
        List<It> r = new ArrayList<It>();
        JSONArray a = j == null ? null : j.optJSONArray("data");
        if (a == null) return r;
        for (int i = 0; i < a.length(); i++) { It t = dzTrack(a.optJSONObject(i), albumImg, albumImgL, albumName); if (t != null) r.add(t); }
        return r;
    }

    public static List<It> dzAlbums(JSONObject j, String artistName) {
        List<It> r = new ArrayList<It>();
        JSONArray a = j == null ? null : j.optJSONArray("data");
        if (a == null) return r;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i); if (o == null || id(o).length() == 0) continue;
            It t = new It(); t.kind = "album"; t.id = id(o); t.name = s(o, "title");
            JSONObject ar = o.optJSONObject("artist");
            String an = ar != null ? s(ar, "name") : (artistName == null ? "" : artistName);
            if (an.length() > 0) t.artists.add(an);
            t.img = s(o, "cover_medium"); t.imgL = s(o, "cover_xl");
            t.total = o.optInt("nb_tracks", -1);
            String yr = s(o, "release_date"); if (yr.length() >= 4) yr = yr.substring(0, 4);
            t.sub = an + (yr.length() == 4 ? (an.length() > 0 ? " • " : "") + yr : "");
            r.add(t);
        }
        return r;
    }

    public static List<It> dzArtists(JSONObject j) {
        List<It> r = new ArrayList<It>();
        JSONArray a = j == null ? null : j.optJSONArray("data");
        if (a == null) return r;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i); if (o == null || id(o).length() == 0) continue;
            It t = new It(); t.kind = "artist"; t.id = id(o); t.name = s(o, "name");
            t.img = s(o, "picture_medium"); t.imgL = s(o, "picture_xl"); t.sub = "";
            r.add(t);
        }
        return r;
    }

    public static List<It> dzPlaylists(JSONObject j) {
        List<It> r = new ArrayList<It>();
        JSONArray a = j == null ? null : j.optJSONArray("data");
        if (a == null) return r;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i); if (o == null || id(o).length() == 0) continue;
            It t = new It(); t.kind = "playlist"; t.id = id(o); t.name = s(o, "title");
            t.img = s(o, "picture_medium"); t.imgL = s(o, "picture_xl");
            t.total = o.optInt("nb_tracks", -1);
            JSONObject u = o.optJSONObject("user"); if (u == null) u = o.optJSONObject("creator");
            t.sub = u != null ? s(u, "name") : "";
            r.add(t);
        }
        return r;
    }

    static Res search(final String q) throws SpErr {
        String k = q.trim().toLowerCase();
        synchronized (RES) { Res c = RES.get(k); if (c != null) return c; }
        // international: Deezer search has no country parameter here (worldwide catalog)
        final String e = enc(q.trim());
        final String[] paths = {"search?q=" + e + "&limit=25", "search/artist?q=" + e + "&limit=10", "search/album?q=" + e + "&limit=25", "search/playlist?q=" + e + "&limit=25"};
        final JSONObject[] out = new JSONObject[4];
        final SpErr[] errs = new SpErr[4];
        java.util.List<java.util.concurrent.Future<?>> fs = new ArrayList<java.util.concurrent.Future<?>>();
        for (int i = 0; i < 4; i++) {
            final int n = i;
            fs.add(DZP.submit(new Runnable() { public void run() { try { out[n] = dz(paths[n]); } catch (SpErr x) { errs[n] = x; } } }));
        }
        for (java.util.concurrent.Future<?> f : fs) { try { f.get(); } catch (Throwable ignored) {} }
        if (out[0] == null && out[1] == null && out[2] == null && out[3] == null) throw errs[0] != null ? errs[0] : new SpErr(5, 0, "dz");
        Res r = new Res();
        r.tracks.addAll(dzTracks(out[0], null, null, null));
        r.artists.addAll(dzArtists(out[1]));
        r.albums.addAll(dzAlbums(out[2], null));
        r.playlists.addAll(dzPlaylists(out[3]));
        synchronized (RES) { RES.put(k, r); }
        return r;
    }

    static final class ListData { List<It> tracks = new ArrayList<It>(); List<It> albums = new ArrayList<It>(); int msg; }

    static final int MAX_LIST = 200;

    /** Follows Deezer's "next" links (same host only) up to MAX_LIST tracks. */
    static List<It> dzPaged(String first, String img, String imgL, String albumName) throws SpErr {
        List<It> r = new ArrayList<It>();
        String path = first;
        int pages = 0;
        while (path != null && r.size() < MAX_LIST && pages < 5) {
            JSONObject j = dz(path);
            r.addAll(dzTracks(j, img, imgL, albumName));
            pages++;
            String nx = j.optString("next", "");
            path = nx.startsWith(DZ) ? nx.substring(DZ.length()) : null;
        }
        if (r.size() > MAX_LIST) r = new ArrayList<It>(r.subList(0, MAX_LIST));
        return r;
    }

    static ListData load(It it) throws SpErr {
        ListData d = new ListData();
        if ("album".equals(it.kind)) {
            d.tracks = dzPaged("album/" + it.id + "/tracks?limit=100", it.img, it.imgL, it.name);
        } else if ("playlist".equals(it.kind)) {
            try { d.tracks = dzPaged("playlist/" + it.id + "/tracks?limit=100", null, null, null); }
            catch (SpErr e) { if (e.kind != 4) throw e; }
        } else if ("artist".equals(it.kind)) {
            try { d.tracks = dzTracks(dz("artist/" + it.id + "/top?limit=50"), null, null, null); }
            catch (SpErr e) { if (e.kind != 4) throw e; }
            try { d.albums = dzAlbums(dz("artist/" + it.id + "/albums?limit=25"), it.name); }
            catch (SpErr e) { if (e.kind != 4) throw e; }
        }
        return d;
    }

    /** Tab label = the one string resource search_source_device (currently "Spotify"). */
    static String brand(Context c) {
        try { int r = c.getResources().getIdentifier("search_source_device", "string", c.getPackageName()); if (r != 0) return c.getString(r); } catch (Throwable ignored) {}
        return "Spotify";
    }

    static TextView attr(Context c) {
        TextView a = new TextView(c);
        a.setText(t("sp_attr")); a.setTextColor(fg2(c)); a.setTextSize(11); a.setAlpha(0.7f); a.setGravity(Gravity.CENTER);
        a.setPadding(dp(c, 16), dp(c, 18), dp(c, 16), dp(c, 8));
        return a;
    }

'''
s = s[:a] + DZ + s[b:]

# ---- UI
rep('TextView logo = text("Spotify", 22, GREEN, true);', 'TextView logo = text(brand(c), 22, GREEN, true);')
rep('            sv.scrollTo(0, 0);\n', '            list.addView(attr(c));\n            sv.scrollTo(0, 0);\n')
rep('final boolean keyIssue = e != null && e.kind == 1;', 'final boolean keyIssue = false;')
rep('TextView r = pill(c, e != null && e.kind == 1 ? t("sp_set_key") : t("sp_retry"), true);', 'TextView r = pill(c, t("sp_retry"), true);')
rep('NvUtil.play(l, 0, "Spotify • " + it.name);', 'NvUtil.play(l, 0, brand(c) + " • " + it.name);')
rep('NvUtil.play(l, idx, "Spotify • " + src.name);', 'NvUtil.play(l, idx, brand(c) + " • " + src.name);')
rep('brand.setText("Spotify");', 'brand.setText(brand(c));')
rep('try { NvUtil.image(art, it.img, asz); } catch (Throwable ignored) {}',
    'try { NvUtil.image(art, it.imgL != null && it.imgL.length() > 0 ? it.imgL : it.img, asz); } catch (Throwable ignored) {}')
# attribution under list screen content
rep('''                if (!L.albums.isEmpty()) {
                    body.addView(hdr(c, t("sp_albums")));
                    for (int i = 0; i < L.albums.size(); i++) body.addView(row(c, L.albums, i, null));
                }
''', '''                if (!L.albums.isEmpty()) {
                    body.addView(hdr(c, t("sp_albums")));
                    for (int i = 0; i < L.albums.size(); i++) body.addView(row(c, L.albums, i, null));
                }
                body.addView(attr(c));
''')

# ---- ListCtl: match at most a 50-song window (lists can now be up to 200 songs)
rep('''            final int n = tracks.size();
            final NvYtm.Item[] out = new NvYtm.Item[n];''', '''            final int n0 = tracks.size();
            final int base = from >= 0 ? from : 0;
            final int n = Math.min(n0, base + 50);
            final NvYtm.Item[] out = new NvYtm.Item[n];''')
rep('''            status.setText(f("sp_matching_n", 0, n));''', '''            final int total = n - base;
            status.setText(f("sp_matching_n", 0, total));''')
rep('''            for (int k = 0; k < n; k++) if (k != from) order.add(k);''', '''            for (int k = base; k < n; k++) if (k != from) order.add(k);''')
rep('''                        status.setText(f("sp_matching_n", d, n));''', '''                        status.setText(f("sp_matching_n", d, total));''')
rep('''                        if (d == n) finish(out, from);''', '''                        if (d == total) finish(out, from);''')

P.write_text(s, encoding='utf-8')
print('patched OK')
