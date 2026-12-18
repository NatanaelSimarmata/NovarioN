# NovarioN 1.02 vc39 — worker "sync" (task 7). exec'd from patch137.py (globals: smali, rd, wr, rep, LOG, re ...).
# Java: Nv139Sync.java (+ one "// 1.02 vc39 sync" init line in Nv105.init). Smali here:
#  (a) ListeningStreakManager streak computation: server-restored listening days join the day list (before Nv134.days,
#      after Nv139Guest.days from patch139_guest.py).
#  (b) BackupRestoreViewModel.backup: "Backup created" toast -> Nv139Sync.backupDone (Google: short note what is in the
#      Google account; guests: the original toast).
#  (c) BackupRestoreViewModel.restore: Nv139Sync.onBackupRestore first (merge with server again before the next upload).
_S = 'Lcom/novarion/app/nv/Nv139Sync;'
_L = r'(?:\s*\.line \d+\n|\s*\n)*'

# ---------------------------------------------------------------- (a) streak days
_p = smali('com/metrolist/music/utils/ListeningStreakManager$start$1$2$2')
s = rd(_p)
_a = '    invoke-static {v1}, Lcom/novarion/app/nv/Nv134;->days(Ljava/util/List;)V\n'
assert s.count(_a) == 1, '139 sync: Nv134.days anchor'
s = s.replace(_a, '    invoke-static {v1}, ' + _S + '->days(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object v1\n\n' + _a)
wr(_p, s); LOG.append('OK 139-sync streak: server days -> Nv139Sync.days before Nv134.days')

# ---------------------------------------------------------------- (b)(c) Cadangkan / Pulihkan
_p = smali('com/metrolist/music/viewmodels/BackupRestoreViewModel')
s = rd(_p)
_b0, _b1 = method_span(s, 'public final backup(Landroid/content/Context;Landroid/net/Uri;)V')
body = s[_b0:_b1]
_t = re.compile(re.escape('    const p0, 0x7f1101c7\n') + _L +
                re.escape('    invoke-static {p1, p0, p2}, Landroid/widget/Toast;->makeText(Landroid/content/Context;II)Landroid/widget/Toast;\n') + _L +
                re.escape('    move-result-object p0\n') + _L +
                re.escape('    invoke-virtual {p0}, Landroid/widget/Toast;->show()V\n'))
_ms = list(_t.finditer(body))
assert len(_ms) == 1, ('139 sync: backup success toast anchor', len(_ms))
body = body[:_ms[0].start()] + '    const p0, 0x7f1101c7\n\n    invoke-static {p1}, ' + _S + '->backupDone(Landroid/content/Context;)V\n' + body[_ms[0].end():]
s = s[:_b0] + body + s[_b1:]
_r = '    invoke-static {p1, p2}, Lcom/novarion/app/nv/Nv116;->restoreExtras(Landroid/content/Context;Landroid/net/Uri;)V\n'
assert s.count(_r) == 1, '139 sync: restoreExtras anchor'
s = s.replace(_r, '    invoke-static {p1}, ' + _S + '->onBackupRestore(Landroid/content/Context;)V\n\n' + _r)
wr(_p, s); LOG.append('OK 139-sync backup: success toast -> Nv139Sync.backupDone, restore -> Nv139Sync.onBackupRestore')
