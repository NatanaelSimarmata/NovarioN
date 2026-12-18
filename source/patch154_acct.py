# NovarioN 1.23 r3 (vc23 fix build 3) — worker "acct" (exec'd from patch137.py; helpers rd/wr/smali/LOG from patch105.py)
# Item 6: base NvFb.auth() signed up a NEW anonymous Firebase uid whenever the refresh-token call failed for ANY reason
# (timeout / no network / 5xx / 429 ...), overwriting the Google session (uid + rt) -> Nv143Ac.audit S_STALE -> nv113_gmail
# removed -> 'Masuk untuk melanjutkan' gate. NvFb.auth() now delegates to Nv154Acct.auth() (same contract: uid or null).

def _a154_fail(msg):
    raise Exception('patch154_acct: ' + msg)

_a154_p = smali('com/novarion/app/nv/NvFb')
_a154_s = rd(_a154_p)
_a154_head = '.method static auth()Ljava/lang/String;\n'
if _a154_s.count(_a154_head) != 1:
    _a154_fail('NvFb.auth() header not found (count %d)' % _a154_s.count(_a154_head))
if 'Nv154Acct;->auth()' in _a154_s:
    _a154_fail('NvFb.auth already patched')
_a154_i = _a154_s.index(_a154_head)
_a154_j = _a154_s.index('.end method', _a154_i)
_a154_body = _a154_s[_a154_i:_a154_j]
# sanity: this must be the base auth (refresh + signUp), nothing else
for _a154_need in ('grant_type=refresh_token&refresh_token=', 'accounts:signUp', '"rt"', '"uid"'):
    if _a154_need not in _a154_body:
        _a154_fail('NvFb.auth() body changed (missing %s)' % _a154_need)
_a154_new = ('.method static auth()Ljava/lang/String;\n'
             '    .locals 1\n\n'
             '    invoke-static {}, Lcom/novarion/app/nv/Nv154Acct;->auth()Ljava/lang/String;\n\n'
             '    move-result-object v0\n\n'
             '    return-object v0\n')
_a154_s = _a154_s[:_a154_i] + _a154_new + _a154_s[_a154_j:]
wr(_a154_p, _a154_s)
LOG.append('OK 154-acct NvFb.auth -> Nv154Acct.auth (no anonymous signUp over a Google session, transient refresh failures keep the session)')
