# NovarioN 1.23 r4 (vc23 fix build 4) — worker "nm" (exec'd from patch137.py; helpers rd/wr/smali/LOG from patch105.py)
# Item 4: strict profanity filter for names. The old base NvName name dialog (NvName.askNow, reached from NvGate) enables its
# confirm button with NvName.valid (1..30 chars) in lambda$askNow$4. Now: Nv155Name.mark(EditText) shows/clears the red
# error and Nv155Name.dialogOk(String) = old rule AND no forbidden word. (Saving still goes through Nv116.saveName ->
# Nv122Id.check, which also refuses forbidden words.) NvName.valid itself is NOT changed: Nv116.restoreFromServer uses it,
# and existing names must never be dropped/changed.

def _nm155_fail(msg):
    raise Exception('patch155_nm: ' + msg)

_nm155_p = smali('com/novarion/app/nv/NvName')
_nm155_s = rd(_nm155_p)
_nm155_head = '.method static synthetic lambda$askNow$4(Landroid/widget/EditText;Landroid/widget/Button;Landroid/widget/TextView;Landroid/content/Context;)V\n'
if _nm155_s.count(_nm155_head) != 1:
    _nm155_fail('NvName.lambda$askNow$4 header not found (count %d)' % _nm155_s.count(_nm155_head))
if 'Nv155Name;->' in _nm155_s:
    _nm155_fail('NvName already patched')
_nm155_i = _nm155_s.index(_nm155_head)
_nm155_j = _nm155_s.index('.end method', _nm155_i)
_nm155_body = _nm155_s[_nm155_i:_nm155_j]
_nm155_old_valid = '    invoke-static {p0}, Lcom/novarion/app/nv/NvName;->valid(Ljava/lang/String;)Z\n'
_nm155_old_loc = '    .locals 1\n'
if _nm155_body.count(_nm155_old_valid) != 1 or _nm155_body.count(_nm155_old_loc) != 1:
    _nm155_fail('lambda$askNow$4 body changed')
if 'Landroid/widget/Button;->setEnabled(Z)V' not in _nm155_body:
    _nm155_fail('lambda$askNow$4 has no setEnabled')
_nm155_new = _nm155_body.replace(_nm155_old_loc, _nm155_old_loc + '\n    invoke-static {p0}, Lcom/novarion/app/nv/Nv155Name;->mark(Landroid/widget/EditText;)V\n', 1)
_nm155_new = _nm155_new.replace(_nm155_old_valid, '    invoke-static {p0}, Lcom/novarion/app/nv/Nv155Name;->dialogOk(Ljava/lang/String;)Z\n', 1)
_nm155_s = _nm155_s[:_nm155_i] + _nm155_new + _nm155_s[_nm155_j:]
wr(_nm155_p, _nm155_s)
LOG.append('OK 155-nm NvName.lambda$askNow$4 -> Nv155Name.mark + Nv155Name.dialogOk (name profanity: red error + confirm disabled)')
