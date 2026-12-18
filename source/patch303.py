# 303 Siap TikTok (OBX): toggle opsional di sheet ekspor Buat Proyek Video
# (Nv156Ex, hanya Nv122Ed), bawaan mati + diingat, ON -> 1080p60 bila
# mendukung lalu patch container MP4 (Nv303Obx, implementasi Java sendiri,
# metode tiktok-lossless-upload MIT, kredit di Nv144Lc). Patch gagal ->
# file ekspor asli utuh + toast jujur. NOTES-303-obx.md.
# Guard read-only/idempoten. JANGAN daftar sendiri ke patch137 (koordinator).
_nv303 = 'java/com/novarion/app/nv/'
_obx303 = open(os.path.join(B, _nv303 + 'Nv303Obx.java'), encoding='utf-8').read()
_ex303 = open(os.path.join(B, _nv303 + 'Nv156Ex.java'), encoding='utf-8').read()
_ed303 = open(os.path.join(B, _nv303 + 'Nv122Ed.java'), encoding='utf-8').read()
_lc303 = open(os.path.join(B, _nv303 + 'Nv144Lc.java'), encoding='utf-8').read()
for _n in ['public final class Nv303Obx', 'public static boolean patch(File in)',
           'tiktok-lossless-upload', 'lisensi MIT',
           'WATERMARK = "Patched by https://git.buwryy.net/buwryy/tiktok-lossless-upload"',
           '"moof"', '"free"', '\\u00A9cmt', 'tailFrame']:
    assert _n in _obx303, '303 obx missing ' + _n
for _n in ['Nv105T.p("ex303_obx"', 'Nv105T.p("ex303_obx_s"', 'Nv105T.p("ex303_obx_fail"',
           'public final boolean obx', 'obxOffered', 'savedObx', 'saveObx',
           '"obx303", false', 's.r = 1;', 's.f = 3;']:
    assert _n in _ex303, '303 sheet missing ' + _n
# toggle hanya ditawarkan Buat Proyek Video (Nv122Ed), bukan poster/lirik lama
assert 'st.tp.on(), true); if (exP == null) return;' in _ed303, '303 gate obxOffered hilang'
for _n in ['exP.obx && !Nv303Obx.patch(out)', 't("ex303_obx_fail")']:
    assert _n in _ed303, '303 export missing ' + _n
# patch harus sebelum save, dan kegagalan tidak membatalkan ekspor
assert _ed303.index('Nv303Obx.patch(out)') < _ed303.index('Nv121Export.save(ac, out, nm)'), \
    '303: patch OBX harus sebelum save'
assert 'tiktok-lossless-upload oleh buwryme' in _lc303, '303 kredit MIT hilang dari Lisensi'
LOG.append('303 obx guard ok')
