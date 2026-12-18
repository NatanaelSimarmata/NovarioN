# NovarioN 1.12 vc49 worker "ly" — task 7: lyrics providers, ONE fixed best-first order, priority/on-off menu deleted.
# 251 (1.33): 20 providers + NovarioN AI last = 21 (NOTES-251-lirik20.md); glue is generic in k.
# 257: the player "Sumber lirik" sheet list + manual pick -> Nv149Ly.sheetProviders() (21, AI last); before,
# both went through orderedProviders()->providers() (20) so the AI row never showed (NOTES-257-lirik-ai.md).
# exec'd from patch137.py (globals of patch105.py: W, smali, rd, wr, rep, replace_method, method_span, LOG).
#  (G) glue class Nv149LyGlue (smali, implements LyricsProvider -> Nv149LyNet) written into work/smali_classes4
#  (A) LyricsProviderRegistry.<clinit>: providerMap = Nv149Ly.registry(map)   (12 original + 9 ours, fixed order)
#  (B) LyricsProviderRegistry.getDefaultProviderOrder() -> Nv149Ly.order()
#  (C) LyricsHelper.resolveLyricsProviders(MutablePreferences) -> Nv149Ly.providers()  (DataStore order ignored)
#  (D) isEnabled(Context) of the 12 original providers -> true (per-provider DataStore switches ignored)
#  (E) ContentSettings "Lirik" group: provider on/off row + priority row removed (Romanisasi row stays)
#  (F) settings search: Nv149Ly.search after Nv133.search (entries of the deleted rows dropped)
import os as _os149ly

_L149 = 'Lcom/metrolist/music/lyrics/LyricsProvider;'
_NV149 = 'Lcom/novarion/app/nv/'

# ---------------------------------------------------------------- (G) glue class
_d149ly = _os149ly.path.join(W, 'smali_classes4', 'com', 'novarion', 'app', 'nv')
assert _os149ly.path.isdir(_d149ly), _d149ly
for _x in ('Lcom/metrolist/music/lyrics/LyricsProvider', 'Lkotlin/ResultKt'):
    smali(_x[1:])   # exists exactly once
assert 'createFailure(Ljava/lang/Throwable;)Lkotlin/Result$Failure;' in rd(smali('kotlin/ResultKt')), '149-ly ResultKt.createFailure'
_glue = '''.class public final Lcom/novarion/app/nv/Nv149LyGlue;
.super Ljava/lang/Object;
.source "Nv149LyGlue.smali"

# interfaces
.implements Lcom/metrolist/music/lyrics/LyricsProvider;


# NovarioN 1.12 vc49 (worker ly, task 7): our lyrics providers in the app's engine. Written by patch149_ly.py.
# getLyrics-bMdYcbs can't be declared from Java (the '-' name), so this thin smali class forwards to Nv149LyNet.

# instance fields
.field public final k:I


# direct methods
.method public constructor <init>(I)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput p1, p0, Lcom/novarion/app/nv/Nv149LyGlue;->k:I

    return-void
.end method

.method public static make(I)Ljava/lang/Object;
    .locals 1

    new-instance v0, Lcom/novarion/app/nv/Nv149LyGlue;

    invoke-direct {v0, p0}, Lcom/novarion/app/nv/Nv149LyGlue;-><init>(I)V

    return-object v0
.end method


# virtual methods
.method public final getLyrics-bMdYcbs(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;ILjava/lang/String;Lkotlin/coroutines/jvm/internal/ContinuationImpl;)Ljava/lang/Object;
    .locals 7

    iget v0, p0, Lcom/novarion/app/nv/Nv149LyGlue;->k:I

    move-object v1, p1

    move-object v2, p2

    move-object v3, p3

    move-object v4, p4

    move v5, p5

    move-object v6, p6

    invoke-static/range {v0 .. v6}, Lcom/novarion/app/nv/Nv149LyNet;->lyrics(ILandroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;ILjava/lang/String;)Ljava/lang/String;

    move-result-object v0

    if-eqz v0, :cond_fail

    return-object v0

    :cond_fail
    new-instance v0, Ljava/lang/Exception;

    const-string v1, "Lyrics not found"

    invoke-direct {v0, v1}, Ljava/lang/Exception;-><init>(Ljava/lang/String;)V

    invoke-static {v0}, Lkotlin/ResultKt;->createFailure(Ljava/lang/Throwable;)Lkotlin/Result$Failure;

    move-result-object v0

    return-object v0
.end method

.method public final getName()Ljava/lang/String;
    .locals 1

    iget v0, p0, Lcom/novarion/app/nv/Nv149LyGlue;->k:I

    invoke-static {v0}, Lcom/novarion/app/nv/Nv149LyNet;->name(I)Ljava/lang/String;

    move-result-object v0

    return-object v0
.end method

.method public final isEnabled(Landroid/content/Context;)Z
    .locals 1

    const/4 v0, 0x1

    return v0
.end method
'''
_gp = _os149ly.path.join(_d149ly, 'Nv149LyGlue.smali')
wr(_gp, _glue)
LOG.append('OK 149-ly glue Nv149LyGlue written (smali_classes4)')

