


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
