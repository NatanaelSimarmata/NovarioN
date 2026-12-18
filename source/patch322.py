#!/usr/bin/env python3
# 322 (1.30 vc30): Nova 2026-12-17 23:06 pilih "Dukung addon BitChord lokal".
# Protokol addon HTTP BitChord: manifest.json + GET /search?q=&quality= + GET /stream/{id}?quality=
# (Nv322BcPure parsing/matching). Field addon Sumber yang sudah ada (248) kini menerima
# root addon ATAU URL manifest.json, boleh beberapa addon dipisah koma/baris (dicoba urut).
# NovarioN tidak membundel addon/pool apa pun; pengguna menempel URL pilihannya sendiri.
# Addon "bitchordAuth": true boleh menolak klien non-BitChord (401 atestasi perangkat keras
# terikat kunci tanda tangan BitChord) -> dihormati jujur, tidak dipalsukan/dibypass;
# cooldown 10 menit supaya tidak menambah latensi tiap lagu. Label kualitas tetap dari
# header file terbukti (Nv152Aq validate), bukan klaim metadata addon. HLS/DASH/encrypted
# ditolak jujur (tidak bisa dibuktikan header-nya). Format addon lama NovarioN
# (/search?title=&artist=&dur= -> {url,format,duration}) tetap jalan sebagai fallback.
# Build lokal saja, JANGAN upload (tunggu aba-aba Nova).
import io

def edit(path, pairs):
    s = io.open(path, encoding='utf-8').read()
    for old, new in pairs:
        n = s.count(old)
        assert n >= 1, (path, old[:80], n)
        s = s.replace(old, new)
    io.open(path, 'w', encoding='utf-8').write(s)
    print('ok', path, len(pairs))

J = 'java/com/novarion/app/nv/'

# --- Nv248Src: teks + lookup manifest + UI tes/kualitas ---
edit(J + 'Nv248Src.java', [
    ('''        Nv105T.p("src248_addon_d", "Point NovarioN at an addon server you host or were given a link to",
                "Arahkan NovarioN ke server addon milikmu atau tautan yang diberikan",
                "Pointez vers votre serveur addon", "Mutass a saját addon szerveredre",
                "自分のアドオンサーバーを指定", "指向你自己的外掛伺服器");''',
     '''        Nv105T.p("src248_addon_d", "Paste a BitChord addon root or manifest.json URL you host or were given (several: comma separated, tried in order)",
                "Tempel root addon BitChord atau URL manifest.json milikmu / yang diberikan (beberapa: pisah koma, dicoba urut)",
                "Collez la racine ou le manifest.json d'un addon BitChord", "BitChord addon gyökér vagy manifest.json URL",
                "BitChord アドオンのルートか manifest.json URL を貼る", "貼上 BitChord 外掛根目錄或 manifest.json URL");
        Nv105T.p("src248_bc_auth", "This addon only accepts the official BitChord app (bitchordAuth) — NovarioN cannot use it",
                "Addon ini hanya menerima aplikasi BitChord resmi (bitchordAuth) — NovarioN tidak bisa memakainya",
                "Cet addon n'accepte que BitChord officiel", "Ez az addon csak a hivatalos BitChordot fogadja",
                "このアドオンは公式 BitChord のみ受け付けます", "此外掛只接受官方 BitChord");
        Nv105T.p("src248_bc_q", "Addon quality", "Kualitas addon", "Qualité de l'addon",
                "Addon minőség", "アドオン品質", "外掛品質");'''),
])

