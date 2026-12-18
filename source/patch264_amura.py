# 264+270 Mesin Amura unduhan per ABI (libphonon.so keluar APK, NOTES-263/264/270):
# unduh hanya ABI perangkat dari release amura-1, SHA-256 terpin per ABI,
# kartu di Penyimpanan > Alat AI, izin unduh sekali (tidak diam-diam),
# belum terunduh -> fallback jujur Resonance tanpa mengubah pilihan tersimpan.
# Read-only/idempotent guard. No smali, no new permissions, no version change.
_nv264 = 'java/com/novarion/app/nv/'
def _r264(name):
    return open(os.path.join(B, _nv264 + name), encoding='utf-8').read()
_am264 = _r264('Nv264Amura.java')
_pure264 = _r264('Nv264AmuraPure.java')
_a3d264 = _r264('Nv152A3d.java')
_page264 = _r264('Nv262AiTools.java')
_pack264 = _r264('Nv132Pack.java')
_t264 = _r264('Nv105T.java')
_build264 = open(os.path.join(B, 'build105.sh'), encoding='utf-8').read()

# --- pinned per-ABI spec (hashes of lib249/so/<abi>/libphonon.so, 1.37 files)
for _n in ['releases/download/amura-1/', 'libphonon-" + ABIS[idx] + ".so',
           'LICENSE-SteamAudio-Apache-2.0.txt',
           '4e36347801d32cac210a40f194e93b145e8bd8e0de2c24139bbf1b107c2acb32',
           'c1b7899cd1cd38e1f7d32a1baec67058e56b928ae4b7e7092e8632794b93536e',
           'f99aa375dfd98eed99e98b61993b897827e119ecd51a5c65891a1c34fede22d0',
           '69527e0ff93b6c5afc29f668599a3568501621eda4c4206edc3b59202ece5b70',
           'd6069bc202f2eaf94ff0139832379a1f846a17ccc491d91da416b3321c43c7a3',
           'static int pickAbi(', 'static int effectiveEngine(', 'static boolean shouldAsk(']:
    assert _n in _pure264, '264 pure missing ' + _n

# --- downloader: verified, read-only, progress/cancel/delete, permission first
for _n in ['public static boolean download(', 'public static void cancelDownload()',
           'public static void delete(', 'public static File verifiedLib(',
           'public static boolean ready(', 'public static void checkAsync()',
           'public static void maybeAsk(', 'fetchAmura(', 'fetchUpstream(',
           'setReadOnly()', 'amu264_ask_now', 'amu264_ask_wifi', 'amu264_missing',
           'K_ASKED', 'K_WIFI', 'registerDefaultNetworkCallback']:
    assert _n in _am264, '264 downloader missing ' + _n
# --- 270: amura-1 404 -> Valve official SDK Range fallback + specific errors.
#     The generic "check the connection" toast must never come back here.
assert 'bt259_fail' not in _am264, '270 generic download-fail toast is back'
for _n in ['ValveSoftware/steam-audio/releases/download/v4.8.1/steamaudio_4.8.1.zip',
           '05b953634ad38fb6b1307cadd4d3be78e61c07205e38db958789ca14f4c70487',
           'f5f30dac18ee6ea8149be7cf045a26f9e56beaecd3462db1b5bfa6615fb4381e',
           'static long upstreamBytes(', 'static int classifyHttp(',
           'static ZipEntry findEntry(', 'static StripPlan stripPlan(',
           'ERR_NOT_PUBLISHED']:
    assert _n in _pure264, '270 pure missing ' + _n
for _n in ['amu270_err_404', 'amu270_err_http', 'amu270_err_net', 'amu270_err_verify',
           'amu270_err_io', 'amu270_src', 'public static String lastErrorText(',
           'rangeConn(', 'InflaterInputStream', 'LICENSE_ASSET', 'noteAmuraGone(bundled(ac))']:
    assert _n in _am264, '270 downloader missing ' + _n
assert 'Nv264Amura.lastErrorText(a)' in _page264, '270 card must show the specific error'
assert 'amu270_need' in _page264, '270 card must show the approximate need'
assert '"Nv264Amura"' in _t264, '264 TEXT_CLASSES missing Nv264Amura'

# --- steamOk: downloaded file System.load()ed BEFORE nSteamVersion (native
#     dlopen latches failure per process); bundled loadLibrary only as fallback
_i_load = _a3d264.index('System.load(f.getAbsolutePath())')
_i_ver = _a3d264.index('Nv152A3dN.nSteamVersion()', _i_load)
assert _i_load < _i_ver, '264 steamOk must load the file before nSteamVersion'
for _n in ['public static boolean steamOk()', 'public static int effectiveEngine()',
           'public static void noteAmuraReady()', 'public static void noteAmuraGone(',
           'public static String amuraFallbackText()', 'Nv264Amura.checkAsync()',
           'Nv264Amura.maybeAsk(true)', 'Nv262AiTools.openFrom(a, null)',
           'System.loadLibrary("phonon")']:
    assert _n in _a3d264, '264 a3d missing ' + _n
# saved engine choice is never rewritten by the fallback
assert 'putInt(K_ENGINE, ENGINE_RESONANCE)' not in _a3d264, '264 fallback must not rewrite saved engine'

# --- Alat AI card + non-arm64 reachability
for _n in ['amuraCard(a, th, changed)', 'ai262_sec_a3d', 'Nv264Amura.download(',
           'Nv264Amura.cancelDownload()', 'Nv264Amura.delete(',
           'Nv264Amura.downloading()', 'amu264_dl_status']:
    assert _n in _page264, '264 Alat AI missing ' + _n
assert 'Nv264Amura.supported()' in _pack264, '264 storage row must open for Amura-only devices'

# --- build: libphonon.so must not be copied into the APK any more
assert 'cp lib249/so/$a/libnva3d.so' in _build264, '264 build must copy only libnva3d from lib249'
assert 'cp lib249/so/$a/*.so' not in _build264, '264 build must not bundle libphonon.so'
