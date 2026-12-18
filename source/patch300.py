# 300 Crash Project video 1.21: mix hemat memori + OOM jujur.
# Guard read-only/idempoten: akumulator float penuh / tahan semua bagian
# / 3 salinan decode tidak boleh kembali di jalur mix Buat Proyek Video;
# batas Nova 10/5 menit tidak boleh diturunkan; pesan OOM 6 bahasa dan
# permukaan pratinjau/ekspor harus tetap ada. NOTES-300-crash-project.md.
# JANGAN daftar sendiri ke patch137.py — koordinator yang mendaftarkan.
_nv300 = 'java/com/novarion/app/nv/'
_pure300 = open(os.path.join(B, _nv300 + 'Nv300MixPure.java'), encoding='utf-8').read()
for _n in ['public final class Nv300MixPure', 'public static void addSat(',
           'public static final class StreamPcm', 'public static int framesForMs(',
           'public static int chunkEnd(']:
    assert _n in _pure300, '300 pure missing ' + _n
for _f300 in ['Nv122.java', 'Nv138Xfade.java', 'Nv158Aud.java']:
    _t300 = open(os.path.join(B, _nv300 + _f300), encoding='utf-8').read()
    assert 'float[] acc = new float[frames' not in _t300, '300 akumulator float penuh kembali di ' + _f300
    assert 'Nv300MixPure.addSat' in _t300, '300 akumulator saturasi hilang di ' + _f300
_snd300 = open(os.path.join(B, _nv300 + 'Nv122Snd.java'), encoding='utf-8').read()
assert 'static void addBeds(short[] acc' in _snd300, '300 addBeds bukan akumulator short'
assert 'float[] acc = new float[p.data' not in _snd300, '300 withVideos float penuh kembali'
assert 'instanceof OutOfMemoryError' in _snd300, '300 OOM bed/video ditelan diam-diam lagi'
_aud300 = open(os.path.join(B, _nv300 + 'Nv158Aud.java'), encoding='utf-8').read()
assert 'short[][] seg = new short' not in _aud300, '300 Smart menahan semua bagian lagi'
assert 'decodePart(clips, i, ext, cancel, preOut)' in _aud300, '300 dua lintasan Smart hilang'
_vid300 = open(os.path.join(B, _nv300 + 'Nv156Vid.java'), encoding='utf-8').read()
assert 'float[] acc = new float[p.data' not in _vid300, '300 overlay float penuh kembali'
_p297 = open(os.path.join(B, _nv300 + 'Nv297ProjPure.java'), encoding='utf-8').read()
assert 'MAX_TOTAL_MS = 600000L' in _p297 and 'MAX_SONG_MS = 300000L' in _p297, '300 batas 10/5 menit diturunkan'
_s300 = open(os.path.join(B, _nv300 + 'Nv122.java'), encoding='utf-8').read()
assert '"pj300_oom"' in _s300 and 'Memori HP tidak cukup' in _s300, '300 pesan OOM hilang'
_ed300 = open(os.path.join(B, _nv300 + 'Nv122Ed.java'), encoding='utf-8').read()
assert 'foom ? "pj300_oom"' in _ed300, '300 OOM pratinjau tidak jujur lagi'
_ui300 = open(os.path.join(B, _nv300 + 'Nv122Ui.java'), encoding='utf-8').read()
assert 'instanceof OutOfMemoryError ? "pj300_oom"' in _ui300, '300 OOM ekspor tidak jujur lagi'
LOG.append('300 crash project mix hemat memori guard ok')
