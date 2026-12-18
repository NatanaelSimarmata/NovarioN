# NovarioN 1.22 vc30 smali hooks — exec'd from the end of patch121.py (same globals: smali, rd, wr, rep, replace_method, LOG, W, B)
# task 8: no username / no name step. NvName.get() now returns the typed name or "Pengguna <ID>" (Nv122Id.shown()),
# so the login gate (NvGate.tick), NvName.wrap and every old caller never ask for a name and always get a non-empty one.
p = smali('com/novarion/app/nv/NvName')
replace_method(p, 'public static get()Ljava/lang/String;',
               '    .locals 1\n\n    invoke-static {}, Lcom/novarion/app/nv/Nv122Id;->shown()Ljava/lang/String;\n\n    move-result-object v0\n\n    return-object v0',
               tag='122d-8 NvName.get')
LOG.append('OK 122d vc30 hooks applied')

exec(open(os.path.join(B, "patch122e.py")).read())   # 1.22 vc31
