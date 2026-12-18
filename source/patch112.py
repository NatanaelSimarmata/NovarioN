# NovarioN 1.12 (vc15) smali hooks — exec'd from the end of patch111.py (same globals: smali, rd, wr, rep, prepend, replace_method, method_span, LOG, W, B)
#  (1)+(4) Pengaturan: group "Riwayat / Statistik dan recap" removed (both moved to Pustaka)
#  (3) lyrics translation targets = all app languages; zh-HK -> Google zh-TW
#  (6) online search opened from an empty Akses cepat tile starts with the matching filter
#  (1)/(12) BottomSheetState registry (decor hotspots ignore taps while the player sheet is open)
#  (11)/(12) ListeningStreakManager instance for the Akun streak card
#  (12) Home greeting header: profile avatar (AndroidView inside the header Box) + Akun activity in the manifest
import os, re

_N112 = 'Lcom/novarion/app/nv/Nv112;'

# ---------------------------------------------------------------- (1)+(4) You screen: first settings group (history + stats) hidden
p = smali('com/metrolist/music/ui/screens/YouScreenKt')
s = rd(p)
_G = 'invoke-static/range {v2 .. v7}, Lcom/metrolist/music/ui/component/Material3SettingsGroupKt;->Material3SettingsGroup('
assert s.count(_G) == 3, s.count(_G)
_k = s.index(_G)
_pre = s[max(0, _k - 400):_k]
assert 'move-object v3, v0' in _pre, 'You group 1 layout changed'
s = s[:_k] + 'invoke-static/range {v2 .. v7}, Lcom/novarion/app/nv/Nv102;->noGroup(' + s[_k + len(_G):]
wr(p, s); LOG.append('OK 112-1/4 Pengaturan: Riwayat + Statistik dan recap group hidden')

# ---------------------------------------------------------------- (3) translation target languages
p = smali('com/metrolist/music/utils/NovarionLocale')
replace_method(p, 'public static aiTargetCodes()Ljava/util/List;',
    '    .locals 3\n\n'
    '    const/4 v0, 0x6\n\n    new-array v0, v0, [Ljava/lang/String;\n\n'
    '    const/4 v1, 0x0\n\n    const-string v2, "id"\n\n    aput-object v2, v0, v1\n\n'
    '    const/4 v1, 0x1\n\n    const-string v2, "en"\n\n    aput-object v2, v0, v1\n\n'
    '    const/4 v1, 0x2\n\n    const-string v2, "fr"\n\n    aput-object v2, v0, v1\n\n'
    '    const/4 v1, 0x3\n\n    const-string v2, "hu"\n\n    aput-object v2, v0, v1\n\n'
    '    const/4 v1, 0x4\n\n    const-string v2, "ja"\n\n    aput-object v2, v0, v1\n\n'
    '    const/4 v1, 0x5\n\n    const-string v2, "zh-HK"\n\n    aput-object v2, v0, v1\n\n'
    '    invoke-static {v0}, Ljava/util/Arrays;->asList([Ljava/lang/Object;)Ljava/util/List;\n\n'
    '    move-result-object v0\n\n    return-object v0',
    tag='112-3 aiTargetCodes = id en fr hu ja zh-HK')
s = rd(p)
assert s.count('.method public static aiTargetCodes()') == 1
_i, _j = method_span(s, 'public static aiTargetCodes()Ljava/util/List;')
assert '"zh-HK"' in s[_i:_j] and s[_j:_j + 11] == '.end method'

p = smali('com/metrolist/music/api/GoogleTranslateService')
prepend(p, 'public final fetchLine(Ljava/lang/String;Ljava/lang/String;ZLkotlin/coroutines/jvm/internal/ContinuationImpl;)Ljava/lang/Object;',
    '    invoke-static {p2}, ' + _N112 + '->gtl(Ljava/lang/String;)Ljava/lang/String;\n\n    move-result-object p2\n',
    tag='112-3 fetchLine target zh-HK -> zh-TW')

