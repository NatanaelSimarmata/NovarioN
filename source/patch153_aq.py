# NovarioN 1.23 r2 (worker aq, phone-test item 14) — exec'd from patch137.py (globals of patch105.py), after patch152_aq.py.
# No new smali hooks: the fix lives in Java (Nv152Aq / Nv152AqPure: honest per-tier reasons, tier-change re-decision,
# safer matcher, new cache file). This file only GUARDS that the three 1.23 hooks the fix relies on are still in place
# exactly once (another worker's patch must not have dropped or duplicated them).

def _aq153_guard(cls, needle, tag):
    s = rd(smali(cls))
    n = s.count(needle)
    assert n == 1, '153-aq guard %s: %d' % (tag, n)
    LOG.append('OK 153-aq guard ' + tag)

_NV153 = 'Lcom/novarion/app/nv/Nv152Aq;'
_aq153_guard('com/metrolist/music/playback/MusicService$$ExternalSyntheticLambda24',
             _NV153 + '->http(Landroidx/media3/datasource/DataSpec;Ljava/lang/String;)Landroidx/media3/datasource/DataSpec;',
             'resolver http')
_aq153_guard('com/metrolist/music/local/DeviceAwareDataSource',
             _NV153 + '->outer(Landroidx/media3/datasource/DataSpec;)Landroidx/media3/datasource/DataSpec;',
             'DeviceAwareDataSource outer')
_aq153_guard('com/metrolist/music/local/DeviceAwareExtractorsFactory',
             _NV153 + '->allFormats(Landroid/net/Uri;)Z',
             'extractors allFormats')
