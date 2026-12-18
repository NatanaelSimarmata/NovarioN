# NovarioN 1.00 vc37 — exec'd from the end of patch134.py (globals: smali, rd, wr, rep, prepend, replace_method, method_span, LOG, W, B, os, re).
# Main: task 1 (Pengaturan Opsi C) + task 2. Sub-files (each optional): patch137_di.py (Dynamic Island), patch137_recap.py (Recap tahunan),
# patch137_guest.py (Masuk sebagai tamu + logo Google).
for _f137 in ['patch137_set.py', 'patch137_di.py', 'patch137_recap.py', 'patch137_guest.py']:
    if os.path.exists(os.path.join(B, _f137)):
        exec(open(os.path.join(B, _f137)).read())

# 1.01 vc38: sub-files patch138_*.py (each optional)
for _f138 in ['patch138_di.py', 'patch138_queue.py', 'patch138_sin.py', 'patch138_editor.py', 'patch138_ai.py']:
    if os.path.exists(os.path.join(B, _f138)):
        exec(open(os.path.join(B, _f138)).read())

# 1.02 vc39: sub-files patch139_*.py (each optional)
for _f139 in ['patch139_set.py', 'patch139_social.py', 'patch139_guest.py', 'patch139_sync.py']:
    if os.path.exists(os.path.join(B, _f139)):
        exec(open(os.path.join(B, _f139)).read())

# 1.03 vc40: sub-files patch140_*.py (each optional)
for _f140 in ['patch140_tile.py', 'patch140_yt.py', 'patch140_player.py', 'patch140_extra.py']:
    if os.path.exists(os.path.join(B, _f140)):
        exec(open(os.path.join(B, _f140)).read())

# 1.07 vc44: optional per-worker smali patches (each file self-checks its anchors)
for _f144 in ['patch144_ac.py', 'patch144_fix.py', 'patch144_off.py', 'patch144_ai.py']:
    if os.path.exists(os.path.join(B, _f144)):
        exec(open(os.path.join(B, _f144)).read())

# 1.08 vc45: optional per-worker smali patches (each file self-checks its anchors)
for _f145 in ['patch145_di.py', 'patch145_pl.py', 'patch145_th.py', 'patch145_fx.py']:
    if os.path.exists(os.path.join(B, _f145)):
        exec(open(os.path.join(B, _f145)).read())

for _f146 in ['patch146_di.py', 'patch146_fx.py', 'patch146_th.py', 'patch146_rc.py', 'patch146_aq.py', 'patch146_ex.py']:
    if os.path.exists(os.path.join(B, _f146)):
        exec(open(os.path.join(B, _f146)).read())
for _f147 in ['patch147_di.py', 'patch147_rc.py', 'patch147_aq.py', 'patch147_ly.py', 'patch147_th.py', 'patch147_pt.py', 'patch147_st.py', 'patch147_hs.py', 'patch147_ic.py']:
    if os.path.exists(os.path.join(B, _f147)):
        exec(open(os.path.join(B, _f147)).read())
for _f148 in ['patch148_bp.py']:
    if os.path.exists(os.path.join(B, _f148)):
        exec(open(os.path.join(B, _f148)).read())
# 1.12 vc49: one patch file per area (exec'd only if present)
for _f149 in ['patch149_pfx.py', 'patch149_di.py', 'patch149_ly.py', 'patch149_acct.py', 'patch149_rc.py', 'patch149_lm.py', 'patch149_cast.py', 'patch149_mix.py', 'patch149_ff.py', 'patch149_co.py']:
    if os.path.exists(os.path.join(B, _f149)):
        exec(open(os.path.join(B, _f149)).read())
for _f151 in ['patch151_yt.py', 'patch151_usb.py', 'patch151_ly.py', 'patch151_co.py']:
    if os.path.exists(os.path.join(B, _f151)):
        exec(open(os.path.join(B, _f151)).read())
# 1.23 vc23 workers
for _f152 in ['patch152_fix.py', 'patch152_tx.py', 'patch152_set.py', 'patch152_yt.py', 'patch152_vt.py', 'patch152_r2.py', 'patch152_chat.py', 'patch152_aq.py', 'patch152_a3d.py', 'patch152_di.py', 'patch152_sync.py', 'patch152_co.py']:
    if os.path.exists(os.path.join(B, _f152)):
        exec(open(os.path.join(B, _f152)).read())