# ---------------------------------------------------------------- (6) preset search filter
p = smali('com/metrolist/music/viewmodels/OnlineSearchViewModel')
rep(p, r'(    const/4 p1, 0x0\n(?:\s*\.line \d+\n)*\s*)invoke-static \{p1\}, Lkotlinx/coroutines/flow/StateFlowKt;->MutableStateFlow\(Ljava/lang/Object;\)Lkotlinx/coroutines/flow/StateFlowImpl;\n(\s*(?:\.line \d+\s*)*)move-result-object p2\n',
    r'\1invoke-static {}, ' + _N112.replace('$', r'\$') + r'->searchFilter()Ljava/lang/Object;\n\n    move-result-object v0\n\n    invoke-static {v0}, Lkotlinx/coroutines/flow/StateFlowKt;->MutableStateFlow(Ljava/lang/Object;)Lkotlinx/coroutines/flow/StateFlowImpl;\n\2move-result-object p2\n',
    regex=True, count=1, tag='112-6 search filter preset')

# ---------------------------------------------------------------- constructor-end hooks
def _ctor_end(rel, sigstart, call, tag):
    f = smali(rel); s = rd(f)
    i, j = method_span(s, sigstart)
    body = s[i:j]
    assert body.count('    return-void\n') == 1, tag
    body = body.replace('    return-void\n', call + '\n    return-void\n')
    wr(f, s[:i] + body + s[j:]); LOG.append('OK ' + tag)

_ctor_end('com/metrolist/music/ui/component/BottomSheetState', 'public constructor <init>(',
          '    invoke-static {p0}, ' + _N112 + '->sheet(Ljava/lang/Object;)V\n', '112 BottomSheetState registry')
_ctor_end('com/metrolist/music/utils/ListeningStreakManager', 'public constructor <init>(',
          '    invoke-static {p0}, ' + _N112 + '->streakMgr(Ljava/lang/Object;)V\n', '112 ListeningStreakManager ref')

# ---------------------------------------------------------------- (12) Home greeting header avatar
p = smali('com/metrolist/music/ui/component/LargeTitleKt')
s = rd(p)
i, j = method_span(s, 'public static final LargeTitleHeaderGreeting(')
body = s[i:j]
_t = body.index('Landroidx/compose/material3/TextKt;->Text-Nvy7gAk(')
_m = body.index('    move-object/from16 v0, v20\n', _t)
assert _m - _t < 600, 'greeting layout changed'
_e = body.index('invoke-virtual {v0, v1}, Landroidx/compose/runtime/GapComposer;->end(Z)V', _m)
assert _e - _m < 200, 'greeting end changed'
_m2 = _m + len('    move-object/from16 v0, v20\n')
body = body[:_m2] + '\n    invoke-static {v0}, ' + _N112 + '->homeAvatar(Landroidx/compose/runtime/Composer;)V\n' + body[_m2:]
wr(p, s[:i] + body + s[j:]); LOG.append('OK 112-12 Home greeting avatar')

# ---------------------------------------------------------------- (12) Akun activity (not exported, no permission)
mf = os.path.join(W, 'AndroidManifest.xml')
s = rd(mf)
_a = '<activity android:clearTaskOnLaunch="true" android:name="com.journeyapps.barcodescanner.CaptureActivity"'
assert s.count(_a) == 1
s = s.replace(_a, '<activity android:configChanges="keyboard|keyboardHidden|orientation|screenLayout|screenSize|smallestScreenSize" '
              'android:exported="false" android:name="com.novarion.app.nv.Nv112Akun" '
              'android:theme="@android:style/Theme.Material.NoActionBar" android:windowSoftInputMode="adjustResize"/>\n        ' + _a, 1)
wr(mf, s); LOG.append('OK 112-12 manifest: Nv112Akun activity')

# ---------------------------------------------------------------- chain: 1.13
exec(open(os.path.join(B, "patch113.py")).read())
