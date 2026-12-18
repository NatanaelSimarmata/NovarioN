# NovarioN 1.13 (vc16) smali hooks — exec'd from the end of patch112.py (same globals: smali, rd, wr, rep, prepend, replace_method, method_span, LOG, W, B)
#  (1)  lyrics translation targets: English (US) "en" + English (UK) "en-GB" (7 app languages)
#  (3)  real bottom-nav click captured (Nv113.navClick) -> code-driven tab switches restore stacks like a tap
#  (6)  secret frame item in the Gaya api gallery (after Abadi), name/how-to "(?)" until unlocked
#  (7)  Dengar Bersama: invite pill wrapper + invited friends auto-approved on the host
#  (8)(9) Pengaturan > Account: AccountTilesSection -> slim rows + "Akun NovarioN"
#  (10) bottom-nav tab "Obrolan" (index 1), route "obrolan", unread dot, activities in the manifest
import os, re

_N = 'Lcom/novarion/app/nv/Nv113;'

# ---------------------------------------------------------------- (1) translation targets
p = smali('com/metrolist/music/utils/NovarionLocale')
_codes = ['id', 'en', 'en-GB', 'fr', 'hu', 'ja', 'zh-HK']
_b = '    .locals 3\n\n    const/4 v0, 0x%x\n\n    new-array v0, v0, [Ljava/lang/String;\n\n' % len(_codes)
for _i, _c in enumerate(_codes):
    _b += '    const/4 v1, 0x%x\n\n    const-string v2, "%s"\n\n    aput-object v2, v0, v1\n\n' % (_i, _c)
_b += '    invoke-static {v0}, Ljava/util/Arrays;->asList([Ljava/lang/Object;)Ljava/util/List;\n\n    move-result-object v0\n\n    return-object v0'
replace_method(p, 'public static aiTargetCodes()Ljava/util/List;', _b, tag='113-1 aiTargetCodes = id en en-GB fr hu ja zh-HK')
s = rd(p)
assert s.count('.method public static aiTargetCodes()') == 1 and '"en-GB"' in s

# ---------------------------------------------------------------- (10) tabs: Obrolan at index 1
p = smali('com/metrolist/music/ui/screens/Screens')
rep(p, '    sput-object v0, Lcom/metrolist/music/ui/screens/Screens;->MainScreens:Ljava/util/List;\n',
    '    invoke-static {v0}, ' + _N + '->tabs(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object v0\n\n'
    '    sput-object v0, Lcom/metrolist/music/ui/screens/Screens;->MainScreens:Ljava/util/List;\n', tag='113-10 MainScreens + Obrolan')

# NavHost: register "obrolan" right after "you"; wrap the listen_together content
p = smali('com/metrolist/music/MainActivity$$ExternalSyntheticLambda57')
s = rd(p)
_k = s.index('    const-string/jumbo v2, "you"\n')
_CD = 'invoke-static/range {v1 .. v9}, Landroidx/sqlite/SQLite;->composable$default('
_e = s.index(_CD, _k)
_e = s.index('\n', _e) + 1
assert _e - _k < 1200, 'you registration layout changed'
_reg = ('\n    new-instance v2, Lcom/novarion/app/nv/Nv113Page;\n\n'
        '    invoke-direct {v2, v10}, Lcom/novarion/app/nv/Nv113Page;-><init>(Landroidx/navigation/NavHostController;)V\n\n'
        '    new-instance v8, Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n\n'
        '    const/4 v14, 0x1\n\n'
        '    const v3, 0x4e563133\n\n'
        '    invoke-direct {v8, v14, v3, v2}, Landroidx/compose/runtime/internal/ComposableLambdaImpl;-><init>(ZILjava/lang/Object;)V\n\n'
        '    const-string v2, "obrolan"\n\n'
        '    const/4 v3, 0x0\n\n    const/4 v4, 0x0\n\n    const/4 v5, 0x0\n\n    const/4 v6, 0x0\n\n    const/4 v7, 0x0\n\n'
        '    const/16 v9, 0xfe\n\n'
        '    ' + s[s.index(_CD, _k):_e])
s = s[:_e] + _reg + s[_e:]
_lt = s.index('    const-string v2, "listen_together"\n')
_d = s.rfind('    invoke-direct {v2, v10, v3}, Lcom/metrolist/music/ui/screens/NavigationBuilderKt$$ExternalSyntheticLambda2;-><init>(Landroidx/navigation/NavHostController;B)V\n', 0, _lt)
assert _d > 0 and _lt - _d < 1400, 'listen_together registration changed'
_d2 = s.index('\n', _d) + 1
s = s[:_d2] + '\n    invoke-static {v2}, ' + _N + '->ltWrap(Ljava/lang/Object;)Ljava/lang/Object;\n\n    move-result-object v2\n' + s[_d2:]
wr(p, s); LOG.append('OK 113-10 NavHost route "obrolan" + 113-7 listen_together wrapper')

