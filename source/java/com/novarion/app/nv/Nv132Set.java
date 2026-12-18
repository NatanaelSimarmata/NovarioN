package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.graphics.painter.Painter;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function2;

/**
 * NovarioN 1.22 vc32 (task 1, Nova 09:22): the only settings entry for the optional AI pack —
 * Pengaturan › Penyimpanan, directly below "Hapus semua unduhan". Shows the installed size; tap = Unduh / Hapus.
 */
public final class Nv132Set {
    static final String TAG = "NvAiPack";
    /** title lambda of "Hapus semua unduhan" (StorageSettings, group "Penyimpanan"). */
    static final String CLEAR_ALL = "lambda$241772953";
    private static Material3SettingsItem row, locRow;
    private static androidx.compose.runtime.ParcelableSnapshotMutableState tick;

    static androidx.compose.runtime.ParcelableSnapshotMutableState tick() {
        if (tick == null) tick = new androidx.compose.runtime.ParcelableSnapshotMutableState(Integer.valueOf(0), androidx.compose.runtime.NeverEqualPolicy.INSTANCE);
        return tick;
    }

    static void bump() {
        try { Object v = tick().getValue(); tick().setValue(Integer.valueOf((v instanceof Integer ? (Integer) v : 0) + 1)); } catch (Throwable ignored) {}
    }

    /** Re-draws the row text while a download runs (progress), and once more at the end. */
    static void follow() {
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
            bump();
            if (Nv132Pack.busy) NvUtil.MAIN.postDelayed(this, 500);
        }}, 300);
    }

    /** Called from Nv109.filter for every settings group. */
    static void addStorage(List<Object> out) {
        Object clear = Nv109.field(Nv109.SS, CLEAR_ALL);
        if (clear == null) return;
        for (int i = 0; i < out.size(); i++) {
            Object o = out.get(i);
            if (!(o instanceof Material3SettingsItem) || ((Material3SettingsItem) o).title != clear) continue;
            if (i + 1 < out.size() && out.get(i + 1) == row && row != null) return;   // already added (row + locRow)
            if (row == null) {
                Nv132Pack.init();
                Painter icon = ((Material3SettingsItem) o).icon;
                row = new Material3SettingsItem(icon, Nv109.label("ai132_set"), desc(), (ComposableLambdaImpl) null,
                        false, false, true, new Function0() {
                            public Object invoke() { tap(); return Unit.INSTANCE; }
                        }, 0);
            }
            out.add(i + 1, row);
            // 1.22 vc32 (task 9): Lokasi simpan proyek, right below Alat AI
            if (locRow == null) {
                Nv132Proj.init();
                locRow = new Material3SettingsItem(((Material3SettingsItem) o).icon, Nv109.label("pj132_loc"), new Function2() {
                    public Object invoke(Object c, Object k) {
                        try { tick().getValue(); } catch (Throwable ignored) {}
                        Context x = NvCtx.ctx();
                        String sub = "";
                        try { sub = x == null ? "" : Nv132Proj.locSub(x); } catch (Throwable ignored) {}
                        com.novarion.app.nvc.NvC.text(sub, (Composer) c);
                        return Unit.INSTANCE;
                    }
                }, (ComposableLambdaImpl) null, false, false, true, new Function0() {
                    public Object invoke() {
                        try { Nv132Proj.locPick(NvCtx.activity(), new Runnable() { public void run() { bump(); } }); } catch (Throwable t) { Log.w(TAG, "loc", t); }
                        return Unit.INSTANCE;
                    }
                }, 0);
            }
            out.add(i + 2, locRow);
            return;
        }
    }

    static Function2 desc() {
        return new Function2() {
            public Object invoke(Object c, Object i) {
                try { tick().getValue(); } catch (Throwable ignored) {}   // read -> recomposed after bump()
                Context x = NvCtx.ctx();
                com.novarion.app.nvc.NvC.text(x == null ? "" : Nv132Pack.rowSub(x), (Composer) c);
                return Unit.INSTANCE;
            }
        };
    }

    static void tap() {
        try {
            Activity a = NvCtx.activity();
            Nv132Pack.rowTap(a, new Runnable() { public void run() { bump(); follow(); } });
        } catch (Throwable t) { Log.w(TAG, "settings row", t); }
    }
}
