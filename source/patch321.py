#!/usr/bin/env python3
# 321 (1.30 vc30): Nova tes 21:43 + 21:45/21:46 WIB
# 1. Nama tampil penyedia lirik Batak Simalungun -> samaran Velora Lyrics "Velora Lyrics"
#    (tanpa unsur suku/budaya), tetap paling bawah di bawah NovarioN AI.
#    Sumber asli: KlikBatak.com + Doding Simalungun (atribusi di dalam lirik tetap).
#    Info Nova: tidak ada API resmi Batak Simalungun; LRCLIB/SimpMusic/LyricsPlus/
#    BetterLyrics sudah ada di daftar dan bukan sumber Batak khusus.
# 2. Lirik tidak muncul: akar = dua sumber ditanya BERURUTAN dalam budget 6,5 dtk
#    (KlikBatak terukur 1,6-5,6 dtk, Doding sering tidak kebagian), walk Otomatis
#    berurutan 7 dtk/penyedia dengan Batak di ekor (kehabisan cap sebelum dicoba),
#    tap manual dipotong 9 dtk. Perbaikan: paralel dua sumber, budget Batak 14 dtk,
#    tap manual 16 dtk, walk menjalankan Batak paralel sejak awal dan menggabungkan
#    hasilnya sebelum plain lain/AI diputuskan.
# 3. Hapus teks "Unduhan selalu memakai YouTube." + klausa "bila tidak ada lossless
#    terbaik di bawahnya yang diputar dan labelnya jujur" (semua 6 bahasa).
import io, sys

def edit(path, pairs):
    s = io.open(path, encoding='utf-8').read()
    for old, new in pairs:
        n = s.count(old)
        assert n >= 1, (path, old[:70], n)
        s = s.replace(old, new)
    io.open(path, 'w', encoding='utf-8').write(s)
    print('ok', path, len(pairs))

J = 'java/com/novarion/app/nv/'

# --- 1. nama samaran Velora Lyrics (tampil saja; kunci internal tetap) ---
edit(J + 'Nv149LyPure.java', [
    ('"Batak Simalungun"', '"Velora Lyrics"'),
])

# --- 3. hapus teks (6 bahasa) ---
edit(J + 'Nv146Aq.java', [
    (' Downloads always use YouTube.', ''),
    (' Unduhan selalu memakai YouTube.', ''),
    (' Les téléchargements utilisent toujours YouTube.', ''),
    (' A letöltések mindig YouTube-ot használnak.', ''),
    ('ダウンロードは常に YouTube を使います。', ''),
    ('下載一律使用 YouTube。', ''),
    (', otherwise the best lossless below them plays and the label says so.', '.'),
    (', bila tidak ada lossless terbaik di bawahnya yang diputar dan labelnya jujur.', '.'),
    (', sinon le meilleur lossless en dessous est lu et l’étiquette le dit.', '.'),
    (', különben az alatta lévő legjobb lossless szól, és a címke ezt jelzi.', '.'),
    ('、なければ下の最良の lossless を再生し、ラベルに正直に表示します。', '。'),
    ('，否則播放其下最佳的 lossless 並如實標示。', '。'),
])

# --- 2a. budget Batak 14 dtk + dua sumber paralel ---
edit(J + 'Nv149LyNet.java', [
    ('''    static final long BUDGET_MS = 6500;''',
     '''    static final long BUDGET_MS = 6500;
    /** 321: Batak (tampil "Velora Lyrics") — KlikBatak lambat terukur 1,6-5,6 dtk/query dan
     *  Doding fallback berurutan sering kehabisan budget 6,5 dtk (Nova: lirik tidak muncul).
     *  Budget khusus 14 dtk + dua sumber ditanya paralel di batak(). */
    static final long BUDGET_BATAK_MS = 14000;'''),
    ('''            final long deadline = System.currentTimeMillis() + (k == Nv149LyPure.K_AI ? BUDGET_AI_MS : BUDGET_MS);''',
     '''            final long deadline = System.currentTimeMillis() + (k == Nv149LyPure.K_AI ? BUDGET_AI_MS
                    : k == Nv149LyPure.K_BATAK ? BUDGET_BATAK_MS : BUDGET_MS);'''),
])

