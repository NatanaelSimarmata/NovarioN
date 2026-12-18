# NovarioN 1.16 (vc19) smali / manifest / resource hooks — exec'd from the end of patch115.py
# (same globals: smali, rd, wr, rep, method_span, prepend, replace_method, LOG, W, B)
import os, re, glob

NV116 = 'Lcom/novarion/app/nv/Nv116;'

# ---------------------------------------------------------------- (8-10) login gate first in NvGate.tick
p = smali('com/novarion/app/nv/NvGate')
rep(p, '    :cond_3\n    invoke-static {}, Lcom/novarion/app/nv/NvName;->get()Ljava/lang/String;\n',
       '    :cond_3\n    invoke-static {}, ' + NV116 + '->gate()Z\n\n    move-result v1\n\n    if-eqz v1, :nv116_gate_go\n\n    return-void\n\n'
       '    :nv116_gate_go\n    invoke-static {}, Lcom/novarion/app/nv/NvName;->get()Ljava/lang/String;\n', tag='116 gate')
LOG.append('OK 116-8/10 NvGate.tick: mandatory Google login gate')

# ---------------------------------------------------------------- (8) device recognition off
p = smali('com/novarion/app/nv/NvDev')
prepend(p, 'static restoreBlocking(Ljava/lang/String;)I',
        '    invoke-static {}, ' + NV116 + '->noDevRestore()Z\n\n    move-result v0\n\n    if-eqz v0, :nv116_dr\n\n    const/4 v0, 0x0\n\n    return v0\n\n    :nv116_dr\n',
        tag='116 dev restore')

# ---------------------------------------------------------------- (3) name dialog: claim the username first
p = smali('com/novarion/app/nv/NvName')
replace_method(p, 'static synthetic lambda$askNow$5(Landroid/widget/EditText;Landroid/app/Dialog;Ljava/lang/Runnable;)V',
               '    .locals 0\n\n    invoke-static {p0, p1, p2}, ' + NV116 + '->saveName(Landroid/widget/EditText;Landroid/app/Dialog;Ljava/lang/Runnable;)V\n\n    return-void',
               tag='116-3 name save')

# ---------------------------------------------------------------- version strings in NvFb (users/{id}.appVersion)
p = smali('com/novarion/app/nv/NvFb')
_s = rd(p); _n = _s.count('"1.16"'); assert _n >= 1, '116 ver'
LOG.append('OK 116 NvFb appVersion 1.16')

# ---------------------------------------------------------------- (11) NvCtx.activity() back to MainActivity after sub-activities
# Akun / Akun NovarioN / chat / Google activities call NvCtx.init(this); after they finished NvCtx.activity() stayed
# null, so NvSound.intercept() returned false and the stock Metrolist Equalizer opened (and gate dialogs failed).
p = smali('com/metrolist/music/MainActivity')
prepend(p, 'public final onStart()V', '    invoke-static {p0}, Lcom/novarion/app/nv/NvCtx;->init(Landroid/content/Context;)V\n', tag='116-11 ctx onStart')

# ---------------------------------------------------------------- (15) new link hosts handled first
prepend(p, 'public final handleDeepLinkIntent(Landroid/content/Intent;Landroidx/navigation/NavHostController;)V',
        '    invoke-static {p0, p1, p2}, ' + NV116 + '->deepLink(Landroid/app/Activity;Landroid/content/Intent;Landroidx/navigation/NavHostController;)Z\n\n'
        '    move-result v0\n\n    if-eqz v0, :nv116_dl\n\n    return-void\n\n    :nv116_dl\n', tag='116-15 deep link')

# ---------------------------------------------------------------- (16) Impor: song links -> exact songs
p = smali('com/novarion/app/nv/NvImport')
prepend(p, 'static start(Landroid/app/Activity;Landroid/app/Dialog;Ljava/lang/String;Ljava/lang/String;)V',
        '    invoke-static {p0, p1, p2, p3}, ' + NV116 + '->importStart(Landroid/app/Activity;Landroid/app/Dialog;Ljava/lang/String;Ljava/lang/String;)Z\n\n'
        '    move-result v0\n\n    if-eqz v0, :nv116_imp\n\n    return-void\n\n    :nv116_imp\n', tag='116-16 import')

# ---------------------------------------------------------------- (6) .backup extras
p = smali('com/metrolist/music/viewmodels/BackupRestoreViewModel')
s = rd(p)
a, b = method_span(s, 'public final backup(Landroid/content/Context;Landroid/net/Uri;)V')
seg = s[a:b]
old = '    invoke-direct {v6, v4}, Ljava/util/zip/ZipOutputStream;-><init>(Ljava/io/OutputStream;)V\n'
assert seg.count(old) == 1, '116-6 backup zip'
i = seg.index(old)
j = seg.index(':try_start_2\n', i) + len(':try_start_2\n')
seg = seg[:j] + '    invoke-static {p1, v6}, ' + NV116 + '->backupExtras(Landroid/content/Context;Ljava/util/zip/ZipOutputStream;)V\n\n' + seg[j:]
s = s[:a] + seg + s[b:]
wr(p, s)
prepend(p, 'public final restore(Landroid/content/Context;Landroid/net/Uri;)V',
        '    invoke-static {p1, p2}, ' + NV116 + '->restoreExtras(Landroid/content/Context;Landroid/net/Uri;)V\n', tag='116-6 restore')
