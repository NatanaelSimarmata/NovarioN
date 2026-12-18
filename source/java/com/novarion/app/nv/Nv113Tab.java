package com.novarion.app.nv;

import android.content.Context;

/** NovarioN 1.13 item 10: bottom-nav tab "Obrolan" (route "obrolan"); resources added by patch113 (res/drawable + values-*). */
public final class Nv113Tab extends com.metrolist.music.ui.screens.Screens {
    static final int TITLE, OUT, FILL, OUT_DOT, FILL_DOT;
    static {
        Context c = app();
        TITLE = id(c, "string", "nv113_obrolan");
        OUT = id(c, "drawable", "nv113_chat_outlined");
        FILL = id(c, "drawable", "nv113_chat_filled");
        OUT_DOT = id(c, "drawable", "nv113_chat_outlined_dot");
        FILL_DOT = id(c, "drawable", "nv113_chat_filled_dot");
    }

    static Context app() {
        try { Context c = NvCtx.ctx(); if (c != null) return c; } catch (Throwable ignored) {}
        try { return (Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null); } catch (Throwable t) { return null; }
    }

    static int id(Context c, String type, String name) {
        try { return c.getResources().getIdentifier(name, type, c.getPackageName()); } catch (Throwable t) { return 0; }
    }

    public Nv113Tab() { super(TITLE, OUT, FILL, Nv113.ROUTE); }
}
