# 1.23 r9 worker "qs" (r8 item 9 F: QS tile "Penelusuran Lagu" still opened NovarioN).
# exec'd from patch137.py AFTER patch159_qs.py (globals: rd, wr, LOG, W, os, re).
# Idempotent: running it twice (or on an already-patched manifest) is a logged no-op.
#
# Root cause (proven from the manifest, see NOTES-160-qs.md): RecognitionLaunchActivity is
# singleTask + translucent with NO android:taskAffinity, so it shares MainActivity's default
# affinity (package name). Tile tap launched it NEW_TASK -> Android placed it in the existing
# NovarioN task and brought that task forward; MainActivity showed through the translucent
# trampoline and finish() revealed it. Listening was background, but the app visibly opened.
# Fix: taskAffinity="" (own task, same pattern as Nv146DiAct/patch146_di.py) + launch flags
# NEW_TASK|MULTIPLE_TASK|SINGLE_TOP in Nv159Qs/Nv160QsPure. Finishing the trampoline then
# returns to the app the user was in. Widget flow through the same activity keeps working
# (mic granted -> RecognitionForegroundService, finish -> back to previous app, which is also
# what the widget always wanted; mic denied -> MainActivity RECOGNITION as before).
# No new permission (still 19; asserted: uses-permission count unchanged by this patch).

_mf160qs = os.path.join(W, 'AndroidManifest.xml')
_s160qs = rd(_mf160qs)
_perms_before160qs = _s160qs.count('uses-permission')
for _perm160qs in ('android.permission.FOREGROUND_SERVICE"',
                   'android.permission.FOREGROUND_SERVICE_MICROPHONE',
                   'android.permission.RECORD_AUDIO',
                   'android.permission.POST_NOTIFICATIONS'):
    assert _s160qs.count(_perm160qs) == 1, '160-qs permission %s count %d' % (_perm160qs, _s160qs.count(_perm160qs))

# The trampoline tag, pre-rename (com.metrolist.*) or post-rename (com.novarion.*) alike.
_tag160qs = re.findall(r'<activity[^>]*RecognitionLaunchActivity[^>]*/>', _s160qs)
assert len(_tag160qs) == 1, '160-qs trampoline activity tag count %d' % len(_tag160qs)
_old160qs = _tag160qs[0]
assert 'android:launchMode="singleTask"' in _old160qs, '160-qs trampoline launchMode changed: ' + _old160qs
assert 'Transparent' in _old160qs, '160-qs trampoline theme changed: ' + _old160qs
if 'android:taskAffinity=""' in _old160qs:
    LOG.append('OK 160-qs trampoline already taskAffinity="" (idempotent no-op)')
else:
    assert 'taskAffinity' not in _old160qs, '160-qs trampoline has unexpected taskAffinity: ' + _old160qs
    _new160qs = _old160qs.replace(' android:theme=', ' android:taskAffinity="" android:theme=', 1)
    assert _new160qs != _old160qs and 'android:taskAffinity=""' in _new160qs, '160-qs insert failed'
    _s160qs = _s160qs.replace(_old160qs, _new160qs, 1)
    wr(_mf160qs, _s160qs)
    LOG.append('OK 160-qs trampoline taskAffinity="" (own task; tile listen no longer brings MainActivity forward)')

_s160qs = rd(_mf160qs)
assert _s160qs.count('uses-permission') == _perms_before160qs, '160-qs permission count changed'
_tag160qs = re.findall(r'<activity[^>]*RecognitionLaunchActivity[^>]*/>', _s160qs)
assert len(_tag160qs) == 1 and 'android:taskAffinity=""' in _tag160qs[0], '160-qs trampoline affinity verify failed'
LOG.append('OK 160-qs done (permissions unchanged: %d uses-permission in work manifest)' % _perms_before160qs)
