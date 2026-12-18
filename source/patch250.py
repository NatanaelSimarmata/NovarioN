# 250 (1.33B): NvText.t miss must never show the raw key.
# NvText (smali-only table, 166 keys) returned the key itself on a miss, same bug
# class as Nv105T.t (Nova 1.32: n109_shuffle / ui213_3d / set157_neu_d /
# lv121_a_type raw). Delegate the miss to Nv105T.t, which preloads every text
# class, knows the mirrored NvText keys (Nv152Tx.keys, 250) and otherwise
# humanizes the key. Nv105T is public; t(String) is public.
# Integration: exec this from the patch chain (same globals: smali, rd, wr, LOG, W, B).
import glob, os
_hits = glob.glob(os.path.join(W, 'smali*', 'com/novarion/app/nv/NvText.smali'))
assert len(_hits) == 1, _hits
_p = _hits[0]
_s = rd(_p)
_old = ('    if-nez v0, :cond_0\n'
        '\n'
        '    return-object p0\n')
_new = ('    if-nez v0, :cond_0\n'
        '\n'
        '    invoke-static {p0}, Lcom/novarion/app/nv/Nv105T;->t(Ljava/lang/String;)Ljava/lang/String;\n'
        '\n'
        '    move-result-object p0\n'
        '\n'
        '    return-object p0\n')
assert _s.count(_old) == 1, '250 NvText.t miss branch'
_s = _s.replace(_old, _new)
assert 'Nv105T;->t(Ljava/lang/String;)Ljava/lang/String;' in _s
wr(_p, _s)
LOG.append('OK 250 NvText.t miss -> Nv105T.t (no raw key)')
