# NovarioN 1.12 vc49 worker "acct" — task 6: Negara konten default = United States (US).
# exec'd from patch137.py (globals of patch105.py: smali, rd, wr, LOG, method_span ...).
# NovarionLocale.resolveCountry$nv0 (YouTube Music gl when the DataStore key "contentCountry" is missing/invalid) and
# NovarionLocale.countryUi (value shown in Bahasa & Konten › Negara konten when nothing is stored) fell back to "FR".
# Both now fall back to "US". The one-time migration of existing users (contentCountry = "US", pref nv149_us_done)
# is Java: Nv149Acct.migrateCountry() from Nv143Ac.audit().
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
