#!/usr/bin/env python3
"""NovarioN 1.05 patcher: copies dec/ -> work/ and applies assert-checked edits."""
import os, re, shutil, sys, glob

B = os.path.dirname(os.path.abspath(__file__))
DEC = os.path.join(B, 'dec')
W = os.path.join(B, 'work')
NV = 'Lcom/novarion/app/nv/'

if os.path.exists(W):
    shutil.rmtree(W)
shutil.copytree(DEC, W, symlinks=True)

LOG = []

def smali(rel):
    """rel like 'com/metrolist/music/Foo' -> path in whichever smali dir has it"""
    hits = glob.glob(os.path.join(W, 'smali*', rel + '.smali'))
    assert len(hits) == 1, (rel, hits)
    return hits[0]

def rd(p):
    with open(p, encoding='utf-8') as f:
        return f.read()

def wr(p, s):
    with open(p, 'w', encoding='utf-8') as f:
        f.write(s)

def rep(path, old, new, count=1, regex=False, tag=''):
    s = rd(path)
    if regex:
        n = len(re.findall(old, s, flags=re.M))
        assert n == count, f'{tag}: regex matched {n} != {count} in {path}'
        s = re.sub(old, new, s, flags=re.M)
    else:
        n = s.count(old)
        assert n == count, f'{tag}: matched {n} != {count} in {path}\n{old[:200]}'
        s = s.replace(old, new)
    wr(path, s)
    LOG.append(f'OK {tag} ({os.path.relpath(path, W)})')

def method_span(s, sig):
    i = s.find('.method ' + sig)
    assert i >= 0, sig
    j = s.find('.end method', i)
    return i, j

def prepend(path, sig, code, tag=''):
    """insert code at the start of method body (after .locals and annotations)"""
    s = rd(path)
    i, j = method_span(s, sig)
    body = s[i:j]
    lines = body.split('\n')
    k = None
    for idx, ln in enumerate(lines):
        if ln.strip().startswith('.locals') or ln.strip().startswith('.registers'):
            k = idx + 1
            break
    assert k is not None, sig
    # skip annotation/param blocks
    while True:
        t = lines[k].strip()
        if t == '' :
            k += 1; continue
        if t.startswith('.annotation') or t.startswith('.param'):
            if t.startswith('.param') and not lines[k+1].strip().startswith('.annotation'):
                k += 1; continue
            while not lines[k].strip().startswith('.end annotation') and not lines[k].strip().startswith('.end param'):
                k += 1
            k += 1
            if k < len(lines) and lines[k].strip().startswith('.end param'):
                k += 1
            continue
        break
    lines.insert(k, code)
    s = s[:i] + '\n'.join(lines) + s[j:]
    wr(path, s)
    LOG.append(f'OK {tag} prepend ({os.path.relpath(path, W)})')

def replace_method(path, sig, newbody, tag=''):
    s = rd(path)
    i, j = method_span(s, sig)
    s = s[:i] + '.method ' + sig + '\n' + newbody + '\n' + s[j:]
    wr(path, s)
    LOG.append(f'OK {tag} replace ({os.path.relpath(path, W)})')

# ---------------------------------------------------------------- init hook
p = smali('com/novarion/app/nv/NvHooks')
rep(p, '    sput-boolean v1, Lcom/novarion/app/nv/NvHooks;->done:Z\n',
       '    sput-boolean v1, Lcom/novarion/app/nv/NvHooks;->done:Z\n\n    invoke-static {p0}, Lcom/novarion/app/nv/Nv105;->init(Landroid/content/Context;)V\n',
       tag='init hook')

# ---------------------------------------------------------------- TUGAS 2: Dynamic Island
mf = os.path.join(W, 'AndroidManifest.xml')
s = rd(mf)
m = re.search(r'\n\s*<service [^>]*IslandAccessibilityService[^>]*>.*?</service>', s, flags=re.S)
assert m, 'island service'
s = s[:m.start()] + s[m.end():]
wr(mf, s); LOG.append('OK T2 manifest IslandAccessibilityService removed')
# controller never started
p = smali('com/metrolist/music/playback/MusicService')
rep(p, r'(iget-object v1, v0, Lcom/metrolist/music/playback/DynamicIslandController;->mainJob:Lkotlinx/coroutines/StandaloneCoroutine;\s*(?:\.line \d+\s*)*const/4 v12, 0x3\s*(?:\.line \d+\s*)*)if-eqz v1, :cond_6',
    r'\1goto :goto_5', regex=True, tag='T2 island controller disabled')
# settings row (Appearance > Dynamic Island) banned + gallery rows (T8) removed
p = smali('com/novarion/app/nv/Nv102')
rep(p, '    filled-new-array {v0, v1, v2}, [[Ljava/lang/String;\n',
       '    const-string v3, "com.metrolist.music.ui.screens.settings.ComposableSingletons$AppearanceSettingsKt"\n'
       '    const-string v4, "lambda$-42258397"\n'
       '    filled-new-array {v3, v4}, [Ljava/lang/String;\n'
       '    move-result-object v3\n'
       '    filled-new-array {v0, v1, v2, v3}, [[Ljava/lang/String;\n', tag='T2 ban island row')
