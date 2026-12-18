package com.novarion.app.nv;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** NovarioN 1.08 vc45 (worker pl): line icons of the Piringan hitam / landscape player, drawn in a 24-unit box. */
final class Nv145PlIc {
    private Nv145PlIc() {}

    static void stroke(Paint p, float w) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); }
    static void fill(Paint p) { p.setStyle(Paint.Style.FILL); }

    /** Draws icon k centred in a square of side s whose top-left is (0,0). */
    static void draw(Canvas c, String k, float s, Paint p) {
        float u = s / 24f;
        Path h = new Path();
        switch (k) {
            case "vinyl":   // 1.10 view pill: small record (ring, grooves, label dot)
                stroke(p, 1.8f * u);
                c.drawCircle(12 * u, 12 * u, 9.6f * u, p);
                stroke(p, 1.0f * u);
                c.drawArc(new RectF(5.6f * u, 5.6f * u, 18.4f * u, 18.4f * u), 200, 70, false, p);
                c.drawArc(new RectF(5.6f * u, 5.6f * u, 18.4f * u, 18.4f * u), 20, 70, false, p);
                fill(p);
                c.drawCircle(12 * u, 12 * u, 3.0f * u, p);
                break;
            case "play":
                fill(p);
                h.moveTo(8 * u, 5.2f * u); h.lineTo(19 * u, 12 * u); h.lineTo(8 * u, 18.8f * u); h.close();
                c.drawPath(h, p);
                break;
            case "pause":
                fill(p);
                c.drawRoundRect(new RectF(6.5f * u, 5 * u, 10.3f * u, 19 * u), 1.2f * u, 1.2f * u, p);
                c.drawRoundRect(new RectF(13.7f * u, 5 * u, 17.5f * u, 19 * u), 1.2f * u, 1.2f * u, p);
                break;
            case "next":
            case "prev": {
                fill(p);
                c.save();
                if (k.equals("prev")) c.scale(-1, 1, 12 * u, 12 * u);
                h.moveTo(3 * u, 6 * u); h.lineTo(11.5f * u, 12 * u); h.lineTo(3 * u, 18 * u); h.close();
                h.moveTo(11.5f * u, 6 * u); h.lineTo(20 * u, 12 * u); h.lineTo(11.5f * u, 18 * u); h.close();
                c.drawPath(h, p);
                c.restore();
                break;
            }
            case "heart":
            case "heart_on": {
                h.moveTo(12 * u, 20 * u);
                h.cubicTo(4.5f * u, 15 * u, 2.6f * u, 11.2f * u, 3.3f * u, 8.3f * u);
                h.cubicTo(4.2f * u, 4.6f * u, 9.4f * u, 3.9f * u, 12 * u, 7.6f * u);
                h.cubicTo(14.6f * u, 3.9f * u, 19.8f * u, 4.6f * u, 20.7f * u, 8.3f * u);
                h.cubicTo(21.4f * u, 11.2f * u, 19.5f * u, 15 * u, 12 * u, 20 * u);
                h.close();
                if (k.equals("heart_on")) fill(p); else stroke(p, 1.9f * u);
                c.drawPath(h, p);
                break;
            }
            case "shuffle":
                stroke(p, 1.9f * u);
                h.moveTo(3 * u, 7 * u); h.cubicTo(9 * u, 7 * u, 13 * u, 17 * u, 19.5f * u, 17 * u);
                h.moveTo(3 * u, 17 * u); h.cubicTo(9 * u, 17 * u, 13 * u, 7 * u, 19.5f * u, 7 * u);
                h.moveTo(17 * u, 4.5f * u); h.lineTo(19.8f * u, 7 * u); h.lineTo(17 * u, 9.5f * u);
                h.moveTo(17 * u, 14.5f * u); h.lineTo(19.8f * u, 17 * u); h.lineTo(17 * u, 19.5f * u);
                c.drawPath(h, p);
                break;
            case "repeat":
            case "repeat1":
                stroke(p, 1.9f * u);
                h.moveTo(5 * u, 11 * u); h.lineTo(5 * u, 9 * u); h.quadTo(5 * u, 6.5f * u, 7.5f * u, 6.5f * u); h.lineTo(19 * u, 6.5f * u);
                h.moveTo(16.5f * u, 4 * u); h.lineTo(19 * u, 6.5f * u); h.lineTo(16.5f * u, 9 * u);
                h.moveTo(19 * u, 13 * u); h.lineTo(19 * u, 15 * u); h.quadTo(19 * u, 17.5f * u, 16.5f * u, 17.5f * u); h.lineTo(5 * u, 17.5f * u);
                h.moveTo(7.5f * u, 15 * u); h.lineTo(5 * u, 17.5f * u); h.lineTo(7.5f * u, 20 * u);
                c.drawPath(h, p);
                if (k.equals("repeat1")) {
                    fill(p);
                    Paint t = new Paint(p); t.setTextSize(7.5f * u); t.setTextAlign(Paint.Align.CENTER); t.setFakeBoldText(true);
                    c.drawText("1", 12 * u, 14.6f * u, t);
                }
                break;
            case "lyrics":
                stroke(p, 1.9f * u);
                c.drawLine(3.5f * u, 6 * u, 14 * u, 6 * u, p);
                c.drawLine(3.5f * u, 11 * u, 14 * u, 11 * u, p);
                c.drawLine(3.5f * u, 16 * u, 9.5f * u, 16 * u, p);
                c.drawLine(18.5f * u, 4.5f * u, 18.5f * u, 16 * u, p);
                c.drawLine(18.5f * u, 4.5f * u, 21 * u, 5.6f * u, p);
                fill(p); c.drawCircle(16.4f * u, 17 * u, 2.3f * u, p);
                break;
            case "queue":
                stroke(p, 1.9f * u);
                c.drawLine(3.5f * u, 6 * u, 15 * u, 6 * u, p);
                c.drawLine(3.5f * u, 11 * u, 15 * u, 11 * u, p);
                c.drawLine(3.5f * u, 16 * u, 10 * u, 16 * u, p);
                c.drawLine(17.5f * u, 12.5f * u, 17.5f * u, 20.5f * u, p);
                c.drawLine(13.5f * u, 16.5f * u, 21.5f * u, 16.5f * u, p);
                break;
            case "headphones":
                stroke(p, 1.9f * u);
                c.drawArc(new RectF(4 * u, 4 * u, 20 * u, 20 * u), 180, 180, false, p);
                fill(p);
                c.drawRoundRect(new RectF(3.2f * u, 12 * u, 8 * u, 20 * u), 1.8f * u, 1.8f * u, p);
                c.drawRoundRect(new RectF(16 * u, 12 * u, 20.8f * u, 20 * u), 1.8f * u, 1.8f * u, p);
                break;
            case "moon":   // r22: ambient mode in the Vinyl heart/headset pill
                stroke(p, 1.9f * u);
                h.moveTo(15 * u, 3.5f * u);
                h.cubicTo(7 * u, 4 * u, 4 * u, 13 * u, 9 * u, 18 * u);
                h.cubicTo(13 * u, 22 * u, 19 * u, 20 * u, 21 * u, 15 * u);
                h.cubicTo(15 * u, 17 * u, 10 * u, 10 * u, 15 * u, 3.5f * u);
                c.drawPath(h, p);
                break;
            case "device":
                stroke(p, 1.8f * u);
                c.drawRoundRect(new RectF(3 * u, 5 * u, 17 * u, 15 * u), 1.6f * u, 1.6f * u, p);
                c.drawLine(7 * u, 18.5f * u, 13 * u, 18.5f * u, p);
                c.drawRoundRect(new RectF(16 * u, 9 * u, 21.5f * u, 19.5f * u), 1.4f * u, 1.4f * u, p);
                break;
            case "more":
                fill(p);
                c.drawCircle(12 * u, 5.5f * u, 1.9f * u, p);
                c.drawCircle(12 * u, 12 * u, 1.9f * u, p);
                c.drawCircle(12 * u, 18.5f * u, 1.9f * u, p);
                break;
            case "down":
                stroke(p, 2.2f * u);
                h.moveTo(6 * u, 9.5f * u); h.lineTo(12 * u, 15 * u); h.lineTo(18 * u, 9.5f * u);
                c.drawPath(h, p);
                break;
            case "plus":
                stroke(p, 2f * u);
                c.drawLine(12 * u, 6 * u, 12 * u, 18 * u, p); c.drawLine(6 * u, 12 * u, 18 * u, 12 * u, p);
                break;
            case "minus":
                stroke(p, 2f * u);
                c.drawLine(6 * u, 12 * u, 18 * u, 12 * u, p);
                break;
            case "close":
                stroke(p, 2f * u);
                c.drawLine(6.5f * u, 6.5f * u, 17.5f * u, 17.5f * u, p); c.drawLine(17.5f * u, 6.5f * u, 6.5f * u, 17.5f * u, p);
                break;
            case "moreh":   // 200: horizontal ... (Gambar reference)
                fill(p);
                c.drawCircle(5.5f * u, 12 * u, 1.9f * u, p);
                c.drawCircle(12 * u, 12 * u, 1.9f * u, p);
                c.drawCircle(18.5f * u, 12 * u, 1.9f * u, p);
                break;
            case "spk_lo":   // 200: speaker, small (volume left end)
            case "spk_hi": { // 200: speaker, large with waves (volume right end)
                fill(p);
                h.moveTo(3.5f * u, 9.8f * u); h.lineTo(7.5f * u, 9.8f * u);
                h.lineTo(12.5f * u, 5.5f * u); h.lineTo(12.5f * u, 18.5f * u);
                h.lineTo(7.5f * u, 14.2f * u); h.lineTo(3.5f * u, 14.2f * u); h.close();
                c.drawPath(h, p);
                if (k.equals("spk_hi")) {
                    stroke(p, 1.8f * u);
                    c.drawArc(new RectF(11.5f * u, 8.5f * u, 18.5f * u, 15.5f * u), -55, 110, false, p);
                    c.drawArc(new RectF(11.5f * u, 5.5f * u, 21.5f * u, 18.5f * u), -55, 110, false, p);
                }
                break;
            }
            case "lyricq":   // 200: quote bubble (Gambar bottom-left, reference)
                stroke(p, 1.8f * u);
                c.drawRoundRect(new RectF(3.5f * u, 5 * u, 20.5f * u, 16.5f * u), 3 * u, 3 * u, p);
                h.moveTo(8 * u, 16.5f * u); h.lineTo(8 * u, 20.5f * u); h.lineTo(13 * u, 16.5f * u);
                c.drawPath(h, p);
                fill(p);
                c.drawCircle(9 * u, 10.8f * u, 1.5f * u, p);
                c.drawCircle(15 * u, 10.8f * u, 1.5f * u, p);
                break;
            case "list":   // 200: plain list lines (Gambar bottom-right, reference)
                stroke(p, 1.9f * u);
                c.drawLine(8.5f * u, 6 * u, 20.5f * u, 6 * u, p);
                c.drawLine(8.5f * u, 12 * u, 20.5f * u, 12 * u, p);
                c.drawLine(8.5f * u, 18 * u, 20.5f * u, 18 * u, p);
                fill(p);
                c.drawCircle(4.5f * u, 6 * u, 1.4f * u, p);
                c.drawCircle(4.5f * u, 12 * u, 1.4f * u, p);
                c.drawCircle(4.5f * u, 18 * u, 1.4f * u, p);
                break;
            case "globe":   // 261: terjemahan lirik (mode lirik lebar)
                stroke(p, 1.8f * u);
                c.drawCircle(12 * u, 12 * u, 8.6f * u, p);
                c.drawLine(3.4f * u, 12 * u, 20.6f * u, 12 * u, p);
                c.drawArc(new RectF(7.6f * u, 3.4f * u, 16.4f * u, 20.6f * u), 90, 180, false, p);
                c.drawArc(new RectF(7.6f * u, 3.4f * u, 16.4f * u, 20.6f * u), 270, 180, false, p);
                break;
            default:
                break;
        }
    }
}
