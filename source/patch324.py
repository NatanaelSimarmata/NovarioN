#!/usr/bin/env python3
# 324 Nova 2026-12-18: "Extreme Hi-Res" + "Impossible Master" (nama tier di atas
# Lossless). Hanya nama tampil; ambang jujur TIDAK berubah:
# Extreme Hi-Res = terbukti 24-bit/48-192 kHz, Impossible Master = DSD/DXD master,
# label hanya dari header terbukti, fallback jujur, tidak upscale/relabel.
import io, sys

def sub(path, pairs):
    s = io.open(path, encoding='utf-8').read()
    for old, new, n in pairs:
        c = s.count(old)
        assert c == n, f"{path}: {old!r} count {c} != {n}"
        s = s.replace(old, new)
    io.open(path, 'w', encoding='utf-8').write(s)
    print("patched", path)

AQ = 'java/com/novarion/app/nv/Nv146Aq.java'
sub(AQ, [
    # nama tier: semua bahasa sama persis pilihan Nova
    ('"Extreme (Hi-Res)"', '"Extreme Hi-Res"', 4),
    ('"Extreme（Hi-Res）"', '"Extreme Hi-Res"', 2),
    ('"Impossible (Master/DSD)"', '"Impossible Master"', 4),
    ('"Impossible（Master/DSD）"', '"Impossible Master"', 2),
    # deskripsi Impossible: fallback menyebut nama baru
    ('else Extreme/Ultra fallback', 'else Extreme Hi-Res/Ultra fallback', 1),
    ('turun ke Extreme/Ultra', 'turun ke Extreme Hi-Res/Ultra', 1),
    ('sinon repli Extreme/Ultra', 'sinon repli Extreme Hi-Res/Ultra', 1),
    ('különben Extreme/Ultra', 'különben Extreme Hi-Res/Ultra', 1),
    ('なければ Extreme/Ultra', 'なければ Extreme Hi-Res/Ultra', 1),
    ('否則降至 Extreme/Ultra', '否則降至 Extreme Hi-Res/Ultra', 1),
    # catatan anti-upscale memakai nama baru
    ('"Extreme and Impossible never upscale', '"Extreme Hi-Res and Impossible Master never upscale', 1),
    ('"Extreme dan Impossible tidak pernah', '"Extreme Hi-Res dan Impossible Master tidak pernah', 1),
    ('"Extreme et Impossible n’upscalent', '"Extreme Hi-Res et Impossible Master n’upscalent', 1),
    ('"Az Extreme és az Impossible sosem', '"Az Extreme Hi-Res és az Impossible Master sosem', 1),
    ('"Extreme と Impossible は', '"Extreme Hi-Res と Impossible Master は', 1),
    ('"Extreme 與 Impossible 永不', '"Extreme Hi-Res 與 Impossible Master 永不', 1),
])

DL = 'java/com/novarion/app/nv/Nv105Dl.java'
sub(DL, [
    # ubin Smart Download 5 tingkat
    ('{"Medium", "High", "Ultra", "Extreme", "Impossible"}',
     '{"Medium", "High", "Ultra", "Extreme Hi-Res", "Impossible Master"}', 1),
])

T = 'java/com/novarion/app/nv/Nv105T.java'
sub(T, [
    ('Ultra/Extreme/Impossible download', 'Ultra/Extreme Hi-Res/Impossible Master download', 1),
    ('Ultra/Extreme/Impossible mengunduh', 'Ultra/Extreme Hi-Res/Impossible Master mengunduh', 1),
    ('Ultra/Extreme/Impossible téléchargent', 'Ultra/Extreme Hi-Res/Impossible Master téléchargent', 1),
    ('Ultra/Extreme/Impossible a legjobb', 'Ultra/Extreme Hi-Res/Impossible Master a legjobb', 1),
    ('Ultra/Extreme/Impossible は', 'Ultra/Extreme Hi-Res/Impossible Master は', 1),
    ('Ultra/Extreme/Impossible 下載', 'Ultra/Extreme Hi-Res/Impossible Master 下載', 1),
])
print("patch324 OK")
