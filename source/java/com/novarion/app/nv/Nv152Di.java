package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.BatteryManager;
import android.os.SystemClock;
import android.util.Log;

/**
 * NovarioN 1.23 vc23 (worker di) — Android side of the Dynamic Island changes:
 *  - one-time migration (pref Nv152DiPure.K_MIG = "di152_mig1"): Lebar 225 dp / Tinggi 45 dp for everybody (C20),
 *    preset Meleleh -> Ombak (C22), "Menempel di bawah" users -> "Menempel di samping" on the RIGHT (C19; the stored
 *    position value 2 is reused, so only the side is written);
 *  - side card prefs (side + vertical centre fraction);
 *  - battery level for the side card (BatteryManager, no permission; cached 30 s).
 * Only called from Nv137Di / Nv145Di (same package).
 */
final class Nv152Di {
    private Nv152Di() {}

    static volatile boolean migChecked;

    static SharedPreferences sp() { return NvCtx.prefs(); }

    /** Runs the one-time migration once per install (cheap no-op afterwards). */
    static void migrate() {
        if (migChecked) return;
        try {
            SharedPreferences p = sp();
            if (p == null) return;
            migChecked = true;
            if (p.getBoolean(Nv152DiPure.K_MIG, false)) return;
            int[] sz = Nv152DiPure.migSize();
            SharedPreferences.Editor e = p.edit();
            e.putInt(Nv148DiGeo.K_W, sz[0]).putInt(Nv148DiGeo.K_H, sz[1]);
            String pre = p.getString(Nv145Di.K_PRESET, null);
            String np = Nv152DiPure.migPreset(pre);
            if (np != null && !np.equals(pre)) e.putString(Nv145Di.K_PRESET, np);
            int pos = p.getInt(Nv148DiGeo.K_POS, 0);
            if (pos == Nv148DiGeo.POS_SIDE) e.putInt(Nv152DiPure.K_SIDE, Nv152DiPure.migSide(pos, p.getInt(Nv152DiPure.K_SIDE, -1)));
            e.putBoolean(Nv152DiPure.K_MIG, true).apply();
        } catch (Throwable t) { migChecked = false; Log.w("NovarioN", "152 di mig", t); }
    }

    static boolean right() {
        try { return Nv152DiPure.side(sp().getInt(Nv152DiPure.K_SIDE, Nv152DiPure.SIDE_RIGHT)) == Nv152DiPure.SIDE_RIGHT; } catch (Throwable e) { return true; }
    }

    static float frac() {
        try { return sp().getFloat(Nv152DiPure.K_SY, Nv152DiPure.SY_DEF); } catch (Throwable e) { return Nv152DiPure.SY_DEF; }
    }

    static void save(boolean right, float frac) {
        try { sp().edit().putInt(Nv152DiPure.K_SIDE, right ? Nv152DiPure.SIDE_RIGHT : Nv152DiPure.SIDE_LEFT).putFloat(Nv152DiPure.K_SY, frac).apply(); } catch (Throwable ignored) {}
    }

    // ---------------------------------------------------------------- battery (no permission needed)
    static long batAt;
    static int batPct = -1, batSt;

    /** {pct (-1 unknown), state 0 normal / 1 low / 2 charging}; re-read at most every 30 s. */
    static int[] battery(Context c) {
        long now = SystemClock.uptimeMillis();
        if (c != null && (batAt == 0 || now - batAt > 30000)) {
            batAt = now;
            try {
                BatteryManager bm = (BatteryManager) c.getSystemService(Context.BATTERY_SERVICE);
                if (bm != null) {
                    int cap = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
                    batPct = Nv152DiPure.pct(cap, 100);
                    batSt = Nv152DiPure.batState(batPct, bm.isCharging());
                }
            } catch (Throwable t) { batPct = -1; batSt = 0; }
        }
        return new int[]{batPct, batSt};
    }
}
