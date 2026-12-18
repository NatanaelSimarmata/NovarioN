


_p226 = smali('com/metrolist/music/ui/screens/settings/SyncSettingsKt')
_s226 = rd(_p226)
assert '226 YTM section removed' not in _s226, '226 already patched'
_sig226 = '.method public static final SyncSettings(Landroidx/navigation/NavHostController;Lcom/metrolist/music/sync/SyncViewModel;Landroidx/compose/runtime/Composer;I)V'
_i226 = _s226.index(_sig226)
_j226 = _s226.index('.end method', _i226) + len('.end method')
_s226 = _s226[:_i226] + _sig226 + '''
    .locals 0
    # 226 YTM section removed (Nova 19:07): no YouTube Music section,
    # no auto-sync toggle, no Keluar/logout path in the UI.
    return-void
.end method''' + _s226[_j226:]
wr(_p226, _s226)
LOG.append('OK 226 SyncSettings (YouTube Music section + Keluar) removed')


