


_nsc_p = os.path.join(W, 'res', 'xml', 'network_security_config.xml')
_nsc_old = rd(_nsc_p)
_nsc_new = '''<?xml version="1.0" encoding="utf-8"?>
<!-- NovarioN: internet is HTTPS only. Cleartext is allowed solely for loopback
     (127.0.0.1 playlist proxy) and *.local LAN names. Cast media serving and
     user-configured LAN WebDAV are raw-socket paths that enforce the same
     local-only rule in code (Nv149CastHttp / Nv149LmHttp); see
     assets/nv173/README-NovarioN.txt. -->
<network-security-config>
    <base-config cleartextTrafficPermitted="false">
        <trust-anchors>
            <certificates src="system" />
        </trust-anchors>
    </base-config>
    <domain-config cleartextTrafficPermitted="true">
        <domain includeSubdomains="true">localhost</domain>
        <domain includeSubdomains="false">127.0.0.1</domain>
        <domain includeSubdomains="true">local</domain>
    </domain-config>
</network-security-config>
'''
assert 'cleartextTrafficPermitted="true"' in _nsc_old or _nsc_old == _nsc_new, \
    '173-net: unexpected network_security_config.xml'
if _nsc_old != _nsc_new:
    wr(_nsc_p, _nsc_new)
LOG.append('OK 173-net cleartext base=false, localhost/127.0.0.1/*.local only')


_173_excl = [
    '<exclude domain="sharedpref" path="novarion_fb.xml" />',
    '<exclude domain="sharedpref" path="nv106_spotify_key.xml" />',
    '<exclude domain="file" path="./datastore/settings.preferences_pb" />',
    '<exclude domain="file" path="./nvai-pack-1" />',
    '<exclude domain="file" path="./nvai-pack-2" />',
]
for _x173 in ('backup_rules.xml', 'data_extraction_rules.xml'):
    _xp173 = os.path.join(W, 'res', 'xml', _x173)
    _s173 = rd(_xp173)
    _anchor173 = '<exclude domain="sharedpref" path="novarion_spotify_auth.xml" />'
    assert _s173.count(_anchor173) >= 1, '173-net %s anchor missing' % _x173
    for _e173 in _173_excl:
        if _e173 not in _s173:
            _s173 = _s173.replace(_anchor173, _anchor173 + '\n        ' + _e173)

    for _keep173 in ('exoplayer', 'download', 'poster_stickers', 'innertubex_ejs',
                     'novarion_spotify_auth.xml', 'nv149_lm.xml', 'nv148_lb.xml', 'app_webview'):
        assert _keep173 in _s173, '173-net %s lost exclusion %s' % (_x173, _keep173)
    wr(_xp173, _s173)
LOG.append('OK 173-net backup exclusions +fb/spotify-key/settings-store/ai-packs')


assert os.path.exists(os.path.join(W, 'assets', 'nv173', 'README-NovarioN.txt')), \
    '173-net: assets/nv173/README-NovarioN.txt missing (assets_add copy order?)'
_lc173 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv144Lc.java'), encoding='utf-8').read()
assert '"nv173/README-NovarioN.txt"' in _lc173, '173-net: Nv144Lc FILES entry missing'


_lm173 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv149LmHttp.java'), encoding='utf-8').read()
for _n173 in ('Nv149LmPure.privateIp(a.getAddress())', 'http = local/LAN only, use https',
              'boolean downgrade = wasTls'):
    assert _n173 in _lm173, '173-net: Nv149LmHttp missing ' + _n173
_pure173 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv149LmPure.java'), encoding='utf-8').read()
assert 'public static boolean privateIp(byte[] a)' in _pure173, '173-net: privateIp missing'
assert 'public static boolean localHostName(String host)' in _pure173, '173-net: localHostName missing'


_man173 = rd(os.path.join(W, 'AndroidManifest.xml'))
assert 'android:networkSecurityConfig="@xml/network_security_config"' in _man173, '173-net: NSC not referenced'
assert 'android:fullBackupContent="@xml/backup_rules"' in _man173, '173-net: backup_rules not referenced'
assert 'android:dataExtractionRules="@xml/data_extraction_rules"' in _man173, '173-net: data_extraction not referenced'
assert 'android:debuggable="true"' not in _man173, '173-net: debuggable build'
assert 'usesCleartextTraffic' not in _man173, '173-net: usesCleartextTraffic present'


for _abi173 in ('arm64-v8a', 'armeabi-v7a', 'x86', 'x86_64'):
    for _so173 in ('libnvff.so', 'libnvusb.so', 'libnva3d.so', 'libnvlame.so', 'libnvdsd.so'):
        assert os.path.exists(os.path.join(B, 'lib149', 'so', _abi173, _so173)), \
            '173-net: lib149/so/%s/%s missing' % (_abi173, _so173)
    for _so173 in ('libquickjs.so', 'libandroidx.graphics.path.so', 'libdatastore_shared_counter.so'):
        assert os.path.exists(os.path.join(W, 'lib', _abi173, _so173)), \
            '173-net: work/lib/%s/%s missing' % (_abi173, _so173)
LOG.append('OK 173-net README+licence entry, manifest hygiene, native libs 4 ABIs (5 own + 3 upstream)')
