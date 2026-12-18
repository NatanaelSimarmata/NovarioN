# NovarioN 1.15 patch226: hapus bagian YouTube Music (Nova 19:07 foto
# bertanda biru: "ini juga dihapus. Jadi user gk bisa keluar dari
# YouTube Music lagi"). Judul YouTube Music + Sinkronisasi otomatis
# dengan akun + toggle + Keluar adalah composable SyncSettingsKt
# .SyncSettings yang dirender inline di hub pengaturan/akun.
# Netralkan method-nya jadi return-void: bagian hilang seluruhnya,
# tidak ada jalur keluar YTM tersisa di UI. Akun NovarioN, Spotify,
# Dengar bersama, Volume Suara & Equalizer tidak disentuh.
# Terdaftar di akhir patch137.py.
_p226 = smali('com/metrolist/music/ui/screens/settings/SyncSettingsKt')
_s226 = rd(_p226)
assert '226 YTM section removed' not in _s226, '226 already patched'
_sig226 = '.method public static final SyncSettings(Landroidx/navigation/NavHostController;Lcom/metrolist/music/sync/SyncViewModel;Landroidx/compose/runtime/Composer;I)V'
_i226 = _s226.index(_sig226)
_j226 = _s226.index('.end method', _i226) + len('.end method')
_s226 = _s226[:_i226] + _sig226 + '''
    .locals 0
    # 226 YTM section removed (Nova 19:07): no YouTube Music section,
    # no auto-sync toggle, no Keluar/logout path in the UI.
    return-void
.end method''' + _s226[_j226:]
wr(_p226, _s226)
LOG.append('OK 226 SyncSettings (YouTube Music section + Keluar) removed')

# 237 netralisasi YtmAccountSection DIBATALKAN 1.17 (Nova 21:13:
# Spotify + Akun NovarioN ikut hilang) -> lihat patch239.
