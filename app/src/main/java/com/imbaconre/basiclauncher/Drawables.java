package com.imbaconre.basiclauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

public class Drawables {

    public static final String[] WALLPAPER_NAMES = {
            "Sky", "Sunset", "Ocean", "Aurora", "Midnight", "Bloom", "Graphite"
    };

    private static final int[][] WALLPAPERS = {
            {0xFFA9D4FF, 0xFFC9C2FF, 0xFFFFD0E4}, // Sky
            {0xFFFFB07A, 0xFFFF7A9C, 0xFF8A5CF6}, // Sunset
            {0xFF0B2C6B, 0xFF1E63C8, 0xFF55D6E8}, // Ocean
            {0xFF072B2E, 0xFF0F6B63, 0xFF7FE3C4}, // Aurora
            {0xFF0A0A12, 0xFF1A1A3A, 0xFF3A2E7A}, // Midnight
            {0xFFFFE1EC, 0xFFD9CCFF, 0xFFBFE3FF}, // Bloom
            {0xFF1C1C1E, 0xFF2C2C2E, 0xFF48484A}  // Graphite
    };

    private static final boolean[] LIGHT_WALLPAPERS = {
            true, false, false, false, false, true, false
    };

    public static int wallpaperCount() {
        return WALLPAPERS.length;
    }

    public static boolean isLightWallpaper(int index) {
        return LIGHT_WALLPAPERS[Math.max(0, Math.min(index, LIGHT_WALLPAPERS.length - 1))];
    }

    private static int clamp(int index) {
        return Math.max(0, Math.min(index, WALLPAPERS.length - 1));
    }

    public static Bitmap makeWallpaper(int index, int width, int height) {
        int[] c = WALLPAPERS[clamp(index)];
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        paint.setShader(new LinearGradient(0, 0, width * 0.35f, height,
                new int[]{c[0], c[1], c[2]}, new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, width, height, paint);

        // Soft glow top-left
        paint.setShader(new RadialGradient(width * 0.18f, height * 0.14f, width * 0.95f,
                new int[]{0x80FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, width, height, paint);

        // Accent glow bottom-right
        paint.setShader(new RadialGradient(width * 0.9f, height * 0.8f, width * 0.9f,
                new int[]{withAlpha(c[2], 0x88), withAlpha(c[2], 0x00)}, null, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, width, height, paint);

        // Deep tone glow near bottom-left
        paint.setShader(new RadialGradient(width * 0.1f, height * 0.95f, width * 0.8f,
                new int[]{withAlpha(c[0], 0x66), withAlpha(c[0], 0x00)}, null, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, width, height, paint);

        return bitmap;
    }

    public static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    public static float averageLuminance(Bitmap bitmap) {
        if (bitmap == null || bitmap.getWidth() == 0 || bitmap.getHeight() == 0) {
            return 0.5f;
        }
        int w = Math.min(bitmap.getWidth(), 48);
        int h = Math.min(bitmap.getHeight(), 48);
        Bitmap small = Bitmap.createScaledBitmap(bitmap, w, h, false);
        long sum = 0;
        int count = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = small.getPixel(x, y);
                int r = (p >> 16) & 0xFF;
                int g = (p >> 8) & 0xFF;
                int b = p & 0xFF;
                sum += (r * 299 + g * 587 + b * 114) / 1000;
                count++;
            }
        }
        return count == 0 ? 0.5f : (sum / (float) count) / 255f;
    }

    public static Drawable roundIcon(Drawable inner, float radiusRatio) {
        if (inner == null) {
            return null;
        }
        return new RoundedIconDrawable(inner, radiusRatio);
    }

    public static class RoundedIconDrawable extends Drawable {
        private final Drawable inner;
        private final float radiusRatio;
        private final Path path = new Path();
        private final RectF rect = new RectF();

        public RoundedIconDrawable(Drawable inner, float radiusRatio) {
            this.inner = inner;
            this.radiusRatio = radiusRatio;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect bounds = getBounds();
            if (bounds.isEmpty()) {
                return;
            }
            rect.set(bounds.left, bounds.top, bounds.right, bounds.bottom);
            path.reset();
            float r = Math.min(bounds.width(), bounds.height()) * radiusRatio;
            path.addRoundRect(rect, r, r, Path.Direction.CW);
            int save = canvas.save();
            canvas.clipPath(path);
            inner.setBounds(bounds.left, bounds.top, bounds.right, bounds.bottom);
            inner.draw(canvas);
            canvas.restoreToCount(save);
        }

        @Override
        public void setAlpha(int alpha) {
            inner.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter colorFilter) {
            inner.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    public static Drawable makeSettingsIcon(Context context, int sizePx) {
        Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        float s = sizePx;
        float cx = s / 2f;
        float cy = s / 2f;

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new LinearGradient(0, 0, 0, s, 0xFFF7F7FA, 0xFFC9C9D2, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, s, s, paint);

        paint.setShader(null);
        paint.setColor(0xFF6E6E76);
        float ringOuter = s * 0.30f;
        float ringInner = s * 0.115f;
        float toothInner = s * 0.26f;
        float toothOuter = s * 0.40f;
        float toothHalf = s * 0.085f;

        canvas.save();
        canvas.translate(cx, cy);
        for (int i = 0; i < 8; i++) {
            canvas.save();
            canvas.rotate(i * 45f);
            RectF tooth = new RectF(-toothHalf, -toothOuter, toothHalf, -toothInner);
            canvas.drawRoundRect(tooth, toothHalf * 0.45f, toothHalf * 0.45f, paint);
            canvas.restore();
        }
        canvas.drawCircle(0, 0, ringOuter, paint);
        paint.setColor(0xFFE9E9EF);
        canvas.drawCircle(0, 0, ringInner, paint);
        canvas.restore();

        return new BitmapDrawable(context.getResources(), bitmap);
    }
}
