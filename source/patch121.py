


p = smali('com/metrolist/music/MainActivity')
_s = rd(p)
assert 'dispatchTouchEvent(Landroid/view/MotionEvent;)Z' not in _s, '121 MainActivity already has dispatchTouchEvent'
_m = ('\n.method public dispatchTouchEvent(Landroid/view/MotionEvent;)Z\n'
      '    .locals 1\n\n'
      '    invoke-static {p0, p1}, Lcom/novarion/app/nv/Nv121Touch;->gate(Landroid/app/Activity;Landroid/view/MotionEvent;)Z\n\n'
      '    move-result v0\n\n'
      '    if-eqz v0, :nv121_t\n\n'
      '    const/4 v0, 0x1\n\n'
      '    return v0\n\n'
      '    :nv121_t\n'
      '    invoke-super {p0, p1}, Lcom/metrolist/music/Hilt_MainActivity;->dispatchTouchEvent(Landroid/view/MotionEvent;)Z\n\n'
      '    move-result v0\n\n'
      '    return v0\n'
      '.end method\n')
wr(p, _s.rstrip('\n') + '\n' + _m)
LOG.append('OK 121-3 MainActivity.dispatchTouchEvent -> Nv121Touch.gate')


p = smali('com/metrolist/music/MainActivity$$ExternalSyntheticLambda53')
rep(p, '    const/high16 v8, 0x43c80000    # 400.0f\n', '    const/high16 v8, 0x44160000    # 600.0f\n', tag='121-3 spring')
rep(p, '    const/16 v5, 0xb4\n', '    const/16 v5, 0x96\n', tag='121-3 fade 180')
rep(p, '    const/16 v3, 0xdc\n', '    const/16 v3, 0xb4\n', tag='121-3 fade 220')
LOG.append('OK 121 vc26 hooks applied')
exec(open(os.path.join(B, "patch122d.py")).read())
