package com.imbaconre.basiclauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

public class StatusBarView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private int iconColor = Color.WHITE;
    private int batteryPct = 100;
    private boolean charging = false;
    private String time = "";

    public StatusBarView(Context context) {
        super(context);
        float density = getResources().getDisplayMetrics().density;
        textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        textPaint.setTextSize(16f * getResources().getDisplayMetrics().scaledDensity);
        textPaint.setColor(iconColor);
        paint.setColor(iconColor);
    }

    public void setIconColor(int color) {
        if (iconColor != color) {
            iconColor = color;
            textPaint.setColor(color);
            paint.setColor(color);
            invalidate();
        }
    }

    public void setBattery(int pct, boolean isCharging) {
        int clamped = Math.max(0, Math.min(100, pct));
        if (batteryPct != clamped || charging != isCharging) {
            batteryPct = clamped;
            charging = isCharging;
            invalidate();
        }
    }

    public void setTime(String value) {
        if (value != null && !value.equals(time)) {
            time = value;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float d = getResources().getDisplayMetrics().density;
        float cy = h / 2f;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(iconColor);

        // Clock
        float tx = 28f * d;
        float ty = cy - (textPaint.descent() + textPaint.ascent()) / 2f;
        canvas.drawText(time, tx, ty, textPaint);

        // Battery
        float margin = 20f * d;
        float bw = 25f * d;
        float bh = 12.5f * d;
        float bx2 = w - margin - 2f * d;
        float bx1 = bx2 - bw;
        float by1 = cy - bh / 2f;
        float by2 = cy + bh / 2f;

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.1f * d);
        paint.setStrokeCap(Paint.Cap.ROUND);
        rect.set(bx1 + 0.55f * d, by1 + 0.55f * d, bx2 - 0.55f * d, by2 - 0.55f * d);
        canvas.drawRoundRect(rect, 3.4f * d, 3.4f * d, paint);

        paint.setStyle(Paint.Style.FILL);
        rect.set(bx2 + 0.7f * d, cy - 2.1f * d, bx2 + 2.1f * d, cy + 2.1f * d);
        canvas.drawRoundRect(rect, 0.9f * d, 0.9f * d, paint);

        float innerPad = 2.3f * d;
        float fillW = (bw - 2f * innerPad) * batteryPct / 100f;
        if (fillW > 0.4f * d) {
            paint.setColor(batteryPct <= 20 && !charging ? 0xFFFF3B30 : iconColor);
            rect.set(bx1 + innerPad, by1 + innerPad, bx1 + innerPad + fillW, by2 - innerPad);
            canvas.drawRoundRect(rect, 1.5f * d, 1.5f * d, paint);
            paint.setColor(iconColor);
        }

        // Wi-Fi
        float wifiCx = bx1 - 17f * d;
        float wifiCy = cy + 4.6f * d;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.7f * d);
        paint.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 1; i <= 3; i++) {
            float r = 3.0f * d * i;
            rect.set(wifiCx - r, wifiCy - r, wifiCx + r, wifiCy + r);
            canvas.drawArc(rect, -135f, 90f, false, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(wifiCx, wifiCy - 0.4f * d, 1.35f * d, paint);

        // Signal bars
        float sigRight = wifiCx - 18f * d;
        float barW = 3.0f * d;
        float gap = 1.9f * d;
        float[] heights = {4.5f, 7.0f, 9.5f, 12.0f};
        float bottom = cy + 5.6f * d;
        for (int i = 0; i < 4; i++) {
            float x2 = sigRight - (3 - i) * (barW + gap);
            float x1 = x2 - barW;
            float top = bottom - heights[i] * d;
            rect.set(x1, top, x2, bottom);
            canvas.drawRoundRect(rect, 1.0f * d, 1.0f * d, paint);
        }
    }
}
