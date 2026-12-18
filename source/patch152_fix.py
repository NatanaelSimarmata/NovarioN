# NovarioN 1.23 vc23 — worker "fix" (exec'd from patch137.py; helpers rd/wr/smali/LOG/W from patch105.py)
# C11e: leftover Metrolist "KMP" upgrade dialog ("NovarioN KMP %s is available" / "Try KMP" / "Not now").
#
# Findings (see NOTES-152-fix.md): in this APK the dialog is ALREADY unreachable — R8 removed the check upstream:
#   * com/metrolist/music/AvailableUpdate is an empty ABSTRACT class with no subclass -> no instance can ever exist,
#     so the MutableState that drives the dialog (MainActivity$$ExternalSyntheticLambda18 f$38) is always null;
#   * at the only call site (Lambda18, group 0x2ad91e45) the "update != null" body is an empty replace-group;
#   * the dialog composable (MainActivity$$ExternalSyntheticLambda1 ctor (Function0, MainActivity, AvailableUpdate)) is never
#     constructed; its "Not now" TextButton (MainActivity$$ExternalSyntheticLambda34 classId 0) is never constructed either;
#   * kmp_upgrade_title / _warning / _action are referenced by NO code at all (only res/values/public.xml).
# This patch (1) VERIFIES all of that loudly (fails the chain if a future base brings the dialog back), and (2) blanks the four
#   leftover strings in all 6 languages so no "KMP" text exists in the APK any more. Resource ids stay (public.xml / dead refs).
import os as _os152f, re as _re152f, glob as _g152f

def _f152_fail(msg):
    raise Exception('patch152_fix: ' + msg)

# ---- (1) verify the dialog can never appear
_au = rd(smali('com/metrolist/music/AvailableUpdate'))
if '.class abstract Lcom/metrolist/music/AvailableUpdate;' not in _au or '.field' in _au or '.method' in _au:
    _f152_fail('AvailableUpdate is no longer an empty abstract class — KMP/update dialog may be reachable again')
_sub = []
for _d in _g152f.glob(_os152f.path.join(W, 'smali*')):
    for _root, _ds, _fs in _os152f.walk(_d):
        for _fn in _fs:
            if not _fn.endswith('.smali'):
                continue
            _p = _os152f.path.join(_root, _fn)
            try:
                _s = open(_p, encoding='utf-8', errors='replace').read()
            except Exception:
                continue
            for _id in ('0x7f110464', '0x7f110466', '0x7f110467'):   # kmp_upgrade_action / _title / _warning: must stay unused
                if _id in _s:
                    _sub.append(_p + ' (uses KMP string ' + _id + ')')
            if 'AvailableUpdate' not in _s:
                continue
            if '.super Lcom/metrolist/music/AvailableUpdate;' in _s or 'new-instance' in _s and _re152f.search(r'new-instance [vp]\d+, Lcom/metrolist/music/AvailableUpdate;', _s):
                _sub.append(_p)
            if 'MainActivity$$ExternalSyntheticLambda1;-><init>(Lkotlin/jvm/functions/Function0;Lcom/metrolist/music/MainActivity;Lcom/metrolist/music/AvailableUpdate;)V' in _s:
                _sub.append(_p + ' (constructs the update dialog)')
if _sub:
    _f152_fail('KMP/update dialog reachable: ' + ', '.join(_sub))
_l18 = rd(smali('com/metrolist/music/MainActivity$$ExternalSyntheticLambda18'))
_m = _re152f.search(r'check-cast v0, Lcom/metrolist/music/AvailableUpdate;(.*?)goto :goto_5', _l18, _re152f.S)
if not _m or 'invoke-static' in _m.group(1) or 'invoke-direct' in _m.group(1):
    _f152_fail('Lambda18 update branch is not empty any more')
LOG.append('OK 152-fix C11e KMP upgrade dialog verified unreachable (AvailableUpdate abstract/no instances, call site empty, dialog never constructed)')

# ---- (2) blank the leftover KMP strings in every language
_n = 0
for _f in sorted(_g152f.glob(_os152f.path.join(W, 'res', 'values*', 'strings.xml'))):
    _s = rd(_f); _o = _s
    for _k in ('kmp_upgrade_title', 'kmp_upgrade_warning', 'kmp_upgrade_action', 'kmp_upgrade_later'):
        _s = _re152f.sub(r'<string name="%s"( [^>]*)?>.*?</string>' % _k, '<string name="%s"></string>' % _k, _s, flags=_re152f.S)
    if _s != _o:
        wr(_f, _s); _n += 1
    if _re152f.search(r'\bKMP\b', _s):
        _f152_fail('"KMP" text still in ' + _f)
if _n < 6:
    _f152_fail('KMP strings blanked in only %d strings.xml files (expected 6)' % _n)
LOG.append('OK 152-fix C11e KMP strings blanked in %d strings.xml' % _n)
