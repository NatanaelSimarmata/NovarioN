# NovarioN 1.09 vc46 (worker fx): exec'd at the end of patch137.py (patch105 globals: smali, rd, wr, LOG).
# Task 2: Pengaturan > Cadangan, Impor & Tautan > "Import music playlists from file" (M3U/CSV) opened Metrolist's old
# untranslated picker (AddToPlaylistDialogOnline). First instruction of that composable:
#     if (Nv146FxSave.fileImport(isVisible, allowSyncing, initialName, songs, onDismiss)) isVisible = false
# -> the composable runs its own not-visible branch in place (no group skipped/deferred, start/end stay balanced) and the
#    NovarioN flow (match songs -> "Simpan N lagu" sheet: Buat playlist baru / Pilih playlist / Favorit) runs instead.
# fileImport never throws and returns false on any problem -> old dialog (no feature lost).
import re as _re146fx
p = smali('com/metrolist/music/ui/menu/AddToPlaylistDialogOnlineKt')
_s = rd(p)
_h = ('.method public static final AddToPlaylistDialogOnline(ZZLjava/lang/String;Landroidx/compose/runtime/snapshots/SnapshotStateList;'
      'Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function1;Lkotlin/jvm/functions/Function1;Lkotlin/jvm/functions/Function1;'
      'Lcom/metrolist/music/viewmodels/PlaylistsViewModel;Landroidx/compose/runtime/Composer;II)V\n    .locals 34\n')
assert _s.count(_h) == 1, '146-fx AddToPlaylistDialogOnline head'
assert 'Nv146FxSave' not in _s, '146-fx already patched'
_i = _s.index(_h) + len(_h)
# the original body starts by copying p0 (isVisible) into v1 -> our write to p0 happens before that read
assert _s[_i:_i + 200].lstrip().split('\n')[0].strip() in ('move/from16 v1, p0', '.line 1') or 'move/from16 v1, p0' in _s[_i:_i + 200], '146-fx body start moved'
_s = _s[:_i] + ('\n    invoke-static/range {p0 .. p4}, Lcom/novarion/app/nv/Nv146FxSave;->fileImport(ZZLjava/lang/String;Ljava/util/List;Lkotlin/jvm/functions/Function0;)Z\n'
                '\n    move-result v0\n'
                '\n    if-eqz v0, :nv146_imp_old\n'
                '\n    const/4 v0, 0x0\n'
                '\n    move/from16 p0, v0\n'
                '\n    :nv146_imp_old\n') + _s[_i:]
wr(p, _s)
LOG.append('OK 146-fx AddToPlaylistDialogOnline (Import from file) -> Nv146FxSave.fileImport (NovarioN sheet)')
