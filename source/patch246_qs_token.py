


import glob, os, re
_hits = glob.glob(os.path.join(W, 'smali*', 'com/metrolist/music/canvas/AnimatedArtworkRepository.smali'))
assert len(_hits) == 1, _hits
_p = _hits[0]
_s = rd(_p)

_pat = re.compile(r'    :cond_6\n    const-string p1, "eyJ[^"]*"\n.*?    :cond_8\n', re.S)
assert len(_pat.findall(_s)) == 1, '246 token block'
_s = _pat.sub('    :cond_6\n    return-object v1\n\n    :cond_8\n', _s, count=1)


assert _s.count('const-string v3, "AMPWebPlay"') == 1
_s = _s.replace('const-string v3, "AMPWebPlay"', 'const-string v3, ""')
assert 'AMPWebPlay' not in _s and 'eyJ0eXAiOiJKV1Qi' not in _s
wr(_p, _s)
LOG.append('OK 246 token Apple tertanam dihapus (fallback sampul statis)')
