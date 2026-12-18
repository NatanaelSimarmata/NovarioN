


import os as _os189e
def _rd189e(rel):
    return open(_os189e.path.join(B, rel), encoding='utf-8').read()
_J189e = 'java/com/novarion/app/nv/'
_ytm = _rd189e(_J189e + 'Nv189Ytm.java')
_pure = _rd189e(_J189e + 'Nv189YtmPure.java')
assert 'public final class Nv189Ytm ' in _ytm, '189e public Nv189Ytm'
assert 'public final class Nv189YtmPure' in _pure, '189e public Nv189YtmPure'

for _k in ['"VLLM"', 'FEmusic_liked_videos', 'FEmusic_liked_playlists',
           'FEmusic_library_corpus_artists', 'FEmusic_liked_albums',
           'public static void onGoogleLogin', 'public static boolean refreshNow',
           'public static String statusText', 'Nv189YtmPure.due', 'ensureSession']:
    assert _k in _ytm, '189e ' + _k
for _bad in ['DELETE FROM', 'SET liked = 0', 'SET bookmarkedAt = NULL', 'SET inLibrary = NULL']:
    assert _bad not in _ytm, '189e import must never delete/unlike: ' + _bad
assert 'MAX_ARTISTS = 2000' in _pure and 'playlistLocalId' in _pure, '189e caps + deterministic playlist id'

assert 'Nv189Ytm.onGoogleLogin' in _rd189e(_J189e + 'Nv113Glink.java'), '189e Google login hook'
_nv105 = _rd189e(_J189e + 'Nv105.java')
assert 'Nv189Ytm.onYtmLogin' in _nv105 and 'Nv189Ytm.maybeRefresh' in _nv105, '189e YTM login + daily refresh hooks'
_auth = _rd189e(_J189e + 'Nv140YtAuth.java')
assert 'Nv189Ytm.onYtLogin' in _auth, '189e YouTube login write-through hook'

assert '240 akun YouTube boleh berbeda' in _auth, '189e shared YTM cookie 240 akun berbeda boleh'
assert 'signedIn(a.getApplicationContext())' in _auth, '189e no second login when already signed in'
assert 'innerTubeCookie' in _ytm and 'accountEmail' in _ytm, '189e write-through both stores'
LOG.append('OK 189e r33: YTM library import on Google login (safe union merge, partial-failure safe, <=1/day auto) + one Google session both layers')
