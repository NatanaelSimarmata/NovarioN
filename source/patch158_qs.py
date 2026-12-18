


_mf158qs = os.path.join(W, 'AndroidManifest.xml')
_s158qs = rd(_mf158qs)
_tile158qs = ('<service android:exported="true" android:icon="@drawable/mic" '
              'android:label="@string/qs_tile_music_recognizer" '
              'android:name="com.metrolist.music.quicksettings.MusicRecognizerTileService" '
              'android:permission="android.permission.BIND_QUICK_SETTINGS_TILE">')
assert _s158qs.count(_tile158qs) == 1, '158-qs manifest tile service anchor count %d' % _s158qs.count(_tile158qs)
assert _s158qs.count('android.service.quicksettings.action.QS_TILE') == 1, '158-qs QS_TILE filter count'
assert _s158qs.count('android.permission.RECORD_AUDIO') == 1, '158-qs RECORD_AUDIO already declared'
assert _s158qs.count('android.permission.FOREGROUND_SERVICE_MICROPHONE') == 1, '158-qs FGS mic already declared'
assert 'Nv158Qs' not in _s158qs, '158-qs manifest already patched'
LOG.append('OK 158-qs manifest tile service present (BIND_QUICK_SETTINGS_TILE + QS_TILE, no new permission)')


import re as _re158qs
_labels158qs = {
    'values': 'Song Search',
    'values-in': 'Penelusuran Lagu',
    'values-fr': 'Recherche de titre',
    'values-hu': 'Dal keresése',
    'values-ja': '曲を検索',
    'values-zh-rHK': '搜尋歌曲',
}
for _d158qs, _v158qs in _labels158qs.items():
    _f158qs = os.path.join(W, 'res', _d158qs, 'strings.xml')
    _x158qs = rd(_f158qs)
    _pat158qs = r'(<string name="qs_tile_music_recognizer">)[^<]*(</string>)'
    assert len(_re158qs.findall(_pat158qs, _x158qs)) == 1, '158-qs label in %s' % _d158qs
    wr(_f158qs, _re158qs.sub(_pat158qs, lambda m: m.group(1) + _v158qs + m.group(2), _x158qs))
LOG.append('OK 158-qs res qs_tile_music_recognizer label x6 (Penelusuran Lagu / Song Search / ...)')


_p158qs = smali('com/metrolist/music/quicksettings/MusicRecognizerTileService')
assert 'Nv158Qs' not in rd(_p158qs), '158-qs tile smali already patched'
_NV158QS = 'Lcom/novarion/app/nv/Nv158Qs;'
_SUP158QS = 'Landroid/service/quicksettings/TileService;'
replace_method(_p158qs, 'public final onClick()V',
    '    .locals 0\n\n'
    '    invoke-super {p0}, ' + _SUP158QS + '->onClick()V\n\n'
    '    invoke-static {p0}, ' + _NV158QS + '->onClick(Landroid/service/quicksettings/TileService;)V\n\n'
    '    return-void\n',
    tag='158-qs tile onClick -> Nv158Qs.onClick')
replace_method(_p158qs, 'public final onStartListening()V',
    '    .locals 0\n\n'
    '    invoke-super {p0}, ' + _SUP158QS + '->onStartListening()V\n\n'
    '    invoke-static {p0}, ' + _NV158QS + '->onStartListening(Landroid/service/quicksettings/TileService;)V\n\n'
    '    return-void\n',
    tag='158-qs tile onStartListening -> Nv158Qs.onStartListening')
LOG.append('OK 158-qs done')
