# NovarioN 1.00 vc37 — area "guest" (task 5 Masuk sebagai tamu + task 6 official Google logo).
# Everything is in our own Java (Nv137Guest.java + marked "// 1.00 vc37 guest" lines in Nv105Welcome / Nv116 / Nv113Glink /
# Nv113 / Nv113Page / Nv113ChatAct / Nv112Akun / Nv112Friends / Nv132ChatUi). No smali edit is needed; this file only
# asserts that the original welcome screen still calls our Java welcome (Nv105Welcome.content), which hosts the buttons.
_g137 = rd(smali('com/metrolist/music/ui/component/WelcomeScreenKt'))
assert 'Lcom/novarion/app/nv/Nv105Welcome;->content' in _g137, 'guest: WelcomeScreenKt no longer calls Nv105Welcome.content'
LOG.append('137 guest: welcome hook present (Java only, no smali change)')
