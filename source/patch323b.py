#!/usr/bin/env python3
# 323b (1.22 vc22): sisa hantu terbukti dari audit 2026-12-17 malam.
# - Toggle Terjemahan lirik AI + Romanisasi di sheet Pilih dari lirik: pref
#   nv134_ly_ai/nv134_ly_rom tidak dibaca di mana pun (mekanisme asli per lagu).
# - Gaya ikon aplikasi: applyIcon mengabaikan pilihan. Desain mini-player baru:
#   forceStyles memaksa ON tiap start. Keduanya dibanned (pola Nv134.BANNED),
#   pencarian pengaturan sudah menyembunyikannya (Nv110.HIDDEN110).
# - Sampul bernapas: konsumen hanya jalur STYLE_DEFAULT+alpha0 yang praktis
#   tidak pernah tampil (Kartu/Piringan/Clasic menutup player asli).
# - Teks basi: crossfeed di subtitle, game di tile Perangkat, urutan/catatan
#   Sumber yang tidak menyebut GD Studio/Internet Archive/addon-dulu.
import io

def edit(path, pairs):
    s = io.open(path, encoding='utf-8').read()
    for old, new in pairs:
        n = s.count(old)
        assert n == 1, (path, old[:90], n)
        s = s.replace(old, new)
    io.open(path, 'w', encoding='utf-8').write(s)
    print('ok', path, len(pairs))

J = 'java/com/novarion/app/nv/'

# Nv134Lyr sudah diedit pada jalan pertama
edit(J + 'Nv134.java', [
    ('''            {PS, "lambda$478659339"},    // Lompatan progresif -> OFF''',
     '''            {PS, "lambda$478659339"},    // Lompatan progresif -> OFF
            {AS, "lambda$-366266780"},  // 323 Gaya ikon aplikasi: pilihan diabaikan applyIcon
            {AS, "lambda$-1268330971"}, // 323 Desain mini-player baru: dipaksa ON forceStyles'''),
])

edit(J + 'Nv145Pl.java', [
    ('''        l.add(new Material3SettingsItem(icon, text("pl145_breath"), live(new Desc() { public String get() {
            if (Nv159Set.locked()) return t("pl145_off") + " · " + Nv158Set.lockedNote() + " · " + Nv159Set.audioNote();   // r8-set
            String s = breath() ? t("pl145_on") : t("pl145_off");
            s += " · " + t("pl145_breath_d");   // 1.11: applies to the Audio view of the pill
            return s;
        } }), (ComposableLambdaImpl) null, false, false, !lock, click(new Runnable() { public void run() {
            if (Nv159Set.guard()) return;   // r8-set
            sp().edit().putBoolean("pl145_breath", !breath()).apply(); changed();
        } }), 0));
''', '''        // 323: baris Sampul bernapas dihapus (jalur tampilnya sudah tertutup Kartu/Piringan/Clasic)
'''),
])

edit(J + 'Nv137Hub.java', [
    ('''        Nv105T.p("s137_perangkat_d", "Bluetooth, games, screen", "Bluetooth, game, layar", "Bluetooth, jeux, écran", "Bluetooth, játékok, képernyő", "Bluetooth、ゲーム、画面", "藍牙、遊戲、螢幕");''',
     '''        Nv105T.p("s137_perangkat_d", "Bluetooth, screen", "Bluetooth, layar", "Bluetooth, écran", "Bluetooth, képernyő", "Bluetooth、画面", "藍牙、螢幕"); // 323: baris game sudah dihapus'''),
    ('''        Nv105T.p("s137_sampul_d", "Breathing cover, record centre, landscape player", "Sampul bernapas, tengah piringan, pemutar mendatar", "Pochette qui respire, centre du disque, lecteur paysage", "Lélegző borító, lemez közepe, fekvő lejátszó", "呼吸するカバー、レコードの中心、横向きプレーヤー", "呼吸封面、唱片中心、橫向播放器");''',
     '''        Nv105T.p("s137_sampul_d", "Record centre, Kartu cover, landscape player", "Tengah piringan, sampul Kartu, pemutar mendatar", "Centre du disque, pochette Kartu, lecteur paysage", "Lemez közepe, Kartu borító, fekvő lejátszó", "レコードの中心、Kartuカバー、横向きプレーヤー", "唱片中心、Kartu封面、橫向播放器"); // 323'''),
])

