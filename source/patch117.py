# NovarioN 1.17 (vc20) hooks — exec'd from the end of patch116.py
# Java-side fixes (Nv113Glink login hotfix, Nv105Dl Music/NovarioN export) need no smali hooks.
p = smali('com/novarion/app/nv/NvFb')
_s = rd(p); _n = _s.count('"1.16"'); assert _n >= 1, '117 ver'
wr(p, _s.replace('"1.16"', '"1.17"'))
LOG.append('OK 117 NvFb appVersion 1.17')

exec(open(os.path.join(B, "patch118.py")).read())