# top-level routes (no back arrow / nav bar shown)
p = smali('com/metrolist/music/MainActivity$$ExternalSyntheticLambda13')
rep(p, r'(    filled-new-array \{v15, v3, v8, v14, v13\}, \[Ljava/lang/String;\n(?:\s*\.line \d+\n|\s*\n)*\s*move-result-object v13\n(?:\s*\.line \d+\n|\s*\n)*\s*invoke-static \{v13\}, Lokhttp3/HttpUrl\$Companion;->listOf\(\[Ljava/lang/Object;\)Ljava/util/List;\n(?:\s*\.line \d+\n|\s*\n)*\s*move-result-object v13\n)',
    r'\1\n    invoke-static {v13}, ' + _N.replace('$', r'\$') + r'->routes(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object v13\n',
    regex=True, tag='113-10 top-level routes + obrolan')

# unread dot icon + nav-icon family for the dotted variants
p = smali('com/metrolist/music/ui/component/IosIconsKt')
prepend(p, 'public static final painterResource(IILandroidx/compose/runtime/Composer;)Landroidx/compose/ui/graphics/painter/Painter;',
        '    invoke-static {p0}, ' + _N + '->icon(I)I\n\n    move-result p0\n', tag='113-10 painterResource unread dot')
prepend(p, 'static nvIsNavIcon(I)Z', '    invoke-static {p0}, ' + _N + '->navIconBase(I)I\n\n    move-result p0\n', tag='113-10 nvIsNavIcon dotted')

# ---------------------------------------------------------------- (3) capture the bottom-nav click
NAVK = smali('com/metrolist/music/ui/component/AppNavigationKt')
prepend(NAVK, 'public static final PillNavBar(Ljava/util/List;ILcom/metrolist/music/ui/component/LensController;Lkotlin/jvm/functions/Function2;ZZLkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V',
        '    invoke-static/range {p3 .. p3}, ' + _N + '->navClick(Lkotlin/jvm/functions/Function2;)V\n', tag='113-3 PillNavBar click')
prepend(NAVK, 'public static final LiquidTabsBar-w1UEO1U(Ljava/util/List;ILkotlin/jvm/functions/Function2;Lcom/metrolist/music/ui/component/backdrop/backdrops/LayerBackdrop;ZLkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;JFLcom/metrolist/music/ui/component/LensMode;Landroidx/compose/runtime/Composer;I)V',
        '    invoke-static/range {p2 .. p2}, ' + _N + '->navClick(Lkotlin/jvm/functions/Function2;)V\n', tag='113-3 LiquidTabsBar click')
prepend(NAVK, 'public static final AppNavigationRail(Ljava/util/List;Ljava/lang/String;Lkotlin/jvm/functions/Function2;Landroidx/compose/ui/Modifier;ZLkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V',
        '    invoke-static/range {p2 .. p2}, ' + _N + '->navClick(Lkotlin/jvm/functions/Function2;)V\n', tag='113-3 AppNavigationRail click')

# ---------------------------------------------------------------- (7) host auto-approves invited friends
p = smali('com/metrolist/music/listentogether/ListenTogetherClient')
rep(p, r'(->ListenTogetherAutoApprovalKey:Landroidx/datastore/preferences/core/Preferences\$Key;\n(?:[^\n]*\n){0,90}?\s*invoke-virtual \{v0\}, Ljava/lang/Boolean;->booleanValue\(\)Z\n(?:\s*\.line \d+\n|\s*\n)*\s*move-result v0\n)(?=(?:\s*\.line \d+\n|\s*\n)*\s*invoke-virtual \{v4\}, Lkotlinx/coroutines/flow/StateFlowImpl;->getValue\(\)Ljava/lang/Object;\n(?:[^\n]*\n){0,90}?\s*invoke-virtual \{v10\}, Lcom/metrolist/music/listentogether/proto/Listentogether\$JoinRequestPayload;->getUsername)',
    r'\1\n    invoke-static {v0, v10}, ' + _N.replace('$', r'\$') + r'->autoOk(ZLjava/lang/Object;)Z\n\n    move-result v0\n',
    regex=True, tag='113-7 auto-approve invited friends')

