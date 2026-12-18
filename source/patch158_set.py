# NovarioN Truth Final r7 (worker set) #9: phone Back must shrink the playing music at Display Size
# 85/125/150 % like at 100 %. Root cause (evidence in NOTES-158-set.md): the player's non-predictive
# BackHandler is gated on BottomSheetState.isExpanded(), which is EXACT float equality
# (sheet value == expanded bound). At scaled densities the bounds are fractional dp and move while the
# nav-bar height animates, so the settled value can sit a fraction off the bound -> handler never arms;
# the remaining PredictiveBackHandler treats a Back-button press as a cancelled gesture -> expandSoft().
# Fix: (1) PlayerKt BackHandler gate -> Nv158Set.backEnabled(state) (progress > 1/2);
#      (2) isExpanded itself gets a 2 dp tolerance (value >= upperBound - 2).
p = smali('com/metrolist/music/ui/player/PlayerKt')
_s = rd(p)
_a = ('    .line 766\n'
      '    invoke-virtual {v7}, Lcom/metrolist/music/ui/component/BottomSheetState;->isExpanded()Z\n')
assert _s.count(_a) == 1, '158-set PlayerKt BackHandler gate anchor'
assert 'Nv158Set;->backEnabled' not in _s, '158-set PlayerKt already patched'
_s = _s.replace(_a, '    .line 766\n'
                     '    invoke-static {v7}, Lcom/novarion/app/nv/Nv158Set;->backEnabled(Lcom/metrolist/music/ui/component/BottomSheetState;)Z\n')
wr(p, _s)
LOG.append('OK 158-set PlayerKt BackHandler gate -> Nv158Set.backEnabled (progress, not exact anchor)')

p = smali('com/metrolist/music/ui/component/BottomSheetKt$$ExternalSyntheticLambda3')
_s = rd(p)
_a = ('    iget p0, p0, Landroidx/compose/ui/unit/Dp;->value:F\n'
      '\n'
      '    .line 87\n'
      '    .line 88\n'
      '    invoke-static {v0, p0}, Ljava/lang/Float;->compare(FF)I\n'
      '\n'
      '    .line 89\n'
      '    .line 90\n'
      '    .line 91\n'
      '    move-result p0\n'
      '\n'
      '    .line 92\n'
      '    if-eqz p0, :cond_2\n')
assert _s.count(_a) == 1, '158-set isExpanded anchor'
assert '0x40000000' not in _s, '158-set isExpanded already patched'
_s = _s.replace(_a, '    iget p0, p0, Landroidx/compose/ui/unit/Dp;->value:F\n'
                     '\n'
                     '    const v3, 0x40000000    # 2.0f (r7-set #9: isExpanded tolerance)\n'
                     '\n'
                     '    sub-float/2addr p0, v3\n'
                     '\n'
                     '    invoke-static {v0, p0}, Ljava/lang/Float;->compare(FF)I\n'
                     '\n'
                     '    move-result p0\n'
                     '\n'
                     '    if-gez p0, :cond_2\n')
wr(p, _s)
LOG.append('OK 158-set BottomSheetState.isExpanded 2dp tolerance (was exact float equality)')
