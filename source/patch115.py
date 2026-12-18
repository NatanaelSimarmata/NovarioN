# NovarioN 1.15 (vc18) smali hooks — exec'd from the end of patch114.py (same globals: smali, rd, wr, rep, method_span, LOG, W, B)
#  (1) NvFb.readConfig() -> Nv115.readConfig()  (gate config/app2 + admin/{userId} + private/{userId})
#  (2) name dialog notice: name, device and Google email (if linked) are sent to the developer (7 languages)
import re

# ---------------------------------------------------------------- (1) gate
p = smali('com/novarion/app/nv/NvFb')
s = rd(p)
i, j = method_span(s, 'static readConfig()V')
j = j + len('.end method\n')
new = ('.method static readConfig()V\n    .locals 0\n\n'
       '    invoke-static {}, Lcom/novarion/app/nv/Nv115;->readConfig()V\n\n    return-void\n.end method\n')
s = s[:i] + new + s[j:]
assert s.count('documents/config/app"') == 0, '115-1 old config URL still used'
wr(p, s); LOG.append('OK 115-1 NvFb.readConfig -> Nv115.readConfig (config/app2)')

# ---------------------------------------------------------------- (2) notice texts
p = smali('com/novarion/app/nv/NvText')
s = rd(p)
k = s.index('const-string v7, "name_notice"')
a = s.rfind('const-string v12,', 0, k); b = s.index('invoke-static/range {v7 .. v13}', k)
seg = s[a:b]
def jesc(t):
    return ''.join(c if ord(c) < 128 else '\\u%04x' % ord(c) for c in t).replace("'", "\\'")
T = {
 'v8':  "Your name, the songs you play, your device model and your Google email (if linked) are sent to the NovarioN developer for statistics.",
 'v9':  "Nama, lagu yang kamu putar, model perangkat, dan email Google-mu (jika ditautkan) dikirim ke pengembang NovarioN untuk statistik.",
 'v10': "Votre nom, les titres écoutés, le modèle de l'appareil et votre e-mail Google (si associé) sont envoyés au développeur de NovarioN à des fins de statistiques.",
 'v11': "A neved, a lejátszott dalok, az eszközöd típusa és a Google e-mail-címed (ha összekapcsoltad) statisztikai célból a NovarioN fejlesztőjéhez kerül.",
 'v12': "名前、再生した曲、端末のモデル、Google のメールアドレス(連携している場合)が統計のため NovarioN の開発者に送信されます。",
 'v13': "你的名字、播放的歌曲、裝置型號同 Google 電郵(如已連結)會傳送給 NovarioN 開發者作統計用途。",
}
for reg, txt in T.items():
    seg, n = re.subn(r'const-string %s, "(?:[^"\\]|\\.)*"' % reg, lambda m, r=reg, t=txt: 'const-string %s, "%s"' % (r, jesc(t)), seg, count=1)
    assert n == 1, ('115-2', reg)
s = s[:a] + seg + s[b:]
wr(p, s); LOG.append('OK 115-2 name_notice: device + Google email notice (7 languages)')


# ---------------------------------------------------------------- chain: 1.16
exec(open(os.path.join(B, "patch116.py")).read())