# ---------------------------------------------------------------- (8)(9) Account rows
p = smali('com/metrolist/music/ui/component/AccountKitKt')
replace_method(p, 'public static final AccountTilesSection(Ljava/util/List;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V',
    '    .locals 0\n\n    invoke-static {p0, p2}, ' + _N + '->accounts(Ljava/util/List;Landroidx/compose/runtime/Composer;)V\n\n    return-void',
    tag='113-8 AccountTilesSection -> slim rows + Akun NovarioN')

# ---------------------------------------------------------------- (6) secret gallery item
p = smali('com/metrolist/music/ui/screens/ListeningStreakCardKt$$ExternalSyntheticLambda12')
rep(p, '    invoke-static {v7, v1}, Lkotlin/collections/CollectionsKt;->chunked(Ljava/lang/Iterable;I)Ljava/util/ArrayList;\n',
    '    invoke-static {v7}, ' + _N + '->galleryAdd(Ljava/util/ArrayList;)V\n\n'
    '    invoke-static {v7, v1}, Lkotlin/collections/CollectionsKt;->chunked(Ljava/lang/Iterable;I)Ljava/util/ArrayList;\n', tag='113-6 gallery + secret item')
p = smali('com/metrolist/music/ui/screens/ListeningStreakCardKt')
s = rd(p)
i, j = method_span(s, 'public static final FlameTile(')
body = s[i:j]
body, n1 = re.subn(r'(    iget v7, v6, Lcom/metrolist/music/utils/StreakTier;->nameRes:I\n(?:\s*\.line \d+\n|\s*\n)*\s*invoke-static \{v7, v11\}, Landroidx/tracing/Trace;->stringResource\(ILandroidx/compose/runtime/Composer;\)Ljava/lang/String;\n(?:\s*\.line \d+\n|\s*\n)*\s*move-result-object v7\n)',
    r'\1\n    invoke-static {v7, v6}, Lcom/novarion/app/nv/Nv113;->tierName(Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/String;\n\n    move-result-object v7\n', body)
body, n2 = re.subn(r'(    invoke-static \{v7, v8, v6, v11\}, Landroidx/tracing/Trace;->pluralStringResource\(II\[Ljava/lang/Object;Landroidx/compose/runtime/Composer;\)Ljava/lang/String;\n(?:\s*\.line \d+\n|\s*\n)*\s*move-result-object v6\n)',
    r'\1\n    invoke-static {v6}, Lcom/novarion/app/nv/Nv113;->tierHow(Ljava/lang/String;)Ljava/lang/String;\n\n    move-result-object v6\n', body)
assert n1 == 1 and n2 == 1, ('FlameTile hooks', n1, n2)
wr(p, s[:i] + body + s[j:]); LOG.append('OK 113-6 FlameTile name/how-to (?)')

# ---------------------------------------------------------------- resources: tab icons + strings (7 languages)
_res = os.path.join(W, 'res')
os.makedirs(os.path.join(_res, 'drawable'), exist_ok=True)
_OUT = ('M4,4h16c1.1,0 2,0.9 2,2v10c0,1.1 -0.9,2 -2,2H8l-4,4V6c0,-1.1 0.9,-2 2,-2z',)
_vec = '''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">
%s
</vector>
'''
_line = ('    <path android:fillColor="#00000000" android:strokeColor="#FFFFFFFF" android:strokeWidth="1.8" android:strokeLineJoin="round" '
         'android:pathData="M5,4.5h14a2,2 0 0,1 2,2v9a2,2 0 0,1 -2,2H9.5L5,21v-3.5a2,2 0 0,1 -2,-2v-9a2,2 0 0,1 2,-2z"/>\n'
         '    <path android:fillColor="#FFFFFFFF" android:pathData="M8,11m-1.2,0a1.2,1.2 0 1,0 2.4,0a1.2,1.2 0 1,0 -2.4,0M12,11m-1.2,0a1.2,1.2 0 1,0 2.4,0a1.2,1.2 0 1,0 -2.4,0M16,11m-1.2,0a1.2,1.2 0 1,0 2.4,0a1.2,1.2 0 1,0 -2.4,0"/>')
_fill = ('    <path android:fillColor="#FFFFFFFF" android:pathData="M5,4.5h14a2,2 0 0,1 2,2v9a2,2 0 0,1 -2,2H9.5L5,21v-3.5a2,2 0 0,1 -2,-2v-9a2,2 0 0,1 2,-2z"/>\n'
         '    <path android:fillColor="#FF000000" android:fillAlpha="0.35" android:pathData="M8,11m-1.2,0a1.2,1.2 0 1,0 2.4,0a1.2,1.2 0 1,0 -2.4,0M12,11m-1.2,0a1.2,1.2 0 1,0 2.4,0a1.2,1.2 0 1,0 -2.4,0M16,11m-1.2,0a1.2,1.2 0 1,0 2.4,0a1.2,1.2 0 1,0 -2.4,0"/>')
