# 311 Recap: panggung lokasi 3D (drag arah pandang + parallax lapisan) +
# Jaringan Musikmu (jumlah teman mutual asli) — NOTES-311-recap-jaringan.md.
# Guard read-only/idempoten; TIDAK didaftarkan di patch137.py (tugas 311).
_nv311 = 'java/com/novarion/app/nv/'
_pure311 = open(os.path.join(B, _nv311 + 'Nv311RcPure.java'), encoding='utf-8').read()
_story311 = open(os.path.join(B, _nv311 + 'Nv137RecapStory.java'), encoding='utf-8').read()
_data311 = open(os.path.join(B, _nv311 + 'Nv137Recap.java'), encoding='utf-8').read()
for _n in ['public static float clampLook(', 'public static float lookAmplitude(',
           'public static boolean isLookDrag(', 'public static float lookFromDrag(',
           'public static float parallaxShift(', 'public static int netKind(',
           'public static int netNodes(']:
    assert _n in _pure311, '311 pure missing ' + _n
for _n in ['rc311_loc_look', 'rc311_net_head', 'rc311_net_zero', 'rc311_net_many',
           'void locScene3D(', 'void sceneFestival(', 'void crowdRow(',
           'Nv311RcPure.lookDragEnabled(motion)', 'Nv311RcPure.parallaxShift(',
           'void twinPage(']:
    assert _n in _story311, '311 story missing ' + _n
# halaman kembaran lama tidak boleh kembali
assert 'rc302_twin' not in _story311, '311: string kembaran lama kembali'
for _n in ['int friends = -1', 'Nv113Social.LAST',
           'd.friends = Nv113Social.graph().mutual().size()']:
    assert _n in _data311, '311 data missing ' + _n
LOG.append('311 recap jaringan guard ok')
