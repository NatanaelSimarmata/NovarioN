#!/usr/bin/env python3
"""NovarioN qa150 access check (added after 1.12 vc49 IllegalAccessError crash).
Every reference from smali OUTSIDE com/novarion/app/nv to a class/method/field/constructor
INSIDE com/novarion/app/nv must resolve to a PUBLIC class + PUBLIC member (ART enforces
package access across packages; javac-only compile of nv/ never sees the smali callers).
Usage: access_check.py [work_dir]   (default: work/ of this build tree, after build105.sh)
Exit 1 and list violations if any. Members are resolved up the superclass chain."""
import os, re, sys

W = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'work')
NV = 'Lcom/novarion/app/nv/'
classes = {}   # desc -> dict(flags, super, methods{name+proto:flags}, fields{name:flags})
srcs = []      # (desc, path) for non-nv classes

cls_re = re.compile(r'^\.class\s+(.*?)\s*(L[^;\s]+;)\s*$')
sup_re = re.compile(r'^\.super\s+(L[^;\s]+;)')
met_re = re.compile(r'^\.method\s+(.*?)\s*([^\s(]+)(\(.*)$')
fld_re = re.compile(r'^\.field\s+(.*?)\s*([^\s:]+):')

for d in sorted(os.listdir(W)):
    if not d.startswith('smali'): continue
    for root, _, files in os.walk(os.path.join(W, d)):
        for f in files:
            if not f.endswith('.smali'): continue
            p = os.path.join(root, f)
            with open(p, encoding='utf-8', errors='replace') as fh:
                first = True; info = None
                for line in fh:
                    s = line.strip()
                    if first:
                        m = cls_re.match(s)
                        if not m: continue
                        first = False
                        desc = m.group(2)
                        info = dict(flags=m.group(1).split(), super=None, methods={}, fields={}, path=p)
                        classes[desc] = info
                        if not desc.startswith(NV):
                            srcs.append((desc, p))
                        continue
                    if s.startswith('.super'):
                        m = sup_re.match(s); info['super'] = m.group(1) if m else None
                    elif s.startswith('.method'):
                        m = met_re.match(s)
                        if m: info['methods'][m.group(2) + m.group(3)] = m.group(1).split()
                    elif s.startswith('.field'):
                        m = fld_re.match(s)
                        if m: info['fields'][m.group(2)] = m.group(1).split()

ref_m = re.compile(r'(Lcom/novarion/app/nv/[^;\s]+;)->([^\s(:]+)(\([^)]*\)\S+)')
ref_f = re.compile(r'(Lcom/novarion/app/nv/[^;\s]+;)->([^\s(:]+):(\S+)')
ref_c = re.compile(r'(?:new-instance|const-class|check-cast|instance-of|new-array|filled-new-array)\b.*?(\[*Lcom/novarion/app/nv/[^;\s]+;)')

def resolve(desc, key, kind):
    seen = 0
    while desc in classes and seen < 50:
        tbl = classes[desc]['methods' if kind == 'm' else 'fields']
        if key in tbl: return desc, tbl[key]
        desc = classes[desc]['super']; seen += 1
    return None, None

viol = {}
def add(cls, what, where):
    viol.setdefault((cls, what), set()).add(where)

for desc, p in srcs:
    with open(p, encoding='utf-8', errors='replace') as fh:
        txt = fh.read()
    if NV not in txt: continue
    where = desc
    for m in ref_m.finditer(txt):
        c, n, pr = m.group(1), m.group(2), m.group(3)
        if c not in classes: add(c, 'MISSING CLASS', where); continue
        if 'public' not in classes[c]['flags']: add(c, 'class not public', where)
        owner, fl = resolve(c, n + pr, 'm')
        if owner is None: add(c, f'method {n}{pr} NOT FOUND', where)
        elif 'public' not in fl: add(owner, f'method {n}{pr} not public ({" ".join(fl)})', where)
    for m in ref_f.finditer(txt):
        c, n = m.group(1), m.group(2)
        if c not in classes: add(c, 'MISSING CLASS', where); continue
        if 'public' not in classes[c]['flags']: add(c, 'class not public', where)
        owner, fl = resolve(c, n, 'f')
        if owner is None: add(c, f'field {n} NOT FOUND', where)
        elif 'public' not in fl: add(owner, f'field {n} not public ({" ".join(fl)})', where)
    for m in ref_c.finditer(txt):
        c = m.group(1).lstrip('[')
        if c not in classes: add(c, 'MISSING CLASS', where); continue
        if 'public' not in classes[c]['flags']: add(c, 'class not public', where)

# ---- pass 2: nv code -> app classes in OTHER packages (cp.jar stubs may hide package-private access)
def pkg(d): return d[:d.rfind('/')]
ref_any_m = re.compile(r'(L[^;\s]+;)->([^\s(:]+)(\([^)]*\)\S+)')
ref_any_f = re.compile(r'(L[^;\s]+;)->([^\s(:]+):(\S+)')
ref_any_c = re.compile(r'(?:new-instance|const-class|check-cast|instance-of)\s+\S+,\s*(L[^;\s]+;)')
def ok(fl, caller, owner):
    if 'public' in fl: return True
    if 'private' in fl: return False
    if 'protected' in fl:  # allowed only from a subclass
        d = caller
        for _ in range(50):
            d = classes.get(d, {}).get('super')
            if d is None: return False
            if d == owner: return True
        return False
    return pkg(caller) == pkg(owner)
for desc, info in list(classes.items()):
    if not desc.startswith(NV): continue
    with open(info['path'], encoding='utf-8', errors='replace') as fh: txt = fh.read()
    outer = desc.split('$')[0]
    for rx, kind in ((ref_any_m, 'm'), (ref_any_f, 'f')):
        for m in rx.finditer(txt):
            c = m.group(1)
            if c.startswith(NV) or c not in classes: continue
            if pkg(c) == pkg(desc): continue
            if 'public' not in classes[c]['flags'] and not ok(classes[c]['flags'], desc, c):
                add(c, 'class not accessible from nv', desc)
            key = m.group(2) + m.group(3) if kind == 'm' else m.group(2)
            owner, fl = resolve(c, key, kind)
            if owner and not ok(fl, desc, owner):
                add(owner, f'{"method" if kind=="m" else "field"} {key} not accessible ({" ".join(fl)}) from nv', desc)
    for m in ref_any_c.finditer(txt):
        c = m.group(1)
        if c.startswith(NV) or c not in classes or pkg(c) == pkg(desc): continue
        if 'public' not in classes[c]['flags']: add(c, 'class not public (used by nv)', desc)

nv_n = sum(1 for k in classes if k.startswith(NV))
print(f'access_check: {len(classes)} classes scanned, {nv_n} nv classes, {len(srcs)} non-nv classes')
for (c, w), ws in sorted(viol.items()):
    print(f'VIOLATION {c} : {w}  <- {", ".join(sorted(ws)[:4])}{" ..." if len(ws) > 4 else ""}')
print(f'access_check: {len(viol)} violation(s)')
sys.exit(1 if viol else 0)