_dot = '\n    <path android:fillColor="#FFE53935" android:strokeColor="#FFFFFFFF" android:strokeWidth="1" android:pathData="M19.5,5m-3.6,0a3.6,3.6 0 1,0 7.2,0a3.6,3.6 0 1,0 -7.2,0"/>'
for _n, _body in [('nv113_chat_outlined', _line), ('nv113_chat_filled', _fill), ('nv113_chat_outlined_dot', _line + _dot), ('nv113_chat_filled_dot', _fill + _dot)]:
    wr(os.path.join(_res, 'drawable', _n + '.xml'), _vec % _body)
_str = {
    'values': ('Chats', 'NovarioN — save audio + A-B loop'),
    'values-en-rGB': ('Chats', 'NovarioN — save audio + A-B loop'),
    'values-in': ('Obrolan', 'NovarioN — simpan audio + A-B loop'),
    'values-fr': ('Discussions', 'NovarioN — audio + boucle A-B'),
    'values-hu': ('Csevegések', 'NovarioN — hang + A-B ismétlés'),
    'values-ja': ('チャット', 'NovarioN — 音声保存 + A-B ループ'),
    'values-zh-rHK': ('傾偈', 'NovarioN — 儲存音訊 + A-B 循環'),
}  # 256: label entri share masuk (simpan audio + A-B), bukan Kirim ke teman
for _d, (_a, _b2) in _str.items():
    _dir = os.path.join(_res, _d)
    assert os.path.isdir(_dir), _d
    wr(os.path.join(_dir, 'nv113_strings.xml'),
       '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <string name="nv113_obrolan">%s</string>\n    <string name="nv113_share">%s</string>\n</resources>\n' % (_a, _b2))
LOG.append('OK 113-10 res: 4 tab icons + nv113 strings in 7 languages')

# ---------------------------------------------------------------- manifest: chat / account / share / Google link activities
mf = os.path.join(W, 'AndroidManifest.xml')
s = rd(mf)
_a = '<activity android:clearTaskOnLaunch="true" android:name="com.journeyapps.barcodescanner.CaptureActivity"'
assert s.count(_a) == 1
_cfg = 'android:configChanges="keyboard|keyboardHidden|orientation|screenLayout|screenSize|smallestScreenSize" '
_acts = (
    '<activity ' + _cfg + 'android:exported="false" android:name="com.novarion.app.nv.Nv113ChatAct" '
    'android:theme="@android:style/Theme.Material.NoActionBar" android:windowSoftInputMode="adjustResize"/>\n        '
    '<activity ' + _cfg + 'android:exported="false" android:name="com.novarion.app.nv.Nv113Acct" '
    'android:theme="@android:style/Theme.Material.NoActionBar"/>\n        '
    '<activity ' + _cfg + 'android:exported="true" android:excludeFromRecents="true" android:label="@string/nv113_share" '
    'android:name="com.novarion.app.nv.Nv113Share" android:theme="@android:style/Theme.Translucent.NoTitleBar">\n'
    '            <intent-filter>\n'
    '                <action android:name="android.intent.action.SEND"/>\n'
    '                <category android:name="android.intent.category.DEFAULT"/>\n'
    '                <data android:mimeType="text/plain"/>\n'
    '            </intent-filter>\n'
    '        </activity>\n        '
    '<activity ' + _cfg + 'android:exported="true" android:excludeFromRecents="true" android:launchMode="singleTask" '
    'android:name="com.novarion.app.nv.Nv113Glink" android:theme="@android:style/Theme.Translucent.NoTitleBar">\n'
    '            <intent-filter>\n'
    '                <action android:name="android.intent.action.VIEW"/>\n'
    '                <category android:name="android.intent.category.DEFAULT"/>\n'
    '                <category android:name="android.intent.category.BROWSABLE"/>\n'
    '                <data android:scheme="novarion" android:host="glink"/>\n'
    '            </intent-filter>\n'
    '        </activity>\n        ')
s = s.replace(_a, _acts + _a, 1)
wr(mf, s); LOG.append('OK 113 manifest: Nv113ChatAct, Nv113Acct, Nv113Share (SEND text), Nv113Glink (novarion://glink)')

# ---------------------------------------------------------------- chain: 1.14
exec(open(os.path.join(B, "patch114.py")).read())
