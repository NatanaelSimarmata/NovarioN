#!/usr/bin/env python3
"""217 (Nova 17:11): default tema NovarioN = Hitam + palet Kabut Batu
(P_SLATE). Berlaku instal baru / belum pernah memilih; pilihan pengguna
yang sudah tersimpan tidak ditimpa (DEF_FLAG lama tetap, mode() hanya
default saat tm_mode belum ada)."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK217', name)

edit('Nv105Theme.java', [
('    public static int mode() { return Math.max(0, Math.min(6, p().getInt("tm_mode", M_FROST))); }',
 '    public static int mode() { return Math.max(0, Math.min(6, p().getInt("tm_mode", M_BLACK))); }   // 217 default Hitam'),
('            p().edit().putInt("tm_mode", M_FROST).putInt("tm_pal", P_SLATE).putBoolean("tm_tabs", true)',
 '            p().edit().putInt("tm_mode", M_BLACK).putInt("tm_pal", P_SLATE).putBoolean("tm_tabs", true)   // 217 Hitam + Kabut Batu'),
('            NvDs.put(ctx, dsFor(M_FROST, P_SLATE));',
 '            NvDs.put(ctx, dsFor(M_BLACK, P_SLATE));   // 217'),
])
edit('Nv105.java', [
('                p.edit().putInt("tm_mode", Nv105Theme.M_FROST).putInt("tm_pal", Nv105Theme.P_SLATE)',
 '                p.edit().putInt("tm_mode", Nv105Theme.M_BLACK).putInt("tm_pal", Nv105Theme.P_SLATE)   // 217 default Hitam + Kabut Batu'),
])
edit('Nv156Acc.java', [
('        try { int m = Nv160Set.effMode(); return m < 0 ? Nv156AccPure.M_FROST : m; }',
 '        try { int m = Nv160Set.effMode(); return m < 0 ? Nv156AccPure.M_BLACK : m; }   // 217'),
('        catch (Throwable t) { return Nv156AccPure.M_FROST; }',
 '        catch (Throwable t) { return Nv156AccPure.M_BLACK; }   // 217'),
])
edit('Nv159Set.java', [
('                    .putInt(K_TM, Nv159SetPure.themeMode(p.getInt("tm_mode", Nv105Theme.M_FROST)))',
 '                    .putInt(K_TM, Nv159SetPure.themeMode(p.getInt("tm_mode", Nv105Theme.M_BLACK)))   // 217'),
])
print('patch217 done')
