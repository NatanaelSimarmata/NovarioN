#!/usr/bin/env python3
"""NovarioN 1.22 vc22 — Rebrand A (Nova 2026-12-11 19:48): final pass on work/ (after patches + baksmali, before apktool b).
Renames the Metrolist package tree com.metrolist.* -> com.novarion.* and Metrolist-named identifiers, consistently in
smali, manifest, resources and META-INF/services. NOT touched on purpose:
  - functional URLs (github.com/MetrolistGroup/faraday, jsdelivr /gh/MetrolistGroup/...) — player decipher service
  - credit / licence text ("Metrolist" word in Lisensi & kredit, GPL-3.0 notice) — legally required
  - server-facing tokens: user agent "Metrolist/", "Metrolist:ListenTogether", "__metrolist_search_query__"
"""
import os, re, sys, shutil, glob

W = sys.argv[1] if len(sys.argv) > 1 else 'work'

# order matters: longer / specific first
TEXT = [
    ('Lcom/metrolist/', 'Lcom/novarion/'),
    ('com/metrolist/', 'com/novarion/'),
    ('com.metrolist.', 'com.novarion.'),
    ('com_github_MetrolistGroup_innertubex', 'com_github_NovarionGroup_innertubex'),
    ('comMetrolist', 'comNovarion'),
    ('MetrolistApp', 'NovarionApp'),
    ('MetrolistTheme', 'NovarionTheme'),
]
FNAME = [('MetrolistApp', 'NovarionApp'), ('MetrolistTheme', 'NovarionTheme'), ('comMetrolist', 'comNovarion'),
         ('com_github_MetrolistGroup_innertubex', 'com_github_NovarionGroup_innertubex')]
RES = [
    ('com.metrolist.', 'com.novarion.'),
    ('Theme.Metrolist', 'Theme.NovarioN'),
    ('name="listen_on_metrolist"', 'name="listen_on_novarion"'),
    ('@string/listen_on_metrolist', '@string/listen_on_novarion'),
    ('name="metrolist"', 'name="novarion_name"'),
    ('@string/metrolist"', '@string/novarion_name"'),
]

def sub(s, pairs):
    for a, b in pairs:
        s = s.replace(a, b)
    return s

stats = {'moved_dirs': 0, 'renamed_files': 0, 'smali_changed': 0, 'other_changed': 0}

# 1. move package dirs
for sd in sorted(glob.glob(os.path.join(W, 'smali*'))):
    src = os.path.join(sd, 'com', 'metrolist')
    if not os.path.isdir(src):
        continue
    dst = os.path.join(sd, 'com', 'novarion')
    os.makedirs(dst, exist_ok=True)
    for sub_ in os.listdir(src):
        d2 = os.path.join(dst, sub_)
        if os.path.exists(d2):
            sys.exit('rebrand: collision %s' % d2)
        shutil.move(os.path.join(src, sub_), d2)
        stats['moved_dirs'] += 1
    os.rmdir(src)

# 2. smali text + file names
for sd in sorted(glob.glob(os.path.join(W, 'smali*'))):
    for root, dirs, files in os.walk(sd):
        for f in files:
            if not f.endswith('.smali'):
                continue
            p = os.path.join(root, f)
            with open(p, encoding='utf-8') as fh:
                s = fh.read()
            if 'etrolist' in s:
                t = sub(s, TEXT)
                if t != s:
                    with open(p, 'w', encoding='utf-8') as fh:
                        fh.write(t)
                    stats['smali_changed'] += 1
            nf = sub(f, FNAME)
            if nf != f:
                np_ = os.path.join(root, nf)
                if os.path.exists(np_):
                    sys.exit('rebrand: file collision %s' % np_)
                os.rename(p, np_)
                stats['renamed_files'] += 1

# 3. manifest, resources, META-INF/services
others = [os.path.join(W, 'AndroidManifest.xml')]
others += glob.glob(os.path.join(W, 'res', '**', '*.xml'), recursive=True)
for base in ('META-INF/services', 'original/META-INF/services', 'unknown/META-INF/services'):
    others += glob.glob(os.path.join(W, base, '*'))
for p in others:
    if not os.path.isfile(p):
        continue
    try:
        with open(p, encoding='utf-8') as fh:
            s = fh.read()
    except UnicodeDecodeError:
        continue
    if 'etrolist' not in s:
        continue
    t = sub(s, RES + TEXT[2:3])
    if t != s:
        with open(p, 'w', encoding='utf-8') as fh:
            fh.write(t)
        stats['other_changed'] += 1

# 4. report leftovers (descriptor-like only = must be 0)
left = 0
for sd in glob.glob(os.path.join(W, 'smali*')):
    for root, dirs, files in os.walk(sd):
        if 'metrolist' in root:
            left += 1
        for f in files:
            p = os.path.join(root, f)
            with open(p, encoding='utf-8') as fh:
                s = fh.read()
            if 'Lcom/metrolist/' in s or 'com.metrolist.' in s or 'com/metrolist/' in s:
                left += 1
for p in others:
    if os.path.isfile(p):
        try:
            if 'com.metrolist.' in open(p, encoding='utf-8').read():
                left += 1
        except UnicodeDecodeError:
            pass
print('rebrand151:', stats, 'leftover_refs=%d' % left)
if left:
    sys.exit('rebrand151: leftover com.metrolist references')
