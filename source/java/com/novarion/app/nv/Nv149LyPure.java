package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


final class Nv149LyPure {
private Nv149LyPure() {}


static final String[] ORDER = {
"LyricsPlus", "BetterLyrics", "LrcRed", "BiniLyrics", "Unison", "NetEase", "Paxsenix", "Lrcmux",
"LrcLib", "QQMusic", "KuGou", "Joox", "Megalobiz", "YouTubeSubtitle", "SimpMusic", "Zemer",
"YouTube", "Genius", "LyricsOvh", "JioSaavn",
"NovarioNAI",
"BatakSimalungun"
};

static final String[] NAMES = {
"LyricsPlus", "BetterLyrics", "lrc.red", "BiniLyrics", "Unison", "NetEase", "Paxsenix", "Lrcmux",
"LrcLib", "QQ Music", "Kugou", "JOOX", "Megalobiz", "YouTube Subtitle", "SimpMusic", "Zemer",
"YouTube Music", "Genius", "lyrics.ovh", "JioSaavn",
"NovarioN AI",
"Velora Lyrics"
};


static final int K_NETEASE = 0, K_QQ = 1, K_JOOX = 2, K_OVH = 3, K_SAAVN = 4,
K_LRCMUX = 5, K_MEGALOBIZ = 6, K_GENIUS = 7, K_AI = 8, K_BATAK = 9, K_COUNT = 10;
static final String[] NEW_KEYS = {"NetEase", "QQMusic", "Joox", "LyricsOvh", "JioSaavn",
"Lrcmux", "Megalobiz", "Genius", "NovarioNAI", "BatakSimalungun"};
static final String[] NEW_NAMES = {"NetEase", "QQ Music", "JOOX", "lyrics.ovh", "JioSaavn",
"Lrcmux", "Megalobiz", "Genius", "NovarioN AI", "Velora Lyrics"};


static final String AI_KEY = "NovarioNAI";


static final String BATAK_KEY = "BatakSimalungun";


static final String SUBTITLE_KEY = "YouTubeSubtitle";


static boolean longForm(int durSec, String title, String artist) {
if (durSec >= 1200) return true;
if (durSec < 600) return false;
String s = ((title == null ? "" : title) + " " + (artist == null ? "" : artist)).toLowerCase(Locale.ROOT);
return s.contains("podcast") || s.contains("episode") || s.matches(".*\\bep\\.?\\s*\\d+.*");
}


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


static List<String> ordered(java.util.Collection<String> present) {
List<String> o = new ArrayList<String>();
for (String k: ORDER) if (present.contains(k) &&!o.contains(k)) o.add(k);
for (String k: present) if (k!= null &&!o.contains(k)) o.add(k);
return o;
}


static final long STEP_MS = 7000;

static final long WALK_CAP_MS = 75000;


static final long AI_STEP_MS = 75000;


static final long SUB_STEP_MS = 30000;
static final long LONG_STEP_MS = 4000;
static final long LONG_WALK_CAP_MS = 120000;


static final Set<String> HIDDEN_SEARCH = new HashSet<String>(Arrays.asList(
"enable_better_lyrics", "enable_better_lyrics_desc", "enable_bini_lyrics", "enable_bini_lyrics_desc",
"enable_kugou", "enable_kugou_desc", "enable_lrc_red", "enable_lrc_red_desc", "enable_lrclib", "enable_lrclib_desc",
"enable_lyricsplus", "enable_lyricsplus_desc", "enable_paxsenix", "enable_paxsenix_desc",
"enable_simpmusic", "enable_simpmusic_desc", "enable_unison", "enable_unison_desc", "enable_zemer", "enable_zemer_desc",
"lyrics_provider_priority", "lyrics_provider_priority_desc", "lyrics_provider_selection"));

static boolean hideSearch(String resName) { return resName!= null && HIDDEN_SEARCH.contains(resName);}


static final Pattern LRC_STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");
static final Pattern META = Pattern.compile("^\\[[a-zA-Z#]+:.*\\]\\s*$");

static boolean timed(String s) { return s!= null && LRC_STAMP.matcher(s).find();}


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


static boolean durOk(int wantSec, double gotSec) {
if (wantSec <= 0) return true;
if (gotSec <= 0) return false;
return Math.abs(gotSec - wantSec) <= 4.0;
}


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


static String firstArtist(String a) {
if (a == null) return "";
return a.split("(?i)\\s*(,|&| x | feat\\.? | ft\\.? |;| and)\\s*")[0].trim();
}


static String searchTitle(String t) {
if (t == null) return "";
String x = t.replaceAll("\\(.*?\\)|\\[.*?\\]", " ");
x = x.replaceAll("(?i)\\s+-\\s+(remaster|live|radio|single|version|from|official|lyric|mv).*$", "");
x = x.replaceAll("(?i)\\s(feat\\.?|ft\\.?)\\s.*$", "");
return x.replaceAll("\\s+", " ").trim();
}


static boolean lrcmuxDup(String sourceId) {
if (sourceId == null) return false;
String s = sourceId.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
return s.equals("kugou") || s.equals("ytmusic") || s.equals("youtube") || s.equals("youtubemusic")
|| s.equals("lrclib") || s.equals("genius") || s.equals("netease") || s.equals("qq") || s.equals("qqmusic")
|| s.equals("joox") || s.equals("megalobiz") || s.equals("lyricsovh") || s.equals("jiosaavn");
}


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
if (titleWords < 2) return norm(hay).contains(norm(fa));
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


static boolean batakChordLine(String t) {
String[] tok = t.split("\\s+");
if (tok.length == 0 || tok.length > 12) return false;
for (String x : tok) {
if (!x.matches("[A-G][#b]?(m|maj|min|dim|aug|sus[24]?|add\\d+)?\\d{0,2}(/[A-G][#b]?)?")) return false;
}
return tok.length >= 2 || t.length() <= 4;
}


static int grade(String raw) {
if (!Nv147LyPure.usable(raw)) return 0;
return timed(raw)? 2: 1;
}
}
