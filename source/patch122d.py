


p = smali('com/novarion/app/nv/NvName')
replace_method(p, 'public static get()Ljava/lang/String;',
               '    .locals 1\n\n    invoke-static {}, Lcom/novarion/app/nv/Nv122Id;->shown()Ljava/lang/String;\n\n    move-result-object v0\n\n    return-object v0',
               tag='122d-8 NvName.get')
LOG.append('OK 122d vc30 hooks applied')

exec(open(os.path.join(B, "patch122e.py")).read())
