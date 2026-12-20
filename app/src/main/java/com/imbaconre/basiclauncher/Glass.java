package com.imbaconre.basiclauncher;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;

/**
 * Hand-written Liquid Glass renderer (the "backdrop" technique used by the
 * Android Liquid Glass libraries): every glass surface samples the content
 * actually behind it, blurs and saturates it, then adds tint, a lens-like
 * zoom, a bright inner rim and a darker outer edge.
 */
public class Glass {

    private static final int BACKDROP_WIDTH = 120;

    /** Downscales the wallpaper and box-blurs it; drawing it back up gives a smooth frosted backdrop. */
    public static Bitmap makeBackdrop(Bitmap src, int widthPx) {
        if (src == null || src.getWidth() == 0 || src.getHeight() == 0) {
            return null;
        }
        int tw = Math.max(8, Math.min(widthPx, src.getWidth()));
        int th = Math.max(8, Math.round(tw * (src.getHeight() / (float) src.getWidth())));
        Bitmap small = Bitmap.createScaledBitmap(src, tw, th, true);
        int[] px = new int[tw * th];
        small.getPixels(px, 0, tw, 0, 0, tw, th);
        int[] tmp = new int[px.length];
        int radius = Math.max(2, tw / 34);
        for (int pass = 0; pass < 2; pass++) {
            boxH(px, tmp, tw, th, radius);
            boxV(tmp, px, tw, th, radius);
        }
        small.setPixels(px, 0, tw, 0, 0, tw, th);
        return small;
    }

    private static void boxH(int[] src, int[] dst, int w, int h, int r) {
        int win = r * 2 + 1;
        for (int y = 0; y < h; y++) {
            int row = y * w;
            int a = 0, rr = 0, gg = 0, bb = 0;
            for (int i = -r; i <= r; i++) {
                int p = src[row + clamp(i, 0, w - 1)];
                a += (p >>> 24) & 0xFF;
                rr += (p >> 16) & 0xFF;
                gg += (p >> 8) & 0xFF;
                bb += p & 0xFF;
            }
            for (int x = 0; x < w; x++) {
                dst[row + x] = ((a / win) << 24) | ((rr / win) << 16) | ((gg / win) << 8) | (bb / win);
                int out = src[row + clamp(x - r, 0, w - 1)];
                int in = src[row + clamp(x + r + 1, 0, w - 1)];
                a += ((in >>> 24) & 0xFF) - ((out >>> 24) & 0xFF);
                rr += ((in >> 16) & 0xFF) - ((out >> 16) & 0xFF);
                gg += ((in >> 8) & 0xFF) - ((out >> 8) & 0xFF);
                bb += (in & 0xFF) - (out & 0xFF);
            }
        }
    }

    private static void boxV(int[] src, int[] dst, int w, int h, int r) {
        int win = r * 2 + 1;
        for (int x = 0; x < w; x++) {
            int a = 0, rr = 0, gg = 0, bb = 0;
            for (int i = -r; i <= r; i++) {
                int p = src[clamp(i, 0, h - 1) * w + x];
                a += (p >>> 24) & 0xFF;
                rr += (p >> 16) & 0xFF;
                gg += (p >> 8) & 0xFF;
                bb += p & 0xFF;
            }
            for (int y = 0; y < h; y++) {
                dst[y * w + x] = ((a / win) << 24) | ((rr / win) << 16) | ((gg / win) << 8) | (bb / win);
                int out = src[clamp(y - r, 0, h - 1) * w + x];
                int in = src[clamp(y + r + 1, 0, h - 1) * w + x];
                a += ((in >>> 24) & 0xFF) - ((out >>> 24) & 0xFF);
                rr += ((in >> 16) & 0xFF) - ((out >> 16) & 0xFF);
                gg += ((in >> 8) & 0xFF) - ((out >> 8) & 0xFF);
                bb += (in & 0xFF) - (out & 0xFF);
            }
        }
    }