# 1.23 r2 (vc23 fix build) workers
for _f153 in ['patch153_live.py', 'patch153_aq.py', 'patch153_di.py', 'patch153_tpl.py', 'patch153_loc.py', 'patch153_acct.py', 'patch153_dl.py', 'patch153_yt.py', 'patch153_gate.py', 'patch153_art.py', 'patch153_co.py']:
    if os.path.exists(os.path.join(B, _f153)):
        exec(open(os.path.join(B, _f153)).read())
# 1.23 r3 (vc23 fix build 3) workers
for _f154 in ['patch154_live.py', 'patch154_di.py', 'patch154_yt.py', 'patch154_dif.py', 'patch154_st.py', 'patch154_acct.py', 'patch154_co.py']:
    if os.path.exists(os.path.join(B, _f154)):
        exec(open(os.path.join(B, _f154)).read())
# 1.23 r4 (vc23 fix build 4) workers
for _f155 in ['patch155_live.py', 'patch155_st.py', 'patch155_di.py', 'patch155_nm.py', 'patch155_co.py']:
    if os.path.exists(os.path.join(B, _f155)):
        exec(open(os.path.join(B, _f155)).read())
# 1.23 r5 (vc23 fix build 5) workers
for _f156 in ['patch156_acc.py', 'patch156_yt.py', 'patch156_vid.py', 'patch156_fx.py', 'patch156_ex.py', 'patch156_ps.py', 'patch156_ed.py', 'patch156_co.py']:
    if os.path.exists(os.path.join(B, _f156)):
        exec(open(os.path.join(B, _f156)).read())
# 1.23 r6 (vc23 fix build 6) workers
for _f157 in ['patch157_ps.py', 'patch157_mp.py', 'patch157_lyr.py', 'patch157_yt.py', 'patch157_set.py', 'patch157_co.py']:
    if os.path.exists(os.path.join(B, _f157)):
        exec(open(os.path.join(B, _f157)).read())

# Truth Final r7 worker patches (optional files, run last)
for _f158 in ['patch158_pip.py','patch158_ai.py','patch158_dl.py','patch158_set.py','patch158_pl.py','patch158_co.py','patch158_qs.py','patch168_qs.py']:
    if os.path.exists(os.path.join(B, _f158)):
        exec(open(os.path.join(B, _f158)).read())

# 1.23 r8 worker patches (optional files, run last)  # r8-pip
for _f159 in ['patch159_pip.py','patch159_dl.py','patch159_ai.py','patch159_set.py','patch159_pl.py','patch159_tmpl.py','patch159_qs.py','patch159_srch.py','patch159_co.py']:
    if os.path.exists(os.path.join(B, _f159)):
        exec(open(os.path.join(B, _f159)).read())

# 1.23 r9 worker patches (optional files, run last)
for _f160 in ['patch160_pip.py','patch160_ai.py','patch160_pl.py','patch160_qs.py','patch160_srch.py','patch160_set.py','patch160_lyr.py','patch160_chord.py']:
    if os.path.exists(os.path.join(B, _f160)):
        exec(open(os.path.join(B, _f160)).read())

# 1.23 r10 fix-only worker patches (optional files, run last)
for _f161 in ['patch161_pip.py','patch161_ai.py','patch161_srch.py','patch161_lyr.py','patch161_chord.py']:
    if os.path.exists(os.path.join(B, _f161)):
        exec(open(os.path.join(B, _f161)).read())

# 1.23 r11 crash-fix worker patches (optional files, run last)
for _f162 in ['patch162_chord.py']:
    if os.path.exists(os.path.join(B, _f162)):
        exec(open(os.path.join(B, _f162)).read())

# 1.23 r12 worker patches (optional files, run last)
for _f163 in ['patch163_srch.py','patch163_searchui.py']:
    if os.path.exists(os.path.join(B, _f163)):
        exec(open(os.path.join(B, _f163)).read())

# 1.23 r14 worker patches (optional files, run last)
for _f165 in ['patch165_artist.py']:
    if os.path.exists(os.path.join(B, _f165)):
        exec(open(os.path.join(B, _f165)).read())

# 1.23 r14 worker G: Now Playing header exact top-centre (optional file, run last)
for _f165np in ['patch165_nowplaying.py']:
    if os.path.exists(os.path.join(B, _f165np)):
        exec(open(os.path.join(B, _f165np)).read())

# 1.23 r14 worker J: lock-screen lyrics translation + animation (optional file, run last)
for _f165lk in ['patch165_locklyr.py']:
    if os.path.exists(os.path.join(B, _f165lk)):
        exec(open(os.path.join(B, _f165lk)).read())

