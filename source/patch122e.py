


import os, shutil

mf = os.path.join(W, 'AndroidManifest.xml')
s = rd(mf)
_svc = '<service android:exported="false" android:name="com.novarion.app.nv.NvMixJob"'
assert s.count(_svc) == 1, 'NvMixJob service anchor'
assert 'Nv131AiSvc' not in s
s = s.replace(_svc, '<service android:exported="false" android:name="com.novarion.app.nv.Nv131AiSvc" android:process=":nvai"/>\n        ' + _svc, 1)
wr(mf, s); LOG.append('OK 122e-1 manifest: Nv131AiSvc (:nvai)')


for a in ('README-AI.txt', 'LICENSE-scnet.txt', 'LICENSE-onnxruntime.txt', 'ThirdPartyNotices-onnxruntime.txt'):
    assert os.path.exists(os.path.join(W, 'assets', 'nv131', a)), a
for a in ('spleeter_vocals.fp16.onnx', 'spleeter_accompaniment.fp16.onnx'):
    assert not os.path.exists(os.path.join(W, 'assets', 'nv131', a)), a
for abi in os.listdir(os.path.join(W, 'lib')):
    assert not os.path.exists(os.path.join(W, 'lib', abi, 'libonnxruntime.so')), abi
LOG.append('OK 132-1 no ORT libs / no model in the APK; AI licences in assets/nv131')


pe = os.path.join(W, 'smali', 'com', 'metrolist', 'music', 'poster', 'PosterEntryKt.smali')
s = rd(pe)
_a = s.index('.method public static final posterMenuItem(Lkotlin/jvm/functions/Function0;)Lcom/metrolist/music/ui/component/Material3MenuItemData;')
_b = s.index('.end method', _a)
s = s[:_a] + '.method public static final posterMenuItem(Lkotlin/jvm/functions/Function0;)Lcom/metrolist/music/ui/component/Material3MenuItemData;\n    .locals 1\n\n    const/4 v0, 0x0\n\n    return-object v0\n' + s[_b:]
wr(pe, s); LOG.append('OK 122e-8 posterMenuItem -> null (album / playlist menus)')


exec(open(os.path.join(B, 'patch132.py')).read())
