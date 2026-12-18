package com.novarion.app.nv;

import android.app.Activity;
import android.app.Fragment;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

/** r25: headless file picker for Alight Motion XML (same mechanism as Nv120Pick, no manifest entry). */
public final class Nv181Pick extends Fragment {
    static final int RQ = 0x4E81;
    static volatile Nv120List.Cb<Uri> CB;

    public Nv181Pick() {}

    public static void pick(Activity a, Nv120List.Cb<Uri> cb) {
        try {
            CB = cb;
            android.app.FragmentManager fm = a.getFragmentManager();
            Fragment old = fm.findFragmentByTag("nv181pick");
            if (old != null) fm.beginTransaction().remove(old).commitAllowingStateLoss();
            fm.beginTransaction().add(new Nv181Pick(), "nv181pick").commitAllowingStateLoss();
        } catch (Throwable t) { Log.w(NvCtx.TAG, "181 pick", t); NvUtil.toast(Nv181Imp.t("imp181_fail")); }
    }

    @Override public void onCreate(android.os.Bundle b) {
        super.onCreate(b);
        if (b != null) return;
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"text/xml", "application/xml", "text/plain", "*/*"});
        try { startActivityForResult(i, RQ); }
        catch (Throwable t) {
            try {
                Intent g = new Intent(Intent.ACTION_GET_CONTENT);
                g.addCategory(Intent.CATEGORY_OPENABLE); g.setType("*/*");
                startActivityForResult(g, RQ);
            } catch (Throwable t2) { NvUtil.toast(Nv181Imp.t("imp181_fail")); done(); }
        }
    }

    @Override public void onActivityResult(int rq, int res, Intent data) {
        super.onActivityResult(rq, res, data);
        Nv120List.Cb<Uri> cb = CB;
        CB = null;
        Uri u = data == null ? null : data.getData();
        done();
        if (rq == RQ && res == Activity.RESULT_OK && u != null && cb != null) cb.on(u);
    }

    void done() {
        try { getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss(); } catch (Throwable ignored) {}
    }
}
