package com.novarion.app.nv;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

/**
 * 1.05 build 2 (TUGAS 1/3 fix): invisible stand-in for the removed widget settings screen.
 * Some launchers keep the old provider info (with the 1.04 configure activity) cached; when the user drops the widget
 * they launch that activity, and if it is missing (or returns CANCELED) the launcher deletes the widget at once.
 * This activity (reached through an activity-alias with the old class name) shows NOTHING: it accepts the widget
 * with RESULT_OK, asks for an immediate render and finishes in the same frame.
 */
public final class Nv105WidgetOk extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int id = AppWidgetManager.INVALID_APPWIDGET_ID;
        try {
            Intent in = getIntent();
            if (in != null && in.getExtras() != null)
                id = in.getExtras().getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        } catch (Throwable ignored) {}
        Intent res = new Intent();
        res.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
        setResult(RESULT_OK, res);
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            try {
                AppWidgetManager m = AppWidgetManager.getInstance(this);
                android.appwidget.AppWidgetProviderInfo info = m.getAppWidgetInfo(id);
                ComponentName prov = info != null ? info.provider : null;
                Intent up = new Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
                if (prov != null) up.setComponent(prov); else up.setPackage(getPackageName());
                up.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, new int[]{id});
                sendBroadcast(up);
            } catch (Throwable t) { Log.w("NovarioN", "widgetOk", t); }
        }
        finish();
        overridePendingTransition(0, 0);
    }
}