# 1.23 r14 worker E: quality badge centred between elapsed/remaining (optional file, run last)
for _f165bd in ['patch165_badge.py']:
    if os.path.exists(os.path.join(B, _f165bd)):
        exec(open(os.path.join(B, _f165bd)).read())

# 1.23 r15 worker A: search UI (sticky Jelajahi remnants; FAB login gate in Java)
for _f166su in ['patch166_searchui.py']:
    if os.path.exists(os.path.join(B, _f166su)):
        exec(open(os.path.join(B, _f166su)).read())

# 1.23 r15 worker B: chord instrument switch button (guard only, no smali; run last)
for _f166ch in ['patch166_chord.py']:
    if os.path.exists(os.path.join(B, _f166ch)):
        exec(open(os.path.join(B, _f166ch)).read())

# 1.23 r15 worker D: perf / audio stutter (AudioTrack buffer clamp; run last)
for _f166pf in ['patch166_perf.py']:
    if os.path.exists(os.path.join(B, _f166pf)):
        exec(open(os.path.join(B, _f166pf)).read())

# 1.23 r15 worker C: Back shrinks full player to mini (authoritative handler in BottomSheet; run last)
for _f166bk in ['patch166_back.py']:
    if os.path.exists(os.path.join(B, _f166bk)):
        exec(open(os.path.join(B, _f166bk)).read())

# 1.23 r16 worker B: Back handler conditional on armed (registers last on expand; run last)
for _f167bk in ['patch167_back.py']:
    if os.path.exists(os.path.join(B, _f167bk)):
        exec(open(os.path.join(B, _f167bk)).read())

# 1.23 r17 worker A: Back activity callback + predictive disabled (run after patch167_back)
for _f168bk in ['patch168_back.py']:
    if os.path.exists(os.path.join(B, _f168bk)):
        exec(open(os.path.join(B, _f168bk)).read())

# 1.23 r16 worker C: sticky Search over Beranda (tab-tap unbind hook; run last)
for _f167su in ['patch167_searchui.py']:
    if os.path.exists(os.path.join(B, _f167su)):
        exec(open(os.path.join(B, _f167su)).read())

# 1.23 r17 worker C: lag regression r16 (force-check cache/backoff guard, no smali; run last)
for _f168pf in ['patch168_perf.py']:
    if os.path.exists(os.path.join(B, _f168pf)):
        exec(open(os.path.join(B, _f168pf)).read())

# 1.23 r17 worker B: ghost Search over Beranda/Jelajahi (sync teardown; run last)
for _f168su in ['patch168_searchui.py']:
    if os.path.exists(os.path.join(B, _f168su)):
        exec(open(os.path.join(B, _f168su)).read())

# 1.23 r18 worker patches (run last, after their 168 counterparts)
for _f169bk in ['patch169_back.py']:
    if os.path.exists(os.path.join(B, _f169bk)):
        exec(open(os.path.join(B, _f169bk)).read())
for _f169pf in ['patch169_perf.py']:
    if os.path.exists(os.path.join(B, _f169pf)):
        exec(open(os.path.join(B, _f169pf)).read())
for _f169su in ['patch169_searchui.py']:
    if os.path.exists(os.path.join(B, _f169su)):
        exec(open(os.path.join(B, _f169su)).read())
for _f169qs in ['patch169_qs.py']:
    if os.path.exists(os.path.join(B, _f169qs)):
        exec(open(os.path.join(B, _f169qs)).read())

# 1.23 r19 worker patches (run last, after their 169 counterparts)
for _f170bk in ['patch170_back.py','patch171_back.py']:
    if os.path.exists(os.path.join(B, _f170bk)):
        exec(open(os.path.join(B, _f170bk)).read())
for _f170pf in ['patch170_perf.py','patch171_perf.py']:
    if os.path.exists(os.path.join(B, _f170pf)):
        exec(open(os.path.join(B, _f170pf)).read())
for _f170su in ['patch170_searchui.py']:
    if os.path.exists(os.path.join(B, _f170su)):
        exec(open(os.path.join(B, _f170su)).read())

# 1.23 r20 worker patches
for _f172 in ['patch172_bitperfect.py']:
    if os.path.exists(os.path.join(B, _f172)):
        exec(open(os.path.join(B, _f172)).read())
for _f173 in ['patch173_net.py']:
    if os.path.exists(os.path.join(B, _f173)):
        exec(open(os.path.join(B, _f173)).read())

