# NovarioN 259-audit (Nova 2026-12-16 20:41): perkuat provenance + manifes/NSC/exported
# vs audit BitChord, TANPA ganti signing key (ganti key = memutus update semua instalasi).
# exec'd from patch137.py (globals: B, W, rd, wr, LOG, os). Idempotent: aman dijalankan
# ulang di tree yang sudah ter-patch (simulasi QA), assert kalau bentuk tak dikenal.
#
# Manifes:
#  - CaptureActivity (ZXing): exported=false eksplisit (sebelumnya tanpa atribut =
#    implisit; scanner hanya dibuka dari dalam app).
#  - Nv105WidgetOk: exported true->false; pintu publiknya tetap activity-alias
#    NovarionWidgetConfigActivity (exported=true, APPWIDGET_CONFIGURE) yang menarget
#    activity ini — alias yang menentukan izin masuk, target tak perlu exported.
#  - application: debuggable=false + testOnly=false + usesCleartextTraffic=false
#    eksplisit (NSC tetap yang berlaku untuk pengecualian localhost/*.local;
#    usesCleartextTraffic diabaikan bila NSC ada, API 24+). Scanner audit membaca
#    nilai eksplisit, bukan menebak default.
#  - TIDAK diubah (exported memang fungsi nyata, permission guard akan memutusnya):
#    MainActivity+alias (launcher/deep-link/share), Nv113Share (SEND), Nv113Glink
#    (deep link), MusicService (MediaSessionService: controller/Android Auto),
#    MediaButtonReceiver (tombol media sistem), 5 widget receiver
#    (APPWIDGET_UPDATE dari launcher), alias config widget. Yang sudah ber-permission
#    guard: QS tile (BIND_QUICK_SETTINGS_TILE), ProfileInstallReceiver (DUMP),
#    NvMixJob (BIND_JOB_SERVICE). Lihat NOTES-259-audit.md.
#  - Permission TIDAK dikurangi: kamera/mik/overlay/install/alarm/dll semua fungsi
#    nyata yang terlihat user (alasan per izin di README in-APK + Izin & privasi).
# NSC: domain-config localhost/*.local diberi trust-anchors system eksplisit
# (sebelumnya mewarisi base; perilaku sama, terbaca jelas: sertifikat user TIDAK
# dipercaya di mana pun). Pinning sertifikat endpoint sendiri SENGAJA tidak:
# Firebase/GitHub/YouTube rotasi sertifikat, pin = app mati saat rotasi.
# Kode (java/, bukan di sini): trustAll Cast (Nv149CastNet) + WebDAV self-signed
# (Nv149LmHttp) sekarang LAN-only dibuktikan kode (privateIp semua alamat +
# connect ke alamat tervalidasi); provenance+fingerprint runtime di Nv144Lc.
# Patch ini meng-assert guard kode itu ada supaya tidak hilang diam-diam.

_mf259 = os.path.join(W, 'AndroidManifest.xml')
_m259 = rd(_mf259)

def _rep259(old, new, tag):
    global _m259
    if new in _m259 and old not in _m259:
        return  # sudah terpasang (idempotent)
    assert _m259.count(old) == 1, '259-audit %s anchor count=%d' % (tag, _m259.count(old))
    _m259 = _m259.replace(old, new, 1)

# CaptureActivity: tambah exported=false (atribut urut alfabetis gaya apktool)
_rep259('<activity android:clearTaskOnLaunch="true" android:name="com.journeyapps.barcodescanner.CaptureActivity"',
        '<activity android:clearTaskOnLaunch="true" android:exported="false" android:name="com.journeyapps.barcodescanner.CaptureActivity"',
        'CaptureActivity exported=false')
# Nv105WidgetOk: exported true->false (alias config tetap pintu publik)
_rep259('<activity android:excludeFromRecents="true" android:exported="true" android:name="com.novarion.app.nv.Nv105WidgetOk"',
        '<activity android:excludeFromRecents="true" android:exported="false" android:name="com.novarion.app.nv.Nv105WidgetOk"',
        'Nv105WidgetOk exported=false')
