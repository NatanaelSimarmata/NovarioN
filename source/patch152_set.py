# NovarioN 1.23 vc23 — worker "set" (exec'd at the end of patch137.py; patch105 globals: smali, rd, wr, LOG)
#  C2  settings sub-page spacing: inter-group spacers draw nothing, top/bottom spacers open/close the Nv152Set window
#  C16 Volume: "Maksimum" -> "200%", "∆! Max (Beta)" 500 % row, knob "[¿]", Max ends on any other set()
# Anchors are located relative to unique neighbouring calls inside ONE method (never by line number); every expected
# count is asserted, a missing/changed anchor raises.

_N = 'Lcom/novarion/app/nv/Nv152Set;->'
_SPACER = 'Landroidx/compose/foundation/layout/OffsetKt;->Spacer(Landroidx/compose/runtime/Composer;Landroidx/compose/ui/Modifier;)V'
_OUTL = 'Lio/ktor/http/Cookie$$ExternalSyntheticOutline0;->m(FILandroidx/compose/runtime/GapComposer;Landroidx/compose/runtime/GapComposer;Landroidx/compose/ui/Modifier$Companion;)Ljava/lang/String;'
_SM = _N + 'sm(FILandroidx/compose/runtime/GapComposer;Landroidx/compose/runtime/GapComposer;Landroidx/compose/ui/Modifier$Companion;)Ljava/lang/String;'
_GAP = _N + 'gap(Landroidx/compose/runtime/Composer;Landroidx/compose/ui/Modifier;)V'
_TOP = _N + 'top(Landroidx/compose/runtime/Composer;Landroidx/compose/ui/Modifier;)V'
_BTOP_O = 'Lcom/metrolist/music/ui/utils/ScrollUnderBarsKt;->BarsTopSpacer(ILandroidx/compose/runtime/Composer;)V'
_BBOT_O = 'Lcom/metrolist/music/ui/utils/ScrollUnderBarsKt;->BarsBottomSpacer(ILandroidx/compose/runtime/Composer;)V'
_BTOP = _N + 'barsTop(ILandroidx/compose/runtime/Composer;)V'
_BBOT = _N + 'bottom(ILandroidx/compose/runtime/Composer;)V'
_G102 = 'Lcom/novarion/app/nv/Nv102;->group('


def _s152_method(s, i):
    a = s.rfind('\n.method ', 0, i)
    b = s.find('\n.end method', i)
    assert a >= 0 and b > i, 'set152: no method around index %d' % i
    return a, b


def _s152_range(s, start_pat, end_pat, start_last=False, end_last=False, tag=''):
    """[i, j) between start_pat and end_pat, both inside the same method."""
    i = s.rfind(start_pat) if start_last else s.find(start_pat)
    assert i >= 0, '%s: start anchor %s' % (tag, start_pat)
    j = s.rfind(end_pat) if end_last else s.find(end_pat, i)
    assert j > i, '%s: end anchor %s' % (tag, end_pat)
    a, b = _s152_method(s, i)
    assert a < j < b, '%s: anchors in different methods' % tag
    return i, j


def _s152_sub(s, i, j, old, new, expect, tag):
    seg = s[i:j]
    n = seg.count(old)
    assert n == expect, '%s: %d != %d occurrences of %s' % (tag, n, expect, old[:90])
    s = s[:i] + seg.replace(old, new) + s[j:]
    LOG.append('OK set152 %s (%d)' % (tag, n))
    return s


def _s152_last_before(s, old, new, before_pat, tag):
    k = s.find(before_pat)
    assert k >= 0, '%s: anchor %s' % (tag, before_pat)
    i = s.rfind(old, 0, k)
    assert i >= 0, '%s: %s not before anchor' % (tag, old[:80])
    a, b = _s152_method(s, k)
    assert a < i, '%s: not in the same method' % tag
    LOG.append('OK set152 %s' % tag)
    return s[:i] + new + s[i + len(old):]


