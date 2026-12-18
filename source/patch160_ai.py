# NovarioN 1.23 r9 worker "ai" (A keyboard, B/C layer chips).
# exec'd from patch137.py (globals: smali, rd, wr, rep, LOG, W, B, os, re).
# Coordinator: add 'patch160_ai.py' to a _f160 list in patch137.py (after the _f159 block).
#
# Pure-Java worker (Nv160Ai/Nv160AiPure + hooks in Nv142AiUi, delegates in Nv159Ai):
# no smali hook, no manifest change, no new permission. This file only asserts the
# invariants the Java relies on, so it is idempotent: re-running it changes nothing.

if globals().get('_AI160_DONE'):
    LOG.append('OK 160-ai already checked (idempotent skip)')
else:
    _mf160 = os.path.join(W, 'AndroidManifest.xml')
    _s160 = rd(_mf160)
    assert _s160.count('<uses-permission') == 19, \
        '160-ai permission count %d (want 19, none added)' % _s160.count('<uses-permission')
    # Host activities keep adjustResize in the manifest; the AI Dialog window sets its own
    # ADJUST_PAN at runtime (Nv160Ai.kbFix) — the manifest must not be "fixed" for this.
    assert _s160.count('MainActivity"') >= 1, '160-ai MainActivity anchor'  # pre-rebrand name at patch time
    assert 'Nv160Ai' not in _s160, '160-ai manifest must stay untouched (no new component/permission)'

    _j160 = rd(os.path.join(B, 'java/com/novarion/app/nv/Nv160Ai.java'))
    assert 'SOFT_INPUT_ADJUST_PAN' in _j160, '160-ai kbFix must use ADJUST_PAN (visible frame live)'
    assert 'SOFT_INPUT_ADJUST_NOTHING' not in _j160, '160-ai ADJUST_NOTHING would blind measurement (r8 bug)'
    assert _j160.count('Nv105T.p("ai160_') == 7, '160-ai ai160_* strings (7 keys x 6 languages)'
    _ui160 = rd(os.path.join(B, 'java/com/novarion/app/nv/Nv142AiUi.java'))
    assert _ui160.count('Nv160Ai.kbFix(root, w, sc, in)') == 1, '160-ai kbFix hook (both surfaces)'
    assert _ui160.count('Nv160Ai.addChips(s)') == 2, '160-ai addChips hooks (openMusic + openOverlay)'
    assert 'Nv159Ai.kbFix' not in _ui160 and 'Nv159Ai.addChips' not in _ui160, '160-ai stale r8 hooks in UI'
    globals()['_AI160_DONE'] = True
    LOG.append('OK 160-ai asserts: 19 perms, manifest untouched, ADJUST_PAN kbFix + layer chips hooked (pure Java)')
