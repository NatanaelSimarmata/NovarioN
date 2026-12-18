package com.novarion.app.nv;

import android.app.Activity;
import android.app.Fragment;
import android.app.FragmentManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.util.Log;

/** NovarioN 1.20: gallery picker for playlist covers without a new manifest entry (headless platform fragment). */
public final class Nv120Pick extends Fragment {
    static final int RQ = 0x4E78;
    static volatile Nv120List.Cb<Uri> CB;

    public Nv120Pick() {}

    static void pick(Activity a, Nv120List.Cb<Uri> cb) {
        try {
            CB = cb;
            FragmentManager fm = a.getFragmentManager();
            Fragment old = fm.findFragmentByTag("nv120pick");
            if (old != null) fm.beginTransaction().remove(old).commitAllowingStateLoss();
            fm.beginTransaction().add(new Nv120Pick(), "nv120pick").commitAllowingStateLoss();
        } catch (Throwable t) { Log.w(Nv120.TAG, "pick", t); NvUtil.toast(NvText.t("imp_fail")); }
    }

    @Override public void onCreate(android.os.Bundle b) {
        super.onCreate(b);
        if (b != null) return;
        Intent i;
        if (Build.VERSION.SDK_INT >= 33) { i = new Intent(MediaStore.ACTION_PICK_IMAGES); i.setType("image/*"); }
        else { i = new Intent(Intent.ACTION_GET_CONTENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("image/*"); }
        try { startActivityForResult(i, RQ); }
        catch (Throwable t) {
            try {
                Intent g = new Intent(Intent.ACTION_GET_CONTENT);
                g.addCategory(Intent.CATEGORY_OPENABLE); g.setType("image/*");
                startActivityForResult(g, RQ);
            } catch (Throwable t2) { NvUtil.toast(NvText.t("imp_fail")); done(); }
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
