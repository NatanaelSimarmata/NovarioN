# NovarioN 1.15 patch201: MainActivity.dispatchKeyEvent -> Nv201Back.dispatch
# FIRST, before window/dispatcher (Nova video 2026-12-15 13:47: repeated Back
# presses, player shrank only after ~6 s). One press while the player is
# visibly expanded starts the verified collapse immediately; everything else
# falls through to super unchanged. Registered at END of patch137.py.
# Nv201Back.dispatch is PUBLIC (access_check). No Compose group touched.
_p201 = smali('com/metrolist/music/MainActivity')
_s201 = rd(_p201)
assert 'Nv201Back' not in _s201, '201 already patched'
assert 'dispatchKeyEvent' not in _s201, '201 MainActivity already has dispatchKeyEvent'
_s201 = _s201.rstrip() + '''

# 201: deterministic hardware Back for the expanded player (patch201_back_key.py)
.method public dispatchKeyEvent(Landroid/view/KeyEvent;)Z
    .locals 1

    invoke-static {p0, p1}, Lcom/novarion/app/nv/Nv201Back;->dispatch(Landroid/app/Activity;Landroid/view/KeyEvent;)Z

    move-result v0

    if-eqz v0, :nv201_super

    const/4 v0, 0x1

    return v0

    :nv201_super
    invoke-super {p0, p1}, Lcom/metrolist/music/Hilt_MainActivity;->dispatchKeyEvent(Landroid/view/KeyEvent;)Z

    move-result v0

    return v0
.end method
'''
wr(_p201, _s201)
LOG.append('OK 201 MainActivity.dispatchKeyEvent -> Nv201Back first, super fallback')
