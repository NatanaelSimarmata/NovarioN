# NovarioN 1.02 vc39 task 4 (worker "social"): real profile photo in Dengar Bersama 'Pengguna tersambung'.
# ListenTogetherScreenKt.UserAvatar(UserInfo, isMe, ?, onClick): Box { Surface(56 dp circle, initial letter) ; crown Surface (host) }.
# The FIRST Surface (the circle) is replaced by Nv139Peer.circle (same signature: one replace group + AndroidView with the
# same 56 dp modifier + requiredSize 96x72 so the Ultimate Supporter gold frame fits). Right before it
# Nv139Peer.cur(v1 = UserInfo, v2 = isMe) hands over who is drawn. Crown Surface, name, Host/Kamu labels untouched.
p = smali('com/metrolist/music/ui/screens/ListenTogetherScreenKt')
_s = rd(p)
assert 'Nv139Peer' not in _s, '139-social already patched'
_sig = 'public static final UserAvatar(Lcom/metrolist/music/listentogether/proto/Listentogether$UserInfo;ZZLkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V'
_i, _j = method_span(_s, _sig)
_body = _s[_i:_j]
_surf = '    invoke-static/range {v3 .. v15}, Landroidx/compose/material3/SurfaceKt;->Surface-T9BRK9s(Landroidx/compose/ui/Modifier;Landroidx/compose/ui/graphics/Shape;JJFFLandroidx/compose/foundation/BorderStroke;Landroidx/compose/runtime/internal/ComposableLambdaImpl;Landroidx/compose/runtime/Composer;II)V\n'
assert _body.count(_surf) == 2, '139-social: expected 2 Surface calls in UserAvatar (circle + crown)'
_k = _body.index(_surf)
_lam = '    invoke-direct {v7, v1, v2, v3}, Lkotlin/text/StringsKt__StringsKt$$ExternalSyntheticLambda1;-><init>(Ljava/lang/Object;ZB)V\n'
_l = _body.find(_lam)
assert 0 <= _l < _k, '139-social: circle content lambda (initial letter) before the first Surface'
assert _body[:_l].count('move-object/from16 v1, p0\n') == 1 and _body[:_l].count('move/from16 v2, p1\n') == 1, '139-social: v1 = UserInfo, v2 = isMe'
_mid = _body[_l + len(_lam):_k]
assert not re.search(r'^\s*\S+\s+v[12],', _mid, re.M), '139-social: v1/v2 overwritten before the circle Surface'
assert 'CircleShape' in _body[:_k] and '0x42600000' in _body[:_k], '139-social: 56 dp circle'
_new = ('    invoke-static {v1, v2}, Lcom/novarion/app/nv/Nv139Peer;->cur(Lcom/metrolist/music/listentogether/proto/Listentogether$UserInfo;Z)V\n\n'
        '    invoke-static/range {v3 .. v15}, Lcom/novarion/app/nv/Nv139Peer;->circle(Landroidx/compose/ui/Modifier;Landroidx/compose/ui/graphics/Shape;JJFFLandroidx/compose/foundation/BorderStroke;Landroidx/compose/runtime/internal/ComposableLambdaImpl;Landroidx/compose/runtime/Composer;II)V\n')
_body = _body[:_k] + _new + _body[_k + len(_surf):]
_s = _s[:_i] + _body + _s[_j:]
wr(p, _s)
LOG.append('OK 139-social: UserAvatar circle -> Nv139Peer.circle (photo / White Holes / gold frame), crown kept')
