


_g137 = rd(smali('com/metrolist/music/ui/component/WelcomeScreenKt'))
assert 'Lcom/novarion/app/nv/Nv105Welcome;->content' in _g137, 'guest: WelcomeScreenKt no longer calls Nv105Welcome.content'
LOG.append('137 guest: welcome hook present (Java only, no smali change)')
