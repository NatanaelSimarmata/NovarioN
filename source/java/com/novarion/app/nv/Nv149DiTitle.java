package com.novarion.app.nv;

import android.content.Context;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.widget.TextView;


final class Nv149DiTitle extends TextView {
    int fitW = -1;
    CharSequence fitText;
    float fitPx = -1;

    Nv149DiTitle(Context c) {
        super(c);
        setSingleLine(false);
        setHorizontallyScrolling(false);
        setMaxLines(Nv149DiPure.MAX_LINES);
        setEllipsize(TextUtils.TruncateAt.END);
        setLineSpacing(0f, 0.94f);
        setIncludeFontPadding(true);
        setTextSize(TypedValue.COMPLEX_UNIT_SP, Nv149DiPure.TI_BASE_SP);
    }

    float sp(float v) { return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics()); }

    @Override protected void onMeasure(int ws, int hs) {
        int mode = MeasureSpec.getMode(ws);
        int w = MeasureSpec.getSize(ws) - getCompoundPaddingLeft() - getCompoundPaddingRight();
        CharSequence t = getText();
        if (mode != MeasureSpec.UNSPECIFIED && w > 0 && (w != fitW || !String.valueOf(t).equals(String.valueOf(fitText)))) {
            fitW = w; fitText = String.valueOf(t);
            final TextPaint p = new TextPaint(getPaint());
            final float mult = getLineSpacingMultiplier();
            Nv149DiPure.Fits m = new Nv149DiPure.Fits() { public boolean ok(String text, float s, int ww) {
                p.setTextSize(sp(s));
                return new StaticLayout(text, p, ww, Layout.Alignment.ALIGN_NORMAL, mult, 0f, true).getLineCount() <= Nv149DiPure.MAX_LINES;
            } };
            float s = Nv149DiPure.fit(m, fitText.toString(), w, Nv149DiPure.TI_BASE_SP, Nv149DiPure.TI_MIN_SP, Nv149DiPure.TI_STEP_SP);
            float px = sp(s);
            if (Math.abs(px - getTextSize()) > 0.5f) setTextSize(TypedValue.COMPLEX_UNIT_PX, px);
            fitPx = px;
        }
        super.onMeasure(ws, hs);
    }
}
