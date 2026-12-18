package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;

/**
 * NovarioN 1.23 r2 fix build (worker tpl, Nova task 7 + "25 CORRECTION"): "Bersihkan latar belakang" for the Lirik Karakter
 * character picture — MANUAL only (the user taps the button; never automatic, never by default). Runs on the phone:
 * - MODE_PLAIN "Latar polos": own edge-connected flood fill of the plain background (Nv153TpCutPure, tolerance slider);
 * - MODE_AI "AI (orang)": the app's existing on-device person cut-out (Nv131Cut → PosterCutout + assets/poster/modnet_q.bin,
 *   MODNet, Apache-2.0, already bundled and credited since 1.22 for Poster "Potong orang");
 * - MODE_AUTO (first tap): plain when most of the picture border is one plain colour (the white-box case), else AI; when AI
 *   finds no person, plain is tried.
 * The result is a transparent PNG cropped to the character, written to the app's private files (filesDir/nv153cut/), named
 * after original + mode + tolerance (same settings reuse the same file). The original stays referenced for "Kembalikan asli".
 */
final class Nv153TpCut {
    static final String TAG = "Nv153TpCut";
    static final int MODE_AUTO = 0, MODE_PLAIN = 1, MODE_AI = 2;
    static final int OK = 0, NO_SUBJECT = 1, FAILED = 2, NOTHING = 3;
    static final int MAX_SIDE = 1600;

    interface Done { void on(int code, Uri out, int modeUsed); }

    static final java.util.concurrent.ExecutorService EX = java.util.concurrent.Executors.newSingleThreadExecutor();

    /** Starts a cleanup of the original picture; done is called on the main thread. */
    static void start(final Context ctx, final Uri orig, final int mode, final int tol, final Nv131Cut.Prog prog, final Done done) {
        final Context c = ctx.getApplicationContext();
        EX.execute(new Runnable() { public void run() {
            int code = FAILED; Uri out = null; int used = mode;
            try {
                Object[] r = work(c, orig, mode, tol, prog);
                code = (Integer) r[0]; out = (Uri) r[1]; used = (Integer) r[2];
            } catch (Throwable e) { Log.w(TAG, "cut", e); }
            final int fc = code; final Uri fo = out; final int fu = used;
            NvUtil.MAIN.post(new Runnable() { public void run() { try { done.on(fc, fo, fu); } catch (Throwable e) { Log.w(TAG, "done", e); } } });
        }});
    }

    /** Worker thread: {code, uri, modeUsed}. */
    static Object[] work(Context c, Uri orig, int mode, int tol, Nv131Cut.Prog prog) {
        Bitmap src = Nv152VtMedia.fit(Nv122Ui.loadPhoto(c, orig, MAX_SIDE), MAX_SIDE);
        if (src == null) return new Object[]{FAILED, null, mode};
        if (src.getConfig() != Bitmap.Config.ARGB_8888) { Bitmap b = src.copy(Bitmap.Config.ARGB_8888, false); if (b != null) src = b; }
        int w = src.getWidth(), h = src.getHeight();
        int[] px = new int[w * h];
        src.getPixels(px, 0, w, 0, 0, w, h);
        int use = mode;
        if (use == MODE_AUTO) use = Nv153TpCutPure.plainBorder(px, w, h) ? MODE_PLAIN : MODE_AI;
        String key = orig.toString();
        if (use == MODE_AI) {
            File f = file(c, key, MODE_AI, 0);
            if (f.length() > 0) return new Object[]{OK, Uri.fromFile(f), MODE_AI};
            Nv131Cut.Res r = Nv131Cut.run(c, src, prog);
            if (r.code == Nv131Cut.OK && r.bmp != null) {
                boolean saved = save(r.bmp, f);
                return new Object[]{saved ? OK : FAILED, saved ? Uri.fromFile(f) : null, MODE_AI};
            }
            if (mode != MODE_AUTO) return new Object[]{r.code == Nv131Cut.NO_SUBJECT ? NO_SUBJECT : FAILED, null, MODE_AI};
            use = MODE_PLAIN;   // automatic first tap: no person found → try the plain-background cleanup
        }
        File f = file(c, key, MODE_PLAIN, tol);
        if (f.length() > 0) return new Object[]{OK, Uri.fromFile(f), MODE_PLAIN};
        if (prog != null) prog.on(30);
        Nv153TpCutPure.Res r = Nv153TpCutPure.clean(px, w, h, tol);
        if (!Nv153TpCutPure.useful(r, w, h)) return new Object[]{NOTHING, null, MODE_PLAIN};
        int[] cr = Nv153TpCutPure.crop(r, w, h);
        Bitmap o = Bitmap.createBitmap(cr[2], cr[3], Bitmap.Config.ARGB_8888);
        o.setPixels(r.px, cr[1] * w + cr[0], w, 0, 0, cr[2], cr[3]);
        if (prog != null) prog.on(90);
        boolean saved = save(o, f);
        return new Object[]{saved ? OK : FAILED, saved ? Uri.fromFile(f) : null, MODE_PLAIN};
    }

    static File file(Context c, String key, int mode, int tol) {
        File d = new File(c.getFilesDir(), "nv153cut");
        if (!d.isDirectory()) d.mkdirs();
        return new File(d, Nv153TpCutPure.fileName(key, mode, mode == MODE_PLAIN ? tol : 0));
    }

    static boolean save(Bitmap b, File f) {
        File tmp = new File(f.getPath() + ".tmp");
        FileOutputStream os = null;
        try {
            os = new FileOutputStream(tmp);
            if (!b.compress(Bitmap.CompressFormat.PNG, 100, os)) return false;
            os.close(); os = null;
            return tmp.renameTo(f) || (f.delete() && tmp.renameTo(f));
        } catch (Throwable e) { Log.w(TAG, "save", e); return false; }
        finally { if (os != null) try { os.close(); } catch (Throwable ignored) {} if (tmp.exists() && !f.exists()) tmp.delete(); }
    }
}