# ---------------------------------------------------------------- (A) registry map in our order (+9 providers, AI last)
_p = smali('com/metrolist/music/lyrics/LyricsProviderRegistry')
_a = '    sput-object v0, Lcom/metrolist/music/lyrics/LyricsProviderRegistry;->providerMap:Ljava/util/Map;\n'
rep(_p, _a, '    invoke-static {v0}, ' + _NV149 + 'Nv149Ly;->registry(Ljava/util/Map;)Ljava/util/Map;\n\n    move-result-object v0\n\n' + _a,
    tag='149-ly registry: providerMap = Nv149Ly.registry(map)')

# ---------------------------------------------------------------- (B) default order
replace_method(_p, 'public static getDefaultProviderOrder()Ljava/util/List;',
               '    .locals 1\n\n    invoke-static {}, ' + _NV149 + 'Nv149Ly;->order()Ljava/util/List;\n\n    move-result-object v0\n\n    return-object v0\n',
               tag='149-ly getDefaultProviderOrder -> Nv149Ly.order')

# ---------------------------------------------------------------- (C) player engine provider list: fixed, DataStore ignored
_p = smali('com/metrolist/music/lyrics/LyricsHelper')
replace_method(_p, 'public static resolveLyricsProviders(Landroidx/datastore/preferences/core/MutablePreferences;)Ljava/util/ArrayList;',
               '    .locals 1\n\n    invoke-static {}, ' + _NV149 + 'Nv149Ly;->providers()Ljava/util/ArrayList;\n\n    move-result-object v0\n\n    return-object v0\n',
               tag='149-ly resolveLyricsProviders -> Nv149Ly.providers')

# ---------------------------------------------------------------- (D) per-provider switches gone: always enabled
for _c in ('BetterLyricsProvider', 'BiniLyricsProvider', 'KuGouLyricsProvider', 'LrcLibLyricsProvider', 'LrcRedLyricsProvider',
           'LyricsPlusProvider', 'PaxsenixLyricsProvider', 'SimpMusicLyricsProvider', 'UnisonLyricsProvider',
           'YouTubeLyricsProvider', 'YouTubeSubtitleLyricsProvider', 'ZemerLyricsProvider'):
    _p = smali('com/metrolist/music/lyrics/' + _c)
    _s = rd(_p)
    assert _s.count('.method public final isEnabled(Landroid/content/Context;)Z') == 1, '149-ly isEnabled ' + _c
    assert ('.implements ' + _L149) in _s, '149-ly implements ' + _c
    replace_method(_p, 'public final isEnabled(Landroid/content/Context;)Z', '    .locals 1\n\n    const/4 v0, 0x1\n\n    return v0\n',
                   tag='149-ly isEnabled true ' + _c)

# ---------------------------------------------------------------- (E) settings: provider switches + priority rows deleted
_p = smali('com/metrolist/music/ui/screens/settings/ContentSettingsKt')
_s = rd(_p)
for _lam in ('lambda$-1089637887', 'lambda$1445969538', 'lambda$-313390333'):
    assert _s.count('ComposableSingletons$ContentSettingsKt;->' + _lam + ':') == 1, '149-ly settings row ' + _lam
rep(_p, '    filled-new-array {v15, v1, v4}, [Lcom/metrolist/music/ui/component/Material3SettingsItem;\n',
    '    filled-new-array {v4}, [Lcom/metrolist/music/ui/component/Material3SettingsItem;  # 1.12 vc49 ly: provider on/off + priority rows deleted\n',
    tag='149-ly Lirik group: only Romanisasi row')

# ---------------------------------------------------------------- (F) settings search
_p = smali('com/metrolist/music/ui/screens/settings/SettingsSearchIndexKt')
_a = '    invoke-static {v0}, Lcom/novarion/app/nv/Nv133;->search(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object v0\n'
rep(_p, _a, _a + '\n    invoke-static {v0}, ' + _NV149 + 'Nv149Ly;->search(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object v0\n',
    tag='149-ly settings search: provider menu entries dropped')

