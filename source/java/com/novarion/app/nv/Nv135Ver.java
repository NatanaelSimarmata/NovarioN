package com.novarion.app.nv;

import android.content.Context;
import android.content.pm.PackageInfo;

/** NovarioN 1.22 vc35 task 6: crash / playback-error reports show the real installed version (was hardcoded "1.15 (18)"). */
public final class Nv135Ver {
    public static String line(String old) {
        try {
            Context c = NvCtx.ctx();
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            long vc = android.os.Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
            return old.replace("1.15 (18)", Nv189Pure.plainVersion(p.versionName));   // r33 C6: plain version, nothing beside it
        } catch (Throwable t) { return old; }
    }

    // 1.02 vc39: real installed versionName (Tentang, Studio "app" field, device signature). Was hardcoded "1.00" in Nv110About/Nv115.
    private static volatile String vn;
    public static String name() {
        String v = vn;
        if (v != null) return v;
        try {
            Context c = NvCtx.ctx();
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            if (p.versionName != null && p.versionName.length() > 0) { vn = Nv189Pure.plainVersion(p.versionName); return vn; }
        } catch (Throwable ignored) {}
        return "1.15";
    }

    // 1.09 vc46: real installed versionCode for the old-version gate (config/app2 minVc) and profile "vc".
    // Was Nv115.VC = 30 hardcoded in every build, so minVc 44 blocked ALL builds (2026-12-10 22:00 incident).
    static final int FALLBACK_VC = 23; // 1.23 vc23
    private static volatile int vcc;
    public static int code() {
        int v = vcc;
        if (v > 0) return v;
        try {
            Context c = NvCtx.ctx();
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            long l = android.os.Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
            if (l > 0 && l < Integer.MAX_VALUE) { vcc = (int) l; return vcc; }
        } catch (Throwable ignored) {}
        return FALLBACK_VC;
    }
}
