# NovarioN 1.23 r10 worker "ai" (fix-only: r9 typed text never appeared, both AI surfaces).
# exec'd from patch137.py (globals: smali, rd, wr, rep, LOG, W, B, os, re); already in _f161 list.
#
# Pure-Java worker (Nv161Ai/Nv161AiPure; Nv160Ai.kbFix now delegates to Nv161Ai, r9 chips in
# Nv160Ai untouched): no smali hook, no manifest change, no new permission, no new strings.
# This file only asserts the invariants the Java relies on, so it is idempotent.

if globals().get('_AI161_DONE'):
    LOG.append('OK 161-ai already checked (idempotent skip)')
else:
    _mf161 = os.path.join(W, 'AndroidManifest.xml')
    _s161 = rd(_mf161)
    assert _s161.count('<uses-permission') == 19, \
        '161-ai permission count %d (want 19, none added)' % _s161.count('<uses-permission')
    assert 'Nv161Ai' not in _s161, '161-ai manifest must stay untouched (no new component/permission)'

    _j161 = rd(os.path.join(B, 'java/com/novarion/app/nv/Nv161Ai.java'))
    # The r9 regression: pan + visible-frame measurement + global-layout re-apply loop.
    assert 'SOFT_INPUT_ADJUST_NOTHING' in _j161, '161-ai kbFix must return to ADJUST_NOTHING (r7/r8 typing mode)'
    assert 'SOFT_INPUT_ADJUST_PAN' not in _j161, '161-ai ADJUST_PAN was the r9 typing regression'
    assert 'OnGlobalLayoutListener' not in _j161, '161-ai no global-layout re-apply loop under the IME'
    assert 'getWindowVisibleDisplayFrame' not in _j161, '161-ai no visible-frame measurement feedback'
    assert 'setOnFocusChangeListener' not in _j161, '161-ai no focus-delay re-applies'
    assert _j161.count('Nv161AiPure.shouldApply(pad,') == 1, '161-ai churn guard on pad/height writes'
    _p161 = rd(os.path.join(B, 'java/com/novarion/app/nv/Nv161AiPure.java'))
    assert 'STRIP_DP = 88' in _p161, '161-ai Gboard toolbar-strip allowance (video-measured)'
    assert 'android.' not in _p161.split('*/', 1)[-1], '161-ai pure logic must stay android-free'

    # One keyboard implementation: r9 entry point delegates; sheet hook + r9 T chips untouched.
    _j160 = rd(os.path.join(B, 'java/com/novarion/app/nv/Nv160Ai.java'))
    assert _j160.count('Nv161Ai.kbFix(root, w, sc, input)') == 1, '161-ai Nv160Ai.kbFix delegate'
    assert 'OnGlobalLayoutListener' not in _j160, '161-ai r9 layout loop must be gone from Nv160Ai'
    _ui161 = rd(os.path.join(B, 'java/com/novarion/app/nv/Nv142AiUi.java'))
    assert _ui161.count('Nv160Ai.kbFix(root, w, sc, in)') == 1, '161-ai kbFix hook (both surfaces)'
    assert _ui161.count('Nv160Ai.addChips(s)') == 2, '161-ai r9 chips hooks untouched (openMusic + openOverlay)'
    globals()['_AI161_DONE'] = True
    LOG.append('OK 161-ai asserts: 19 perms, ADJUST_NOTHING inset pad + strip allowance, no pan/layout loop, chips untouched (pure Java)')
