# 1.23 r10 worker "lyr" (fix-only: translation loading pill inside the lyrics settings sheet).
# exec'd from patch137.py (globals: smali, rd, wr, rep, prepend, replace_method, LOG, W, B, os, re).
# Already hooked last in patch137.py r10 list: [..., 'patch161_lyr.py', 'patch161_chord.py'].
#
# Root cause (r9 Nt): the r9 loading pill/dots live on the lyrics surface, which the settings
# sheet (LyricsMenu — one shared sheet over the Vinyl panel and over full lyrics) covers; in
# Vinyl the request itself also only started after the sheet closed (overlay hidden while a
# menu is visible -> Nv145PlView.bind/pollFx never ran; fixed in Nv145Pl.java, r10-lyr).
#
# Insert: Nv161Lyr.panel(composer) in LyricsMenuKt$$ExternalSyntheticLambda25 (the LazyItemScope
# content that builds the settings group), directly above the settings-group call — i.e. above
# the "Terjemahan lirik AI" toggle row. Composer is v2 there. The insert sits in the same
# shouldExecute branch as the group call, so it composes exactly when the group does; the view
# itself ticks while attached and collapses to height 0 while hidden (Nv161LyrPure), so the
# sheet is unchanged until translation is toggled on. One row in the one shared sheet: Vinyl
# and full-lyrics both get it, no duplicate indicator; the surface pill/dots (patch160) keep
# working after the sheet closes.
# Anchor is the post-patch151 group call (Nv151Ly.group); the original MenuKt line is accepted
# as a fallback so the patch also applies standalone. No new permissions/strings.
# Idempotent: a file already containing Nv161Lyr is left untouched.

_p161 = smali('com/metrolist/music/ui/menu/LyricsMenuKt$$ExternalSyntheticLambda25')
_s161 = rd(_p161)
if 'Nv161Lyr' in _s161:
    LOG.append('OK 161-lyr lyrics sheet panel pill already patched (idempotent skip)')
else:
    _ins161 = '    invoke-static {v2}, Lcom/novarion/app/nv/Nv161Lyr;->panel(Landroidx/compose/runtime/Composer;)V\n\n'
    _grp161 = '    invoke-static {v0, v5, v2, v5, v4}, Lcom/novarion/app/nv/Nv151Ly;->group(Ljava/util/List;ILandroidx/compose/runtime/Composer;II)V  # 1.22 ly task 6\n'
    _orig161 = '    invoke-static {v0, v5, v2, v5, v4}, Lcom/metrolist/music/ui/component/MenuKt;->Material3MenuGroup(Ljava/util/List;ILandroidx/compose/runtime/Composer;II)V\n'
    if _grp161 in _s161:
        rep(_p161, _grp161, _ins161 + _grp161,
            tag='161-lyr lyrics sheet -> Nv161Lyr.panel pill above settings group')
    elif _orig161 in _s161:
        rep(_p161, _orig161, _ins161 + _orig161,
            tag='161-lyr lyrics sheet -> Nv161Lyr.panel pill above settings group (pre-151 anchor)')
    else:
        raise AssertionError('161-lyr anchor not found in LyricsMenuKt$$ExternalSyntheticLambda25')

LOG.append('OK 161-lyr done')
