# 246 (1.23): hapus token tertanam Apple Music (JWT AMPWebPlay) dari
# AnimatedArtworkRepository. Jalur lama: token tersimpan -> token tertanam ->
# scrape token baru dari web Apple. Sekarang: token tersimpan yang masih valid
# tetap dipakai, selain itu return null jujur (sampul statis), tanpa token
# tertanam dan tanpa scrape. Kunci Firebase/YouTube tidak disentuh.
import glob, os, re
_hits = glob.glob(os.path.join(W, 'smali*', 'com/metrolist/music/canvas/AnimatedArtworkRepository.smali'))
assert len(_hits) == 1, _hits
_p = _hits[0]
_s = rd(_p)
# Blok fallback token tertanam: :cond_6 const-string JWT ... sampai :cond_8
_pat = re.compile(r'    :cond_6\n    const-string p1, "eyJ[^"]*"\n.*?    :cond_8\n', re.S)
assert len(_pat.findall(_s)) == 1, '246 token block'
_s = _pat.sub('    :cond_6\n    return-object v1\n\n    :cond_8\n', _s, count=1)
# usable() menolak semua token Apple (iss tidak akan pernah cocok string kosong),
# jadi token tersimpan lama pun tidak dipakai lagi.
assert _s.count('const-string v3, "AMPWebPlay"') == 1
_s = _s.replace('const-string v3, "AMPWebPlay"', 'const-string v3, ""')
assert 'AMPWebPlay' not in _s and 'eyJ0eXAiOiJKV1Qi' not in _s
wr(_p, _s)
LOG.append('OK 246 token Apple tertanam dihapus (fallback sampul statis)')
