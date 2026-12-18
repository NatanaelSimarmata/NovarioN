package com.novarion.app.nv;

import android.content.Context;
import android.content.pm.PackageInfo;


public final class Nv135Ver {
    public static String line(String old) {
        try {
            Context c = NvCtx.ctx();
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            long vc = android.os.Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
            return old.replace("1.15 (18)", Nv189Pure.plainVersion(p.versionName));
        } catch (Throwable t) { return old; }
    }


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


    static final int FALLBACK_VC = 23;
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
