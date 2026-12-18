#!/bin/bash
# Build NovarioN 1.21 vc21 (286-290: login Custom Tab, volume, Back, lirik Clasic, BTC) (Nova 2026-12-16 22:53: versi jadi 1.17, tidak masalah uninstall, file 1.17.apk)
# from pristine apktool decode (dec/) + patch105.py + java/ sources.
# NOTE (source package): paths B=, ~/workspace/tools/env.sh, cp.jar, lib144/, lib149/,
# dec/ and the signing key are build-machine inputs NOT included in this package; see README.md.
set -euo pipefail
. ~/workspace/tools/env.sh
B=~/workspace/novarion-work/build-1.39
cd $B
rm -rf work out
mkdir -p out/classes
echo "[1] patch"
python3 patch105.py
echo "[2] javac"
python3 qa152/gen_textclasses.py
if [ -d java ] && [ -n "$(find java -name '*.java')" ]; then
  javac -nowarn -source 8 -target 8 -encoding UTF-8 -cp "$AJAR:$B/cp.jar$(for j in lib149/*.jar; do [ -e "$j" ] && printf ':%s' "$B/$j"; done)" -d out/classes $(find java lib144/stub -name '*.java') > out/javac.log 2>&1 || { grep -v "warning\|^Note:" out/javac.log; echo "javac failed"; exit 1; }
  test -n "$(find out/classes -name '*.class')" || { echo "javac failed"; exit 1; }
  ( cd out/classes && jar cf ../nv105.jar . )
  echo "[3] d8"
  d8 --min-api 26 --release --lib "$AJAR" --classpath "$B/cp.jar" --output out out/nv105.jar lib144/x/integrity-1.6.0.jar lib144/x/play-services-basement-18.9.0.jar lib144/x/play-services-tasks-18.2.0.jar lib144/x/core-common-2.0.4.jar $(ls lib149/*.jar 2>/dev/null)
  test ! -e out/classes3.dex || { echo "d8 produced classes3.dex (not handled)"; exit 1; }
  echo "[4] baksmali"
  java -jar ~/workspace/tools/baksmali.jar d out/classes.dex -o work/smali_classes5
  if [ -e out/classes2.dex ]; then java -jar ~/workspace/tools/baksmali.jar d out/classes2.dex -o work/smali_classes6; fi
fi
sed -i 's/versionCode: 5/versionCode: 20/; s/versionName: 1.04/versionName: 1.20/' work/apktool.yml
if [ -d lib149/so ]; then for a in arm64-v8a armeabi-v7a x86 x86_64; do [ -d lib149/so/$a ] && mkdir -p work/lib/$a && cp lib149/so/$a/*.so work/lib/$a/ 2>/dev/null || true; done; fi
python3 - <<'PY'
import os,glob
y=open('work/apktool.yml').read()
add=[f"- lib/{a}/{os.path.basename(f)}" for a in ['arm64-v8a','armeabi-v7a','x86','x86_64'] for f in glob.glob(f'lib149/so/{a}/*.so')]
add=[x for x in add if x not in y]
if add:
    y=y.replace('doNotCompress:\n','doNotCompress:\n'+'\n'.join(add)+'\n',1); open('work/apktool.yml','w').write(y)
PY
# 249/266 (1.38): Steam Audio "Amura" libnva3d saja di APK; libphonon.so TIDAK
# dibundel lagi (diunduh terpisah per ABI, aset ~/workspace/tools/amura264/).
if [ -d lib249/so ]; then for a in arm64-v8a armeabi-v7a x86 x86_64; do [ -d lib249/so/$a ] && mkdir -p work/lib/$a && cp lib249/so/$a/libnva3d.so work/lib/$a/ 2>/dev/null || true; done; fi
rm -f work/lib/*/libphonon.so
python3 - <<'PYEOF'
import os,glob
y=open('work/apktool.yml').read()
y='\n'.join(l for l in y.split('\n') if 'libphonon' not in l)
add=[f"- lib/{a}/libnva3d.so" for a in ['arm64-v8a','armeabi-v7a','x86','x86_64'] if os.path.exists(f'lib249/so/{a}/libnva3d.so')]
add=[x for x in add if x not in y]
if add:
    y=y.replace('doNotCompress:\n','doNotCompress:\n'+'\n'.join(add)+'\n',1)
open('work/apktool.yml','w').write(y)
PYEOF
if find work/lib -name 'libphonon.so' 2>/dev/null | grep -q .; then echo "ERROR: libphonon.so masih di work/lib"; exit 1; fi
echo "[4b] rebrand151 (com.metrolist -> com.novarion)"
python3 rebrand151.py work
echo "[5] apktool b"
java -Xmx3g -jar ~/workspace/tools/apktool.jar b work -o out/unsigned.apk >out/apktool.log 2>&1 || { tail -40 out/apktool.log; exit 1; }
echo "[6] zipalign+sign"
zipalign -P 16 -f 4 out/unsigned.apk out/aligned.apk
# REDACTED for source publication: signing keystore is NOT included.
# Set NOVARION_KEYSTORE / NOVARION_KEY_ALIAS / NOVARION_KS_PASS_FILE to your own key.
: "${NOVARION_KEYSTORE:?set NOVARION_KEYSTORE to your keystore path}"
apksigner sign --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --ks "$NOVARION_KEYSTORE" --ks-key-alias "${NOVARION_KEY_ALIAS:-novarion}" \
  --ks-pass "file:${NOVARION_KS_PASS_FILE:?set NOVARION_KS_PASS_FILE}" \
  --out out/NovarioN-1.20.apk out/aligned.apk
apksigner verify --print-certs out/NovarioN-1.20.apk | grep SHA-256
ls -la out/NovarioN-1.20.apk