# 1.23 r21 UI/UX upgrade guards
for _f174 in ['patch174_ui.py']:
    if os.path.exists(os.path.join(B, _f174)):
        exec(open(os.path.join(B, _f174)).read())

# 1.23 r22 worker patches
for _f175 in ['patch175_di.py']:
    if os.path.exists(os.path.join(B, _f175)):
        exec(open(os.path.join(B, _f175)).read())
for _f176 in ['patch176_player.py']:
    if os.path.exists(os.path.join(B, _f176)):
        exec(open(os.path.join(B, _f176)).read())
for _f177 in ['patch177_theme.py']:
    if os.path.exists(os.path.join(B, _f177)):
        exec(open(os.path.join(B, _f177)).read())

for _f178 in ['patch178_chat.py']:
    if os.path.exists(os.path.join(B, _f178)):
        exec(open(os.path.join(B, _f178)).read())

for _f179 in ['patch179_r23.py']:
    if os.path.exists(os.path.join(B, _f179)):
        exec(open(os.path.join(B, _f179)).read())

for _f180 in ['patch180_r24.py']:
    if os.path.exists(os.path.join(B, _f180)):
        exec(open(os.path.join(B, _f180)).read())

for _f181 in ['patch181_r25.py']:
    if os.path.exists(os.path.join(B, _f181)):
        exec(open(os.path.join(B, _f181)).read())

for _f182 in ['patch182_r26.py']:
    if os.path.exists(os.path.join(B, _f182)):
        exec(open(os.path.join(B, _f182)).read())

for _f183 in ['patch183_r27.py']:
    if os.path.exists(os.path.join(B, _f183)):
        exec(open(os.path.join(B, _f183)).read())

for _f184 in ['patch184_r28.py']:
    if os.path.exists(os.path.join(B, _f184)):
        exec(open(os.path.join(B, _f184)).read())

for _f185 in ['patch185_r29.py']:
    if os.path.exists(os.path.join(B, _f185)):
        exec(open(os.path.join(B, _f185)).read())

for _f186 in ['patch186_r30.py']:
    if os.path.exists(os.path.join(B, _f186)):
        exec(open(os.path.join(B, _f186)).read())

for _f187 in ['patch187_r31.py']:
    if os.path.exists(os.path.join(B, _f187)):
        exec(open(os.path.join(B, _f187)).read())

for _f188 in ['patch188_r32.py']:
    if os.path.exists(os.path.join(B, _f188)):
        exec(open(os.path.join(B, _f188)).read())

for _f189a in ['patch189_a.py']:
    if os.path.exists(os.path.join(B, _f189a)):
        exec(open(os.path.join(B, _f189a)).read())

for _f189x in ['patch189_b.py', 'patch189_c.py', 'patch189_d.py', 'patch189_e.py']:
    if os.path.exists(os.path.join(B, _f189x)):
        exec(open(os.path.join(B, _f189x)).read())

for _f190 in ['patch190.py']:
    if os.path.exists(os.path.join(B, _f190)):
        exec(open(os.path.join(B, _f190)).read())

for _f191 in ['patch191.py']:
    if os.path.exists(os.path.join(B, _f191)):
        exec(open(os.path.join(B, _f191)).read())

for _f193 in ['patch193_player.py']:
    if os.path.exists(os.path.join(B, _f193)):
        exec(open(os.path.join(B, _f193)).read())

for _f194 in ['patch194_splash.py']:
    if os.path.exists(os.path.join(B, _f194)):
        exec(open(os.path.join(B, _f194)).read())

for _f195 in ['patch195_video.py']:
    if os.path.exists(os.path.join(B, _f195)):
        exec(open(os.path.join(B, _f195)).read())

for _f201 in ['patch201_back_key.py']:
    if os.path.exists(os.path.join(B, _f201)):
        exec(open(os.path.join(B, _f201)).read())

# 238 sebelum 208 juga (crash ColorSpace + toggle terjemahan OFF)
for _f238 in ['patch238_crash_toggle.py']:
    if os.path.exists(os.path.join(B, _f238)):
        exec(open(os.path.join(B, _f238)).read())

# 226 sebelum 208: patch208 raise SystemExit(0) menghentikan rantai
for _f240 in ['patch240_kaca_air_rak.py']:
    if os.path.exists(os.path.join(B, _f240)):
        exec(open(os.path.join(B, _f240)).read())

for _f239 in ['patch239_hub_kartu.py']:
    if os.path.exists(os.path.join(B, _f239)):
        exec(open(os.path.join(B, _f239)).read())