LOG.append('OK 116-6 backup/restore: NovarioN prefs, chat history, background photo')

# ---------------------------------------------------------------- (7, 14) Pengaturan: Cadangan & impor + Tautan tiles removed
p = smali('com/metrolist/music/ui/screens/settings/SettingsScreenKt')
s = rd(p)
i = s.index('const-string/jumbo v20, "settings/backup_restore"')
k = s.index('    invoke-virtual {v3, v7}, Lkotlin/collections/builders/ListBuilder;->add(Ljava/lang/Object;)Z\n', i)
assert k - i < 1500, '116-7 tile add'
s = s[:k] + '    # 1.16: moved to Akun NovarioN\n' + s[k + len('    invoke-virtual {v3, v7}, Lkotlin/collections/builders/ListBuilder;->add(Ljava/lang/Object;)Z\n'):]
i = s.index('const-string v20, "action:default_links"')
k = s.index('    invoke-virtual {v3, v6}, Lkotlin/collections/builders/ListBuilder;->add(Ljava/lang/Object;)Z\n', i)
assert k - i < 1500, '116-14 tile add'
s = s[:k] + '    # 1.16: moved to Akun NovarioN\n' + s[k + len('    invoke-virtual {v3, v6}, Lkotlin/collections/builders/ListBuilder;->add(Ljava/lang/Object;)Z\n'):]
wr(p, s)
LOG.append('OK 116-7/14 Pengaturan: Cadangan dan impor + Tautan tiles removed (now in Akun NovarioN)')

# ---------------------------------------------------------------- (7) screen title "Cadangan, Impor & Tautan" (7 languages)
TITLE = {
    'values': 'Backup, Import &amp; Links', 'values-en-rGB': 'Backup, Import &amp; Links', 'values-in': 'Cadangan, Impor &amp; Tautan',
    'values-fr': 'Sauvegarde, import et liens', 'values-hu': 'Mentés, importálás és hivatkozások',
    'values-ja': 'バックアップ・インポート・リンク', 'values-zh-rHK': '備份、匯入及連結'}
for d, txt in TITLE.items():
    f = os.path.join(W, 'res', d, 'strings.xml')
    if not os.path.exists(f):
        continue
    s = rd(f)
    for nm in ('backup_restore', 'hub_cat_backup'):
        s, n = re.subn(r'<string name="%s">[^<]*</string>' % nm, '<string name="%s">%s</string>' % (nm, txt), s)
    wr(f, s)
LOG.append('OK 116-7 backup screen title -> Cadangan, Impor & Tautan (7 languages)')

# ---------------------------------------------------------------- (15) manifest: link hosts + verified Pages domain
mf = os.path.join(W, 'AndroidManifest.xml')
s = rd(mf)
old = ('<intent-filter android:autoVerify="false">\n'
       '                <action android:name="android.intent.action.VIEW"/>\n'
       '                <category android:name="android.intent.category.DEFAULT"/>\n'
       '                <category android:name="android.intent.category.BROWSABLE"/>\n'
       '                <data android:scheme="https"/>\n'
       '                <data android:host="natanaelsimarmata.github.io"/>')
assert s.count(old) == 1, '116-15 pages filter'
s = s.replace(old, old.replace('android:autoVerify="false"', 'android:autoVerify="true"'))
anchor = ('                <data android:host="youtu.be"/>\n'
          '                <data android:pathPrefix="/"/>\n'
          '            </intent-filter>\n')
assert s.count(anchor) == 1, '116-15 youtu.be anchor'
VIEW = ('            <intent-filter>\n'
        '                <action android:name="android.intent.action.VIEW"/>\n'
        '                <category android:name="android.intent.category.DEFAULT"/>\n'
        '                <category android:name="android.intent.category.BROWSABLE"/>\n'
        '                <data android:scheme="http"/>\n'
        '                <data android:scheme="https"/>\n')
hosts = ['open.spotify.com', 'spotify.link', 'deezer.com', 'www.deezer.com', 'link.deezer.com', 'deezer.page.link', 'music.apple.com']
add = VIEW + ''.join('                <data android:host="%s"/>\n' % h for h in hosts) + '            </intent-filter>\n'
add += VIEW + ('                <data android:host="youtube-nocookie.com"/>\n'
               '                <data android:host="www.youtube-nocookie.com"/>\n'
               '                <data android:pathPrefix="/embed/"/>\n'
               '            </intent-filter>\n')
s = s.replace(anchor, anchor + add)
for bad in ('myaccount.google.com', 'studio.youtube.com', 'oauth-redirect.googleusercontent.com'):
    assert bad not in s, bad
wr(mf, s)
LOG.append('OK 116-15 manifest: Spotify/Deezer/Apple Music/youtube-nocookie hosts; natanaelsimarmata.github.io autoVerify=true')


# ---------------------------------------------------------------- chain: 1.17
exec(open(os.path.join(B, "patch117.py")).read())
