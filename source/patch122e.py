# NovarioN 1.22 vc31 hooks — exec'd from the end of patch122d.py (same globals: smali, rd, wr, rep, LOG, W, B)
# task 1: on-device AI vocal separation.
#  - service Nv131AiSvc in its OWN process ":nvai" (not exported, no permission, no foreground type) -> a crash there can't kill NovarioN
#  - ONNX Runtime 1.32.0 native libs (arm64-v8a only) stored uncompressed (extractNativeLibs=false, like the existing libs)
#  - the ai.onnxruntime Java classes are dexed together with java/ (build105.sh); its telemetry provider / INTERNET entry are NOT merged
import os, shutil

mf = os.path.join(W, 'AndroidManifest.xml')
s = rd(mf)
_svc = '<service android:exported="false" android:name="com.novarion.app.nv.NvMixJob"'
assert s.count(_svc) == 1, 'NvMixJob service anchor'
assert 'Nv131AiSvc' not in s
s = s.replace(_svc, '<service android:exported="false" android:name="com.novarion.app.nv.Nv131AiSvc" android:process=":nvai"/>\n        ' + _svc, 1)
wr(mf, s); LOG.append('OK 122e-1 manifest: Nv131AiSvc (:nvai)')

# 1.22 vc32 task 1: ONNX Runtime + model are NOT in the APK any more (downloadable AI pack, Nv132Pack); only licences/notices stay
for a in ('README-AI.txt', 'LICENSE-scnet.txt', 'LICENSE-onnxruntime.txt', 'ThirdPartyNotices-onnxruntime.txt'):
    assert os.path.exists(os.path.join(W, 'assets', 'nv131', a)), a
for a in ('spleeter_vocals.fp16.onnx', 'spleeter_accompaniment.fp16.onnx'):
    assert not os.path.exists(os.path.join(W, 'assets', 'nv131', a)), a
for abi in os.listdir(os.path.join(W, 'lib')):
    assert not os.path.exists(os.path.join(W, 'lib', abi, 'libonnxruntime.so')), abi
LOG.append('OK 132-1 no ORT libs / no model in the APK; AI licences in assets/nv131')

# task 8: every "Buat poster" entry point is removed. Metrolist's album / playlist menus build their poster row with
# PosterEntryKt.posterMenuItem(); returning null drops the row (all callers already pass it through filterNotNull and
# use null when the poster is unavailable). The poster screen itself stays in the dex (the new Poster can open it as
# "Alat lanjutan"); Recap / Runtutan share images are untouched.
pe = os.path.join(W, 'smali', 'com', 'metrolist', 'music', 'poster', 'PosterEntryKt.smali')
s = rd(pe)
_a = s.index('.method public static final posterMenuItem(Lkotlin/jvm/functions/Function0;)Lcom/metrolist/music/ui/component/Material3MenuItemData;')
_b = s.index('.end method', _a)
s = s[:_a] + '.method public static final posterMenuItem(Lkotlin/jvm/functions/Function0;)Lcom/metrolist/music/ui/component/Material3MenuItemData;\n    .locals 1\n\n    const/4 v0, 0x0\n\n    return-object v0\n' + s[_b:]
wr(pe, s); LOG.append('OK 122e-8 posterMenuItem -> null (album / playlist menus)')

# 1.22 vc32 hooks
exec(open(os.path.join(B, 'patch132.py')).read())
