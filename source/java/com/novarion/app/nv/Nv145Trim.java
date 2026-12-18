package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.app.Fragment;
import android.app.FragmentManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.media.ExifInterface;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import java.util.ArrayList;

/**
 * NovarioN 1.08 (vc45): shared photo/video picker (owned by worker th; used by the gallery theme and the vinyl centre).
 * System picker only (Photo Picker on API 33+, ACTION_GET_CONTENT before) -> no storage permission, no new Activity
 * (headless platform Fragment, same mechanism as Nv120Pick / Nv121Pick).
 *  photo            -> decoded, EXIF-rotated, max 2048 px, saved as dir/name.jpg
 *  video <= maxMs   -> remuxed (audio dropped, no re-encode) to dir/name.mp4
 *  video  > maxMs   -> themed trim sheet (thumbnail strip, draggable maxMs window, muted looping preview), then
 *                      MediaExtractor + MediaMuxer cut starting on the nearest fitting keyframe, audio dropped.
 * Never rejects: if the remux fails the original file is copied (callers loop only the first maxMs).
 */
public final class Nv145Trim {
    private Nv145Trim() {}

    public interface Cb { void done(java.io.File f, boolean isVideo); void cancel(); }

    public static final long MAX_MS = 7300L;
    static final int RQ = 0x4E91;

    static volatile Cb CB;
    static volatile File DIR;
    static volatile String NAME;
    static volatile long MAX = MAX_MS;