# ---------------------------------------------------------------- (H) 257: sheet rows = 21 (AI last)
# LyricsSourceViewModel.open builds the "Sumber lirik" rows from orderedProviders() names; that resolves to
# providers() (20, AI excluded for the parallel race), so NovarioN AI never appeared. sheetProviders() is a
# plain static list (never COROUTINE_SUSPENDED), so the existing move-result + suspended check falls through.
_p = smali('com/metrolist/music/viewmodels/LyricsSourceViewModel$open$1')
rep(_p, '    invoke-virtual {v2, p0}, Lcom/metrolist/music/lyrics/LyricsHelper;->orderedProviders(Lkotlin/coroutines/jvm/internal/ContinuationImpl;)Ljava/lang/Object;\n',
    '    invoke-static {}, ' + _NV149 + 'Nv149Ly;->sheetProviders()Ljava/util/ArrayList;\n',
    tag='257-ly sheet rows: sheetProviders (21, NovarioN AI last)')

# ---------------------------------------------------------------- (I) 257: manual pick resolves AI too
# LyricsHelper.fetchSource(metadata, name) finds the tapped provider in orderedProviders() (20): a manual
# "NovarioN AI" tap could never resolve. Same static-list swap. fetchAllSources (sheet-open probe) and
# automatic/fetch (race) keep orderedProviders() = 20, so AI is only asked on an explicit tap.
_p = smali('com/metrolist/music/lyrics/LyricsHelper')
rep(_p, '    invoke-virtual {p0, v0}, Lcom/metrolist/music/lyrics/LyricsHelper;->orderedProviders(Lkotlin/coroutines/jvm/internal/ContinuationImpl;)Ljava/lang/Object;\n',
    '    invoke-static {}, ' + _NV149 + 'Nv149Ly;->sheetProviders()Ljava/util/ArrayList;\n',
    tag='257-ly fetchSource: sheetProviders (manual NovarioN AI pick resolves)')

# ---------------------------------------------------------------- (J) 258: manual AI pick gets generation time
# LyricsHelper.fetchSource wraps the tapped provider in withTimeoutOrNull(9000) (fetchSource$2):
# right for an HTTP lookup (own budget 6.5 s), impossible for NovarioN AI generation (own budget
# 70 s) — a manual "NovarioN AI" tap therefore ALWAYS timed out into Answer.Failed ("Tidak
# ditemukan / tidak ada internet") even with perfect internet (Nova 1.34). The wait is now
# Nv149Ly.fetchTimeoutMs(providerName): AI = AI_STEP_MS (75 s), every other provider = the old
# 9000 exactly. Registers at the const: v2/v3 are dead (label already stored, request/this$0
# already copied into the fetchSource$2$1 lambda), p0 = this (holds $provider), p1 = the lambda.
_p = smali('com/metrolist/music/lyrics/LyricsHelper$fetchSource$2')
rep(_p, '    const-wide/16 v0, 0x2328\n',
    '    iget-object v2, p0, Lcom/metrolist/music/lyrics/LyricsHelper$fetchSource$2;->$provider:Lcom/metrolist/music/lyrics/LyricsProvider;\n\n'
    '    invoke-interface {v2}, Lcom/metrolist/music/lyrics/LyricsProvider;->getName()Ljava/lang/String;\n\n'
    '    move-result-object v2\n\n'
    '    invoke-static {v2}, ' + _NV149 + 'Nv149Ly;->fetchTimeoutMs(Ljava/lang/String;)J\n\n'
    '    move-result-wide v0\n',
    tag='258-ly fetchSource wait: AI 75 s, others 9 s (Nv149Ly.fetchTimeoutMs)')

# ---------------------------------------------------------------- (K) 258: isOnline must not false-negative
# LyricsHelper.isOnline() read only the ACTIVE network (NetworkConnectivityObserver), which is
# transiently null during a network switch / VPN rebind -> fetchSource returned Answer.Failed
# without asking the provider at all, while the internet worked. Nv149Ly.onlineNow() scans all
# networks (Nv144AiNet.online) and only reports offline when no internet-capable network exists.
_p = smali('com/metrolist/music/lyrics/LyricsHelper')
replace_method(_p, 'public final isOnline()Z',
               '    .locals 1\n\n    invoke-static {}, ' + _NV149 + 'Nv149Ly;->onlineNow()Z\n\n    move-result v0\n\n    return v0\n',
               tag='258-ly isOnline -> Nv149Ly.onlineNow (scan all networks)')
