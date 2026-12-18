# 258: login Google/YouTube tidak boleh gagal karena JavaScript mati
# (foto Nova 2026-12-16 16:03, accounts.google.com di browser eksternal).
#
# Jalur tautkan Google (Nv113Glink) + login YouTube (Nv140YtAuth) diperbaiki di
# java/ lewat Nv258LoginWeb (WebView in-app: JS + DOM storage + cookie pihak
# ketiga + UA tanpa penanda "; wv"). Patch ini untuk jalur ketiga: LoginScreen
# YT Music asli (smali). Di sana JS + DOM storage memang sudah aktif, tapi
# cookie pihak ketiga tidak pernah diizinkan dan UA WebView mentah ("; wv")
# dipakai apa adanya — dua hal yang membuat halaman login Google menolak /
# sesi tidak menempel. Sisipkan Nv258LoginWeb.configure(v0) tepat sesudah
# setDomStorageEnabled (v0 = WebView, p0 = WebSettings di titik itu);
# configure idempoten dan meneruskan WebChromeClient lama (progress), jadi
# perilaku LoginScreen selain konfigurasi login tidak berubah.
# Nv258LoginWeb + configure() public (dipanggil dari paket lain).
# Integration: exec from patch137.py chain (globals: smali, rd, wr, LOG, W, B),
# after patch258_chord and before patch208 (which raises SystemExit).
import os
_p = smali('com/metrolist/music/ui/screens/LoginScreenKt$$ExternalSyntheticLambda13')
_s = rd(_p)
assert 'accounts.google.com/ServiceLogin' in _s, '258 wrong file: no ServiceLogin'
assert 'Nv258LoginWeb' not in _s, '258 already applied'
_old = '    invoke-virtual {p0, p1}, Landroid/webkit/WebSettings;->setDomStorageEnabled(Z)V\n'
_new = (_old +
        '\n    # 258: JS/DOM/cookie pihak ketiga/UA bersih untuk login Google\n'
        '    invoke-static {v0}, Lcom/novarion/app/nv/Nv258LoginWeb;->configure(Landroid/webkit/WebView;)V\n')
assert _s.count(_old) == 1, '258 LoginScreen anchor matched %d' % _s.count(_old)
_s = _s.replace(_old, _new)
assert _s.count('Nv258LoginWeb;->configure') == 1
wr(_p, _s)
LOG.append('OK 258 LoginScreen YTM WebView configure (JS/DOM/3rd-party cookie/UA)')
