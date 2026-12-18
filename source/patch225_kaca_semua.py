#!/usr/bin/env python3
"""225 (Nova 19:02-19:03): Jumlah kaca Tinggi kurang banyak.
"kurang banyak tambahin hingga semua foto yg Gw kirim beneran jadi kaca"
"Ini kan banyak Gw kirim" — 8 foto patokan wajib dibuka satu per satu:
Pengaturan 1000665746_43, Volume & Equalizer 1000665744_44, Dengar
bersama 1000665742_45, Pencarian 1000665739_46, Tampilan & antarmuka
1000665738_47, Unduhan Pintar 1000665736_48, Ubah Pengaturan
1000665730_40, Beranda 1000665729_41.

Audit sumber kurangnya: gelembung 224 hanya di Nv120.box (150 pemakai)
+ Nv105Draw.Neon; 147 permukaan `new GradientDrawable()` di 58 file nv
melewati helper itu (kartu/tombol/baris/chip/tab/menu/sheet/dialog/
kolom isian/ubin/kartu artis-album-playlist/pesan obrolan), dan
permukaan Compose (Beranda/Pencarian/Perpustakaan/Jelajahi/bilah
bawah/mini player) hanya alpha skema tanpa tepi terang.

Perbaikan (sudah diterapkan di pohon build-1.15l, skrip ini memeriksa):
1. Nv225Gd extends GradientDrawable: setColor/setColors/setStroke
   otomatis gelembung saat Tinggi (sorotan putih atas, bening warna
   permukaan, gelap bawah, tepi terang tebal adaptif terang/gelap).
   Normal/Rendah persis GradientDrawable biasa.
2. 147 `new GradientDrawable()` -> `new Nv225Gd()` di 58 file
   (Nv120.box manual dikecualikan, diperkuat terpisah).
3. Nv120.box gelembung diperkuat (sorotan 0x99, tepi 0xCC +3px).
4. Nv105Draw.Neon sorotan/kilau/tepi diperkuat.
5. glassify221 Compose lebih bening + outline terang 0xD9.
Item 1,3,4 T (Piringan, Unduhan Pintar, regresi) tidak disentuh.
Back tidak diubah."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
assert os.path.exists(os.path.join(NV, 'Nv225Gd.java')), 'Nv225Gd hilang'
total = 0
for f in os.listdir(NV):
    if f.endswith('.java'):
        total += open(os.path.join(NV, f)).read().count('new Nv225Gd()')
assert total >= 140, total
box = open(os.path.join(NV, 'Nv120.java')).read()
assert '0x99FFFFFF' in box and '0xCCFFFFFF' in box
theme = open(os.path.join(NV, 'Nv105Theme.java')).read()
assert 'aD9.applyAsLong(o.outline)' in theme
print('patch225 OK, Nv225Gd sites =', total)