def _s152_first_after_last(s, old, new, after_pat, tag):
    k = s.rfind(after_pat)
    assert k >= 0, '%s: anchor %s' % (tag, after_pat)
    i = s.find(old, k)
    assert i >= 0, '%s: %s not after anchor' % (tag, old[:80])
    a, b = _s152_method(s, k)
    assert i < b, '%s: not in the same method' % tag
    LOG.append('OK set152 %s' % tag)
    return s[:i] + new + s[i + len(old):]


# ------------------------------------------------------------------ C2 PlayerSettings (Suara/Antrean/Timer/Perangkat/Sampul)
_p = smali('com/metrolist/music/ui/screens/settings/PlayerSettingsKt')
_s = rd(_p)
assert _N not in _s, 'set152 PlayerSettings already patched'
_s = _s152_last_before(_s, _SPACER, _TOP, _G102, 'C2 PlayerSettings top Spacer -> Nv152Set.top (window opens)')
_i, _j = _s152_range(_s, _G102, _G102, end_last=True, tag='C2 PlayerSettings groups')
_s = _s152_sub(_s, _i, _j, _OUTL, _SM, 2, 'C2 PlayerSettings inter-group outline spacers -> sm')
_s = _s152_first_after_last(_s, _BBOT_O, _BBOT, _G102, 'C2 PlayerSettings BarsBottomSpacer -> Nv152Set.bottom (window closes)')
wr(_p, _s)

# ------------------------------------------------------------------ C2 AppearanceSettings (Tampilan, Lirik)
_p = smali('com/metrolist/music/ui/screens/settings/AppearanceSettingsKt')
_s = rd(_p)
assert _N not in _s, 'set152 Appearance already patched'
_s = _s152_last_before(_s, _BTOP_O, _BTOP, 'Lcom/novarion/app/nv/Nv133;->umum(', 'C2 Appearance BarsTopSpacer -> Nv152Set.barsTop (window opens)')
_g1 = _s.find(_G102)
_g2 = _s.find(_G102, _g1 + 10)
assert _g1 >= 0 and _g2 > _g1, 'set152 Appearance groups'
_s = _s152_sub(_s, _g1, _g2, _SPACER, _GAP, 2, 'C2 Appearance Spacers after Theme / around removed group -> gap')
_i, _j = _s152_range(_s, _G102, _BBOT_O, end_last=True, tag='C2 Appearance groups')
_s = _s152_sub(_s, _i, _j, _OUTL, _SM, 3, 'C2 Appearance inter-group outline spacers -> sm')
_s = _s152_first_after_last(_s, _BBOT_O, _BBOT, _G102, 'C2 Appearance BarsBottomSpacer -> Nv152Set.bottom (window closes)')
wr(_p, _s)

# ------------------------------------------------------------------ C2 ContentSettings (embedded Umum in Tampilan, Bahasa & Konten, Penyedia lirik)
_p = smali('com/metrolist/music/ui/screens/settings/ContentSettingsKt')
_s = rd(_p)
assert _N not in _s, 'set152 Content already patched'
_i, _j = _s152_range(_s, 'Lcom/novarion/app/nv/Nv133;->cgGeneral(', 'Lcom/novarion/app/nv/Nv133;->bottomSpacer(', tag='C2 Content groups')
_s = _s152_sub(_s, _i, _j, _OUTL, _SM, 6, 'C2 Content inter-group outline spacers -> sm')
_i, _j = _s152_range(_s, 'Lcom/novarion/app/nv/Nv133;->cgGeneral(', 'Lcom/novarion/app/nv/Nv133;->bottomSpacer(', tag='C2 Content groups')
_s = _s152_sub(_s, _i, _j, _SPACER, _GAP, 2, 'C2 Content Spacers -> gap')
wr(_p, _s)

# ------------------------------------------------------------------ C2 AiSettings (Terjemahan AI): spacers of the 2 removed groups
_p = smali('com/metrolist/music/ui/screens/settings/AiSettingsKt')
_s = rd(_p)
assert _N not in _s, 'set152 Ai already patched'
_i, _j = _s152_range(_s, 'Lcom/novarion/app/nv/Nv102;->noGroup(', 'Lcom/novarion/app/nv/Nv110;->aiGroup(', tag='C2 Ai groups')
_s = _s152_sub(_s, _i, _j, _OUTL, _SM, 2, 'C2 Ai outline spacers of removed groups -> sm')
wr(_p, _s)

