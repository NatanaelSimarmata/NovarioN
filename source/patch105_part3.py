# NovarioN 1.05 build 2 (vc7) patcher, part 3 (exec'd at the end of patch105_part2.py; shares helpers/state)

# ---------------------------------------------------------------- T1/T3 widget vanishes when dropped (ROOT CAUSE)
# Android 12+ reads res/xml-v31/novarion_widget_*.xml, which build 1 never patched: it still pointed android:configure
# at the removed NovarionWidgetConfigActivity (+ old aw_flex initialLayout). The launcher starts that activity when the
# widget is dropped, it doesn't exist -> the launcher deletes the widget at once.
WMAP3 = {'info': 'wide', 'square': 'square', 'strip': 'strip', 'tall': 'tall', 'tiny': 'tiny'}
for xn, lay in WMAP3.items():
    xp = os.path.join(W, 'res/xml-v31/novarion_widget_%s.xml' % xn)
    rep(xp, ' android:configure="com.metrolist.music.widget.NovarionWidgetConfigActivity"', '', tag='T3b v31 configure ' + xn)
    rep(xp, ' android:widgetFeatures="reconfigurable"', '', tag='T3b v31 reconfigurable ' + xn)
    rep(xp, 'android:initialLayout="@layout/aw_flex"', 'android:initialLayout="@layout/nv105_init_%s"' % lay, tag='T1b v31 initialLayout ' + xn)
# every provider xml (all API levels) must now be free of the old config activity
for d in glob.glob(os.path.join(W, 'res', 'xml*')):
    for f in glob.glob(os.path.join(d, 'novarion_widget_*.xml')):
        assert 'NovarionWidgetConfigActivity' not in rd(f), f
        assert 'aw_flex' not in rd(f), f
LOG.append('OK T3b no provider xml references the removed config activity')

# safety net for launchers that cached the 1.04 provider info: the old activity name now resolves to an invisible
# activity that accepts the widget (RESULT_OK) and finishes immediately.
mf3 = os.path.join(W, 'AndroidManifest.xml')
s = rd(mf3)
assert 'NovarionWidgetConfigActivity' not in s
anchor = '        <receiver android:exported="true" android:label="@string/aw_name_wide" android:name="com.metrolist.music.widget.NovarionWidgetReceiver">'
assert s.count(anchor) == 1
alias = ('        <activity android:excludeFromRecents="true" android:exported="true" android:name="com.novarion.app.nv.Nv105WidgetOk" '
         'android:noHistory="true" android:theme="@android:style/Theme.Translucent.NoTitleBar"/>\n'
         '        <activity-alias android:exported="true" android:name="com.metrolist.music.widget.NovarionWidgetConfigActivity" '
         'android:targetActivity="com.novarion.app.nv.Nv105WidgetOk">\n'
         '            <intent-filter>\n'
         '                <action android:name="android.appwidget.action.APPWIDGET_CONFIGURE"/>\n'
         '            </intent-filter>\n'
         '        </activity-alias>\n')
s = s.replace(anchor, alias + anchor)
wr(mf3, s); LOG.append('OK T3b invisible stand-in for cached old config activity')

# ---------------------------------------------------------------- T5 New releases ("Rilis baru") filter
p = smali('com/metrolist/innertube/pages/ExplorePage')
rep(p, '    iput-object p1, p0, Lcom/metrolist/innertube/pages/ExplorePage;->newReleaseAlbums:Ljava/util/List;\n',
    '    invoke-static {p1}, Lcom/novarion/app/nv/Nv105Home;->newReleases(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object p1\n\n'
    '    iput-object p1, p0, Lcom/metrolist/innertube/pages/ExplorePage;->newReleaseAlbums:Ljava/util/List;\n', tag='T5b ExplorePage new releases filter')

# ---------------------------------------------------------------- vc8 T5: HomePage hook gets chips (null = continuation page)
p = smali('com/metrolist/innertube/pages/HomePage')
rep(p, '    invoke-static {p2}, Lcom/novarion/app/nv/Nv105Home;->sections(Ljava/util/List;)Ljava/util/List;\n',
    '    invoke-static {p1, p2}, Lcom/novarion/app/nv/Nv105Home;->sections2(Ljava/util/List;Ljava/util/List;)Ljava/util/List;\n',
    tag='vc8 T5 HomePage hook -> sections2(chips, sections)')

# 1.06
exec(open(os.path.join(B, "patch106.py")).read())
