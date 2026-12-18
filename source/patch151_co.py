


rep(smali('com/metrolist/music/utils/Updater$checkForUpdate$2'),
    '    const-string v2, "1.00"\n',
    '    invoke-static {}, Lcom/novarion/app/nv/Nv135Ver;->name()Ljava/lang/String;\n\n    move-result-object v2\n',
    tag='151 updater: compare with installed versionName')