# ------------------------------------------------------------------ C16 NvSound (smali-only, Volume page)
_p = smali('com/novarion/app/nv/NvSound')
_s = rd(_p)
assert _N not in _s, 'set152 NvSound already patched'

def _s152_meth(s, sig, tag):
    i = s.find('\n.method ' + sig)
    assert i >= 0, '%s: method %s' % (tag, sig)
    j = s.find('\n.end method', i)
    return i, j

# set(II): Max ends first; gain hook after gain was computed
_i, _j = _s152_meth(_s, 'static set(II)V', 'C16 set')
_s = _s152_sub(_s, _i, _j, '    .locals 2\n', '    .locals 2\n\n    invoke-static {}, ' + _N + 'onSet()V\n', 1, 'C16 NvSound.set start -> Nv152Set.onSet (Max ends)')
_i, _j = _s152_meth(_s, 'static set(II)V', 'C16 set')
_s = _s152_sub(_s, _i, _j, '    sput p0, Lcom/novarion/app/nv/NvSound;->gain:F\n',
               '    sput p0, Lcom/novarion/app/nv/NvSound;->gain:F\n\n    invoke-static {}, ' + _N + 'applyGain()V\n', 1, 'C16 NvSound.set gain -> Nv152Set.applyGain')
# load(): gain hook
_i, _j = _s152_meth(_s, 'static load()V', 'C16 load')
_s = _s152_sub(_s, _i, _j, '    sput v0, Lcom/novarion/app/nv/NvSound;->gain:F\n',
               '    sput v0, Lcom/novarion/app/nv/NvSound;->gain:F\n\n    invoke-static {}, ' + _N + 'applyGain()V\n', 1, 'C16 NvSound.load gain -> Nv152Set.applyGain')
# volPage: 8th preset label + 3rd row with Max (v0 = Activity, v5 = preset grid, v4 = refresh Runnable)
_i, _j = _s152_meth(_s, 'static volPage(Landroid/app/Activity;)Landroid/view/View;', 'C16 volPage')
_s = _s152_sub(_s, _i, _j,
               '    const-string v10, "snd_max"\n\n    invoke-static {v10}, Lcom/novarion/app/nv/NvText;->t(Ljava/lang/String;)Ljava/lang/String;\n',
               '    invoke-static {}, ' + _N + 'label200()Ljava/lang/String;\n', 1, 'C16 volPage preset Maksimum -> 200%')
_i, _j = _s152_meth(_s, 'static volPage(Landroid/app/Activity;)Landroid/view/View;', 'C16 volPage')
_old = '    move-object/from16 v24, v12\n\n    const/16 v3, 0xe\n'
_s = _s152_sub(_s, _i, _j, _old,
               '    move-object/from16 v24, v12\n\n    invoke-static {v0, v5, v4}, ' + _N + 'addMax(Landroid/app/Activity;Landroid/widget/LinearLayout;Ljava/lang/Runnable;)V\n\n    const/16 v3, 0xe\n',
               1, 'C16 volPage 3rd row: Nv152Set.addMax')
# refresh lambda: knob label + chips
_sig = 'static synthetic lambda$volPage$6(Lcom/novarion/app/nv/NvSound$Knob;Lcom/novarion/app/nv/NvSound$Slider;Landroid/widget/TextView;[Landroid/widget/TextView;[[I)V'
_i, _j = _s152_meth(_s, _sig, 'C16 refresh')
_s = _s152_sub(_s, _i, _j, '    invoke-virtual {p2, p0}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V\n',
               '    invoke-virtual {p2, p0}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V\n\n    invoke-static {p2}, ' + _N + 'knob(Landroid/widget/TextView;)V\n',
               1, 'C16 refresh knob label -> Nv152Set.knob ([¿])')
_i, _j = _s152_meth(_s, _sig, 'C16 refresh')
_s = _s152_sub(_s, _i, _j, '    :cond_3\n    return-void',
               '    :cond_3\n    invoke-static {p3}, ' + _N + 'chips([Landroid/widget/TextView;)V\n\n    return-void',
               1, 'C16 refresh chips -> Nv152Set.chips')
wr(_p, _s)
