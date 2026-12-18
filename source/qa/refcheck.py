#!/usr/bin/env python3
"""1.08 sanity check: every field/method reference to an app class (com/metrolist/*, com/novarion/*) in the patched
smali tree must resolve to a declaration in that class, its app superclasses or app interfaces.
(Catches R8-stripped members like LyricsPosition.CENTER that patches start referencing.)
Usage: refcheck.py <work-dir>"""
import os, re, sys, glob

W = sys.argv[1]
APP = ('Lcom/metrolist/', 'Lcom/novarion/')
cls = {}  # name -> dict(super, ifaces, fields set(name:type), methods set(name(sig)ret))
for f in glob.glob(os.path.join(W, 'smali*', '**', '*.smali'), recursive=True):
    with open(f, encoding='utf-8', errors='replace') as fh:
        s = fh.read()
    m = re.search(r'^\.class [^\n]*?(L[^;\s]+;)', s, re.M)
    if not m: continue
    name = m.group(1)
    sup = re.search(r'^\.super (L[^;]+;)', s, re.M)
    ifs = re.findall(r'^\.implements (L[^;]+;)', s, re.M)
    fields = set(re.findall(r'^\.field [^\n]*?([\w$\-]+:\S+?)(?:\s*=.*)?$', s, re.M))
    methods = set(re.findall(r'^\.method [^\n]*?([\w$<>\-]+\([^)]*\)\S+)$', s, re.M))
    cls[name] = dict(sup=sup.group(1) if sup else None, ifs=ifs, f=fields, m=methods, file=f)

def has(c, kind, member, seen=None):
    """True = declared in app chain; None = chain leaves the tree (framework parent, can't tell); False = missing."""
    seen = seen if seen is not None else set()
    if c in seen: return False
    seen.add(c)
    d = cls.get(c)
    if d is None:
        return None
    if member in d[kind]: return True
    unknown = False
    for p in ([d['sup']] if d['sup'] else []) + d['ifs']:
        r = has(p, kind, member, seen)
        if r: return True
        if r is None: unknown = True
    # fields are practically never inherited from framework classes -> unresolved field = missing
    if unknown and kind == 'm': return None
    return False

ref = re.compile(r'(L(?:com/metrolist|com/novarion)/[^;\s]+;)->([\w$<>\-]+)(\([^)]*\)\S+|:\S+)')
bad = []
for name, d in cls.items():
    with open(d['file'], encoding='utf-8', errors='replace') as fh:
        for ln, line in enumerate(fh, 1):
            if line.lstrip().startswith(('#', '.field', '.method')): continue
            for m in ref.finditer(line):
                c, n, rest = m.groups()
                if rest.startswith(':'):
                    kind, member = 'f', n + rest
                else:
                    kind, member = 'm', n + rest
                if c not in cls:
                    bad.append((d['file'], ln, 'missing class', c + '->' + member)); continue
                if has(c, kind, member) is False:
                    bad.append((d['file'], ln, 'missing ' + ('field' if kind == 'f' else 'method'), c + '->' + member))
print('classes scanned:', len(cls))
print('unresolved app references:', len(bad))
for b in bad[:200]:
    print('%s:%d  %s  %s' % (os.path.relpath(b[0], W), b[1], b[2], b[3]))
