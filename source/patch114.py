# NovarioN 1.14 (vc17) smali + resource hooks — exec'd from the end of patch113.py (same globals: smali, rd, wr, rep, prepend, replace_method, method_span, LOG, W, B)
#  (1)  Artis (+) -> Nv114Artists picker (Java only, Nv110Lib)
#  (2)  social/chat/glink/supporter on their own pool Nv114.SOC + reasons (Java only)
#  (3)  secret gallery item: the "Tinggal %d lagi" counter line hidden until unlocked
#  (4)  Listen Together room card (RoomStatusCard): "Undang teman" button inside the card
#  (5)  one Google button, opens the page right away (Java only)
#  (6)  player screen shuffle button: long-press menu (material3 IconButtonImpl clickable -> Nv114Player.iconClick)
#  (7)  "Gaya api" -> "Runtutan", new subtitle, new flame names (7 languages); first 3 flames redrawn (Java only)
import os, re

_N4 = 'Lcom/novarion/app/nv/Nv114;'

# ---------------------------------------------------------------- (3) secret item: no counter
p = smali('com/metrolist/music/ui/screens/ListeningStreakCardKt')
s = rd(p)
i, j = method_span(s, 'public static final FlameTile(')
body = s[i:j]
body, n = re.subn(r'(    const v3, 0x7f110162\n(?:\s*\.line \d+\n|\s*\n)*\s*invoke-static \{v3, v0, v11\}, Landroidx/tracing/Trace;->stringResource\(I\[Ljava/lang/Object;Landroidx/compose/runtime/Composer;\)Ljava/lang/String;\n(?:\s*\.line \d+\n|\s*\n)*\s*move-result-object v0\n)',
    r'\1\n    invoke-static {v0}, ' + _N4 + r'->tierTogo(Ljava/lang/String;)Ljava/lang/String;\n\n    move-result-object v0\n', body)
assert n == 1, ('114-3 togo', n)
wr(p, s[:i] + body + s[j:]); LOG.append('OK 114-3 FlameTile "Tinggal %d lagi" -> hidden for the secret item')

# ---------------------------------------------------------------- (4) room card: Undang teman
p = smali('com/metrolist/music/ui/screens/ListenTogetherScreenKt')
s = rd(p)
i, j = method_span(s, 'public static final RoomStatusCard(Ljava/lang/String;ZLandroid/content/Context;Landroidx/compose/runtime/Composer;I)V')
body = s[i:j]
body, n = re.subn(r'(    invoke-static \{v1, v0, v4\}, Landroidx/compose/runtime/internal/Expect_jvmKt;->rememberComposableLambda\(ILkotlin/Function;Landroidx/compose/runtime/Composer;\)Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n(?:\s*\.line \d+\n|\s*\n)*\s*move-result-object v5\n)',
    r'\1\n    invoke-static {v5, p0}, Lcom/novarion/app/nv/Nv114Lt;->cardContent(Landroidx/compose/runtime/internal/ComposableLambdaImpl;Ljava/lang/String;)Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n\n    move-result-object v5\n', body)
assert n == 1, ('114-4 room card', n)
# p0 must still be the room code at that point (never reassigned before)
assert not re.search(r'^\s*(?:move-object|const-string|move-result-object|sget-object|iget-object)\s+p0,', body.split('Nv114Lt')[0], re.M), '114-4 p0 reassigned'
wr(p, s[:i] + body + s[j:]); LOG.append('OK 114-4 RoomStatusCard content + Undang teman button')

