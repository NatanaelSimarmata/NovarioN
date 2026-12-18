# NovarioN 1.22 vc22 — coordinator patches (exec'd from patch137.py)
# (1) Updater: compare the GitHub latest tag with the REAL installed versionName (was hardcoded "1.00" by patch107 (g)),
#     so once Nova publishes 1.22 the app doesn't announce an "update" to itself.
rep(smali('com/metrolist/music/utils/Updater$checkForUpdate$2'),
    '    const-string v2, "1.00"\n',
    '    invoke-static {}, Lcom/novarion/app/nv/Nv135Ver;->name()Ljava/lang/String;\n\n    move-result-object v2\n',
    tag='151 updater: compare with installed versionName')