assert 'android:exported="true" android:name="com.novarion.music.widget.NovarionWidgetConfigActivity"' in _m259 \
    or 'NovarionWidgetConfigActivity' in _m259, '259-audit widget config alias hilang'

# application attrs eksplisit; anchor allowBackup=false dari patch243
assert 'android:allowBackup="false"' in _m259, '259-audit allowBackup=false (patch243) hilang'
for _attr259 in ('android:debuggable="false"', 'android:testOnly="false"',
                 'android:usesCleartextTraffic="false"'):
    if _attr259 not in _m259:
        _bad259 = _attr259.replace('="false"', '="true"')
        assert _bad259 not in _m259, '259-audit %s present' % _bad259
        _m259 = _m259.replace('android:allowBackup="false"',
                              'android:allowBackup="false" ' + _attr259, 1)
assert 'android:networkSecurityConfig="@xml/network_security_config"' in _m259, '259-audit NSC ref hilang'
wr(_mf259, _m259)
LOG.append('OK 259-audit manifest CaptureActivity+WidgetOk exported=false, debuggable/testOnly/cleartext=false eksplisit')

# ---------------------------------------------------------------- NSC eksplisit
_nsc259_p = os.path.join(W, 'res', 'xml', 'network_security_config.xml')
_nsc259 = rd(_nsc259_p)
assert '<base-config cleartextTrafficPermitted="false">' in _nsc259, '259-audit NSC base cleartext (patch173) hilang'
assert 'src="user"' not in _nsc259, '259-audit NSC mempercayai sertifikat user'
_dom259 = '''    <domain-config cleartextTrafficPermitted="true">
        <domain includeSubdomains="true">localhost</domain>'''
_dom259_new = '''    <domain-config cleartextTrafficPermitted="true">
        <trust-anchors>
            <certificates src="system" />
        </trust-anchors>
        <domain includeSubdomains="true">localhost</domain>'''
if _dom259_new not in _nsc259:
    assert _nsc259.count(_dom259) == 1, '259-audit NSC domain-config anchor'
    _nsc259 = _nsc259.replace(_dom259, _dom259_new, 1)
    wr(_nsc259_p, _nsc259)
LOG.append('OK 259-audit NSC trust-anchors system eksplisit (base + localhost/*.local), tanpa user certs')

# ------------------------------------------------- guard kode tidak boleh hilang
_cast259 = rd(os.path.join(B, 'java/com/novarion/app/nv/Nv149CastNet.java'))
for _n259 in ('Nv149LmPure.privateIp(a.getAddress())', 'cast = local/LAN only'):
    assert _n259 in _cast259, '259-audit Nv149CastNet LAN guard hilang: ' + _n259
_lm259 = rd(os.path.join(B, 'java/com/novarion/app/nv/Nv149LmHttp.java'))
for _n259 in ('if (!tls || trustAll)', 'self-signed trust = local/LAN only'):
    assert _n259 in _lm259, '259-audit Nv149LmHttp trustAll LAN guard hilang: ' + _n259
_lc259 = rd(os.path.join(B, 'java/com/novarion/app/nv/Nv144Lc.java'))
for _n259 in ('lc259_prov_t', 'github.com/NatanaelSimarmata/NovarioN',
              'GET_SIGNING_CERTIFICATES', 'MessageDigest.getInstance("SHA-256")'):
    assert _n259 in _lc259, '259-audit provenance Nv144Lc hilang: ' + _n259
# hash-pin paket AI runtime yang sudah ada jangan rusak
_pack259 = rd(os.path.join(B, 'java/com/novarion/app/nv/Nv132Pack.java'))
assert 'MessageDigest.getInstance("SHA-256")' in _pack259, '259-audit AI pack SHA-256 pin hilang'
LOG.append('OK 259-audit guard kode: Cast/WebDAV trustAll LAN-only, provenance+fingerprint, AI hash-pin utuh')
