package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.GapComposer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import java.util.Collections;
import java.util.Map;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function3;

/**
 * NovarioN 1.14 item 4: "Undang teman" button INSIDE the Listen Together room card (RoomStatusCard: room code,
 * copy link, share) - the card Nova sees right after creating a session (player menu > Dengar Bersama).
 * 1.13 only floated a pill on the listen_together route, which is not where the card lives.
 * Hook: RoomStatusCard's Card content lambda -> cardContent(orig, roomCode): original content, then the button.
 */
public final class Nv114Lt {
    private Nv114Lt() {}

    static final String TAG = NvCtx.TAG;
    static volatile String ROOM;

    private static final Map<Object, ComposableLambdaImpl> CACHE = Collections.synchronizedMap(new java.util.WeakHashMap<Object, ComposableLambdaImpl>());

    public static ComposableLambdaImpl cardContent(final ComposableLambdaImpl orig, String roomCode) {
        if (orig == null) return null;
        ROOM = roomCode;
        try {
            Nv114.touch();
            ComposableLambdaImpl w = CACHE.get(orig);
            if (w != null) return w;
            Function3 f = new Function3() {
                public Object invoke(Object scope, Object composer, Object changed) {
                    ((Function3) orig).invoke(scope, composer, changed);
                    try {
                        GapComposer g = (GapComposer) composer;
                        g.startReplaceGroup(0x4e563144);
                        AndroidView_androidKt.AndroidView(FACTORY, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), UPDATE, (Composer) composer, 0, 0);
                        g.end(false);
                    } catch (Throwable t) { Log.w(TAG, "114 lt button", t); }
                    return Unit.INSTANCE;
                }
            };
            w = new ComposableLambdaImpl(true, 0x4e563145, f);
            CACHE.put(orig, w);
            return w;
        } catch (Throwable t) { Log.w(TAG, "114 lt wrap", t); return orig; }
    }

    static final Function1 FACTORY = new Function1() { public Object invoke(Object o) { return button((Context) o); } };
    static final Function1 UPDATE = new Function1() { public Object invoke(Object o) { return Unit.INSTANCE; } };

    static int dp(Context c, float v) { return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f); }

    static View button(Context c) {
        FrameLayout box = new FrameLayout(c);
        box.setPadding(dp(c, 16), dp(c, 2), dp(c, 16), dp(c, 14));
        TextView b = new TextView(c);
        b.setText("+  " + Nv105T.t("lt113_invite"));
        b.setTextSize(15f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        int acc = Nv110Lib.acc() | 0xFF000000;
        b.setTextColor(Nv111.on(acc));
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(c, 18), dp(c, 12), dp(c, 18), dp(c, 12));
        GradientDrawable g = new Nv225Gd(); g.setColor(acc); g.setCornerRadius(dp(c, 24));
        b.setBackground(g);
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Context ctx = v.getContext();
            android.app.Activity a = Nv112.act(ctx);
            Nv113.inviteDialog(a != null ? a : ctx, ROOM);
        } });
        box.addView(b, new FrameLayout.LayoutParams(-1, -2));
        return Nv132Chat.cardRow(c, box);   // vc32 task 7: + Obrolan ruang button
    }
}