p = J + 'Nv248Src.java'
s = io.open(p, encoding='utf-8').read()
start = s.index('    /** Addon lookup used by the playback source chain:')
end = s.index('    /** Perangkat row (same pattern as the QS tile row). */')
new_body = '''    // ------------------------------------------------------------------ 322: addon BitChord (manifest HTTP)
    private static final java.util.concurrent.ConcurrentHashMap<String, Object[]> MF_CACHE =
            new java.util.concurrent.ConcurrentHashMap<String, Object[]>();   // base -> {Manifest, atMs}
    private static final java.util.concurrent.ConcurrentHashMap<String, Long> AUTH_COOLDOWN =
            new java.util.concurrent.ConcurrentHashMap<String, Long>();      // base -> untilMs (401/403)

    /** Manifest addon (cache 10 menit, sama seperti BitChord). Null = bukan addon manifest. */
    public static Nv322BcPure.Manifest manifest(String base) {
        Object[] hit = MF_CACHE.get(base);
        if (hit != null && System.currentTimeMillis() - (Long) hit[1] < 10L * 60 * 1000)
            return (Nv322BcPure.Manifest) hit[0];
        String[] r = getResp(base + "/manifest.json", 5000);
        Nv322BcPure.Manifest mf = r != null && "200".equals(r[0]) ? Nv322BcPure.manifest(r[1]) : null;
        if (mf != null) MF_CACHE.put(base, new Object[]{mf, System.currentTimeMillis()});
        return mf;
    }

    public static String addonQualityPick(Context c) {
        try { return c == null ? "" : prefs(c).getString("addonq", ""); } catch (Throwable e) { return ""; }
    }

    /**
     * Addon lookup used by the playback source chain. 322: BitChord manifest protocol first
     * (manifest.json -> /search?q=&quality= -> strict match -> /stream/{id}?quality=),
     * legacy NovarioN addon format as fallback. Returns {url, format, addonName} or null.
     * Several addons may be pasted comma/newline separated; tried in user order.
     */
    public static String[] addonLookup(Context c, String title, String artist, int durSec) {
        return addonLookup(c, title, artist, durSec, Nv146AqPure.ULTRA);
    }

    public static String[] addonLookup(Context c, String title, String artist, int durSec, int tier) {
        if (title == null) return null;
        for (String base : Nv322BcPure.bases(addonUrl(c))) {
            String[] hit = addonOne(c, base, title, artist, durSec, tier);
            if (hit != null) return hit;
        }
        return null;
    }

    static String[] addonOne(Context c, String base, String title, String artist, int durSec, int tier) {
        try {
            Long cool = AUTH_COOLDOWN.get(base);
            if (cool != null && System.currentTimeMillis() < cool) return null;
            Nv322BcPure.Manifest mf = manifest(base);
            if (mf != null && mf.hasSearch) {
                String q = Nv322BcPure.qualityFor(mf, tier, addonQualityPick(c));
                StringBuilder extra = new StringBuilder();
                for (java.util.Map.Entry<String, String> e : mf.defaults.entrySet())
                    extra.append('&').append(URLEncoder.encode(e.getKey(), "UTF-8"))
                            .append('=').append(URLEncoder.encode(e.getValue(), "UTF-8"));
                String query = title + (artist == null || artist.length() == 0 ? "" : " " + artist);
                String[] sr = getResp(base + "/search?q=" + URLEncoder.encode(query, "UTF-8")
                        + "&quality=" + URLEncoder.encode(q, "UTF-8") + "&atmos=auto" + extra, 6000);
                if (sr != null && ("401".equals(sr[0]) || "403".equals(sr[0]))) {
                    // bitchordAuth: addon hanya menerima BitChord resmi. Hormati, jangan palsukan.
                    AUTH_COOLDOWN.put(base, System.currentTimeMillis() + 10L * 60 * 1000);
                    Log.i(TAG, "addon " + mf.name + " menolak klien non-BitChord (" + sr[0] + ")");
                    return null;
                }
                if (sr != null && "200".equals(sr[0])) {
                    java.util.List<Nv322BcPure.Track> tracks = Nv322BcPure.tracks(sr[1]);
                    int i = Nv322BcPure.pick(tracks, title, artist, durSec, toleranceSec(c));
                    if (i >= 0) {
                        Nv322BcPure.Track t = tracks.get(i);
                        if (mf.hasStream) {
                            String[] st = getResp(base + "/stream/"
                                    + URLEncoder.encode(t.id, "UTF-8").replace("+", "%20")
                                    + "?quality=" + URLEncoder.encode(q, "UTF-8") + "&atmos=auto" + extra, 6000);
                            if (st != null && ("401".equals(st[0]) || "403".equals(st[0]))) {
                                AUTH_COOLDOWN.put(base, System.currentTimeMillis() + 10L * 60 * 1000);
                                return null;
                            }
                            String[] stream = st != null && "200".equals(st[0]) ? Nv322BcPure.stream(st[1]) : null;
                            if (stream != null)
                                return new String[]{stream[0], stream[1].length() > 0 ? stream[1] : t.format, mf.name};
                        }
                        if (t.streamUrl.startsWith("https://") || t.streamUrl.startsWith("http://"))
                            return new String[]{t.streamUrl, t.format, mf.name};
                    }
                    return null;   // addon manifest menjawab tapi lagu tidak cocok: jangan jatuh ke format lama
                }
                return null;
            }
            // Format addon lama NovarioN: GET {addon}/search?title=&artist=&dur=
            // expects JSON {"url":"https://...","format":"flac","duration":213}.
            String u = base + "/search?title=" + URLEncoder.encode(title, "UTF-8")
                    + "&artist=" + URLEncoder.encode(artist == null ? "" : artist, "UTF-8") + "&dur=" + durSec;
            String body = get(u, 4000);
            if (body == null) return null;
            String url = jsonStr(body, "url");
            if (url == null || !(url.startsWith("http://") || url.startsWith("https://"))) return null;
            String fmt = jsonStr(body, "format");
            double d = jsonNum(body, "duration");
            if (d > 0 && durSec > 0 && Math.abs(d - durSec) > toleranceSec(c)) return null;
            return new String[]{url, fmt == null ? "" : fmt, ""};
        } catch (Throwable e) { Log.w(TAG, "addon", e); return null; }
    }

    static String jsonStr(String b, String k) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\"" + k + "\\"\\\\s*:\\\\s*\\"([^\\"]+)\\"").matcher(b);
        return m.find() ? m.group(1).replace("\\\\/", "/") : null;
    }
    static double jsonNum(String b, String k) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\"" + k + "\\"\\\\s*:\\\\s*([0-9.]+)").matcher(b);
        try { return m.find() ? Double.parseDouble(m.group(1)) : -1; } catch (Throwable e) { return -1; }
    }
    /** {statusCode, body} or null on transport error. Body capped 512 KB. */
    static String[] getResp(String u, int timeoutMs) {
        HttpURLConnection cn = null;
        try {
            cn = (HttpURLConnection) new URL(u).openConnection();
            cn.setConnectTimeout(timeoutMs); cn.setReadTimeout(timeoutMs);
            cn.setRequestProperty("User-Agent", "NovarioN");
            cn.setRequestProperty("Accept", "application/json");
            int code = cn.getResponseCode();
            java.io.InputStream in = code / 100 == 2 ? cn.getInputStream() : cn.getErrorStream();
            StringBuilder sb = new StringBuilder();
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                String line;
                while ((line = r.readLine()) != null && sb.length() < 524288) sb.append(line);
                r.close();
            }
            return new String[]{String.valueOf(code), sb.toString()};
        } catch (Throwable e) { return null; }
        finally { if (cn != null) cn.disconnect(); }
    }
    static String get(String u, int timeoutMs) {
        String[] r = getResp(u, timeoutMs);
        return r != null && r[0].startsWith("2") ? r[1] : null;
    }

'''
s = s[:start] + new_body + s[end:]
io.open(p, 'w', encoding='utf-8').write(s)
print('ok addonLookup manifest')