# batak(): ganti badan berurutan jadi paralel. Potong dari penanda sampai sebelum AI.
p = J + 'Nv149LyNet.java'
s = io.open(p, encoding='utf-8').read()
start = s.index('    static String batak(String t, String a, long deadline) throws Exception {')
end = s.index('    // ------------------------------------------------------------------ 251: NovarioN AI')
new_body = '''    static String batak(final String t, final String a, long deadline) throws Exception {
        String key = Nv149LyPure.norm(t) + "|" + Nv149LyPure.norm(Nv149LyPure.firstArtist(a));
        String hit = BATAK_CACHE.get(key);
        if (hit != null) return BATAK_MISS.equals(hit) ? null : hit;
        final String q = query(t, a);
        // 321: dua sumber PARALEL (dulu berurutan dalam 6,5 dtk: KlikBatak lambat membuat
        // Doding tidak kebagian waktu -> lirik tidak muncul di HP Nova). KlikBatak tetap
        // diutamakan bila keduanya ketemu; miss hanya di-cache bila keduanya benar ditanya.
        java.util.concurrent.Future<String[]> fKb = POOL.submit(new java.util.concurrent.Callable<String[]>() {
            public String[] call() { return batakKlik(t, a, q); }
        });
        java.util.concurrent.Future<String[]> fDo = POOL.submit(new java.util.concurrent.Callable<String[]>() {
            public String[] call() { return batakDoding(t, a, q); }
        });
        String[] kb = batakWait(fKb, deadline), dor = null;
        if (kb == null || kb[0] == null) dor = batakWait(fDo, deadline);
        else fDo.cancel(true);
        String out = kb != null && kb[0] != null ? kb[0] : (dor != null ? dor[0] : null);
        boolean complete = kb != null && kb[1] != null && (out != null || (dor != null && dor[1] != null));
        if (BATAK_CACHE.size() > 400) BATAK_CACHE.clear();
        if (out != null || complete) BATAK_CACHE.put(key, out == null ? BATAK_MISS : out);
        return out;
    }

    /** {lirik|null, "asked"|null} — asked null = sumber error/timeout, miss tidak boleh di-cache. */
    static String[] batakWait(java.util.concurrent.Future<String[]> f, long deadline) {
        try {
            long left = deadline - System.currentTimeMillis();
            if (left <= 0) { f.cancel(true); return null; }
            return f.get(left, java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (Throwable e) { f.cancel(true); return null; }
    }

    static String[] batakKlik(String t, String a, String q) {
        String raw = get("https://klikbatak.com/wp-json/wp/v2/posts?search=" + enc(q)
                + "&per_page=10&_fields=title,link,slug,content", "https://klikbatak.com/", UA_NV);
        if (raw == null) return new String[]{null, null};
        try {
            JSONArray posts = new JSONArray(raw);
            for (int i = 0; i < posts.length(); i++) {
                JSONObject post = posts.optJSONObject(i);
                if (post == null) continue;
                JSONObject title = post.optJSONObject("title"), content = post.optJSONObject("content");
                String pt = title == null ? "" : title.optString("rendered", "");
                String html = content == null ? "" : content.optString("rendered", "");
                if (!Nv149LyPure.batakPostOk(t, a, pt, html, true)) continue;
                String plain = Nv149LyPure.klikBatakPlain(html);
                if (plain == null) continue;
                String link = post.optString("link", "");
                return new String[]{"\\u2014 Lirik dari KlikBatak.com \\u2014"
                        + (link.startsWith("https://klikbatak.com/") ? "\\n" + link : "") + "\\n\\n" + plain, "asked"};
            }
        } catch (Throwable ignored) {}
        return new String[]{null, "asked"};
    }

    static String[] batakDoding(String t, String a, String q) {
        String feed = get("https://dodingsimalungun.blogspot.com/feeds/posts/default?alt=json&q=" + enc(q),
                "https://dodingsimalungun.blogspot.com/", UA_NV);
        if (feed == null) return new String[]{null, null};
        JSONObject root = obj(feed);
        JSONObject f = root == null ? null : root.optJSONObject("feed");
        JSONArray entries = f == null ? null : f.optJSONArray("entry");
        if (entries != null) {
            for (int i = 0; i < entries.length(); i++) {
                JSONObject e = entries.optJSONObject(i);
                if (e == null) continue;
                JSONObject title = e.optJSONObject("title"), content = e.optJSONObject("content");
                String pt = title == null ? "" : title.optString("$t", "");
                String html = content == null ? "" : content.optString("$t", "");
                if (!Nv149LyPure.batakPostOk(t, a, pt, html, false)) continue;
                String plain = Nv149LyPure.klikBatakPlain(html);
                if (plain == null) continue;
                String link = "";
                JSONArray links = e.optJSONArray("link");
                if (links != null) for (int j = 0; j < links.length(); j++) {
                    JSONObject l = links.optJSONObject(j);
                    if (l != null && "alternate".equals(l.optString("rel"))) link = l.optString("href", "");
                }
                return new String[]{"\\u2014 Lirik dari Doding Simalungun (dodingsimalungun.blogspot.com) \\u2014"
                        + (link.startsWith("https://dodingsimalungun.blogspot.com/") ? "\\n" + link : "") + "\\n\\n" + plain, "asked"};
            }
        }
        return new String[]{null, "asked"};
    }

'''
s = s[:start] + new_body + s[end:]
io.open(p, 'w', encoding='utf-8').write(s)
print('ok batak paralel')

