# NovarioN 1.23 r9 worker "set" — Efisien keeps the last-used theme (gallery photo as-is,
# video/live -> Blue Frost, restart only on effective change) + Music/YouTube theme sync.
# exec'd from patch137.py (globals: smali, rd, wr, LOG, W, os). Coordinator: hook at end of
# patch137.py after the r8 loop, e.g.
#   for _f160 in ['patch160_set.py', ...]: exec if exists   (same pattern as patch159_*)
#
# All behaviour is Java behind existing hooks (Nv160Set/Nv160SetPure + small edits in
# Nv105Theme/Nv110Bg/Nv145Th/Nv159Set and the YouTube palettes), so this patch writes NOTHING:
# it only guards the two smali anchors the Java relies on and the 19-permission invariant.
# Idempotent by construction (read-only; safe to run twice, no double-patch possible).

# Anchor 1: Compose scheme hook — NvTheme.adjust must call Nv105Theme.adjust first
# (which now resolves the effective theme via Nv160Set for both Music and, through
# Nv160Set.ytPalette, the YouTube layer).
_p160 = smali('com/novarion/app/nv/NvTheme')
_s160 = rd(_p160)
_a160 = 'invoke-static/range {p0 .. p0}, Lcom/novarion/app/nv/Nv105Theme;->adjust(Landroidx/compose/material3/ColorScheme;)Landroidx/compose/material3/ColorScheme;'
assert _s160.count(_a160) == 1, '160-set NvTheme.adjust -> Nv105Theme.adjust anchor count %d' % _s160.count(_a160)

# Anchor 2: window-background hook — NvBg.apply must call Nv110Bg.apply first
# (colour-theme art / gallery-photo fall-through; live & gallery-video decoders gated there
# via Nv145Th, so Efisien shows Blue Frost art or the locked gallery photo, never a decoder).
_p160 = smali('com/novarion/app/nv/NvBg')
_s160 = rd(_p160)
_a160 = 'invoke-static {p0}, Lcom/novarion/app/nv/Nv110Bg;->apply(Landroid/app/Activity;)Z'
assert _s160.count(_a160) == 1, '160-set NvBg.apply -> Nv110Bg.apply anchor count %d' % _s160.count(_a160)

# No new permissions: exactly the 19 of r8.
_mf160 = os.path.join(W, 'AndroidManifest.xml')
_n160 = rd(_mf160).count('<uses-permission')
assert _n160 == 19, '160-set permission count %d != 19' % _n160

LOG.append('OK 160-set theme anchors present (NvTheme->Nv105Theme.adjust, NvBg->Nv110Bg.apply), 19 permissions, no smali change')