edit(J + 'Nv242Audio.java', [
    ('''        reg("au242_desc", "Bit-perfect output, precision, DAC, dither, loudness, convolution, crossfeed, Automix",
                "Output bit-perfect, presisi, DAC, dither, kenyaringan, konvolusi, crossfeed, Automix");''',
     '''        reg("au242_desc", "Bit-perfect output, precision, DAC, dither, loudness, convolution, Automix",
                "Output bit-perfect, presisi, DAC, dither, kenyaringan, konvolusi, Automix"); // 323: crossfeed sudah dihapus'''),
])

edit(J + 'Nv248Src.java', [
    ('''        Nv105T.p("src248_d", "Tried in this order: JioSaavn, YouTube Music, addon, WebDAV, SMB",
                "Dicoba urut: JioSaavn, YouTube Music, addon, WebDAV, SMB",''',
     '''        Nv105T.p("src248_d", "Lossless first: your addon, GD Studio, Internet Archive; then JioSaavn, YouTube Music last. WebDAV/SMB for your own files",
                "Lossless dulu: addon pilihanmu, GD Studio, Internet Archive; lalu JioSaavn, terakhir YouTube Music. WebDAV/SMB untuk file sendiri", // 323'''),
    ('''        Nv105T.p("src248_order", "SOURCES, TRIED IN THIS ORDER", "SUMBER, DICOBA URUT INI", "SOURCES, DANS CET ORDRE",''',
     '''        Nv105T.p("src248_order", "SOURCES", "SUMBER", "SOURCES", // 323'''),
    ('''        Nv105T.p("src248_ll", "No enabled source can provide lossless audio. Add an addon, WebDAV or SMB to play lossless files without transcoding.",
                "Belum ada sumber aktif yang bisa memberi audio lossless. Tambah addon, WebDAV, atau SMB untuk memutar file lossless tanpa transcode.",''',
     '''        Nv105T.p("src248_ll", "Built-in lossless is tried from GD Studio and Internet Archive when a match exists. Add an addon, WebDAV or SMB for your own lossless files.",
                "Lossless bawaan dicoba dari GD Studio dan Internet Archive bila ada yang cocok. Tambah addon, WebDAV, atau SMB untuk file lossless sendiri.", // 323'''),
    ('''        Nv105T.p("src248_ll_on", "A lossless source is connected (addon/WebDAV/SMB). Lossless files play without transcoding when they match.",
                "Sumber lossless tersambung (addon/WebDAV/SMB). File lossless diputar tanpa transcode bila cocok.",''',
     '''        Nv105T.p("src248_ll_on", "Your lossless source is connected (addon/WebDAV/SMB), plus built-in GD Studio and Internet Archive. Lossless plays without transcoding when it matches.",
                "Sumber lossless sendiri tersambung (addon/WebDAV/SMB), plus bawaan GD Studio dan Internet Archive. Lossless diputar tanpa transcode bila cocok.", // 323'''),
    ('''        card.addView(row(a, th, "1", "≋", "JioSaavn", t("src248_js_d"), jsState, new View.OnClickListener() {''',
     '''        card.addView(row(a, th, "", "≋", "JioSaavn", t("src248_js_d"), jsState, new View.OnClickListener() { // 323: nomor urutan lama menyesatkan'''),
    ('''        card.addView(row(a, th, "2", "▶", "YouTube Music", t("src248_yt_d"), always, null));''',
     '''        card.addView(row(a, th, "", "▶", "YouTube Music", t("src248_yt_d"), always, null)); // 323'''),
])

print('patch323b done')