rep(p, '.method static constructor <clinit>()V\n    .locals 4\n', '.method static constructor <clinit>()V\n    .locals 5\n', tag='T2 clinit locals')
rep(p, '    invoke-static {v0, v1}, Lcom/novarion/app/nv/NvBg;->addRows(Ljava/util/List;Ljava/lang/Object;)V\n', '', tag='T8 gallery rows removed')
# settings search index: drop island / identify entries
p = smali('com/metrolist/music/ui/screens/settings/SettingsSearchIndexKt')
rep(p, '    invoke-static {v0}, Lcom/novarion/app/nv/Nv103;->search(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object v0\n',
       '    invoke-static {v0}, Lcom/novarion/app/nv/Nv103;->search(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object v0\n\n'
       '    invoke-static {v0}, Lcom/novarion/app/nv/Nv105;->search(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object v0\n',
       tag='T2/T9 settings search filter')

# ---------------------------------------------------------------- TUGAS 3: widget settings screen
s = rd(mf)
m = re.search(r'\n\s*<activity [^>]*NovarionWidgetConfigActivity[^>]*>.*?</activity>', s, flags=re.S)
assert m, 'widget config activity'
s = s[:m.start()] + s[m.end():]
wr(mf, s); LOG.append('OK T3 manifest NovarionWidgetConfigActivity removed')
for x in ['info', 'square', 'strip', 'tall', 'tiny']:
    px = os.path.join(W, 'res/xml/novarion_widget_%s.xml' % x)
    rep(px, ' android:configure="com.metrolist.music.widget.NovarionWidgetConfigActivity"', '', tag='T3 configure ' + x)
    rep(px, ' android:widgetFeatures="reconfigurable"', '', tag='T3 reconfigurable ' + x)

# ---------------------------------------------------------------- TUGAS 6: Moods & genres off Home
p = smali('com/metrolist/music/ui/screens/HomeScreenKt$$ExternalSyntheticLambda65')
rep(p, '    :cond_35\n    iget-object v4, v0, Lcom/metrolist/music/ui/screens/HomeScreenKt$$ExternalSyntheticLambda65;->f$42:Landroidx/compose/runtime/MutableState;\n',
       '    :cond_35\n    goto :cond_34\n\n    iget-object v4, v0, Lcom/metrolist/music/ui/screens/HomeScreenKt$$ExternalSyntheticLambda65;->f$42:Landroidx/compose/runtime/MutableState;\n',
       tag='T6 skip mood_and_genres on Home')

# ---------------------------------------------------------------- TUGAS 9: Identify a song not in settings hub
p = smali('com/metrolist/music/ui/screens/YouScreenKt')
rep(p, '    filled-new-array {v3, v4, v6}, [Lcom/metrolist/music/ui/component/Material3SettingsItem;\n',
       '    filled-new-array {v3, v6}, [Lcom/metrolist/music/ui/component/Material3SettingsItem;\n', tag='T9 recognition row removed')

# ---------------------------------------------------------------- TUGAS 7: smart downloads
p = smali('com/novarion/app/nv/NvDiscoverUi')
rep(p, r'(invoke-virtual \{v1, p0\}, Landroid/widget/TextView;->setOnClickListener\(Landroid/view/View\$OnClickListener;\)V\s*(?:\.line \d+\s*)*)invoke-virtual \{v0, v1\}, Landroid/widget/LinearLayout;->addView\(Landroid/view/View;\)V',
    r'\1', regex=True, tag='T7 Explore entry removed')
p = smali('com/novarion/app/nv/NvDl')
prepend(p, 'public static show(Landroid/content/Context;)V' if 'public static show' in rd(p) else 'static show(Landroid/content/Context;)V',
        '    invoke-static {p0}, Lcom/novarion/app/nv/Nv105Dl;->show(Landroid/content/Context;)V\n    return-void\n', tag='T7 NvDl.show -> new screen')
prepend(p, 'static synthetic lambda$apply$0()V',
        '    invoke-static {}, Lcom/novarion/app/nv/Nv105Dl;->apply()V\n    return-void\n', tag='T7 wifi via Requirements')
p = smali('com/metrolist/music/playback/DownloadUtil')
s = rd(p)
i, j = method_span(s, 'public constructor <init>(Landroid/content/Context;Lcom/metrolist/music/db/MusicDatabase;')
body = s[i:j]
assert body.count('    return-void\n') == 1
body = body.replace('    return-void\n', '    invoke-static {p0}, Lcom/novarion/app/nv/Nv105Dl;->onUtil(Lcom/metrolist/music/playback/DownloadUtil;)V\n\n    return-void\n')
wr(p, s[:i] + body + s[j:]); LOG.append('OK T7 DownloadUtil ctor hook')
p = smali('com/metrolist/music/playback/DownloadUtil$dataSourceFactory$1$playbackData$1')
rep(p, '    check-cast v4, Lcom/metrolist/music/constants/AudioQuality;\n',
       '    check-cast v4, Lcom/metrolist/music/constants/AudioQuality;\n\n    sget-object v4, Lcom/metrolist/music/constants/AudioQuality;->HIGH:Lcom/metrolist/music/constants/AudioQuality;\n',
       tag='T7 downloads always HIGH quality')

if __name__ == '__main__' and len(sys.argv) > 1 and sys.argv[1] == 'part1':
    print('\n'.join(LOG)); sys.exit(0)

exec(open(os.path.join(B, 'patch105_part2.py')).read()) if os.path.exists(os.path.join(B, 'patch105_part2.py')) else None
print('\n'.join(LOG))