# ---------------------------------------------------------------- (6) player shuffle long-press
p = smali('androidx/compose/material3/CardKt')
s = rd(p)
i, j = method_span(s, 'public static final IconButtonImpl(Landroidx/compose/ui/Modifier;Lkotlin/jvm/functions/Function0;ZLandroidx/compose/ui/graphics/Shape;Landroidx/compose/material3/IconButtonColors;Lkotlin/jvm/functions/Function2;Landroidx/compose/runtime/Composer;I)V')
body = s[i:j]
_old = 'Landroidx/compose/foundation/ImageKt;->clickable-O2vRcR0$default(Landroidx/compose/ui/Modifier;Landroidx/compose/foundation/interaction/MutableInteractionSourceImpl;Landroidx/compose/foundation/IndicationNodeFactory;ZLjava/lang/String;Landroidx/compose/ui/semantics/Role;Lkotlin/jvm/functions/Function0;I)Landroidx/compose/ui/Modifier;'
assert body.count(_old) == 1, ('114-6 IconButtonImpl clickable', body.count(_old))
body = body.replace(_old, 'Lcom/novarion/app/nv/Nv114Player;->iconClick(Landroidx/compose/ui/Modifier;Landroidx/compose/foundation/interaction/MutableInteractionSourceImpl;Landroidx/compose/foundation/IndicationNodeFactory;ZLjava/lang/String;Landroidx/compose/ui/semantics/Role;Lkotlin/jvm/functions/Function0;I)Landroidx/compose/ui/Modifier;')
wr(p, s[:i] + body + s[j:]); LOG.append('OK 114-6 IconButtonImpl clickable -> Nv114Player.iconClick')
# the player shuffle toggle must still be QueueKt$$ExternalSyntheticLambda8 classId 3 inside PlayerKt$$ExternalSyntheticLambda47 (IconButton)
_pk = rd(smali('com/metrolist/music/ui/player/PlayerKt$$ExternalSyntheticLambda47'))
assert re.search(r'new-instance v7, Lcom/metrolist/music/ui/player/QueueKt\$\$ExternalSyntheticLambda8;\n(?:\s*\.line \d+\n|\s*\n)*\s*const/4 v11, 0x3\n(?:\s*\.line \d+\n|\s*\n)*\s*invoke-direct \{v7, v10, v13, v11\}', _pk), '114-6 player shuffle lambda moved'
_q8 = rd(smali('com/metrolist/music/ui/player/QueueKt$$ExternalSyntheticLambda8'))
_sw = re.search(r':pswitch_data_0\n\s*\.packed-switch 0x0\n((?:\s*:pswitch_\w+\n)+)', _q8).group(1).split()
_lab = _sw[3]
_k = _q8.index('    ' + _lab + '\n')
_seg = _q8[_k:_k + 1600]
assert 'getPlayerSafe' in _seg and 'setShuffleModeEnabled(Z)V' in _seg and 'xor-int/2addr' in _seg, '114-6 classId 3 is not the shuffle toggle'
LOG.append('OK 114-6 verified: QueueKt$$ExternalSyntheticLambda8 classId 3 = player.shuffleModeEnabled = !shuffle')

