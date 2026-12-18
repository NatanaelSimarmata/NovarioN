package com.novarion.app.nv;

import android.widget.EditText;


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


    public static boolean bad(String name) {
        try { return Nv155NamePure.bad(name); } catch (Throwable t) { return false; }
    }

    public static String msg() { return Nv105T.t("nm155_bad"); }


    public static void mark(EditText e) {
        try {
            String s = e.getText().toString();
            if (bad(s)) { if (e.getError() == null) e.setError(msg()); }
            else if (e.getError() != null && msg().contentEquals(e.getError())) e.setError(null);
        } catch (Throwable ignored) {}
    }


    public static boolean dialogOk(String s) {
        if (s == null) return false;
        int n = s.trim().length();
        return n >= 1 && n <= 30 && !bad(s);
    }
}
