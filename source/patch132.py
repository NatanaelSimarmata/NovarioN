# NovarioN 1.22 vc32 hooks — exec'd from the end of patch122e.py (same globals: smali, rd, wr, rep, LOG, W, B)
import os, glob

# ---- task 1: the changelog list (Updater.getAllReleases, /releases?page=) must never show the AI pack pre-release.
# checkForUpdate uses /releases/latest, which GitHub never answers with a pre-release, so it needs no change.
_f = os.path.join(W, 'smali_classes2', 'com', 'metrolist', 'music', 'utils', 'Updater$getAllReleases$2.smali')
s = rd(_f)
_old = '    invoke-interface {v1, v12}, Ljava/util/List;->add(Ljava/lang/Object;)Z\n'
assert s.count(_old) == 1, 'getAllReleases add anchor'
assert 'const-string v13, "tag_name"' in s
s = s.replace(_old,
    '    const-string v2, "nvai-"\n\n'
    '    invoke-virtual {v13, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z\n\n'
    '    move-result v2\n\n'
    '    if-nez v2, :nv132_skip_nvai\n\n'
    + _old +
    '\n    :nv132_skip_nvai\n', 1)
wr(_f, s); LOG.append('OK 132-1 changelog skips tags nvai-*')

# ---- task 1 (safety): if the AI pack were ever published as a normal release, /releases/latest could return it; the update
# check then fails quietly (Result.Failure = "no update info") instead of offering a non-app release.
_f = os.path.join(W, 'smali_classes2', 'com', 'metrolist', 'music', 'utils', 'Updater$getLatestRelease$2.smali')
s = rd(_f)
_a = s.index('const-string p1, "tag_name"')
_m = s.index('move-result-object v1\n', _a)
assert _m - _a < 400, 'getLatestRelease tag anchor'
_e = _m + len('move-result-object v1\n')
s = s[:_e] + ('\n    const-string p1, "nvai-"\n\n'
              '    invoke-virtual {v1, p1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z\n\n'
              '    move-result p1\n\n'
              '    if-eqz p1, :nv132_tag_ok\n\n'
              '    new-instance p1, Ljava/lang/IllegalStateException;\n\n'
              '    invoke-direct {p1}, Ljava/lang/IllegalStateException;-><init>()V\n\n'
              '    throw p1\n\n'
              '    :nv132_tag_ok\n') + s[_e:]
wr(_f, s); LOG.append('OK 132-1 update check ignores tags nvai-*')

# ---- task 6: Tampilan > "Playlist otomatis" group (Tampilkan playlist Disukai/Diunduh/Teratas/Diunggah) not drawn any more.
# Only the group() call is dropped; the prefs keep their stored values, so what Pustaka shows does not change.
_p = smali('com/metrolist/music/ui/screens/settings/AppearanceSettingsKt')
s = rd(_p)
_a = s.index('const v1, 0x7f110191')          # @string/auto_playlists = section title
_g = '    invoke-static/range {v2 .. v7}, Lcom/novarion/app/nv/Nv102;->group(Ljava/lang/String;Ljava/util/List;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;II)V\n'
_b = s.index(_g, _a)
assert s.count('0x7f110191') == 1 and 'Nv102;->group' not in s[_a:_b]
s = s[:_b] + '    # nv132: Playlist otomatis group removed\n' + s[_b + len(_g):]
wr(_p, s); LOG.append('OK 132-6 Playlist otomatis section removed')

# ---- task 2: "Klasik" card = the old poster card painter; PosterAssets lost its constructor to R8 (it was inlined), add it back
_p = smali('com/metrolist/music/poster/PosterAssets')
s = rd(_p)
assert '.method public constructor <init>()V' not in s
s = s.rstrip('\n') + '\n\n.method public constructor <init>()V\n    .locals 0\n\n    invoke-direct {p0}, Ljava/lang/Object;-><init>()V\n\n    return-void\n.end method\n'
wr(_p, s); LOG.append('OK 132-2 PosterAssets() constructor for the Klasik card')

exec(open(os.path.join(B, 'patch133.py')).read())
