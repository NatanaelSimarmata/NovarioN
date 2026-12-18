package com.novarion.app.nv;

import android.widget.EditText;

/**
 * NovarioN 1.23 r4 item 4 (worker nm): strict profanity filter for account NAMES (Nova 2026-12-12 17:48 "nama juga", "Lebih ketat").
 * Logic in Nv155NamePure (pure, unit-tested in qa155/nm). Used by Nv122Id.check (every name dialog: Ketik namamu, guest name,
 * old NvName dialog via Nv116.saveName), Nv153Acct.NameWatch (live red message + confirm disabled) and the old NvName dialog
 * live check (patch155_nm.py). Existing saved names are never changed; names are never translated.
 */
public final class Nv155Name {
    private Nv155Name() {}

    static {
        try {
            Nv105T.p("nm155_bad", "This name contains words that aren't allowed",
                    "Nama ini berisi kata yang tidak diizinkan",
                    "Ce nom contient des mots interdits",
                    "Ez a név nem megengedett szavakat tartalmaz",
                    "この名前には使えない言葉が含まれています",
                    "呢個名有唔允許嘅字眼");
        } catch (Throwable ignored) {}
    }

    /** true = forbidden word in the name (never throws). */
    public static boolean bad(String name) {
        try { return Nv155NamePure.bad(name); } catch (Throwable t) { return false; }
    }

    public static String msg() { return Nv105T.t("nm155_bad"); }

    /** Old NvName dialog (smali lambda$askNow$4): sets / clears the red error on the field. */
    public static void mark(EditText e) {
        try {
            String s = e.getText().toString();
            if (bad(s)) { if (e.getError() == null) e.setError(msg()); }
            else if (e.getError() != null && msg().contentEquals(e.getError())) e.setError(null);
        } catch (Throwable ignored) {}
    }

    /** Old NvName dialog confirm enabled: the old 1..30 rule AND no forbidden word. */
    public static boolean dialogOk(String s) {
        if (s == null) return false;
        int n = s.trim().length();
        return n >= 1 && n <= 30 && !bad(s);
    }
}