    static {
        Nv105T.p("th145_trim_title", "Choose %s seconds", "Pilih %s detik", "Choisissez %s secondes", "Válassz %s másodpercet", "%s 秒を選択", "選擇 %s 秒");
        Nv105T.p("th145_trim_sub", "Drag the frame to pick the part of the video you want", "Geser bingkai untuk memilih bagian video yang kamu mau",
                "Faites glisser le cadre pour choisir la partie de la vidéo", "Húzd a keretet a kívánt videórész kiválasztásához",
                "枠をドラッグして使いたい部分を選んでください", "拖曳框架選擇想要的影片片段");
        Nv105T.p("th145_trim_use", "Use", "Gunakan", "Utiliser", "Használat", "使用", "使用");
        Nv105T.p("th145_trim_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("th145_trim_working", "Cutting video…", "Memotong video…", "Découpage de la vidéo…", "Videó vágása…", "動画をカット中…", "正在剪輯影片…");
        Nv105T.p("th145_trim_fail", "Couldn't open that file", "File itu tidak bisa dibuka", "Impossible d'ouvrir ce fichier", "A fájl nem nyitható meg", "そのファイルを開けませんでした", "無法開啟該檔案");
        Nv105T.p("th145_trim_long", "Video is %s s long — pick a %s s part", "Video %s dtk — pilih bagian %s dtk", "Vidéo de %s s — choisissez %s s",
                "A videó %s mp — válassz %s mp-et", "動画 %s 秒 — %s 秒分を選択", "影片 %s 秒 — 選擇 %s 秒");
        Nv105T.p("th145_trim_key", "The cut starts on the nearest keyframe (± a fraction of a second)", "Potongan mulai di keyframe terdekat (selisih sepersekian detik)",
                "La coupe commence à l'image clé la plus proche (± une fraction de seconde)", "A vágás a legközelebbi kulcskockánál kezdődik (± a másodperc töredéke)",
                "カットは最も近いキーフレームから始まります（数分の1秒の誤差）", "剪輯會從最近的關鍵影格開始（誤差不到一秒）");
    }

    static String secs(long ms) {
        String s = String.valueOf(Math.round(ms / 100.0) / 10.0);
        if (s.endsWith(".0")) s = s.substring(0, s.length() - 2);
        return Nv105T.col() == 1 || Nv105T.col() == 2 || Nv105T.col() == 3 ? s.replace('.', ',') : s;
    }

    // ------------------------------------------------------------------ entry
    public static void pick(Activity a, File dir, String name, long maxMs, Cb cb) {
        try {
            if (a == null || dir == null || name == null) { if (cb != null) cb.cancel(); return; }
            CB = cb; DIR = dir; NAME = name; MAX = maxMs > 0 ? maxMs : MAX_MS;
            FragmentManager fm = a.getFragmentManager();
            Fragment old = fm.findFragmentByTag("nv145pick");
            if (old != null) fm.beginTransaction().remove(old).commitAllowingStateLoss();
            fm.beginTransaction().add(new Pick(), "nv145pick").commitAllowingStateLoss();
        } catch (Throwable t) {
            Log.w(NvCtx.TAG, "145 pick", t);
            NvUtil.toast(Nv105T.t("th145_trim_fail"));
            Cb c = CB; CB = null; if (c != null) c.cancel();
        }
    }

    public static final class Pick extends Fragment {
        public Pick() {}

        @Override public void onCreate(android.os.Bundle b) {
            super.onCreate(b);
            if (b != null) return;
            Intent i;
            if (Build.VERSION.SDK_INT >= 33) i = new Intent(MediaStore.ACTION_PICK_IMAGES);   // photos + videos by default
            else {
                i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "video/*"});
            }
            try { startActivityForResult(i, RQ); }
            catch (Throwable t) {
                try {
                    Intent g = new Intent(Intent.ACTION_GET_CONTENT);
                    g.addCategory(Intent.CATEGORY_OPENABLE); g.setType("*/*");
                    g.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "video/*"});
                    startActivityForResult(g, RQ);
                } catch (Throwable t2) { NvUtil.toast(Nv105T.t("th145_trim_fail")); done(); finish(null); }
            }
        }

        @Override public void onActivityResult(int rq, int res, Intent data) {
            super.onActivityResult(rq, res, data);
            Activity a = getActivity();
            Uri u = data == null ? null : data.getData();
            done();
            if (rq != RQ) return;
            if (res != Activity.RESULT_OK || u == null || a == null) { finish(null); return; }
            handle(a, u);
        }

        void done() { try { getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss(); } catch (Throwable ignored) {} }
    }

    /** Delivers on the main thread; f == null -> cancel. */
    static void finish(final File f, final boolean video) {
        final Cb c = CB; CB = null;
        if (c == null) return;
        NvUtil.MAIN.post(new Runnable() { public void run() {
            try { if (f == null) c.cancel(); else c.done(f, video); } catch (Throwable t) { Log.w(NvCtx.TAG, "145 cb", t); }
        }});
    }
    static void finish(File f) { finish(f, false); }

    static void handle(final Activity a, final Uri u) {
        final Context app = a.getApplicationContext();
        final File dir = DIR; final String name = NAME; final long max = MAX;
        NvUtil.NET.execute(new Runnable() { public void run() {
            try {
                if (!dir.exists()) dir.mkdirs();
                boolean video = isVideo(app, u);
                if (!video) {
                    File out = new File(dir, name + ".jpg");
                    if (savePhoto(app, u, out)) finish(out, false);
                    else { NvUtil.toast(Nv105T.t("th145_trim_fail")); finish(null); }
                    return;
                }
                final long dur = durationMs(app, u);
                final File out = new File(dir, name + ".mp4");
                if (dur > 0 && dur <= max + 150) {
                    if (cut(app, u, 0, dur * 1000L, out) || copy(app, u, out)) finish(out, true);
                    else { NvUtil.toast(Nv105T.t("th145_trim_fail")); finish(null); }
                    return;
                }
                if (dur <= 0) {   // unknown length: try a cut of the first max ms, else plain copy
                    if (cut(app, u, 0, max * 1000L, out) || copy(app, u, out)) finish(out, true);
                    else { NvUtil.toast(Nv105T.t("th145_trim_fail")); finish(null); }
                    return;
                }
                NvUtil.MAIN.post(new Runnable() { public void run() { sheet(a, u, dur, max, out); } });
            } catch (Throwable t) {
                Log.w(NvCtx.TAG, "145 handle", t);
                NvUtil.toast(Nv105T.t("th145_trim_fail"));
                finish(null);
            }
        }});
    }

    static boolean isVideo(Context c, Uri u) {
        try {
            String t = c.getContentResolver().getType(u);
            if (t != null) return t.startsWith("video/");
        } catch (Throwable ignored) {}
        String s = String.valueOf(u.getLastPathSegment()).toLowerCase();
        return s.endsWith(".mp4") || s.endsWith(".mkv") || s.endsWith(".webm") || s.endsWith(".3gp") || s.endsWith(".mov");
    }

    static long durationMs(Context c, Uri u) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            if ("file".equals(u.getScheme())) r.setDataSource(u.getPath()); else r.setDataSource(c, u);
            String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            return d == null ? -1 : Long.parseLong(d.trim());
        } catch (Throwable t) { return -1; }
        finally { try { r.release(); } catch (Throwable ignored) {} }
    }

    // ------------------------------------------------------------------ photo
    static boolean savePhoto(Context c, Uri u, File out) {
        ContentResolver cr = c.getContentResolver();
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            InputStream in = cr.openInputStream(u);
            try { BitmapFactory.decodeStream(in, null, o); } finally { if (in != null) in.close(); }
            if (o.outWidth <= 0 || o.outHeight <= 0) return false;
            int ss = 1, m = Math.max(o.outWidth, o.outHeight);
            while (m / (ss * 2) >= 2048) ss *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = ss;
            in = cr.openInputStream(u);
            Bitmap b;
            try { b = BitmapFactory.decodeStream(in, null, o2); } finally { if (in != null) in.close(); }
            if (b == null) return false;
            int rot = 0;
            try {
                InputStream ein = cr.openInputStream(u);
                try {
                    int or = new ExifInterface(ein).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                    rot = or == ExifInterface.ORIENTATION_ROTATE_90 ? 90 : or == ExifInterface.ORIENTATION_ROTATE_180 ? 180 : or == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
                } finally { if (ein != null) ein.close(); }
            } catch (Throwable ignored) {}
            float sc = Math.min(1f, 2048f / Math.max(b.getWidth(), b.getHeight()));
            if (rot != 0 || sc < 1f) {
                Matrix mx = new Matrix();
                mx.postScale(sc, sc);
                mx.postRotate(rot);
                Bitmap r = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), mx, true);
                if (r != b) b.recycle();
                b = r;
            }
            File tmp = new File(out.getPath() + ".tmp");
            OutputStream os = new FileOutputStream(tmp);
            try { b.compress(Bitmap.CompressFormat.JPEG, 92, os); } finally { os.close(); b.recycle(); }
            if (out.exists()) out.delete();
            return tmp.renameTo(out);
        } catch (Throwable t) { Log.w(NvCtx.TAG, "145 photo", t); return false; }
    }

    static boolean copy(Context c, Uri u, File out) {
        try {
            InputStream in = c.getContentResolver().openInputStream(u);
            if (in == null) return false;
            File tmp = new File(out.getPath() + ".tmp");
            OutputStream os = new FileOutputStream(tmp);
            try { byte[] b = new byte[65536]; int r; while ((r = in.read(b)) > 0) os.write(b, 0, r); }
            finally { in.close(); os.close(); }
            if (out.exists()) out.delete();
            return tmp.renameTo(out);
        } catch (Throwable t) { Log.w(NvCtx.TAG, "145 copy", t); return false; }
    }

    // ------------------------------------------------------------------ remux (no re-encode)
    /** Cuts [nearest fitting keyframe to startMs, +winUs) of the video track to out; audio dropped. */
    static boolean cut(Context c, Uri u, long startMs, long winUs, File out) {
        MediaExtractor ex = new MediaExtractor();
        MediaMuxer mux = null;
        File tmp = new File(out.getPath() + ".tmp");
        boolean started = false;
        try {
            if ("file".equals(u.getScheme())) ex.setDataSource(u.getPath()); else ex.setDataSource(c, u, null);
            int track = -1; MediaFormat fmt = null;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                MediaFormat f = ex.getTrackFormat(i);
                String mime = f.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("video/")) { track = i; fmt = f; break; }
            }
            if (track < 0) return false;
            ex.selectTrack(track);
            long durUs = fmt.containsKey(MediaFormat.KEY_DURATION) ? fmt.getLong(MediaFormat.KEY_DURATION) : -1;
            // sync sample table (flags only, no data read)
            ArrayList<Long> sy = new ArrayList<Long>();
            long lastT = 0;
            while (true) {
                long t = ex.getSampleTime();
                if (t < 0) break;
                if ((ex.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0) sy.add(t);
                lastT = Math.max(lastT, t);
                if (!ex.advance()) break;
            }
            if (durUs <= 0) durUs = lastT;
            long[] syncs = new long[sy.size()];
            for (int i = 0; i < syncs.length; i++) syncs[i] = sy.get(i);
            long key = Nv145TrimMath.pickKey(syncs, startMs * 1000L, durUs, winUs);
            long end = Nv145TrimMath.endUs(key, winUs, durUs + 1);
            String mime = fmt.getString(MediaFormat.KEY_MIME);
            int of = (mime.contains("vp8") || mime.contains("vp9")) ? MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM : MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4;
            mux = new MediaMuxer(tmp.getPath(), of);
            int rot = 0;
            try { if (fmt.containsKey("rotation-degrees")) rot = fmt.getInteger("rotation-degrees"); } catch (Throwable ignored) {}
            if (rot == 0) rot = rotation(c, u);
            if (rot != 0 && of == MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4) mux.setOrientationHint(rot);
            int ot = mux.addTrack(fmt);
            mux.start(); started = true;
            int cap = fmt.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE) ? Math.max(fmt.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE), 256 * 1024) : 4 * 1024 * 1024;
            ByteBuffer buf = ByteBuffer.allocateDirect(cap);
            MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
            ex.seekTo(key, MediaExtractor.SEEK_TO_CLOSEST_SYNC);
            int n = 0; boolean sawKey = false;
            while (true) {
                long t = ex.getSampleTime();
                if (t < 0) break;
                if (t >= end && sawKey) {
                    // stop once past the end; B-frame reordering can leave a few earlier-PTS samples, skip nothing important
                    if (t >= end + 500_000L) break;
                    if (!ex.advance()) break;
                    continue;
                }
                int flags = ex.getSampleFlags();
                boolean sync = (flags & MediaExtractor.SAMPLE_FLAG_SYNC) != 0;
                if (!sawKey && !sync) { if (!ex.advance()) break; continue; }
                if (Nv145TrimMath.keep(t, key, end)) {
                    buf.clear();
                    int sz = ex.readSampleData(buf, 0);
                    if (sz < 0) break;
                    bi.set(0, sz, t - key, sync ? MediaCodec.BUFFER_FLAG_KEY_FRAME : 0);
                    mux.writeSampleData(ot, buf, bi);
                    sawKey = true; n++;
                }
                if (!ex.advance()) break;
            }
            mux.stop(); started = false;
            mux.release(); mux = null;
            if (n == 0) { tmp.delete(); return false; }
            if (out.exists()) out.delete();
            return tmp.renameTo(out);
        } catch (Throwable t) {
            Log.w(NvCtx.TAG, "145 cut", t);
            try { tmp.delete(); } catch (Throwable ignored) {}
            return false;
        } finally {
            try { if (mux != null) { if (started) mux.stop(); mux.release(); } } catch (Throwable ignored) {}
            try { ex.release(); } catch (Throwable ignored) {}
        }
    }

    static int rotation(Context c, Uri u) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            if ("file".equals(u.getScheme())) r.setDataSource(u.getPath()); else r.setDataSource(c, u);
            String s = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
            return s == null ? 0 : Integer.parseInt(s.trim());
        } catch (Throwable t) { return 0; }
        finally { try { r.release(); } catch (Throwable ignored) {} }
    }

    /** First frame of a video file as a JPEG (poster for the gallery theme). */
    static boolean frame(File video, File jpg) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(video.getPath());
            Bitmap b = r.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            if (b == null) return false;
            OutputStream os = new FileOutputStream(jpg);
            try { b.compress(Bitmap.CompressFormat.JPEG, 90, os); } finally { os.close(); b.recycle(); }
            return true;
        } catch (Throwable t) { Log.w(NvCtx.TAG, "145 frame", t); return false; }
        finally { try { r.release(); } catch (Throwable ignored) {} }
    }

    // ------------------------------------------------------------------ trim sheet
    static int accent() {
        try { androidx.compose.material3.ColorScheme cs = Nv111.cs(); if (cs != null) return NvTheme.argb(cs.primary) | 0xFF000000; } catch (Throwable ignored) {}
        return 0xFFA98BFF;
    }

    static void sheet(final Activity a, final Uri u, final long dur, final long max, final File out) {
        if (a.isFinishing()) { finish(null); return; }
        final int acc = accent();
        final long win = Nv145TrimMath.window(dur, max);
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        final boolean[] used = {false};
        int pd = NvUtil.dp(a, 18);

        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pd, pd, pd, NvUtil.dp(a, 14));
        GradientDrawable bg = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xF51A1830, 0xF50C0C16});
        float rr = NvUtil.dp(a, 26);
        bg.setCornerRadii(new float[]{rr, rr, rr, rr, 0, 0, 0, 0});
        bg.setStroke(NvUtil.dp(a, 1), (acc & 0xFFFFFF) | 0x55000000);
        root.setBackground(bg);

        View grip = new View(a);
        GradientDrawable gd = new Nv225Gd(); gd.setColor(0x55FFFFFF); gd.setCornerRadius(NvUtil.dp(a, 3));
        grip.setBackground(gd);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(NvUtil.dp(a, 40), NvUtil.dp(a, 5));
        glp.gravity = Gravity.CENTER_HORIZONTAL; glp.bottomMargin = NvUtil.dp(a, 12);
        root.addView(grip, glp);

        TextView title = new TextView(a);
        title.setText(String.format(Nv105T.t("th145_trim_title"), secs(win)));
        title.setTextColor(0xFFF4F2FF); title.setTextSize(19); title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        root.addView(title);
        TextView sub = new TextView(a);
        sub.setText(String.format(Nv105T.t("th145_trim_long"), secs(dur), secs(win)) + "\n" + Nv105T.t("th145_trim_sub"));
        sub.setTextColor(0xB8E8E6F5); sub.setTextSize(13);
        sub.setPadding(0, NvUtil.dp(a, 4), 0, NvUtil.dp(a, 12));
        root.addView(sub);

        // preview
        FrameLayout pv = new FrameLayout(a);
        GradientDrawable pbg = new Nv225Gd(); pbg.setColor(0xFF000000); pbg.setCornerRadius(NvUtil.dp(a, 18));
        pv.setBackground(pbg);
        pv.setClipToOutline(true);
        final Nv145ThVid.VidView vv = new Nv145ThVid.VidView(a);
        vv.crop = false;
        pv.addView(vv, new FrameLayout.LayoutParams(-1, -1));
        root.addView(pv, new LinearLayout.LayoutParams(-1, NvUtil.dp(a, 230)));

        // time label
        final TextView tl = new TextView(a);
        tl.setTextColor(acc); tl.setTextSize(14); tl.setGravity(Gravity.CENTER);
        tl.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tl.setPadding(0, NvUtil.dp(a, 12), 0, NvUtil.dp(a, 8));
        root.addView(tl);

        final Strip st = new Strip(a, dur, win, acc);
        root.addView(st, new LinearLayout.LayoutParams(-1, NvUtil.dp(a, 64)));
        st.onChange = new Runnable() { public void run() {
            tl.setText(Nv145TrimMath.label(st.start) + "  –  " + Nv145TrimMath.label(st.start + win));
            vv.setWindow(st.start, st.start + win);
        }};
        TextView kn = new TextView(a);
        kn.setText(Nv105T.t("th145_trim_key")); kn.setTextColor(0x80E8E6F5); kn.setTextSize(11.5f);
        kn.setPadding(0, NvUtil.dp(a, 8), 0, 0);
        root.addView(kn);

        // buttons
        LinearLayout br = new LinearLayout(a);
        br.setOrientation(LinearLayout.HORIZONTAL);
        br.setPadding(0, NvUtil.dp(a, 14), 0, 0);
        TextView cancel = button(a, Nv105T.t("th145_trim_cancel"), false, acc);
        final TextView use = button(a, Nv105T.t("th145_trim_use"), true, acc);
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, NvUtil.dp(a, 48), 1f);
        b1.rightMargin = NvUtil.dp(a, 6);
        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(0, NvUtil.dp(a, 48), 1f);
        b2.leftMargin = NvUtil.dp(a, 6);
        br.addView(cancel, b1); br.addView(use, b2);
        root.addView(br);

        cancel.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        use.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            used[0] = true;
            final long s = st.start;
            d.dismiss();
            final Dialog pg = progress(a, acc);
            final Context app = a.getApplicationContext();
            NvUtil.NET.execute(new Runnable() { public void run() {
                boolean ok = cut(app, u, s, win * 1000L, out) || copy(app, u, out);
                NvUtil.MAIN.post(new Runnable() { public void run() { try { pg.dismiss(); } catch (Throwable ignored) {} } });
                if (ok) finish(out, true);
                else { NvUtil.toast(Nv105T.t("th145_trim_fail")); finish(null); }
            }});
        }});
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface di) { vv.release(); st.recycle(); if (!used[0]) finish(null); }
        });

        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(0.55f);
        }
        d.show();
        vv.setSource(u);
        st.onChange.run();
        st.loadThumbs(a.getApplicationContext(), u);
    }

    static TextView button(Context c, String s, boolean filled, int acc) {
        TextView t = new TextView(c);
        t.setText(s); t.setGravity(Gravity.CENTER); t.setTextSize(15);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        GradientDrawable g = new Nv225Gd();
        g.setCornerRadius(NvUtil.dp(c, 24));
        if (filled) {
            g.setColors(new int[]{acc, Nv105Theme.mix(acc, 0xFFFFFFFF, 0.25f)});
            g.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
            t.setTextColor(Nv105Theme.lum(acc) > 0.55f ? 0xFF101018 : 0xFFFFFFFF);
        } else {
            g.setColor(0x14FFFFFF);
            g.setStroke(NvUtil.dp(c, 1), 0x40FFFFFF);
            t.setTextColor(0xFFEDEBFA);
        }
        t.setBackground(g);
        return t;
    }

    static Dialog progress(Activity a, int acc) {
        Dialog pg = new Dialog(a);
        pg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        int p = NvUtil.dp(a, 20);
        l.setPadding(p, p, p, p);
        GradientDrawable g = new Nv225Gd(); g.setColor(0xF2161624); g.setCornerRadius(NvUtil.dp(a, 20));
        l.setBackground(g);
        ProgressBar pb = new ProgressBar(a);
        try { pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(acc)); } catch (Throwable ignored) {}
        l.addView(pb, new LinearLayout.LayoutParams(NvUtil.dp(a, 32), NvUtil.dp(a, 32)));
        TextView t = new TextView(a);
        t.setText(Nv105T.t("th145_trim_working")); t.setTextColor(0xFFF0EEFA); t.setTextSize(15);
        t.setPadding(NvUtil.dp(a, 14), 0, 0, 0);
        l.addView(t);
        pg.setContentView(l);
        pg.setCancelable(false);
        if (pg.getWindow() != null) pg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        pg.show();
        return pg;
    }

    /** Thumbnail strip with the draggable window (dimmed outside, glowing accent frame with handles). */
    static final class Strip extends View {
        final long dur, win; final int acc;
        long start;
        Runnable onChange;
        final Bitmap[] th = new Bitmap[10];
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final RectF r = new RectF();
        final Path clip = new Path();
        float downX; long downStart; boolean dragging;
        volatile boolean dead;

        Strip(Context c, long dur, long win, int acc) { super(c); this.dur = dur; this.win = win; this.acc = acc; }

        void loadThumbs(final Context app, final Uri u) {
            NvUtil.NET.execute(new Runnable() { public void run() {
                MediaMetadataRetriever mr = new MediaMetadataRetriever();
                try {
                    mr.setDataSource(app, u);
                    for (int i = 0; i < th.length && !dead; i++) {
                        long us = (long) ((i + 0.5) / th.length * dur * 1000L);
                        Bitmap b = mr.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                        if (b == null) continue;
                        int tw = 160, h = Math.max(1, Math.round(b.getHeight() * (tw / (float) b.getWidth())));
                        Bitmap s = Bitmap.createScaledBitmap(b, tw, h, true);
                        if (s != b) b.recycle();
                        th[i] = s;
                        postInvalidate();
                    }
                } catch (Throwable t) { Log.w(NvCtx.TAG, "145 thumbs", t); }
                finally { try { mr.release(); } catch (Throwable ignored) {} }
            }});
        }

        void recycle() { dead = true; }

        float x(long ms, float w) { return ms / (float) dur * w; }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            float pad = NvUtil.dp(getContext(), 4), rad = NvUtil.dp(getContext(), 12);
            r.set(0, pad, w, h - pad);
            clip.reset(); clip.addRoundRect(r, rad, rad, Path.Direction.CW);
            c.save(); c.clipPath(clip);
            p.setColor(0xFF22223A); c.drawRect(r, p);
            float cw = w / th.length;
            for (int i = 0; i < th.length; i++) {
                Bitmap b = th[i];
                if (b == null) continue;
                float sc = Math.max(cw / b.getWidth(), r.height() / b.getHeight());
                float bw = b.getWidth() * sc, bh = b.getHeight() * sc;
                c.save(); c.clipRect(i * cw, r.top, (i + 1) * cw, r.bottom);
                RectF dst = new RectF(i * cw + (cw - bw) / 2f, r.centerY() - bh / 2f, i * cw + (cw + bw) / 2f, r.centerY() + bh / 2f);
                c.drawBitmap(b, null, dst, p);
                c.restore();
            }
            float x0 = x(start, w), x1 = x(start + win, w);
            p.setColor(0xA6000000);
            c.drawRect(0, r.top, x0, r.bottom, p);
            c.drawRect(x1, r.top, w, r.bottom, p);
            c.restore();
            // frame
            float sw = NvUtil.dp(getContext(), 3);
            RectF f = new RectF(x0 + sw / 2f, sw / 2f, x1 - sw / 2f, h - sw / 2f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(sw * 3f); p.setColor((acc & 0xFFFFFF) | 0x33000000);
            c.drawRoundRect(f, rad, rad, p);
            p.setStrokeWidth(sw);
            p.setShader(new LinearGradient(f.left, 0, f.right, 0, acc, Nv105Theme.mix(acc, 0xFFFFFFFF, 0.45f), Shader.TileMode.CLAMP));
            c.drawRoundRect(f, rad, rad, p);
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            // handles
            float hw = NvUtil.dp(getContext(), 4), hh = h * 0.34f;
            p.setColor(0xFFFFFFFF);
            c.drawRoundRect(new RectF(f.left - hw / 2f, h / 2f - hh / 2f, f.left + hw / 2f, h / 2f + hh / 2f), hw, hw, p);
            c.drawRoundRect(new RectF(f.right - hw / 2f, h / 2f - hh / 2f, f.right + hw / 2f, h / 2f + hh / 2f), hw, hw, p);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float w = getWidth();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    getParent().requestDisallowInterceptTouchEvent(true);
                    downX = e.getX(); downStart = start;
                    float x0 = x(start, w), x1 = x(start + win, w);
                    dragging = e.getX() >= x0 - NvUtil.dp(getContext(), 16) && e.getX() <= x1 + NvUtil.dp(getContext(), 16);
                    if (!dragging) { start = Nv145TrimMath.tap(e.getX(), w, dur, win); downStart = start; dragging = true; changed(); }
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (dragging) { long s = Nv145TrimMath.drag(downStart, e.getX() - downX, w, dur, win); if (s != start) { start = s; changed(); } }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    return true;
            }
            return super.onTouchEvent(e);
        }

        long lastCb;
        void changed() {
            invalidate();
            long now = android.os.SystemClock.uptimeMillis();
            if (onChange != null && now - lastCb > 60) { lastCb = now; onChange.run(); }
            else if (onChange != null) { removeCallbacks(late); postDelayed(late, 70); }
        }
        final Runnable late = new Runnable() { public void run() { if (onChange != null) onChange.run(); } };
    }
}