for _f226 in ['patch226_hapus_ytm.py']:
    if os.path.exists(os.path.join(B, _f226)):
        exec(open(os.path.join(B, _f226)).read())

for _f243 in ['patch243_audit.py']:
    if os.path.exists(os.path.join(B, _f243)):
        exec(open(os.path.join(B, _f243)).read())

for _f246 in ['patch246_qs_token.py']:
    if os.path.exists(os.path.join(B, _f246)):
        exec(open(os.path.join(B, _f246)).read())

for _f250 in ['patch250.py']:
    if os.path.exists(os.path.join(B, _f250)):
        exec(open(os.path.join(B, _f250)).read())

# 257 sebelum 208 juga: sync langganan artis YTM tidak boleh meng-unbookmark
# artis disukai lokal (picker) — lihat patch257.py / NOTES-257-artis.md
for _f257 in ['patch257.py']:
    if os.path.exists(os.path.join(B, _f257)):
        exec(open(os.path.join(B, _f257)).read())

# 258 akurasi chord AI (anti stempel seragam) — NOTES-258-chord.md
for _f258ch in ['patch258_chord.py']:
    if os.path.exists(os.path.join(B, _f258ch)):
        exec(open(os.path.join(B, _f258ch)).read())

# 259 chord referensi web resmi (Wikipedia/MusicBrainz/AcousticBrainz) — NOTES-259-chord.md
for _f259ch in ['patch259_chord.py']:
    if os.path.exists(os.path.join(B, _f259ch)):
        exec(open(os.path.join(B, _f259ch)).read())

# 260 chord BTC dari audio (model unduhan terpisah hash-pin, fallback web/AI) — NOTES-260-chord-btc.md
for _f260btc in ['patch260_chord_btc.py']:
    if os.path.exists(os.path.join(B, _f260btc)):
        exec(open(os.path.join(B, _f260btc)).read())

# 258 login Google JS: LoginScreen YTM WebView configure — NOTES-258-login-google.md
for _f258lg in ['patch258_login.py']:
    if os.path.exists(os.path.join(B, _f258lg)):
        exec(open(os.path.join(B, _f258lg)).read())

# 258 serak: ambang rebuffer stream anti underrun — NOTES-258-serak.md
for _f258sk in ['patch258_serak.py']:
    if os.path.exists(os.path.join(B, _f258sk)):
        exec(open(os.path.join(B, _f258sk)).read())

# 259 audit provenance/manifes/NSC vs BitChord — NOTES-259-audit.md
for _f259au in ['patch259_audit.py']:
    if os.path.exists(os.path.join(B, _f259au)):
        exec(open(os.path.join(B, _f259au)).read())

# 260 Clasic shuffle/repeat mengapit volume seperti Kartu — NOTES-260-clasic.md
for _f260cl in ['patch260_clasic.py']:
    if os.path.exists(os.path.join(B, _f260cl)):
        exec(open(os.path.join(B, _f260cl)).read())

# 261 mode lirik lebar ala BitChord — NOTES-261-lirik-lebar.md
for _f261lr in ['patch261_lirik.py']:
    if os.path.exists(os.path.join(B, _f261lr)):
        exec(open(os.path.join(B, _f261lr)).read())

# 262 Alat AI satu tempat: semua model unduhan di Penyimpanan > Alat AI — NOTES-262.md
for _f262ai in ['patch262_aitools.py']:
    if os.path.exists(os.path.join(B, _f262ai)):
        exec(open(os.path.join(B, _f262ai)).read())

# 264 Mesin Amura unduhan per ABI: libphonon keluar APK, fallback Resonance — NOTES-264-amura.md
for _f264am in ['patch264_amura.py']:
    if os.path.exists(os.path.join(B, _f264am)):
        exec(open(os.path.join(B, _f264am)).read())

# 269 label Podcast + nav/mini kaca gelembung + label 5 tab + runtutan Nova infinity — NOTES-269.md
for _f269 in ['patch269_navmini.py']:
    if os.path.exists(os.path.join(B, _f269)):
        exec(open(os.path.join(B, _f269)).read())

# 271 label Perpustakaan terpotong tengah di nav kaca: mask default Text dibersihkan + auto-shrink — NOTES-271-nav-label.md
for _f271 in ['patch271_navlabel.py']:
    if os.path.exists(os.path.join(B, _f271)):
        exec(open(os.path.join(B, _f271)).read())

