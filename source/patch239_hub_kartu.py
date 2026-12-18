# NovarioN 1.17 patch239: Nova 21:13 koreksi — Spotify & Akun
# NovarioN di hub pengaturan HILANG, kembalikan. Akar: 237
# menetralkan YtmAccountSection seluruhnya, padahal method itu
# merender AccountBlock (tile Spotify + Akun NovarioN via
# Nv113.accounts) DAN daftar item YTM (sinkronisasi + Keluar).
# Fix: YtmAccountSection tetap jalan (tile kembali), daftar item
# dikosongkan sebelum AccountBlock -> hanya bagian YouTube Music
# (sinkronisasi otomatis + Keluar) yang hilang, tanpa ruang kosong.
_p239 = smali('com/metrolist/music/ui/screens/settings/YtmAccountSectionKt')
_s239 = rd(_p239)
assert '239 YTM items removed' not in _s239, '239 already patched'
import re as _re239
_pat239 = _re239.compile(
    r"(invoke-static \{v6\}, Lokhttp3/HttpUrl\$Companion;->build\(Ljava/util/List;\)"
    r"Lkotlin/collections/builders/ListBuilder;\n(?:\s*\.line \d+\n|\n)*"
    r"\s*move-result-object v0\n)")
_m239 = _pat239.search(_s239)
assert _m239, '239 anchor build items'
_s239 = _s239[:_m239.end()] + """
    # 239 YTM items removed (Nova 21:13): Spotify + Akun NovarioN
    # tiles stay, YouTube Music sync/Keluar items gone
    invoke-static {}, Ljava/util/Collections;->emptyList()Ljava/util/List;

    move-result-object v0
""" + _s239[_m239.end():]
wr(_p239, _s239)
LOG.append('OK 239 hub Spotify+Akun kembali, item YTM kosong')
