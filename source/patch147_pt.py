# NovarioN 1.10 vc47 (worker pt, task 8): third segment "Piringan" in the now-playing "Audio | Video" pill.
# exec'd at the end of patch137.py (patch105 globals: smali, rd, wr, LOG).
# Only data points of the original Compose pill are routed through Nv147Pt — no Compose group is added, removed or moved:
#  VideoModeUiKt.VideoModePill   : head -> Nv147Pt.ctl(controller); pillVisible -> Nv147Pt.vis(pillVisible)
#  VideoModeUiKt.VideoPillContent: labels list -> Nv147Pt.labels; puck target + "selected" test -> Nv147Pt.sel(origIdx);
#                                  width 168dp -> Nv147Pt.w; spinner segment 1 -> Nv147Pt.vidIdx(); segment onClick
#                                  Lambda10(onSelect, i) -> Nv147Pt.tap(onSelect, i)
#  VideoModeUiKt$$ExternalSyntheticLambda9 (puck): divisor 2f -> Nv147Pt.segsF()
# Setting "Tampilan sampul" = Default -> every Nv147Pt function returns the original value (pill unchanged).
_P = 'Lcom/novarion/app/nv/Nv147Pt;'

def _pt_method(s, head):
    assert s.count(head) == 1, '147-pt head ' + head[:60]
    i = s.index(head)
    j = s.index('\n.end method', i)
    return i, j

def _pt_sub(body, old, new, tag):
    assert body.count(old) == 1, '147-pt anchor ' + tag + ' x' + str(body.count(old))
    return body.replace(old, new)

p = smali('com/metrolist/music/video/VideoModeUiKt')
_s = rd(p)
assert 'Nv147Pt;' not in _s, '147-pt VideoModeUiKt already patched'

# ---- 1) VideoModePill
_h = ('.method public static final VideoModePill(Lcom/metrolist/music/video/VideoModeController;ZLandroidx/compose/ui/Modifier;ZLandroidx/compose/runtime/Composer;I)V\n'
      '    .locals 9\n')
_i, _j = _pt_method(_s, _h)
_b = _s[_i:_j]
_b = _pt_sub(_b, _h, _h + '\n    invoke-static {p0}, ' + _P + '->ctl(Ljava/lang/Object;)V\n', 'pill head')
_b = _pt_sub(_b, '    iget-boolean v4, v4, Lcom/metrolist/music/video/VideoUiState;->pillVisible:Z\n',
             '    iget-boolean v4, v4, Lcom/metrolist/music/video/VideoUiState;->pillVisible:Z\n\n'
             '    invoke-static {v4}, ' + _P + '->vis(Z)Z\n\n    move-result v4\n', 'pillVisible')
_s = _s[:_i] + _b + _s[_j:]

# ---- 2) VideoPillContent
_h = ('.method public static final VideoPillContent(IILandroidx/compose/runtime/Composer;Lkotlin/jvm/functions/Function1;ZZ)V\n'
      '    .locals 37\n')
_i, _j = _pt_method(_s, _h)
_b = _s[_i:_j]
assert _b.count('const v6, 0x7f110842') == 1 and _b.count('const v7, 0x7f110847') == 1, '147-pt pill strings'
# labels: right after "move-result-object v15" that follows listOf
import re as _re147
_m = _re147.search(r'(    invoke-static \{v6\}, Lokhttp3/HttpUrl\$Companion;->listOf\(\[Ljava/lang/Object;\)Ljava/util/List;\n(?:\s*\.line \d+\n)*\s*move-result-object v15\n)', _b)
assert _m and len(_re147.findall(r'move-result-object v15\n', _b)) >= 1, '147-pt listOf v15'
assert _b.count(_m.group(1)) == 1, '147-pt listOf unique'
_b = _b.replace(_m.group(1), _m.group(1) + '\n    invoke-static {v15}, ' + _P + '->labels(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object v15\n')
# puck target
_b = _pt_sub(_b, '    int-to-float v7, v1\n',
             '    invoke-static {v1}, ' + _P + '->sel(I)I\n\n    move-result v7\n\n    int-to-float v7, v7\n', 'puck target')
# width 168dp
_b = _pt_sub(_b, '    const/high16 v10, 0x43280000    # 168.0f\n',
             '    const/high16 v10, 0x43280000    # 168.0f\n\n    invoke-static {v10}, ' + _P + '->w(F)F\n\n    move-result v10\n', 'width')
# selected segment test (loop): if-ne v5, v1 -> if-ne v5, sel(v1)   (v15 is rewritten right after in both branches)
_b = _pt_sub(_b, '    if-ne v5, v1, :cond_b\n',
             '    invoke-static {v1}, ' + _P + '->sel(I)I\n\n    move-result v15\n\n    if-ne v5, v15, :cond_b\n', 'selected')
# loading spinner on the Video segment
_m = _re147.search(r'(    if-eqz p5, :cond_c\n(?:\s*\.line \d+\n)*\s*)const/4 v7, 0x1\n((?:\s*\.line \d+\n)*\s*if-ne v5, v7, :cond_c\n)', _b)
assert _m, '147-pt spinner idx'
_b = _b.replace(_m.group(0), _m.group(1) + 'invoke-static {}, ' + _P + '->vidIdx()I\n\n    move-result v7\n' + _m.group(2), 1)
# segment onClick
_m = _re147.search(r'    new-instance v10, Lcom/metrolist/music/video/VideoModeUiKt\$\$ExternalSyntheticLambda10;\n(?:\s*\.line \d+\n)*\s*const/4 v9, 0x0\n(?:\s*\.line \d+\n)*\s*'
                   r'invoke-direct \{v10, v3, v5, v9\}, Lcom/metrolist/music/video/VideoModeUiKt\$\$ExternalSyntheticLambda10;-><init>\(Lkotlin/jvm/functions/Function1;IB\)V\n', _b)
assert _m and _b.count('ExternalSyntheticLambda10;-><init>') == 1, '147-pt onClick'
_b = _b.replace(_m.group(0), '    invoke-static {v3, v5}, ' + _P + '->tap(Lkotlin/jvm/functions/Function1;I)Lkotlin/jvm/functions/Function0;\n\n'
                '    move-result-object v10\n\n    const/4 v9, 0x0\n', 1)
_s = _s[:_i] + _b + _s[_j:]
wr(p, _s)
LOG.append('OK 147-pt VideoModeUiKt: pill -> Nv147Pt (ctl/vis, labels, sel x2, width, vidIdx, tap)')

# ---- 3) Lambda9 = puck: width maxWidth / 2 -> maxWidth / segs
p = smali('com/metrolist/music/video/VideoModeUiKt$$ExternalSyntheticLambda9')
_s = rd(p)
assert 'Nv147Pt;' not in _s, '147-pt Lambda9 already patched'
assert _s.count('BoxWithConstraintsScopeImpl;->getMaxWidth-D9Ej5fM()F') == 1, '147-pt Lambda9 shape'
_s = _pt_sub(_s, '    const/high16 v0, 0x40000000    # 2.0f\n',
             '    invoke-static {}, ' + _P + '->segsF()F\n\n    move-result v0\n', 'puck divisor')
assert _s.count('div-float/2addr p3, v0') == 1 and _s.count('div-float/2addr p1, v0') == 1, '147-pt Lambda9 divisions'
wr(p, _s)
LOG.append('OK 147-pt Lambda9 puck divisor -> Nv147Pt.segsF()')