# UI: hint manifest, tes = baca manifest (nama/versi/auth), baris kualitas addon bisa diketuk ganti
edit(J + 'Nv248Src.java', [
    ('''        addonIn.setHint("https://addon.example.com");''',
     '''        addonIn.setHint("https://addon.example.com/manifest.json");'''),
    ('''                new Thread(new Runnable() { public void run() {
                    final boolean ok = u.length() > 0 && get(u.replaceAll("/+$", "") + "/search?title=test&artist=&dur=0", 5000) != null;
                    a.runOnUiThread(new Runnable() { public void run() {
                        testRes.setText(ok ? t("src248_ok") : t("src248_fail") + (u.length() == 0 ? " · " + t("src248_none") : ""));
                    } });
                } }).start();''',
     '''                new Thread(new Runnable() { public void run() {
                    // 322: tes = baca manifest.json addon pertama; tampilkan nama/versi,
                    // dan peringatkan jujur bila addon hanya menerima BitChord resmi.
                    String msg;
                    java.util.List<String> bases = Nv322BcPure.bases(u);
                    if (bases.isEmpty()) msg = t("src248_fail") + " · " + t("src248_none");
                    else {
                        Nv322BcPure.Manifest mf = manifest(bases.get(0));
                        if (mf != null) {
                            msg = t("src248_ok") + " · " + (mf.name.length() > 0 ? mf.name : mf.id)
                                    + (mf.version.length() > 0 ? " " + mf.version : "")
                                    + (mf.auth ? "\\n" + t("src248_bc_auth") : "");
                            refreshAddonQuality(a, mf);
                        } else {
                            boolean ok = get(bases.get(0) + "/search?title=test&artist=&dur=0", 5000) != null;
                            msg = ok ? t("src248_ok") : t("src248_fail");
                        }
                    }
                    final String fmsg = msg;
                    a.runOnUiThread(new Runnable() { public void run() { testRes.setText(fmsg); } });
                } }).start();'''),
])

# baris kualitas addon: sisipkan sesudah addonBox masuk card + helper refresh
s = io.open(p, encoding='utf-8').read()
old = '''        addonBox.addView(btns);
        addonBox.addView(testRes);
        card.addView(addonBox);'''
new = '''        addonBox.addView(btns);
        addonBox.addView(testRes);
        // 322: kualitas addon dari manifest (ketuk untuk ganti, tersimpan; kosong = opsi pertama/terbaik)
        addonQRow = Nv120.tv(a, "", 13.5f, th.fg, true);
        addonQRow.setPadding(0, dp(a, 8), 0, dp(a, 2));
        addonQRow.setVisibility(View.GONE);
        addonBox.addView(addonQRow);
        card.addView(addonBox);
        // muat manifest addon tersimpan di latar supaya baris kualitas tampil tanpa tes dulu
        final java.util.List<String> savedBases = Nv322BcPure.bases(addonUrl(a));
        if (!savedBases.isEmpty()) new Thread(new Runnable() { public void run() {
            final Nv322BcPure.Manifest mf = manifest(savedBases.get(0));
            if (mf != null) refreshAddonQuality(a, mf);
        } }).start();'''
