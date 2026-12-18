# 302 Recap tahunan selengkap video referensi (alur story penuh, data nyata,
# halaman tanpa data disembunyikan jujur) — NOTES-302-recap.md.
# Guard read-only/idempoten; TIDAK didaftarkan di patch137.py (tugas 302).
_nv302 = 'java/com/novarion/app/nv/'
_pure302 = open(os.path.join(B, _nv302 + 'Nv302RcPure.java'), encoding='utf-8').read()
_story302 = open(os.path.join(B, _nv302 + 'Nv137RecapStory.java'), encoding='utf-8').read()
_data302 = open(os.path.join(B, _nv302 + 'Nv137Recap.java'), encoding='utf-8').read()
_music302 = open(os.path.join(B, _nv302 + 'Nv149RcMusic.java'), encoding='utf-8').read()
for _n in ['public static List<Integer> pages(', 'public static int tasteAge(',
           'public static List<GenreRank> genreRank(', 'public static int status(',
           'public static int location(', 'public static int motionLevel(',
           'public static int[] countdownRanks(', 'public static int[] cardRanks(']:
    assert _n in _pure302, '302 pure missing ' + _n
for _n in ['rc302_ready', 'rc302_share_story', 'Nv302RcPure.pages(', 'void taste(',
           'void genresPage(', 'void statusPage(', 'void countPage(', 'void playlistPage(',
           'void locPage(', 'void cardsPage(', 'void twinPage(', 'void timePage(',
           'void closePage(', 'void topBar(', 'void sharePill(', 'Nv174Ui.motionMode()',
           'export(a, st, true, st.page())']:
    assert _n in _story302, '302 story missing ' + _n
# halaman tanpa data nyata tidak boleh kembali sebagai angka palsu
assert 'P_GLOBE' not in _story302 and 'P_GREET' not in _story302, \
    '302: halaman bola dunia/sapaan palsu kembali'
assert '0xFF2C1466' not in _story302, '302: ungu dominan lama kembali'
for _n in ['static void load302(', 'static void enrich302(', 'Nv120List.info(md)',
           'static void finish302(']:
    assert _n in _data302, '302 data missing ' + _n
for _n in ['static boolean jump(', 'static boolean addAndJump(', 'static String nowLabel(',
           'static boolean toggleMute(']:
    assert _n in _music302, '302 music missing ' + _n
LOG.append('302 recap tahunan guard ok')
