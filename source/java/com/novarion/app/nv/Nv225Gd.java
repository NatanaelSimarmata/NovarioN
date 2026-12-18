package com.novarion.app.nv;

import android.graphics.drawable.GradientDrawable;

/** 225 Jumlah kaca Tinggi: gelembung kaca otomatis untuk SEMUA permukaan
 *  GradientDrawable kosong-ctor di layar nv (kartu, tombol, baris, chip,
 *  tab, menu, sheet, dialog, kolom isian, ubin, kartu artis/album/
 *  playlist, pesan obrolan) seperti 8 foto contoh Nova 18:03+18:17.
 *  Normal/Rendah: persis perilaku GradientDrawable biasa, tidak diubah. */
public class Nv225Gd extends GradientDrawable {
    public Nv225Gd() { super(); }
    /** 237: permukaan gradien eksplisit (40 situs) ikut gelembung Tinggi. */
    public Nv225Gd(Orientation o, int[] colors) {
        super(o, colors);
        if (tinggi() && colors != null && colors.length > 0) setColors(colors);
    }
    private boolean guard;
    private int lastFill;
    private boolean hasFill;

    private static boolean tinggi() {
        try { return Nv174Ui.glassAmtMode() == 0; } catch (Throwable t) { return false; }
    }

    private static int capA(int color, int cap) {
        int a = color >>> 24;
        if (a > cap) a = cap;
        return (a << 24) | (color & 0x00FFFFFF);
    }

    private static int mixWhite(int color, float f) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        r += (int) ((255 - r) * f); g += (int) ((255 - g) * f); b += (int) ((255 - b) * f);
        return (color & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    @Override public void setColor(int fill) {
        if (!tinggi() || (fill >>> 24) == 0) { hasFill = false; super.setColor(fill); return; }
        if (hasFill && fill == lastFill) return;
        hasFill = true; lastFill = fill;
        int rgb = fill & 0x00FFFFFF;
        guard = true;
        super.setOrientation(Orientation.TOP_BOTTOM);
        // cembung: sorotan putih atas -> bening warna permukaan -> gelap bawah
        super.setColors(new int[]{
                mixWhite(capA(fill, 0xB3), 0.68f),   // 240 batas gelembung tegas
                capA(fill, 0x66),
                capA(fill, 0x4D),
                0x26000000 | rgb});
        guard = false;
        int lum = (((fill>>16)&0xFF)*3 + ((fill>>8)&0xFF)*6 + (fill&0xFF)) / 10;
        super.setStroke(7, lum > 170 ? 0xE69FB6C9 : 0xFFFFFFFF);   // 240 tepi terang tebal, batas jelas
    }

    @Override public void setColors(int[] colors) {
        if (guard || !tinggi() || colors == null || colors.length == 0) {
            super.setColors(colors); return;
        }
        // gradien eksplisit permukaan: beningkan + sorotan atas, tetap
        // bergradasi halus agar tidak mencolok dan teks terbaca
        int[] out = new int[colors.length + 2];
        out[0] = mixWhite(capA(colors[0], 0xB3), 0.68f);   // 240
        for (int i = 0; i < colors.length; i++) out[i + 1] = capA(colors[i], 0x80);   // 240
        out[colors.length + 1] = 0x26000000 | (colors[colors.length - 1] & 0x00FFFFFF);
        guard = true;
        super.setColors(out);
        guard = false;
        super.setStroke(7, 0xFFFFFFFF);   // 240
    }

    @Override public void setStroke(int width, int color) {
        if (!tinggi()) { super.setStroke(width, color); return; }
        if (width <= 0) { super.setStroke(7, 0xFFFFFFFF); return; }   // 240
        super.setStroke(Math.max(width, 7), mixWhite(color | 0xFF000000, 0.55f));   // 240
    }
}
