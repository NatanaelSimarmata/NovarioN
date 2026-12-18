package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;


final class Nv153TpCut {
    static final String TAG = "Nv153TpCut";
    static final int MODE_AUTO = 0, MODE_PLAIN = 1, MODE_AI = 2;
    static final int OK = 0, NO_SUBJECT = 1, FAILED = 2, NOTHING = 3;
    static final int MAX_SIDE = 1600;

    interface Done { void on(int code, Uri out, int modeUsed); }

    static final java.util.concurrent.ExecutorService EX = java.util.concurrent.Executors.newSingleThreadExecutor();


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
            use = MODE_PLAIN;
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