# 274 P0-1..3 NOTES-273: Quick Search overlay + mini scrub + header antrean — NOTES-274.md
for _f274 in ['patch274.py']:
    if os.path.exists(os.path.join(B, _f274)):
        exec(open(os.path.join(B, _f274)).read())

# 275 P0 NOTES-273 bagian 4-7: tahun Top Songs + Album Info hook — NOTES-275.md
for _f275 in ['patch275_year.py']:
    if os.path.exists(os.path.join(B, _f275)):
        exec(open(os.path.join(B, _f275)).read())

# 276 label Perpustakaan masih terpotong di 1.18: slot sadar faktor density aplikasi + clip tab 50%->25% — NOTES-276.md
for _f276 in ['patch276_navlabel.py']:
    if os.path.exists(os.path.join(B, _f276)):
        exec(open(os.path.join(B, _f276)).read())

for _f208 in ['patch208_stats.py']:
    if os.path.exists(os.path.join(B, _f208)):
        exec(open(os.path.join(B, _f208)).read())


# 280 unduhan BTC tanpa release chord-btc-1: checkpoint resmi upstream + splice skeleton — NOTES-280.md
for _f280 in ['patch280_btc_download.py']:
    if os.path.exists(os.path.join(B, _f280)):
        exec(open(os.path.join(B, _f280)).read())

# 282 lirik lebar hanya Clasic, Kartu/Piringan panel lama — NOTES-282.md
for _f282 in ['patch282_lirik_layer.py']:
    if os.path.exists(os.path.join(B, _f282)):
        exec(open(os.path.join(B, _f282)).read())

# 290 Chord BTC: progres jujur + batas waktu + hasil per lagu + fallback
# AI/web otomatis — NOTES-290-btc.md
for _f290 in ['patch290_btc.py']:
    if os.path.exists(os.path.join(B, _f290)):
        exec(open(os.path.join(B, _f290)).read())

# 295 Chord BTC selesai di HP: budget progres + decode cepat + resampler
# polyphase + CQT paralel — NOTES-295-btc.md
for _f295 in ['patch295_btc.py']:
    if os.path.exists(os.path.join(B, _f295)):
        exec(open(os.path.join(B, _f295)).read())

# 297 Buat Proyek Video: proyek maks 10 menit, per lagu maks 5 menit — NOTES-297.md
for _f297 in ['patch297.py']:
    if os.path.exists(os.path.join(B, _f297)):
        exec(open(os.path.join(B, _f297)).read())

# 294 lirik Clasic selalu membesar ~30dp ala BitChord — NOTES-294-lirik-clasic.md
for _f294 in ['patch294_lirik_clasic.py']:
    if os.path.exists(os.path.join(B, _f294)):
        exec(open(os.path.join(B, _f294)).read())

# 298 Penelusuran Lagu gaya Google + mic di atas cari + tile YouTube
# tetap tampil saat musik diputar — NOTES-298.md
for _f298 in ['patch298.py']:
    if os.path.exists(os.path.join(B, _f298)):
        exec(open(os.path.join(B, _f298)).read())

# 299-303 tsunami, crash project, animasi layar, Recap lengkap, OBX
for _f299 in ['patch300.py', 'patch301.py', 'patch302.py', 'patch303.py']:
    if os.path.exists(os.path.join(B, _f299)):
        exec(open(os.path.join(B, _f299)).read())

# 304-308 preset WA/IG, cover Kartu, badge, zoom/putar, like Lossless
for _f304 in ['patch304.py', 'patch305.py', 'patch306.py', 'patch307.py', 'patch308.py']:
    if os.path.exists(os.path.join(B, _f304)):
        exec(open(os.path.join(B, _f304)).read())

# 309-310 perbarui otomatis, foto Tentang
for _f309 in ['patch309.py', 'patch310.py']:
    if os.path.exists(os.path.join(B, _f309)):
        exec(open(os.path.join(B, _f309)).read())

# 312 gear YouTube "Pengaturan gagal dibuka": tangkap NavHostController
# di builder NavHost (Lambda57) — NOTES-312-yt-settings.md
for _f312 in ['patch312.py']:
    if os.path.exists(os.path.join(B, _f312)):
        exec(open(os.path.join(B, _f312)).read())

# 314 Smart Download kualitas Medium/High/Ultra benar-benar dipakai
# unduhan berikutnya (markDownload di resolver DownloadUtil +
# chooseDownload) — NOTES-314-smart-download.md
for _f314 in ['patch314.py']:
    if os.path.exists(os.path.join(B, _f314)):
        exec(open(os.path.join(B, _f314)).read())
