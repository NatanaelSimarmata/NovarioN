# NovarioN 1.18 patch240: Nova 21:54 tes 1.17 item 2 Nt, 4 Nt, 12 Nt.
# Hub pengaturan: jarak antar grup diperpendek (spacer sesudah shelf
# 24dp -> 6dp, spacer sesudah kolom cari 16dp -> 8dp) agar celah
# hitam besar antara grup Volume dan grup Ubah/Tentang hilang.
_p240 = smali('com/metrolist/music/ui/screens/settings/SettingsHubKt')
_s240 = rd(_p240)
assert '240 hub gap' not in _s240, '240 already patched'
_a240 = "    const/high16 v1, 0x41c00000    # 24.0f"
assert _s240.count(_a240) == 1, '240 anchor spacer 24'
_s240 = _s240.replace(_a240,
    "    const/high16 v1, 0x40c00000    # 6.0f 240 hub gap diperpendek", 1)
_b240 = "    const/high16 v1, 0x41800000    # 16.0f"
assert _s240.count(_b240) >= 1, '240 anchor spacer 16'
_s240 = _s240.replace(_b240,
    "    const/high16 v1, 0x41000000    # 8.0f 240 hub gap", 1)
wr(_p240, _s240)
LOG.append('OK 240 hub pengaturan jarak antar grup diperpendek')
