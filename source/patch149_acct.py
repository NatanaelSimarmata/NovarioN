


_p149a = smali('com/metrolist/music/utils/NovarionLocale')
_s149a = rd(_p149a)
for _sig149a in ('private static resolveCountry$nv0(Ljava/lang/String;Ljava/util/Locale;)Ljava/lang/String;',
                 'public static countryUi(Ljava/lang/String;)Ljava/lang/String;'):
    _i, _j = method_span(_s149a, _sig149a)
    _body = _s149a[_i:_j]
    _old = '    const-string v0, "FR"\n\n    return-object v0\n'
    assert _body.count(_old) == 1, '149-acct %s FR fallback count %d' % (_sig149a, _body.count(_old))
    _body = _body.replace(_old, '    const-string v0, "US"  # 1.12 vc49 acct task 6: default content country US\n\n    return-object v0\n')
    _s149a = _s149a[:_i] + _body + _s149a[_j:]
    LOG.append('OK 149-acct NovarionLocale %s default US' % _sig149a.split('(')[0].split()[-1])
wr(_p149a, _s149a)
