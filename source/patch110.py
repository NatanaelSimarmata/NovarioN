# NovarioN 1.10 (vc13) additions — exec'd at the end of patch109.py (same globals: W, rd, wr, rep, smali, prepend, LOG).
# Items: 1 Waves picker/Sound Wave, 2 settings search ghosts + Tampilan caption, 3 AI screen, 4 Pustaka dashboard,
#        5 Tentang, 6 theme backgrounds, 7 flames.

# ================================================================ (2) Tampilan caption: no removed things (app icon)
_CAP110 = {
    '':        'Theme &amp; colours, player, NovarioN Waves',
    '-in':     'Tema &amp; warna, pemutar, NovarioN Waves',
    '-fr':     'Thème et couleurs, lecteur, NovarioN Waves',
    '-hu':     'Téma és színek, lejátszó, NovarioN Waves',
    '-ja':     'テーマと色、プレーヤー、NovarioN Waves',
    '-zh-rHK': '主題與顏色、播放器、NovarioN Waves',
}
for _suf, _val in _CAP110.items():
    f = os.path.join(W, 'res', 'values' + _suf, 'strings.xml')
    s = rd(f)
    s2 = re.sub(r'<string name="hub_cap_appearance">[^<]*</string>', '<string name="hub_cap_appearance">%s</string>' % _val, s)
    assert s2 != s, _suf
    wr(f, s2); LOG.append('OK 110-2 hub_cap_appearance values%s' % _suf)

# ================================================================ (3) AI translation screen: only "Bahasa target"
p = smali('com/metrolist/music/ui/screens/settings/AiSettingsKt')
s = rd(p)
_G = 'invoke-static/range {v2 .. v7}, Lcom/metrolist/music/ui/component/Material3SettingsGroupKt;->Material3SettingsGroup('
assert s.count(_G) == 3, s.count(_G)
_parts = s.split(_G)
s = (_parts[0] + 'invoke-static/range {v2 .. v7}, Lcom/novarion/app/nv/Nv102;->noGroup('
     + _parts[1] + 'invoke-static/range {v2 .. v7}, Lcom/novarion/app/nv/Nv102;->noGroup('
     + _parts[2] + 'invoke-static/range {v2 .. v7}, Lcom/novarion/app/nv/Nv110;->aiGroup(' + _parts[3])
wr(p, s); LOG.append('OK 110-3 AI screen: provider + credentials groups hidden, translation group -> Bahasa target only')

exec(open(os.path.join(B, 'patch110b.py')).read())
