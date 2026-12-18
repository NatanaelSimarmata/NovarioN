package com.novarion.app.nv;

import android.app.Activity;
import android.app.Fragment;
import android.app.FragmentManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.util.Log;

/** NovarioN 1.21: photo / video picker for the lyric video (system Photo Picker or ACTION_GET_CONTENT, no permission). */
public final class Nv121Pick extends Fragment {
    static final int RQ = 0x4E79;
    static volatile Nv120List.Cb<Uri> CB;
    static volatile String MIME = "image/*";

    public Nv121Pick() {}

    static void pick(Activity a, String mime, Nv120List.Cb<Uri> cb) {
        try {
            CB = cb; MIME = mime;
            FragmentManager fm = a.getFragmentManager();
            Fragment old = fm.findFragmentByTag("nv121pick");
            if (old != null) fm.beginTransaction().remove(old).commitAllowingStateLoss();
            fm.beginTransaction().add(new Nv121Pick(), "nv121pick").commitAllowingStateLoss();
        } catch (Throwable t) { Log.w(Nv121.TAG, "pick", t); NvUtil.toast(Nv105T.t("lv121_pick_fail")); }
    }

    @Override public void onCreate(android.os.Bundle b) {
        super.onCreate(b);
        if (b != null) return;
        Intent i;
        if (Build.VERSION.SDK_INT >= 33) { i = new Intent(MediaStore.ACTION_PICK_IMAGES); i.setType(MIME); }
        else { i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType(MIME);   // 1.22 vc32: persistable (saved projects)
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION); }
        try { startActivityForResult(i, RQ); }
        catch (Throwable t) {
            try {
                Intent g = new Intent(Intent.ACTION_GET_CONTENT);
                g.addCategory(Intent.CATEGORY_OPENABLE); g.setType(MIME);
                startActivityForResult(g, RQ);
            } catch (Throwable t2) { NvUtil.toast(Nv105T.t("lv121_pick_fail")); done(); }
        }
    }

    @Override public void onActivityResult(int rq, int res, Intent data) {
        super.onActivityResult(rq, res, data);
        Nv120List.Cb<Uri> cb = CB;
        CB = null;
        Uri u = data == null ? null : data.getData();
        done();
        if (rq == RQ && res == Activity.RESULT_OK && u != null) { try { Nv132Proj.keep(getActivity(), u); } catch (Throwable ignored) {} }   // 1.22 vc32
        if (rq == RQ && res == Activity.RESULT_OK && u != null && cb != null) cb.on(u);
    }

    void done() {
        try { getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss(); } catch (Throwable ignored) {}
    }
}