# ---------------------------------------------------------------- (7) Runtutan texts (7 languages)
_res = os.path.join(W, 'res')
_names = {
    'values':        ['Smoking Wick', 'Spark Glint', 'Candle Flame', 'Flame Wave', 'Ring of Fire', 'Lightning Flame', 'Ice Crystal', 'Plasma Storm', 'Golden Crown', 'Phoenix Wings'],
    'values-en-rGB': ['Smoking Wick', 'Spark Glint', 'Candle Flame', 'Flame Wave', 'Ring of Fire', 'Lightning Flame', 'Ice Crystal', 'Plasma Storm', 'Golden Crown', 'Phoenix Wings'],
    'values-in':     ['Sumbu Berasap', 'Kilau Percik', 'Nyala Lilin', 'Gelombang Api', 'Cincin Api', 'Api Petir', 'Kristal Es', 'Badai Plasma', 'Mahkota Emas', 'Sayap Phoenix'],
    'values-fr':     ['Mèche fumante', 'Éclat d’étincelles', 'Flamme de bougie', 'Vague de feu', 'Anneau de feu', 'Flamme foudre', 'Cristal de glace', 'Tempête de plasma', 'Couronne d’or', 'Ailes de phénix'],
    'values-hu':     ['Füstölgő kanóc', 'Szikracsillogás', 'Gyertyaláng', 'Lánghullám', 'Tűzgyűrű', 'Villámláng', 'Jégkristály', 'Plazmavihar', 'Aranykorona', 'Főnixszárnyak'],
    'values-ja':     ['くすぶる芯', '火花のきらめき', 'ろうそくの炎', '炎の波紋', '炎の輪', '雷の炎', '氷の結晶', 'プラズマの嵐', '黄金の王冠', '不死鳥の翼'],
    'values-zh-rHK': ['冒煙燭芯', '火花閃爍', '燭光', '火焰波紋', '火環', '雷霆之火', '冰晶', '等離子風暴', '黃金皇冠', '鳳凰之翼'],
}
_title = {'values': 'Streak', 'values-en-rGB': 'Streak', 'values-in': 'Runtutan', 'values-fr': 'Série', 'values-hu': 'Sorozat', 'values-ja': '連続記録', 'values-zh-rHK': '連續紀錄'}
_sub = {
    'values': 'Keep your streak going every day and watch your flame evolve, up to 1000 days.',
    'values-en-rGB': 'Keep your streak going every day and watch your flame evolve, up to 1000 days.',
    'values-in': 'Jaga runtutanmu setiap hari dan saksikan apimu berevolusi, hingga 1000 hari.',
    'values-fr': 'Entretenez votre série chaque jour et regardez votre flamme évoluer, jusqu’à 1000 jours.',
    'values-hu': 'Tartsd fenn a sorozatod minden nap, és nézd, ahogy a lángod fejlődik, egészen 1000 napig.',
    'values-ja': '毎日連続記録を守って、炎が進化していく様子を見届けよう。最大1000日まで。',
    'values-zh-rHK': '每日保持連續紀錄，見證你的火焰不斷進化，最多 1000 天。',
}

def _setstr(path, name, val):
    s = rd(path)
    v = val.replace('&', '&amp;').replace('<', '&lt;').replace("'", "\\'")
    pat = r'(<string name="' + re.escape(name) + r'">)[^<]*(</string>)'
    if re.search(pat, s):
        s, k = re.subn(pat, lambda m: m.group(1) + v + m.group(2), s)
        assert k == 1, (path, name, k)
    else:
        assert '</resources>' in s
        s = s.replace('</resources>', '    <string name="%s">%s</string>\n</resources>' % (name, v), 1)
    wr(path, s)

for _d, _l in _names.items():
    _f = os.path.join(_res, _d, 'strings.xml')
    assert os.path.exists(_f), _f
    for _i, _v in enumerate(_l):
        _setstr(_f, 'novarion_flame_%d' % _i, _v)
    _setstr(_f, 'novarion_streak_gallery_title', _title[_d])
    _setstr(_f, 'novarion_streak_gallery_subtitle', _sub[_d])
# no "Gaya api" / old flame names left in the Indonesian strings
_in = rd(os.path.join(_res, 'values-in', 'strings.xml'))
assert 'Gaya api' not in _in and '>Padam<' not in _in and '>Percikan<' not in _in, '114-7 old names left'
LOG.append('OK 114-7 Runtutan title/subtitle + 10 flame names in 7 languages')


# ---------------------------------------------------------------- (5) Firebase web key for the Google link (1.13 looked up a
# resource "google_api_key" that does not exist in this app -> handle() always ended in "Belum tersedia").
_fb = rd(smali('com/novarion/app/nv/NvFb'))
_m = re.search(r'accounts:signUp\?key=([A-Za-z0-9_\-]{20,})"', _fb)
assert _m, '114-5 key not found in NvFb'
_f = os.path.join(_res, 'values', 'strings.xml')
_s = rd(_f)
assert 'name="nv114_fbk"' not in _s
_s = _s.replace('</resources>', '    <string name="nv114_fbk" translatable="false">%s</string>\n</resources>' % _m.group(1), 1)
wr(_f, _s); LOG.append('OK 114-5 nv114_fbk resource (same key NvFb uses) for Nv113Glink.apiKey')


# ---------------------------------------------------------------- chain: 1.15
exec(open(os.path.join(B, "patch115.py")).read())