    private static int clamp(int v, int lo, int hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    /**
     * Drawable that paints blurred backdrop + tint + sheen + rim for a host view.
     * The backdrop is re-sampled from the host's live window position, so the
     * glass follows scrolling, dragging and repositioning.
     */
    public static class Backdrop extends Drawable {
        private final View host;
        private final View anchor;
        private final Bitmap blurred;
        private final Prefs prefs;
        private final float radiusPx;
        private final boolean solid;
        private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clip = new Path();
        private final RectF rect = new RectF();
        private final Rect srcRect = new Rect();
        private final int[] hostLoc = new int[2];
        private final int[] anchorLoc = new int[2];

        public Backdrop(View host, View anchor, Bitmap blurred, Prefs prefs, float radiusPx, boolean solid) {
            this.host = host;
            this.anchor = anchor;
            this.blurred = blurred;
            this.prefs = prefs;
            this.radiusPx = radiusPx;
            this.solid = solid;

            ColorMatrix cm = new ColorMatrix();
            cm.setSaturation(1.45f);
            ColorMatrix bright = new ColorMatrix(new float[]{
                    1.06f, 0, 0, 0, 6,
                    0, 1.06f, 0, 0, 6,
                    0, 0, 1.06f, 0, 6,
                    0, 0, 0, 1, 0
            });
            cm.postConcat(bright);
            bmpPaint.setColorFilter(new ColorMatrixColorFilter(cm));
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) {
                return;
            }
            float w = b.width();
            float h = b.height();
            float r = Math.min(radiusPx, Math.min(w, h) / 2f);
            rect.set(b.left, b.top, b.right, b.bottom);
            clip.reset();
            clip.addRoundRect(rect, r, r, Path.Direction.CW);
            int save = canvas.save();
            canvas.clipPath(clip);

            // 1. Real backdrop: the blurred content behind this view, with a slight lens zoom.
            if (blurred != null && anchor != null && host != null
                    && host.isAttachedToWindow() && anchor.isAttachedToWindow()) {
                host.getLocationInWindow(hostLoc);
                anchor.getLocationInWindow(anchorLoc);
                int aw = anchor.getWidth();
                int ah = anchor.getHeight();
                if (aw > 0 && ah > 0) {
                    float sx = hostLoc[0] - anchorLoc[0];
                    float sy = hostLoc[1] - anchorLoc[1];
                    float kx = blurred.getWidth() / (float) aw;
                    float ky = blurred.getHeight() / (float) ah;
                    float zoom = 1.07f;
                    float cx = sx + w / 2f;
                    float cy = sy + h / 2f;
                    int left = Math.round((cx - (w * zoom) / 2f) * kx);
                    int top = Math.round((cy - (h * zoom) / 2f) * ky);
                    int right = Math.round((cx + (w * zoom) / 2f) * kx);
                    int bottom = Math.round((cy + (h * zoom) / 2f) * ky);
                    left = clamp(left, 0, blurred.getWidth() - 1);
                    top = clamp(top, 0, blurred.getHeight() - 1);
                    right = clamp(right, left + 1, blurred.getWidth());
                    bottom = clamp(bottom, top + 1, blurred.getHeight());
                    srcRect.set(left, top, right, bottom);
                    canvas.drawBitmap(blurred, srcRect, rect, bmpPaint);
                }
            }

            // 2. Tint layer: Liquid Glass slider 0 = ultraclear, 100 = fully tinted.
            boolean dark = prefs.isDark();
            float t = Math.max(0, Math.min(100, prefs.getGlassLevel())) / 100f;
            float topA = solid ? 0.84f : 0.26f + 0.44f * t;
            float botA = solid ? 0.74f : 0.20f + 0.40f * t;
            int baseTop = dark ? 0xFF24262B : 0xFFFFFFFF;
            int baseBot = dark ? 0xFF141518 : 0xFFFFFFFF;
            fillPaint.setShader(new LinearGradient(0, b.top, 0, b.bottom,
                    Drawables.withAlpha(baseTop, Math.round(topA * 255)),
                    Drawables.withAlpha(baseBot, Math.round(botA * 255)),
                    Shader.TileMode.CLAMP));
            canvas.drawRect(rect, fillPaint);

            // 3. Top sheen: brighter highlight across the top half.
            fillPaint.setShader(new LinearGradient(0, b.top, 0, b.top + h * 0.55f,
                    (dark ? 0x30 : 0x55) << 24 | 0xFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            canvas.drawRect(rect, fillPaint);

            // 4. Soft bottom shade for depth.
            fillPaint.setShader(new LinearGradient(0, b.bottom - h * 0.35f, 0, b.bottom,
                    0x00000000, 0x1A000000, Shader.TileMode.CLAMP));
            canvas.drawRect(rect, fillPaint);
            canvas.restoreToCount(save);

            // 5. Rim: dark outer edge plus bright inner highlight.
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(1.2f);
            strokePaint.setColor(dark ? 0x66000000 : 0x38000000);
            canvas.drawRoundRect(rect, r, r, strokePaint);

            highlightPaint.setStyle(Paint.Style.STROKE);
            highlightPaint.setStrokeWidth(1.1f);
            float inset = 1.4f;
            rect.inset(inset, inset);
            highlightPaint.setColor(dark ? 0x3DFFFFFF : 0x99FFFFFF);
            canvas.drawRoundRect(rect, Math.max(0, r - inset), Math.max(0, r - inset), highlightPaint);
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