assert s.count(old) == 1
s = s.replace(old, new)
old2 = '''    static int dp(Activity a, float v) { return Nv120.dp(a, v); }'''
new2 = '''    static int dp(Activity a, float v) { return Nv120.dp(a, v); }

    static TextView addonQRow;
    /** 322: tampilkan opsi kualitas manifest; ketuk = opsi berikutnya (tersimpan per perangkat). */
    static void refreshAddonQuality(final Activity a, final Nv322BcPure.Manifest mf) {
        if (a == null || mf == null || mf.qualityValues.size() < 2) return;
        a.runOnUiThread(new Runnable() { public void run() {
            try {
                if (addonQRow == null) return;
                final Nv120.Th th = Nv120.th(a);
                String pick = addonQualityPick(a);
                int i = mf.qualityValues.indexOf(pick);
                if (i < 0) i = 0;
                addonQRow.setText(t("src248_bc_q") + ": " + mf.qualityLabels.get(i) + "  ›");
                addonQRow.setTextColor(th.acc);
                addonQRow.setVisibility(View.VISIBLE);
                final int cur = i;
                addonQRow.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        int next = (cur + 1) % mf.qualityValues.size();
                        prefs(a).edit().putString("addonq", mf.qualityValues.get(next)).apply();
                        refreshAddonQuality(a, mf);
                    }
                });
            } catch (Throwable e) { Log.w(TAG, "addonq", e); }
        } });
    }'''
assert s.count(old2) == 1
s = s.replace(old2, new2)
io.open(p, 'w', encoding='utf-8').write(s)
print('ok UI kualitas addon')

# --- Nv152Aq: addon dicoba sebelum GD di Ultra (addon pilihan pengguna = sumber utama,
#     seperti BitChord mencoba addon dulu); Extreme/Impossible tetap paralel. ---
edit(J + 'Nv152Aq.java', [
    ('''        } else {
            if (ultra) r = gd(m, tier, gdErr, deadline);        // 189-a commercial FLAC first
            if (r == null && ultra) r = ia(m, tier, deadline);
            if (r == null) r = addon(m, tier);   // 248 own addon server (Sumber)
        }''',
     '''        } else {
            // 322: addon pilihan pengguna (manifest BitChord / addon lama) dicoba DULU di Ultra,
            // seperti BitChord mencoba addon sebelum sumber bawaan. Addon auth yang menolak
            // masuk cooldown 10 menit (Nv248Src) jadi tidak memperlambat lagu berikutnya.
            if (ultra) r = addon(m, tier);
            if (r == null && ultra) r = gd(m, tier, gdErr, deadline);        // 189-a commercial FLAC
            if (r == null && ultra) r = ia(m, tier, deadline);
            if (r == null && !ultra) r = addon(m, tier);   // 248 own addon server (Sumber)
        }'''),
    ('''            String[] hit = Nv248Src.addonLookup(Nv146Aq.app(), m.title,
                    m.artists.isEmpty() ? "" : m.artists.get(0), m.dur);''',
     '''            String[] hit = Nv248Src.addonLookup(Nv146Aq.app(), m.title,
                    m.artists.isEmpty() ? "" : m.artists.get(0), m.dur, tier);   // 322 tier -> quality= addon'''),
    ('''            if (v.length >= 4 && v[3] >= 2822400) d.detail = fmt + " · DSD " + Math.round(v[3] / 1000f) + " kHz · Addon";
            else if (v.length >= 4 && v[2] > 0) d.detail = fmt + " " + v[2] + "-bit" + (v[3] >= 48000 ? " " + Math.round(v[3] / 1000f) + " kHz" : "") + " · Addon";
            else d.detail = fmt + " · Addon";''',
     '''            String srcName = hit.length > 2 && hit[2].length() > 0 ? " · Addon " + hit[2] : " · Addon";   // 322 nama addon dari manifest
            if (v.length >= 4 && v[3] >= 2822400) d.detail = fmt + " · DSD " + Math.round(v[3] / 1000f) + " kHz" + srcName;
            else if (v.length >= 4 && v[2] > 0) d.detail = fmt + " " + v[2] + "-bit" + (v[3] >= 48000 ? " " + Math.round(v[3] / 1000f) + " kHz" : "") + srcName;
            else d.detail = fmt + srcName;'''),
])
print('patch322 done')