# --- 2b. tap manual Batak 16 dtk + walk paralel ---
edit(J + 'Nv149Ly.java', [
    ('''    public static long fetchTimeoutMs(String providerName) {
        return "NovarioN AI".equals(providerName) ? Nv149LyPure.AI_STEP_MS : 9000L;
    }''',
     '''    public static long fetchTimeoutMs(String providerName) {
        if ("NovarioN AI".equals(providerName)) return Nv149LyPure.AI_STEP_MS;
        // 321: "Velora Lyrics" (Batak) budget sendiri 14 dtk, tap manual jangan dipotong 9 dtk.
        if ("Velora Lyrics".equals(providerName)) return 16000L;
        return 9000L;
    }'''),
])

p = J + 'Nv149Ly.java'
s = io.open(p, encoding='utf-8').read()
old = '''        int nonAi = 0, tried = 0;
        for (Nv147LySrc.Src s : all) if (!Nv149LyPure.AI_KEY.equals(s.key)) nonAi++;
        for (Nv147LySrc.Src s : all) {
            if (Nv149LyPure.AI_KEY.equals(s.key)) continue;   // AI handled after the loop, gated below'''
new = '''        int nonAi = 0, tried = 0;
        for (Nv147LySrc.Src s : all) if (!Nv149LyPure.AI_KEY.equals(s.key)) nonAi++;
        // 321: Batak ("Velora Lyrics", tampil paling bawah) dijalankan PARALEL sejak awal walk.
        // Dulu ia langkah terakhir berurutan 7 dtk/penyedia di bawah cap 75 dtk, jadi sering
        // kehabisan waktu sebelum sempat dicoba (Nova: lirik tidak muncul). Hasilnya digabung
        // sebelum plain lain/AI diputuskan; timed dari penyedia lain tetap menang seketika.
        final Nv147LySrc.Src batakSrc = Nv147LySrc.find(Nv149LyPure.BATAK_KEY);
        java.util.concurrent.Future<String> batakFut = null;
        if (batakSrc != null && !lng) {
            final Context appF = app; final Nv147LySrc.Req rF = r;
            batakFut = Nv149LyNet.POOL.submit(new java.util.concurrent.Callable<String>() {
                public String call() { return Nv147LySrc.ask(appF, batakSrc, rF, Nv149LyNet.BUDGET_BATAK_MS + 2000L); }
            });
            tried++;   // Batak benar-benar dicoba (paralel), gerbang AI tetap jujur
        }
        for (Nv147LySrc.Src s : all) {
            if (Nv149LyPure.AI_KEY.equals(s.key)) continue;   // AI handled after the loop, gated below
            if (Nv149LyPure.BATAK_KEY.equals(s.key) && batakFut != null) continue;   // 321: sudah paralel di atas'''
assert s.count(old) == 1
s = s.replace(old, new)
old2 = '''        if (plain == null && !timedOnly && tried >= nonAi && nonAi > 0) {'''
new2 = '''        if (batakFut != null) {
            String bx = null;
            try { bx = batakFut.get(16000L, java.util.concurrent.TimeUnit.MILLISECONDS); }
            catch (Throwable e) { batakFut.cancel(true); }
            int bg = Nv149LyPure.grade(bx);
            if (bg == 2 || (bg == 1 && !timedOnly)) return new String[]{bx, batakSrc.name};
        }
        if (plain == null && !timedOnly && tried >= nonAi && nonAi > 0) {'''
assert s.count(old2) == 1
s = s.replace(old2, new2)
io.open(p, 'w', encoding='utf-8').write(s)
print('ok walk paralel')
print('patch321 done')
