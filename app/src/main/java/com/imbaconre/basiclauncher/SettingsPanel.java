package com.imbaconre.basiclauncher;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class SettingsPanel {

    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private final MainActivity act;
    private final Context ctx;

    public SettingsPanel(MainActivity activity) {
        this.act = activity;
        this.ctx = activity;
    }

    public void build(LinearLayout content) {
        final Prefs prefs = act.prefs;
        content.removeAllViews();

        // Header
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(act.dp(2), act.dp(6), 0, act.dp(8));

        TextView title = new TextView(ctx);
        title.setText("Settings");
        title.setTextColor(act.labelColor());
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 32);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, WRAP, 1f));

        TextView done = new TextView(ctx);
        done.setText("Done");
        done.setTextColor(act.accentColor());
        done.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        done.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        done.setPadding(act.dp(12), act.dp(8), act.dp(4), act.dp(8));
        done.setOnClickListener(v -> act.closeSettings());
        header.addView(done);
        content.addView(header, new LinearLayout.LayoutParams(MATCH, WRAP));

        // ---------------- APPEARANCE
        LinearLayout appearance = section(content, "APPEARANCE");
        appearance.addView(row("Dark Appearance", iosSwitch(prefs.isDark(), value -> {
            prefs.setDark(value);
            act.onSettingsChanged();
        })));
        appearance.addView(divider());
        appearance.addView(row("Icon Size", segmented(new String[]{"Default", "Large"}, prefs.isLargeIcons() ? 1 : 0, index -> {
            prefs.setLargeIcons(index == 1);
            act.onSettingsChanged();
        })));
        appearance.addView(divider());
        appearance.addView(row("Icon Style", segmented(new String[]{"Default", "Dark", "Tinted"}, prefs.getIconStyle(), index -> {
            prefs.setIconStyle(index);
            act.onSettingsChanged();
        })));
        appearance.addView(divider());
        LinearLayout glassWrap = new LinearLayout(ctx);
        glassWrap.setOrientation(LinearLayout.VERTICAL);
        glassWrap.setPadding(act.dp(10), act.dp(4), act.dp(10), act.dp(10));
        glassWrap.addView(glassSliderBlock(), new LinearLayout.LayoutParams(MATCH, WRAP));
        appearance.addView(glassWrap, new LinearLayout.LayoutParams(MATCH, WRAP));
        appearance.addView(divider());
        appearance.addView(row("Show App Labels", iosSwitch(prefs.showLabels(), value -> {
            prefs.setShowLabels(value);
            act.onSettingsChanged();
        })));
        appearance.addView(divider());
        appearance.addView(row("Show Search Pill", iosSwitch(prefs.showSearchPill(), value -> {
            prefs.setShowSearchPill(value);
            act.onSettingsChanged();
        })));
        appearance.addView(divider());
        appearance.addView(row("Show Page Dots", iosSwitch(prefs.showDots(), value -> {
            prefs.setShowDots(value);
            act.onSettingsChanged();
        })));

        // ---------------- WALLPAPER
        LinearLayout wallpaper = section(content, "WALLPAPER");
        HorizontalScrollView hsv = new HorizontalScrollView(ctx);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        hsv.setClipToPadding(false);
        LinearLayout thumbs = new LinearLayout(ctx);
        thumbs.setOrientation(LinearLayout.HORIZONTAL);
        thumbs.setPadding(act.dp(12), act.dp(14), act.dp(12), act.dp(10));

        boolean custom = prefs.getCustomWallpaper() != null;
        int current = prefs.getWallpaperIndex();
        for (int i = 0; i < Drawables.wallpaperCount(); i++) {
            final int index = i;
            boolean selected = !custom && current == i;

            FrameLayout wrap = new FrameLayout(ctx);
            GradientDrawable ring = new GradientDrawable();
            ring.setCornerRadius(act.dp(17));
            ring.setColor(selected ? act.accentColor() : 0x00000000);
            wrap.setBackground(ring);
            wrap.setPadding(act.dp(3), act.dp(3), act.dp(3), act.dp(3));

            Bitmap bmp = Drawables.makeWallpaper(i, act.dp(78), act.dp(136));
            ImageView iv = new ImageView(ctx);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImageBitmap(bmp);
            GradientDrawable clip = new GradientDrawable();
            clip.setCornerRadius(act.dp(14));
            clip.setColor(0xFF888888);
            iv.setBackground(clip);
            iv.setClipToOutline(true);
            iv.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            wrap.addView(iv, new FrameLayout.LayoutParams(act.dp(78), act.dp(136)));

            wrap.setOnClickListener(v -> {
                prefs.setWallpaperIndex(index);
                prefs.setCustomWallpaper(null);
                act.onWallpaperSelected();
            });
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(WRAP, WRAP);
            wlp.rightMargin = act.dp(8);
            thumbs.addView(wrap, wlp);
        }
        hsv.addView(thumbs, new FrameLayout.LayoutParams(WRAP, WRAP));
        wallpaper.addView(hsv, new LinearLayout.LayoutParams(MATCH, WRAP));

        wallpaper.addView(divider());
        LinearLayout choose = row("Choose from Photos", chevron());
        choose.setOnClickListener(v -> act.pickWallpaper());
        wallpaper.addView(choose);

        if (custom) {
            wallpaper.addView(divider());
            TextView remove = new TextView(ctx);
            remove.setText("Remove Photo");
            remove.setTextColor(0xFFFF3B30);
            remove.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
            remove.setPadding(act.dp(16), act.dp(14), act.dp(16), act.dp(14));
            remove.setOnClickListener(v -> {
                prefs.setCustomWallpaper(null);
                act.onWallpaperSelected();
            });
            wallpaper.addView(remove, new LinearLayout.LayoutParams(MATCH, WRAP));
        }

        TextView note = new TextView(ctx);
        note.setText("Photo wallpapers are tinted automatically; the status bar and icon labels switch between light and dark to stay readable.");
        note.setTextColor(act.secondaryLabelColor());
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        note.setPadding(act.dp(16), act.dp(8), act.dp(16), 0);
        content.addView(note, new LinearLayout.LayoutParams(MATCH, WRAP));

        // ---------------- HOME SCREEN
        LinearLayout home = section(content, "HOME SCREEN");
        LinearLayout reset = row("Reset Home Layout", null);
        TextView resetTitle = (TextView) reset.getChildAt(0);
        resetTitle.setTextColor(act.accentColor());
        reset.setOnClickListener(v -> act.resetHomeLayout());
        home.addView(reset);
        home.addView(divider());
        home.addView(row("Apps on Home", valueText(String.valueOf(act.homeAppCount()))));

        // ---------------- DEFAULT LAUNCHER
        LinearLayout def = section(content, "DEFAULT LAUNCHER");
        LinearLayout defRow = new LinearLayout(ctx);
        defRow.setOrientation(LinearLayout.HORIZONTAL);
        defRow.setGravity(Gravity.CENTER_VERTICAL);
        defRow.setPadding(act.dp(16), act.dp(10), act.dp(12), act.dp(10));

        LinearLayout defText = new LinearLayout(ctx);
        defText.setOrientation(LinearLayout.VERTICAL);
        TextView defTitle = new TextView(ctx);
        defTitle.setText("Basic Launcher");
        defTitle.setTextColor(act.labelColor());
        defTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        defText.addView(defTitle, new LinearLayout.LayoutParams(MATCH, WRAP));
        TextView defSub = new TextView(ctx);
        boolean isDefault = act.isDefaultHome();
        defSub.setText(isDefault ? "Default home app" : "Not the default home app");
        defSub.setTextColor(act.secondaryLabelColor());
        defSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        defText.addView(defSub, new LinearLayout.LayoutParams(MATCH, WRAP));
        defRow.addView(defText, new LinearLayout.LayoutParams(0, WRAP, 1f));

        TextView open = new TextView(ctx);
        open.setText(isDefault ? "Home Settings" : "Set as Default");
        open.setTextColor(act.accentColor());
        open.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        open.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        open.setPadding(act.dp(10), act.dp(8), act.dp(6), act.dp(8));
        open.setOnClickListener(v -> act.openHomeSettings());
        defRow.addView(open);
        def.addView(defRow, new LinearLayout.LayoutParams(MATCH, WRAP));

        // ---------------- ABOUT
        LinearLayout about = section(content, "ABOUT");
        TextView aboutText = new TextView(ctx);
        aboutText.setText("Basic Launcher 2.2\nAn iOS 27-style home screen written from scratch: Liquid Glass with live backdrop blur, pages, dock, App Library, Spotlight search and these settings. No third-party libraries.");
        aboutText.setTextColor(act.secondaryLabelColor());
        aboutText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        aboutText.setLineSpacing(0f, 1.15f);
        aboutText.setPadding(act.dp(16), act.dp(12), act.dp(16), act.dp(14));
        about.addView(aboutText, new LinearLayout.LayoutParams(MATCH, WRAP));
    }

    private LinearLayout glassSliderBlock() {
        final Prefs prefs = act.prefs;
        final LinearLayout block = new LinearLayout(ctx);
        block.setOrientation(LinearLayout.VERTICAL);
        block.setPadding(act.dp(14), act.dp(10), act.dp(14), act.dp(8));
        block.setBackground(act.glassFor(block, 16));

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = new TextView(ctx);
        t.setText("Liquid Glass");
        t.setTextColor(act.labelColor());
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        top.addView(t, new LinearLayout.LayoutParams(0, WRAP, 1f));
        final TextView value = new TextView(ctx);
        value.setText(prefs.getGlassLevel() + "%");
        value.setTextColor(act.secondaryLabelColor());
        value.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        top.addView(value);
        block.addView(top, new LinearLayout.LayoutParams(MATCH, WRAP));

        SeekBar bar = new SeekBar(ctx);
        bar.setMax(100);
        bar.setProgress(prefs.getGlassLevel());
        bar.setPadding(act.dp(2), act.dp(6), act.dp(2), act.dp(4));
        bar.setProgressTintList(ColorStateList.valueOf(act.accentColor()));
        bar.setThumbTintList(ColorStateList.valueOf(0xFFFFFFFF));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(prefs.isDark() ? 0x40FFFFFF : 0x26000000));
        bar.setSplitTrack(false);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                value.setText(progress + "%");
                if (fromUser) {
                    prefs.setGlassLevel(progress);
                    block.invalidate();
                    act.onGlassChanged();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        block.addView(bar, new LinearLayout.LayoutParams(MATCH, WRAP));

        LinearLayout labels = new LinearLayout(ctx);
        labels.setOrientation(LinearLayout.HORIZONTAL);
        TextView clear = new TextView(ctx);
        clear.setText("Ultraclear");
        clear.setTextColor(act.secondaryLabelColor());
        clear.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        labels.addView(clear, new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView tinted = new TextView(ctx);
        tinted.setText("Tinted");
        tinted.setTextColor(act.secondaryLabelColor());
        tinted.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        labels.addView(tinted);
        block.addView(labels, new LinearLayout.LayoutParams(MATCH, WRAP));
        return block;
    }

    private LinearLayout section(LinearLayout content, String caption) {
        TextView cap = new TextView(ctx);
        cap.setText(caption);
        cap.setTextColor(act.secondaryLabelColor());
        cap.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        cap.setPadding(act.dp(16), act.dp(22), 0, act.dp(7));
        content.addView(cap, new LinearLayout.LayoutParams(MATCH, WRAP));

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(act.dp(12));
        g.setColor(act.cardColor());
        card.setBackground(g);
        content.addView(card, new LinearLayout.LayoutParams(MATCH, WRAP));
        return card;
    }

    private LinearLayout row(String titleText, View right) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(act.dp(50));
        row.setPadding(act.dp(16), act.dp(8), act.dp(14), act.dp(8));

        TextView t = new TextView(ctx);
        t.setText(titleText);
        t.setTextColor(act.labelColor());
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        row.addView(t, new LinearLayout.LayoutParams(0, WRAP, 1f));

        if (right != null) {
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(WRAP, WRAP);
            rlp.leftMargin = act.dp(10);
            row.addView(right, rlp);
        }
        return row;
    }

    private View divider() {
        View v = new View(ctx);
        v.setBackgroundColor(act.separatorColor());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, Math.max(1, act.dp(0.5f)));
        lp.leftMargin = act.dp(16);
        v.setLayoutParams(lp);
        return v;
    }

    private TextView valueText(String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(act.secondaryLabelColor());
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        return tv;
    }

    private ImageView chevron() {
        ImageView iv = new ImageView(ctx);
        iv.setImageResource(R.drawable.ic_chevron_right);
        iv.setColorFilter(0xFFC4C4C6);
        iv.setLayoutParams(new LinearLayout.LayoutParams(act.dp(13), act.dp(18)));
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        return iv;
    }

    private Switch iosSwitch(boolean checked, BoolFn onChange) {
        Switch sw = new Switch(ctx);
        int[][] states = new int[][]{{android.R.attr.state_checked}, {}};
        int[] track = new int[]{0xFF34C759, act.prefs.isDark() ? 0xFF39393D : 0xFFE9E9EB};
        sw.setTrackTintList(new ColorStateList(states, track));
        sw.setThumbTintList(ColorStateList.valueOf(0xFFFFFFFF));
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> onChange.run(isChecked));
        return sw;
    }

    private LinearLayout segmented(String[] options, int selected, IntFn onSelect) {
        LinearLayout seg = new LinearLayout(ctx);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setBackground(act.glassFor(seg, 11));
        seg.setPadding(act.dp(2), act.dp(2), act.dp(2), act.dp(2));

        for (int i = 0; i < options.length; i++) {
            final int index = i;
            boolean sel = i == selected;
            TextView t = new TextView(ctx);
            t.setText(options[i]);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            t.setGravity(Gravity.CENTER);
            t.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            t.setTextColor(sel ? act.labelColor()
                    : (act.prefs.isDark() ? 0xFFEBEBF5 : 0xFF3C3C43));
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(act.dp(7));
            g.setColor(sel ? (act.prefs.isDark() ? 0xFF636366 : 0xFFFFFFFF) : 0x00000000);
            if (sel && !act.prefs.isDark()) {
                g.setStroke(Math.max(1, act.dp(0.5f)), 0x14000000);
            }
            t.setBackground(g);
            t.setPadding(act.dp(14), act.dp(6), act.dp(14), act.dp(6));
            t.setOnClickListener(v -> onSelect.run(index));
            seg.addView(t, new LinearLayout.LayoutParams(WRAP, WRAP));
        }
        return seg;
    }

    private interface BoolFn {
        void run(boolean value);
    }

    private interface IntFn {
        void run(int value);
    }
}
