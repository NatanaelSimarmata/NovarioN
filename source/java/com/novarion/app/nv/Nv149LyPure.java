package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
* NovarioN 1.12 vc49 (worker ly, task 7) — pure part of the lyrics providers (no Android types; qa149/ly tests it).
* 251 (1.33): 20 providers + NovarioN AI last = 21-step fallback (NOTES-251-lirik20.md). Added Lrcmux (word, via
* Deezer/Musixmatch only — its KuGou/YouTube/LrcLib/Genius results are rejected as duplicates), Megalobiz (line),
* Genius (plain); NovarioN AI is plain-only and only runs when every other provider failed.
*
* Fixed best-first order, measured live on the VM 2026-12-11 on 30 songs (8 ID, 10 EN, 6 K-pop, 6 J-pop), ranked by
* word-synced hits, then total hits (hit rate), then median speed. Table in NOTES-149-ly.md. Unmeasured providers
* (blocked from the VM / need the app's own tokens) sit right after the measured ones of their sync class.
*/
final class Nv149LyPure {
private Nv149LyPure() {}

/** Registry keys, best first (21). Original-app keys keep their names; the rest are ours (Nv149LyNet). */
static final String[] ORDER = {
"LyricsPlus", "BetterLyrics", "LrcRed", "BiniLyrics", "Unison", "NetEase", "Paxsenix", "Lrcmux", // word-synced
"LrcLib", "QQMusic", "KuGou", "Joox", "Megalobiz", "YouTubeSubtitle", "SimpMusic", "Zemer", // line-synced
"YouTube", "Genius", "LyricsOvh", "JioSaavn", // plain
"NovarioNAI", // 251: AI only when all 20 above failed
"BatakSimalungun" // 320: sheet paling bawah di bawah NovarioN AI (perintah Nova); fungsi dicoba SEBELUM AI
};
/** Display names (= getName() of each provider). */
static final String[] NAMES = {
"LyricsPlus", "BetterLyrics", "lrc.red", "BiniLyrics", "Unison", "NetEase", "Paxsenix", "Lrcmux",
"LrcLib", "QQ Music", "Kugou", "JOOX", "Megalobiz", "YouTube Subtitle", "SimpMusic", "Zemer",
"YouTube Music", "Genius", "lyrics.ovh", "JioSaavn",
"NovarioN AI",
"Velora Lyrics"
};

/** Our own providers (implemented in Nv149LyNet; glue class Nv149LyGlue written by patch149_ly.py). */
static final int K_NETEASE = 0, K_QQ = 1, K_JOOX = 2, K_OVH = 3, K_SAAVN = 4,
K_LRCMUX = 5, K_MEGALOBIZ = 6, K_GENIUS = 7, K_AI = 8, K_BATAK = 9, K_COUNT = 10;
static final String[] NEW_KEYS = {"NetEase", "QQMusic", "Joox", "LyricsOvh", "JioSaavn",
"Lrcmux", "Megalobiz", "Genius", "NovarioNAI", "BatakSimalungun"};
static final String[] NEW_NAMES = {"NetEase", "QQ Music", "JOOX", "lyrics.ovh", "JioSaavn",
"Lrcmux", "Megalobiz", "Genius", "NovarioN AI", "Velora Lyrics"};

/** 251: the AI fallback key — never part of the player's parallel race (Nv149Ly.providers), only walk/manual. */
static final String AI_KEY = "NovarioNAI";
/** 320: Batak Simalungun — tampil paling bawah (di bawah AI), tapi dicoba sebelum AI agar lagu
 *  Simalungun tidak keburu dapat lirik AI karangan. Plain non-AI: ikut race player. */
static final String BATAK_KEY = "BatakSimalungun";

/** 254: the one provider that can transcribe a podcast/long episode — YouTube caption/transcript of the exact
 * video id (original app's YouTubeSubtitleLyricsProvider -> YouTube.transcript, LRC-timed cue lines). It is
 * already one of the 20 (position 14 for songs); for long-form it is asked FIRST (see Nv149Ly.walk). */
static final String SUBTITLE_KEY = "YouTubeSubtitle";

/**
 * 254: podcast / long-form episode? Duration is the honest signal we have (no podcast flag reaches the lyrics
 * request): >= 20 min is long-form outright; >= 10 min with a podcast/episode hint in title/artist too.
 * A long song misread as long-form only changes ask order (subtitle first, the other 19 still follow).
 */
static boolean longForm(int durSec, String title, String artist) {
if (durSec >= 1200) return true;
if (durSec < 600) return false;
String s = ((title == null ? "" : title) + " " + (artist == null ? "" : artist)).toLowerCase(Locale.ROOT);
return s.contains("podcast") || s.contains("episode") || s.matches(".*\\bep\\.?\\s*\\d+.*");
}

/**
 * 254: honest end-of-the-line text for a podcast/long episode with no caption transcript. NovarioN AI is
 * text-only here — it cannot hear the audio — so it must never invent a transcript from the title; this
 * notice (no AI call, no quota) says exactly that instead of a bare "tidak tersedia". Plain, >= 4 lines so
 * grade() counts it as the plain last resort. Wording stays true for a manual AI pick too (it does not
 * claim every provider was tried; in the Otomatis walk the gate already guarantees that).
 */
static String podcastNotice() {
return "— Transkrip tidak tersedia —\n\n"
+ "Episode panjang/podcast ini tidak punya caption/transkrip YouTube yang bisa diambil.\n"
+ "Penyedia lirik lagu tidak menyimpan transkrip podcast.\n"
+ "NovarioN AI tidak bisa mendengar audio, jadi tidak membuat transkrip karangan dari judul saja.\n"
+ "Coba sumber \"YouTube Subtitle\" di panel lirik bila caption baru ditambahkan.";
}

static String nameOf(String key) {
if (key == null) return "";
for (int i = 0; i < ORDER.length; i++) if (ORDER[i].equals(key)) return NAMES[i];
return key;
}

static int indexOf(String key) {
for (int i = 0; i < ORDER.length; i++) if (ORDER[i].equals(key)) return i;
return -1;
}

/** Keys in fixed order: ORDER first (only those present), then any unknown extra keys (never dropped), no duplicates. */
static List<String> ordered(java.util.Collection<String> present) {
List<String> o = new ArrayList<String>();
for (String k: ORDER) if (present.contains(k) &&!o.contains(k)) o.add(k);
for (String k: present) if (k!= null &&!o.contains(k)) o.add(k);
return o;
}

// ------------------------------------------------------------------ Otomatis walk timing
/** Per-provider wait in the Otomatis walk (spec ~6-8 s). */
static final long STEP_MS = 7000;
/** Safety cap for the 20 non-AI steps of one walk (20 x 7 s worst case is too long to show "Mencari lirik…"). */
static final long WALK_CAP_MS = 75000;
/** 251: wait for the AI last step (outside WALK_CAP_MS; only reached when all 20 really were tried and failed).
 * 258: 50 s -> 75 s, always above the provider's own AI budget (Nv149LyNet.BUDGET_AI_MS = 70 s: config +
 * App Check + model fallback + full-song generation regularly needs more than the old 45/50 s pair, and
 * the player sheet cut a manual AI pick at 9 s — Nova 1.34 "Tidak ditemukan" with working internet).
 * Every AI wait (walk, panel manual, editor manual, player sheet via Nv149Ly.fetchTimeoutMs) uses this. */
static final long AI_STEP_MS = 75000;
/** 254: long-form walk — the subtitle transcript of a 1-2 h episode is a big payload, so it gets 30 s first;
 * the 19 song providers (duration-gated catalogs, near-certain misses on a podcast title) get 4 s each.
 * Cap covers 30 + 19x4 = 106 s, so all 20 really are tried before the AI/notice last step is allowed. */
static final long SUB_STEP_MS = 30000;
static final long LONG_STEP_MS = 4000;
static final long LONG_WALK_CAP_MS = 120000;

// ------------------------------------------------------------------ settings search: entries of the deleted menu
static final Set<String> HIDDEN_SEARCH = new HashSet<String>(Arrays.asList(
"enable_better_lyrics", "enable_better_lyrics_desc", "enable_bini_lyrics", "enable_bini_lyrics_desc",
"enable_kugou", "enable_kugou_desc", "enable_lrc_red", "enable_lrc_red_desc", "enable_lrclib", "enable_lrclib_desc",
"enable_lyricsplus", "enable_lyricsplus_desc", "enable_paxsenix", "enable_paxsenix_desc",
"enable_simpmusic", "enable_simpmusic_desc", "enable_unison", "enable_unison_desc", "enable_zemer", "enable_zemer_desc",
"lyrics_provider_priority", "lyrics_provider_priority_desc", "lyrics_provider_selection"));

static boolean hideSearch(String resName) { return resName!= null && HIDDEN_SEARCH.contains(resName);}

// ------------------------------------------------------------------ text helpers
static final Pattern LRC_STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");
static final Pattern META = Pattern.compile("^\\[[a-zA-Z#]+:.*\\]\\s*$");

static boolean timed(String s) { return s!= null && LRC_STAMP.matcher(s).find();}

/** "Word" timing in the app's format: a "<w:s:e|w:s:e>" row or inline "<mm:ss.xx>" stamps. */
static boolean wordTimed(String s) {
if (s == null) return false;
for (String r: s.split("\n")) {
String t = r.trim();
if (t.startsWith("<") && t.endsWith(">") && t.matches("^<[^\\n]*?:\\d+(?:\\.\\d+)?:\\d+(?:\\.\\d+)?[^\\n]*>$")) return true;
if (t.matches(".*<\\d{1,3}:\\d{2}[.:]\\d{2,3}>.*")) return true;
}
return false;
}

static String lrcTime(long ms) {
if (ms < 0) ms = 0;
long m = ms / 60000, s = ms / 1000 % 60, cs = ms % 1000 / 10;
return String.format(Locale.ROOT, "[%02d:%02d.%02d]", m, s, cs);
}

static String sec(long ms) { return String.format(Locale.ROOT, "%.3f", ms / 1000.0);}

/**
* NetEase "yrc" (word-synced): rows "[lineStart,lineDur](wStart,wDur,0)word(wStart,wDur,0)word…" (ms), plus JSON
* credit rows {"t":…}. -> app format: "[mm:ss.xx]line text" + next row "<word:start:end|word:start:end>" (seconds),
* the format the app's own TTML converter (BetterLyrics) produces. null when nothing usable.
*/
static final Pattern YRC_LINE = Pattern.compile("^\\[(\\d+),(\\d+)\\](.*)$");
static final Pattern YRC_WORD = Pattern.compile("\\((\\d+),(\\d+),\\d+\\)([^(]*)");

static String yrcToApp(String yrc) {
if (yrc == null) return null;
StringBuilder out = new StringBuilder();
int lines = 0;
for (String row: yrc.replace("\r", "").split("\n")) {
Matcher m = YRC_LINE.matcher(row.trim());
if (!m.matches()) continue;
long ls = Long.parseLong(m.group(1));
Matcher w = YRC_WORD.matcher(m.group(3));
StringBuilder text = new StringBuilder(), words = new StringBuilder();
int n = 0;
while (w.find()) {
String word = w.group(3);
long ws = Long.parseLong(w.group(1)), wd = Long.parseLong(w.group(2));
text.append(word);
String t = word.trim().replace("|", "/").replace(">", "").replace("<", "");
if (t.length() == 0) continue;
if (n > 0) words.append('|');
words.append(t).append(':').append(sec(ws)).append(':').append(sec(ws + wd));
n++;
}
String tx = text.toString().trim();
if (tx.length() == 0 || n == 0) continue;
out.append(lrcTime(ls)).append(tx).append('\n').append('<').append(words).append(">\n");
lines++;
}
return lines >= 3? out.toString().trim(): null;
}

/**
* LRC from QQ / JOOX / NetEase: drop meta tags ([ti:], [ar:], [offset:]…), credit lines at the very start
* ("作词: x", "Lyrics by: x", "Title - Artist" at 0 s), HTML entities. Keeps timing. null if < 3 timed lyric lines.
*/
static String cleanLrc(String raw, String title) {
if (raw == null) return null;
String s = raw.replace("&apos;", "'").replace("&quot;", "\"").replace("&amp;", "&").replace("&#39;", "'")
.replace("&lt;", "<").replace("&gt;", ">").replace("\r", "");
StringBuilder out = new StringBuilder();
int lines = 0;
for (String row: s.split("\n")) {
String t = row.trim();
if (t.length() == 0 || META.matcher(t).matches()) continue;
Matcher m = LRC_STAMP.matcher(t);
if (!m.lookingAt()) continue;
int end = 0;
Matcher mm = LRC_STAMP.matcher(t);
while (mm.find() && mm.start() == end) end = mm.end();
String body = t.substring(end).trim();
if (lines == 0 && credit(body, title)) continue;
if (body.length() == 0 || body.equals("//")) { out.append(t.substring(0, end)).append('\n'); continue;}
out.append(t.substring(0, end)).append(body).append('\n');
lines++;
}
return lines >= 3? out.toString().trim(): null;
}

static boolean credit(String body, String title) {
if (body.length() == 0) return false;
String b = body.toLowerCase(Locale.ROOT);
if (b.matches("^(作词|作詞|作曲|编曲|編曲|制作人|監製|词|曲|lyrics??by|composed?by|written?by|produced?by|arranged?by|composer|lyricist|producer|원곡|작사|작곡|편곡)\\s*[:：].*")) return true;
if (title!= null && title.length() > 0) {
String tt = title.toLowerCase(Locale.ROOT);
if (b.startsWith(tt + " - ") || b.equals(tt)) return true;
}
return false;
}

/** Plain text: trims, collapses 3+ blank lines, drops "Paroles de la chanson … par …" header of lyrics.ovh. */
static String cleanPlain(String raw) {
if (raw == null) return null;
String s = raw.replace("\r", "").replace("<br>", "\n").replace("<br/>", "\n").replace("<br />", "\n");
s = s.replaceFirst("^Paroles de la chanson[^\\n]*\\n", "");
s = s.replaceAll("&quot;", "\"").replaceAll("&#039;", "'").replaceAll("&amp;", "&");
s = s.replaceAll("\\n{3,}", "\n\n").trim();
int lines = 0;
for (String r: s.split("\n")) if (r.trim().length() > 0) lines++;
return lines >= 4? s: null;
}

/** Duration gate (seconds): unknown wanted duration accepts anything; otherwise |got-want| <= 4 s. */
static boolean durOk(int wantSec, double gotSec) {
if (wantSec <= 0) return true;
if (gotSec <= 0) return false;
return Math.abs(gotSec - wantSec) <= 4.0;
}

/** Loose title match after normalisation (lowercase, no brackets/feat, letters+digits of any script). */
static String norm(String s) {
if (s == null) return "";
String t = s.toLowerCase(Locale.ROOT);
t = t.replaceAll("\\(.*?\\)|\\[.*?\\]|（.*?）|", " ");
t = t.replaceAll("\\s(feat\\.?|ft\\.?|with)\\s.*$", " ");
t = t.replaceAll("[^\\p{L}\\p{N}]+", "");
return t;
}

static boolean titleOk(String want, String got) {
String a = norm(want), b = norm(got);
if (a.length() == 0 || b.length() == 0) return false;
return a.equals(b) || a.contains(b) || b.contains(a);
}

/** First artist of "A, B & C feat. D". */
static String firstArtist(String a) {
if (a == null) return "";
return a.split("(?i)\\s*(,|&| x | feat\\.? | ft\\.? |;| and)\\s*")[0].trim();
}

/** Clean title for searching: brackets / "- Remastered" / feat removed. */
static String searchTitle(String t) {
if (t == null) return "";
String x = t.replaceAll("\\(.*?\\)|\\[.*?\\]", " ");
x = x.replaceAll("(?i)\\s+-\\s+(remaster|live|radio|single|version|from|official|lyric|mv).*$", "");
x = x.replaceAll("(?i)\\s(feat\\.?|ft\\.?)\\s.*$", "");
return x.replaceAll("\\s+", " ").trim();
}

// ------------------------------------------------------------------ 251: Lrcmux / Genius / AI text
/**
* Lrcmux aggregates other providers; results that merely repeat a source NovarioN already asks directly
* (KuGou, YouTube Music, LrcLib, Genius, NetEase…) are duplicates and rejected, so Lrcmux only adds what is
* new here (Deezer / Musixmatch word sync). Unknown/absent source id is accepted (label stays "Lrcmux").
*/
static boolean lrcmuxDup(String sourceId) {
if (sourceId == null) return false;
String s = sourceId.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
return s.equals("kugou") || s.equals("ytmusic") || s.equals("youtube") || s.equals("youtubemusic")
|| s.equals("lrclib") || s.equals("genius") || s.equals("netease") || s.equals("qq") || s.equals("qqmusic")
|| s.equals("joox") || s.equals("megalobiz") || s.equals("lyricsovh") || s.equals("jiosaavn");
}

/** HTML entities (named basics + numeric decimal/hex) -> text. */
static String unent(String s) {
if (s == null) return "";
String x = s.replace("&nbsp;", " ").replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'")
.replace("&lt;", "<").replace("&gt;", ">");
Matcher m = Pattern.compile("&#(x[0-9a-fA-F]+|\\d+);").matcher(x);
StringBuffer b = new StringBuffer();
while (m.find()) {
int cp;
try { cp = m.group(1).startsWith("x") ? Integer.parseInt(m.group(1).substring(1), 16) : Integer.parseInt(m.group(1)); }
catch (Throwable t) { cp = -1; }
m.appendReplacement(b, Matcher.quoteReplacement(cp > 0 && cp < 0x110000 ? new String(Character.toChars(cp)) : ""));
}
m.appendTail(b);
return b.toString().replace("&amp;", "&");
}

/**
* Genius song page -> plain lyrics: only the data-lyrics-container div(s), <br> = line break, tags stripped
* (annotation links keep their text). Drops the "… Contributors / Translations" preamble if it ever lands
* inside a container, and trailing "You might also like" / "Embed" junk. null when nothing usable.
*/
static String geniusPlain(String html) {
if (html == null) return null;
StringBuilder all = new StringBuilder();
Matcher m = Pattern.compile("data-lyrics-container=\"true\"[^>]*>(.*?)</div>", Pattern.DOTALL).matcher(html);
boolean any = false;
while (m.find()) { any = true; all.append(m.group(1)).append("\n\n"); }
if (!any) return null;
String s = all.toString().replaceAll("(?i)<br\\s*/?>", "\n").replaceAll("<[^>]+>", "");
s = unent(s).replace("\r", "");
StringBuilder out = new StringBuilder();
for (String row : s.split("\n")) {
String t = row.trim();
if (t.matches("(?i)^\\d+\\s+contributors?$") || t.equalsIgnoreCase("Translations")
|| t.equalsIgnoreCase("You might also like") || t.equalsIgnoreCase("Embed")) continue;
out.append(t).append('\n');
}
return cleanPlain(out.toString());
}

/**
* NovarioN AI answer -> plain lyrics with an honest first line, or null. The model is told to answer exactly
* TIDAK_TAHU when it does not know the song; code fences / a leading "Lirik:" label are stripped. Anything
* that still looks like a refusal or is too short is rejected — never shown as lyrics.
*/
static String aiPlain(String raw) {
if (raw == null) return null;
String s = raw.replace("\r", "").trim();
s = s.replaceAll("(?s)^```[a-zA-Z]*\\n", "").replaceAll("(?s)\\n```\\s*$", "").trim();
s = s.replaceFirst("(?i)^lirik(nya)?\\s*:\\s*\\n?", "").trim();
if (s.length() == 0 || s.toUpperCase(Locale.ROOT).startsWith("TIDAK_TAHU")) return null;
String low = s.toLowerCase(Locale.ROOT);
if (low.startsWith("maaf") || low.startsWith("sorry") || low.contains("tidak tahu lirik")
|| low.contains("tidak dapat memberikan") || low.contains("can't provide") || low.contains("cannot provide")) return null;
String p = cleanPlain(s);
return p == null ? null : "— Lirik dari NovarioN AI, bisa tidak akurat —\n\n" + p;
}


// ------------------------------------------------------------------ 320: Batak Simalungun (KlikBatak / Doding Simalungun)
/**
 * 320: gerbang anti salah-lagu untuk sumber lirik Batak Simalungun.
 * needWord=true (KlikBatak, situs Batak umum): judul post wajib mengandung simalungun/simalangun.
 * needWord=false (Doding Simalungun, blog khusus Simalungun; judul post-nya sering tanpa kata itu,
 * mis. "Hutonggor Hu Siambilou - Joy Tobing"): gerbang judul+artis yang sama tanpa kata wajib.
 * Segmen judul post (pisah - – — | :) harus titleOk terhadap judul lagu; artis dicocokkan di judul
 * post + kepala isi (sebelum <pre>: heading/Voc: — artis KlikBatak sering hanya ada di sana,
 * mis. post Pajenges Simalungun tanpa "Dewita Purba" di judul). Token marga (terakhir) dilonggarkan
 * untuk varian ejaan (jarak edit <=2 / awalan sama >=4), token nama depan <=1. Judul generik 1 kata
 * wajib artis persis (norm utuh terkandung). Tanpa artis: hanya judul >=2 kata yang diterima.
 */
static boolean batakPostOk(String wantTitle, String wantArtist, String postTitle, String contentHtml, boolean needWord) {
if (wantTitle == null || postTitle == null) return false;
String pt = unent(postTitle.replaceAll("<[^>]+>", " ")).trim();
String low = pt.toLowerCase(Locale.ROOT);
if (needWord && !low.contains("simalungun") && !low.contains("simalangun")) return false;
String wt = searchTitle(wantTitle);
if (wt.length() == 0) wt = wantTitle.trim();
boolean titleHit = titleOk(wt, pt);
if (!titleHit) {
for (String seg : pt.split("[-\\u2013\\u2014|:]")) if (titleOk(wt, seg.trim())) { titleHit = true; break; }
}
if (!titleHit) return false;
String fa = firstArtist(wantArtist == null ? "" : wantArtist).trim();
int titleWords = wt.split("\\s+").length;
if (fa.length() == 0) return titleWords >= 2;
String head = contentHtml == null ? "" : contentHtml;
int pre = head.toLowerCase(Locale.ROOT).indexOf("<pre");
if (pre > 0) head = head.substring(0, pre);
if (head.length() > 4000) head = head.substring(0, 4000);
String hay = pt + " " + unent(head.replaceAll("<[^>]+>", " "));
if (titleWords < 2) return norm(hay).contains(norm(fa));   // judul generik: artis wajib persis
java.util.List<String> want = batakTokens(fa), have = batakTokens(hay);
if (want.isEmpty()) return false;
for (int i = 0; i < want.size(); i++) {
String w = want.get(i);
boolean marga = i == want.size() - 1 && want.size() > 1;
boolean ok = false;
for (String h : have) {
if (h.equals(w)) { ok = true; break; }
if (w.length() >= 4 && h.length() >= 4) {
int d = batakLev(w, h);
if (marga ? (d <= 2 || batakPrefix(w, h) >= 4) : d <= 1) { ok = true; break; }
}
}
if (!ok) return false;
}
return true;
}

static java.util.List<String> batakTokens(String s) {
java.util.List<String> o = new ArrayList<String>();
for (String t : s.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) if (t.length() >= 2) o.add(t);
return o;
}

static int batakPrefix(String a, String b) {
int n = Math.min(a.length(), b.length()), i = 0;
while (i < n && a.charAt(i) == b.charAt(i)) i++;
return i;
}

static int batakLev(String a, String b) {
int[] prev = new int[b.length() + 1], cur = new int[b.length() + 1];
for (int j = 0; j <= b.length(); j++) prev[j] = j;
for (int i = 1; i <= a.length(); i++) {
cur[0] = i;
for (int j = 1; j <= b.length(); j++) {
int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
}
int[] t = prev; prev = cur; cur = t;
}
return prev[b.length()];
}

/**
 * 320: isi post KlikBatak/Doding -> lirik plain. Ambil <pre> terpanjang (KlikBatak menaruh lirik
 * di sana); tanpa <pre> (Doding) strip-tag dengan <br>/</p>/</div> = baris baru. Buang baris
 * Voc/Cipt/Judul/Intro/rating/disclaimer/kredit situs dan baris chord-saja. null bila <4 baris.
 */
static String klikBatakPlain(String html) {
if (html == null) return null;
String body = null;
Matcher m = Pattern.compile("(?is)<pre[^>]*>(.*?)</pre>").matcher(html);
while (m.find()) if (body == null || m.group(1).length() > body.length()) body = m.group(1);
if (body == null) body = html;
String s = body.replaceAll("(?i)<br\\s*/?>", "\n")
.replaceAll("(?i)</(p|div|h[1-6]|li|tr)>", "\n")
.replaceAll("<[^>]+>", "");
s = unent(s).replace("\r", "");
StringBuilder out = new StringBuilder();
for (String row : s.split("\n")) {
String t = row.trim();
if (t.length() == 0) { out.append('\n'); continue; }
String l = t.toLowerCase(Locale.ROOT);
if (l.matches("^(voc|vocal|vokalis|cipt|pencipta|judul|lagu|artis|penyanyi|sumber|rating|disclaimer|catatan)\\s*[:\\-].*")
|| l.matches("^(intro|interlude|outro|chord|kunci gitar|daftar isi)\\b.*")) continue;
if (l.matches("^lirik\\s+lagu\\b.*")) continue;
if (l.contains("klikbatak") || l.contains("doding simalungun") || l.contains("lirik lagu simalungun")
|| l.contains("hak cipta") || l.contains("milik pencipta") || l.contains("hanya untuk keperluan")) continue;
if (batakChordLine(t)) continue;
out.append(t).append('\n');
}
return cleanPlain(out.toString());
}

/** Baris chord-saja ("Am G F C", "Intro" sudah dibuang di atas): semua token chord gitar. */
static boolean batakChordLine(String t) {
String[] tok = t.split("\\s+");
if (tok.length == 0 || tok.length > 12) return false;
for (String x : tok) {
if (!x.matches("[A-G][#b]?(m|maj|min|dim|aug|sus[24]?|add\\d+)?\\d{0,2}(/[A-G][#b]?)?")) return false;
}
return tok.length >= 2 || t.length() <= 4;
}

/** Otomatis decision: a provider's answer -> 2 = timed (stop, wins), 1 = plain (remember first, go on), 0 = nothing. */
static int grade(String raw) {
if (!Nv147LyPure.usable(raw)) return 0;
return timed(raw)? 2: 1;
}
}
