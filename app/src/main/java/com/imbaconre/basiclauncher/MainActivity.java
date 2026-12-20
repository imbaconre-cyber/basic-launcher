package com.imbaconre.basiclauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MainActivity extends Activity {

    private static final int REQ_PICK_WALLPAPER = 1001;
    private static final int ROWS_PER_PAGE = 4;
    private static final int DRAWER_COLUMNS = 5;

    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private static final String[] THEME_NAMES = {"Midnight", "Ocean", "Sunset", "Forest", "Graphite"};
    private static final int[][] THEME_COLORS = {
            {0xFF0B1026, 0xFF1B2140, 0xFF2B1A4A},
            {0xFF0F2027, 0xFF203A43, 0xFF2C5364},
            {0xFF2C1B3D, 0xFF5B2A55, 0xFFB3543A},
            {0xFF0B1F14, 0xFF154D2E, 0xFF2E7D4F},
            {0xFF111111, 0xFF222222, 0xFF3A3A3A}
    };

    private Prefs prefs;

    // Layers
    private FrameLayout root;
    private ImageView wallpaperView;
    private View gradientView;
    private FrameLayout homeLayer;
    private FrameLayout drawerLayer;
    private ScrollView settingsLayer;

    // Home
    private LinearLayout clockWidget;
    private TextView clockView;
    private TextView dateView;
    private GridView homeGrid;
    private GridAdapter homeAdapter;
    private LinearLayout dotsRow;
    private LinearLayout dockRow;

    // Drawer
    private EditText search;
    private GridView drawerGrid;
    private GridAdapter drawerAdapter;
    private boolean drawerOpen = false;

    // Settings
    private LinearLayout settingsContent;
    private boolean settingsOpen = false;

    // Data
    private final List<AppEntry> allApps = new ArrayList<>();
    private final Map<String, AppEntry> appIndex = new HashMap<>();
    private final List<String> homeKeys = new ArrayList<>();
    private final List<List<AppEntry>> pages = new ArrayList<>();
    private int currentPage = 0;

    // Gestures
    private float downX;
    private float downY;

    private final SimpleDateFormat timeFormat24 = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat timeFormat12 = new SimpleDateFormat("h:mm", Locale.getDefault());
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault());

    private final BroadcastReceiver timeReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateClock();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);

        Window window = getWindow();
        window.setStatusBarColor(Color.TRANSPARENT);
        window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);

        root = new FrameLayout(this);
        root.setBackgroundColor(0xFF0B1026);

        wallpaperView = new ImageView(this);
        wallpaperView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        wallpaperView.setVisibility(View.GONE);
        root.addView(wallpaperView, new FrameLayout.LayoutParams(MATCH, MATCH));

        gradientView = new View(this);
        root.addView(gradientView, new FrameLayout.LayoutParams(MATCH, MATCH));

        homeLayer = buildHomeLayer();
        root.addView(homeLayer, new FrameLayout.LayoutParams(MATCH, MATCH));

        drawerLayer = buildDrawerLayer();
        drawerLayer.setVisibility(View.GONE);
        root.addView(drawerLayer, new FrameLayout.LayoutParams(MATCH, MATCH));

        settingsLayer = buildSettingsLayer();
        settingsLayer.setVisibility(View.GONE);
        root.addView(settingsLayer, new FrameLayout.LayoutParams(MATCH, MATCH));

        setContentView(root);

        applyTheme();
        applyWallpaper();
        applyClockVisibility();
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_TIME_TICK);
        filter.addAction(Intent.ACTION_TIME_CHANGED);
        filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(timeReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(timeReceiver, filter);
        }
        updateClock();
        loadApps();
        rebuildHomePages();
        if (settingsOpen) {
            rebuildSettings();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            unregisterReceiver(timeReceiver);
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (settingsOpen) {
            settingsOpen = false;
            settingsLayer.animate().cancel();
            settingsLayer.setVisibility(View.GONE);
        }
        if (drawerOpen) {
            drawerOpen = false;
            drawerLayer.animate().cancel();
            drawerLayer.setVisibility(View.GONE);
        }
        search.setText("");
        search.clearFocus();
        hideKeyboard();
        homeGrid.setSelection(0);
    }

    @Override
    public void onBackPressed() {
        if (settingsOpen) {
            closeSettings();
            return;
        }
        if (drawerOpen) {
            closeDrawer();
            return;
        }
        // A home screen does not leave on back.
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_WALLPAPER && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) {
            }
            prefs.setWallpaper(uri.toString());
            applyWallpaper();
            rebuildSettings();
        }
    }

    @Override
    public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
        int action = ev.getActionMasked();
        if (action == android.view.MotionEvent.ACTION_DOWN) {
            downX = ev.getX();
            downY = ev.getY();
        } else if (action == android.view.MotionEvent.ACTION_UP) {
            float dx = ev.getX() - downX;
            float dy = ev.getY() - downY;
            float slop = dp(56);
            if (drawerOpen) {
                boolean atTop = !drawerGrid.canScrollVertically(-1);
                if (dy > slop * 1.4f && Math.abs(dy) > Math.abs(dx)
                        && search.getText().length() == 0 && atTop) {
                    closeDrawer();
                }
            } else if (!settingsOpen) {
                if (dy < -slop && Math.abs(dy) > Math.abs(dx)) {
                    openDrawer();
                } else if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy)) {
                    if (dx < 0) {
                        goToPage(currentPage + 1);
                    } else {
                        goToPage(currentPage - 1);
                    }
                }
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    // ------------------------------------------------------------------ home

    private FrameLayout buildHomeLayer() {
        FrameLayout layer = new FrameLayout(this);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(10), statusBarHeight() + dp(6), dp(10), dp(10));
        layer.addView(column, new FrameLayout.LayoutParams(MATCH, MATCH));

        clockWidget = new LinearLayout(this);
        clockWidget.setOrientation(LinearLayout.VERTICAL);
        clockWidget.setGravity(Gravity.CENTER_HORIZONTAL);
        clockWidget.setPadding(dp(24), dp(6), dp(24), dp(4));
        clockWidget.setOnLongClickListener(v -> {
            showHomeMenu();
            return true;
        });

        clockView = new TextView(this);
        clockView.setTextColor(Color.WHITE);
        clockView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 54);
        clockView.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        clockView.setGravity(Gravity.CENTER_HORIZONTAL);
        clockView.setIncludeFontPadding(false);
        clockView.setShadowLayer(dp(6), 0, dp(2), 0x80000000);
        clockWidget.addView(clockView, new LinearLayout.LayoutParams(MATCH, WRAP));

        dateView = new TextView(this);
        dateView.setTextColor(0xFFD5DBF5);
        dateView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        dateView.setGravity(Gravity.CENTER_HORIZONTAL);
        dateView.setShadowLayer(dp(4), 0, dp(1), 0x80000000);
        LinearLayout.LayoutParams dateLp = new LinearLayout.LayoutParams(MATCH, WRAP);
        dateLp.topMargin = dp(4);
        clockWidget.addView(dateView, dateLp);

        column.addView(clockWidget, new LinearLayout.LayoutParams(MATCH, WRAP));

        homeGrid = new GridView(this);
        homeGrid.setNumColumns(prefs.getColumns());
        homeGrid.setVerticalSpacing(dp(6));
        homeGrid.setHorizontalSpacing(dp(2));
        homeGrid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        homeGrid.setSelector(new ColorDrawable(Color.TRANSPARENT));
        homeGrid.setClipToPadding(false);
        homeGrid.setVerticalScrollBarEnabled(false);
        homeGrid.setOverScrollMode(View.OVER_SCROLL_NEVER);
        homeGrid.setPadding(0, dp(4), 0, dp(4));
        homeGrid.setFocusable(false);
        homeGrid.setFocusableInTouchMode(false);
        homeGrid.setItemsCanFocus(false);
        homeAdapter = new GridAdapter(true);
        homeGrid.setAdapter(homeAdapter);
        homeGrid.setOnItemClickListener((parent, view, position, id) -> {
            if (position < homeAdapter.items.size()) {
                launch(homeAdapter.items.get(position));
            } else {
                openDrawer();
            }
        });
        homeGrid.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position < homeAdapter.items.size()) {
                showHomeAppMenu(homeAdapter.items.get(position));
            } else {
                showHomeMenu();
            }
            return true;
        });
        column.addView(homeGrid, new LinearLayout.LayoutParams(MATCH, 0, 1f));

        dotsRow = new LinearLayout(this);
        dotsRow.setOrientation(LinearLayout.HORIZONTAL);
        dotsRow.setGravity(Gravity.CENTER);
        dotsRow.setMinimumHeight(dp(18));
        dotsRow.setPadding(0, dp(2), 0, dp(6));
        column.addView(dotsRow, new LinearLayout.LayoutParams(MATCH, WRAP));

        dockRow = new LinearLayout(this);
        dockRow.setOrientation(LinearLayout.HORIZONTAL);
        dockRow.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable dockBg = new GradientDrawable();
        dockBg.setColor(0x1FFFFFFF);
        dockBg.setCornerRadius(dp(30));
        dockBg.setStroke(dp(1), 0x22FFFFFF);
        dockRow.setBackground(dockBg);
        dockRow.setPadding(dp(6), dp(6), dp(6), dp(6));
        column.addView(dockRow, new LinearLayout.LayoutParams(MATCH, WRAP));

        return layer;
    }

    private void showHomeMenu() {
        new AlertDialog.Builder(this)
                .setTitle("Home screen")
                .setItems(new String[]{"App drawer", "Home settings", "Change wallpaper"}, (dialog, which) -> {
                    if (which == 0) {
                        openDrawer();
                    } else if (which == 1) {
                        openSettings();
                    } else {
                        openSettings();
                    }
                })
                .show();
    }

    private void buildDock() {
        dockRow.removeAllViews();
        for (final AppEntry entry : resolveDockApps()) {
            FrameLayout slot = new FrameLayout(this);
            ImageView icon = new ImageView(this);
            icon.setImageDrawable(entry.icon);
            slot.addView(icon, new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.CENTER));
            slot.setForeground(ripple());
            slot.setOnClickListener(v -> launch(entry));
            slot.setOnLongClickListener(v -> {
                showAppMenu(entry);
                return true;
            });
            dockRow.addView(slot, new LinearLayout.LayoutParams(0, dp(56), 1f));
        }

        FrameLayout drawerSlot = new FrameLayout(this);
        ImageView drawerIcon = new ImageView(this);
        drawerIcon.setImageResource(R.drawable.ic_drawer);
        drawerIcon.setColorFilter(Color.WHITE);
        drawerSlot.addView(drawerIcon, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
        drawerSlot.setForeground(ripple());
        drawerSlot.setOnClickListener(v -> openDrawer());
        dockRow.addView(drawerSlot, new LinearLayout.LayoutParams(0, dp(56), 1f));
    }

    private List<AppEntry> resolveDockApps() {
        List<AppEntry> out = new ArrayList<>();
        List<Intent> intents = new ArrayList<>();

        intents.add(new Intent(Intent.ACTION_DIAL));

        Intent messaging = new Intent(Intent.ACTION_MAIN);
        messaging.addCategory(Intent.CATEGORY_APP_MESSAGING);
        intents.add(messaging);

        Intent browser = new Intent(Intent.ACTION_MAIN);
        browser.addCategory(Intent.CATEGORY_APP_BROWSER);
        intents.add(browser);

        intents.add(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));

        PackageManager pm = getPackageManager();
        Set<String> seenPackages = new HashSet<>();
        for (Intent intent : intents) {
            List<ResolveInfo> resolved;
            try {
                resolved = pm.queryIntentActivities(intent, 0);
            } catch (Exception e) {
                resolved = null;
            }
            if (resolved == null || resolved.isEmpty()) {
                continue;
            }
            ResolveInfo info = resolved.get(0);
            if (info.activityInfo == null) {
                continue;
            }
            String pkg = info.activityInfo.packageName;
            if (getPackageName().equals(pkg) || seenPackages.contains(pkg)) {
                continue;
            }
            AppEntry entry = findByPackage(pkg);
            if (entry != null) {
                seenPackages.add(pkg);
                out.add(entry);
            }
        }
        return out;
    }

    private AppEntry findByPackage(String pkg) {
        for (AppEntry entry : allApps) {
            if (entry.component.getPackageName().equals(pkg)) {
                return entry;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- drawer

    private FrameLayout buildDrawerLayer() {
        FrameLayout layer = new FrameLayout(this);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(12), statusBarHeight() + dp(12), dp(12), dp(8));
        layer.addView(column, new FrameLayout.LayoutParams(MATCH, MATCH));

        search = makeSearchField("Search apps");
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                refreshDrawer();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        column.addView(search, new LinearLayout.LayoutParams(MATCH, WRAP));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(6), dp(12), dp(2), dp(4));

        TextView allLabel = new TextView(this);
        allLabel.setText("ALL APPS");
        allLabel.setTextColor(0xFFAEB7DD);
        allLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        allLabel.setTypeface(Typeface.DEFAULT_BOLD);
        allLabel.setLetterSpacing(0.1f);
        header.addView(allLabel, new LinearLayout.LayoutParams(0, WRAP, 1f));

        TextView settingsButton = new TextView(this);
        settingsButton.setText("Settings");
        settingsButton.setTextColor(0xFF9FB0FF);
        settingsButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        settingsButton.setTypeface(Typeface.DEFAULT_BOLD);
        settingsButton.setPadding(dp(10), dp(6), dp(10), dp(6));
        settingsButton.setOnClickListener(v -> {
            closeDrawer();
            openSettings();
        });
        header.addView(settingsButton);
        column.addView(header, new LinearLayout.LayoutParams(MATCH, WRAP));

        drawerGrid = new GridView(this);
        drawerGrid.setNumColumns(DRAWER_COLUMNS);
        drawerGrid.setVerticalSpacing(dp(10));
        drawerGrid.setHorizontalSpacing(dp(2));
        drawerGrid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        drawerGrid.setSelector(new ColorDrawable(Color.TRANSPARENT));
        drawerGrid.setClipToPadding(false);
        drawerGrid.setVerticalScrollBarEnabled(false);
        drawerGrid.setOverScrollMode(View.OVER_SCROLL_NEVER);
        drawerGrid.setPadding(0, dp(4), 0, dp(12));
        drawerAdapter = new GridAdapter(false);
        drawerGrid.setAdapter(drawerAdapter);
        drawerGrid.setOnItemClickListener((parent, view, position, id) -> launch(drawerAdapter.items.get(position)));
        drawerGrid.setOnItemLongClickListener((parent, view, position, id) -> {
            showDrawerAppMenu(drawerAdapter.items.get(position));
            return true;
        });
        column.addView(drawerGrid, new LinearLayout.LayoutParams(MATCH, 0, 1f));

        return layer;
    }

    private EditText makeSearchField(String hint) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setHintTextColor(0x80FFFFFF);
        field.setTextColor(Color.WHITE);
        field.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        field.setSingleLine(true);
        field.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);

        GradientDrawable pill = new GradientDrawable();
        pill.setShape(GradientDrawable.RECTANGLE);
        pill.setColor(0x26FFFFFF);
        pill.setCornerRadius(dp(26));
        pill.setStroke(dp(1), 0x33FFFFFF);
        field.setBackground(pill);
        field.setPadding(dp(18), dp(12), dp(18), dp(12));
        return field;
    }

    private void openDrawer() {
        if (drawerOpen) {
            return;
        }
        drawerOpen = true;
        search.setText("");
        refreshDrawer();
        drawerLayer.animate().cancel();
        drawerLayer.setVisibility(View.VISIBLE);
        drawerLayer.setTranslationY(dp(70));
        drawerLayer.setAlpha(0f);
        drawerLayer.animate().translationY(0f).alpha(1f).setDuration(180).start();
    }

    private void closeDrawer() {
        if (!drawerOpen) {
            return;
        }
        drawerOpen = false;
        hideKeyboard();
        search.setText("");
        search.clearFocus();
        drawerLayer.animate().cancel();
        drawerLayer.animate().translationY(dp(70)).alpha(0f).setDuration(140)
                .withEndAction(() -> drawerLayer.setVisibility(View.GONE)).start();
    }

    private void refreshDrawer() {
        if (drawerAdapter == null || search == null) {
            return;
        }
        String q = search.getText().toString().trim().toLowerCase(Locale.getDefault());
        List<AppEntry> out = new ArrayList<>();
        for (AppEntry entry : allApps) {
            if (q.isEmpty() || entry.label.toLowerCase(Locale.getDefault()).contains(q)) {
                out.add(entry);
            }
        }
        drawerAdapter.setItems(out, false);
        if (drawerGrid != null) {
            drawerGrid.setSelection(0);
        }
    }

    // -------------------------------------------------------------- settings

    private ScrollView buildSettingsLayer() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF0D101C);
        sv.setFillViewport(true);
        settingsContent = new LinearLayout(this);
        settingsContent.setOrientation(LinearLayout.VERTICAL);
        settingsContent.setPadding(dp(18), statusBarHeight() + dp(14), dp(18), dp(28));
        sv.addView(settingsContent, new FrameLayout.LayoutParams(MATCH, WRAP));
        return sv;
    }

    private void openSettings() {
        rebuildSettings();
        settingsOpen = true;
        settingsLayer.animate().cancel();
        settingsLayer.setVisibility(View.VISIBLE);
        settingsLayer.setAlpha(0f);
        settingsLayer.setTranslationY(dp(24));
        settingsLayer.animate().alpha(1f).translationY(0f).setDuration(170).start();
    }

    private void closeSettings() {
        if (!settingsOpen) {
            return;
        }
        settingsOpen = false;
        hideKeyboard();
        settingsLayer.animate().cancel();
        settingsLayer.setVisibility(View.GONE);
        loadApps();
        rebuildHomePages();
    }

    private void rebuildSettings() {
        settingsContent.removeAllViews();

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(4));

        TextView title = new TextView(this);
        title.setText("Settings");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, WRAP, 1f));

        TextView done = new TextView(this);
        done.setText("Done");
        done.setTextColor(0xFF9FB0FF);
        done.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        done.setTypeface(Typeface.DEFAULT_BOLD);
        done.setPadding(dp(14), dp(10), dp(4), dp(10));
        done.setOnClickListener(v -> closeSettings());
        header.addView(done);
        settingsContent.addView(header, new LinearLayout.LayoutParams(MATCH, WRAP));

        // ---- Home screen
        settingsContent.addView(sectionTitle("HOME SCREEN"));
        LinearLayout homeCard = card();

        LinearLayout columnsRow = settingRow("Grid columns", "Apps per row on the home screen");
        LinearLayout segment = new LinearLayout(this);
        segment.setOrientation(LinearLayout.HORIZONTAL);
        for (final int n : new int[]{4, 5}) {
            TextView b = new TextView(this);
            b.setText(String.valueOf(n));
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            b.setTypeface(Typeface.DEFAULT_BOLD);
            b.setGravity(Gravity.CENTER);
            b.setTextColor(prefs.getColumns() == n ? Color.WHITE : 0xFFAEB7DD);
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(10));
            g.setColor(prefs.getColumns() == n ? 0xFF5B6CFF : 0x22FFFFFF);
            b.setBackground(g);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(40), dp(36));
            blp.leftMargin = dp(6);
            b.setOnClickListener(v -> {
                prefs.setColumns(n);
                applyColumns();
                rebuildSettings();
            });
            segment.addView(b, blp);
        }
        columnsRow.addView(segment);
        homeCard.addView(columnsRow, rowLp(false));

        homeCard.addView(makeSwitchRow("Show app labels", prefs.showLabels(), value -> {
            prefs.setShowLabels(value);
            rebuildHomePages();
        }), rowLp(true));

        homeCard.addView(makeSwitchRow("Show clock widget", prefs.showClock(), value -> {
            prefs.setShowClock(value);
            applyClockVisibility();
        }), rowLp(true));

        settingsContent.addView(homeCard, cardLp());

        // ---- Appearance
        settingsContent.addView(sectionTitle("APPEARANCE"));
        LinearLayout themeCard = card();

        TextView themeLabel = new TextView(this);
        themeLabel.setText("Gradient theme");
        themeLabel.setTextColor(Color.WHITE);
        themeLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        themeCard.addView(themeLabel);

        LinearLayout swatches = new LinearLayout(this);
        swatches.setOrientation(LinearLayout.HORIZONTAL);
        swatches.setPadding(0, dp(12), 0, dp(2));
        for (int i = 0; i < THEME_COLORS.length; i++) {
            final int index = i;
            View swatch = new View(this);
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, THEME_COLORS[i]);
            g.setShape(GradientDrawable.OVAL);
            boolean selected = prefs.getTheme() == i;
            g.setStroke(dp(selected ? 3 : 1), selected ? Color.WHITE : 0x44FFFFFF);
            swatch.setBackground(g);
            swatch.setForeground(ripple());
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(42), dp(42));
            slp.rightMargin = dp(12);
            swatch.setOnClickListener(v -> {
                prefs.setTheme(index);
                applyTheme();
                rebuildSettings();
            });
            swatches.addView(swatch, slp);
        }
        themeCard.addView(swatches);

        TextView themeName = new TextView(this);
        themeName.setText(THEME_NAMES[clampTheme(prefs.getTheme())] + "  -  tap a swatch to change");
        themeName.setTextColor(0xFF8A93B8);
        themeName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        themeName.setPadding(0, dp(10), 0, 0);
        themeCard.addView(themeName);

        settingsContent.addView(themeCard, cardLp());

        LinearLayout wallpaperCard = card();

        TextView wpLabel = new TextView(this);
        wpLabel.setText("Wallpaper image");
        wpLabel.setTextColor(Color.WHITE);
        wpLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        wallpaperCard.addView(wpLabel);

        TextView wpSub = new TextView(this);
        wpSub.setText("Pick any photo from your device. A gradient tint keeps icons readable.");
        wpSub.setTextColor(0xFF8A93B8);
        wpSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        wpSub.setPadding(0, dp(2), 0, dp(12));
        wallpaperCard.addView(wpSub);

        LinearLayout wpRow = new LinearLayout(this);
        wpRow.setOrientation(LinearLayout.HORIZONTAL);
        wpRow.setGravity(Gravity.CENTER_VERTICAL);
        wpRow.addView(pillButton("Choose image", 0xFF5B6CFF, Color.WHITE, this::pickWallpaper));
        if (prefs.getWallpaper() != null) {
            TextView remove = pillButton("Remove", 0x22FFFFFF, 0xFFE6E9FF, () -> {
                prefs.setWallpaper(null);
                applyWallpaper();
                rebuildSettings();
            });
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(WRAP, WRAP);
            rlp.leftMargin = dp(10);
            wpRow.addView(remove, rlp);
        }
        wallpaperCard.addView(wpRow);
        settingsContent.addView(wallpaperCard, cardLp());

        // ---- Home layout
        settingsContent.addView(sectionTitle("HOME LAYOUT"));
        LinearLayout layoutCard = card();
        LinearLayout resetRow = settingRow("Reset home screen", "Restore the default first page of apps and remove your edits");
        resetRow.addView(pillButton("Reset", 0x22FFFFFF, 0xFFE6E9FF, () -> {
            prefs.resetHome();
            loadHomeKeys();
            rebuildHomePages();
            Toast.makeText(this, "Home screen reset", Toast.LENGTH_SHORT).show();
        }));
        layoutCard.addView(resetRow, rowLp(false));
        settingsContent.addView(layoutCard, cardLp());

        // ---- Default launcher
        settingsContent.addView(sectionTitle("DEFAULT LAUNCHER"));
        LinearLayout defaultCard = card();
        boolean isDefault = isDefaultHome();
        LinearLayout statusRow = settingRow(
                isDefault ? "Basic Launcher is your default home" : "Basic Launcher is not your default home",
                isDefault ? "Pressing Home opens this launcher."
                        : "Set it as the default home app so the Home button always returns here.");
        defaultCard.addView(statusRow, rowLp(false));

        LinearLayout defaultBtnRow = new LinearLayout(this);
        defaultBtnRow.setPadding(0, dp(4), 0, dp(8));
        defaultBtnRow.addView(pillButton(isDefault ? "Home settings" : "Set as default home", 0xFF5B6CFF, Color.WHITE,
                () -> openHomeSettings()));
        defaultCard.addView(defaultBtnRow);
        settingsContent.addView(defaultCard, cardLp());

        // ---- About
        settingsContent.addView(sectionTitle("ABOUT"));
        LinearLayout aboutCard = card();
        TextView aboutTitle = new TextView(this);
        aboutTitle.setText("Basic Launcher 1.1");
        aboutTitle.setTextColor(Color.WHITE);
        aboutTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        aboutCard.addView(aboutTitle, rowLp(false));
        TextView aboutBody = new TextView(this);
        aboutBody.setText("Hand-written home screen. No third-party libraries.");
        aboutBody.setTextColor(0xFF8A93B8);
        aboutBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        aboutBody.setPadding(0, dp(4), 0, dp(6));
        aboutCard.addView(aboutBody);
        settingsContent.addView(aboutCard, cardLp());
    }

    private TextView sectionTitle(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(0xFF7F89B3);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setLetterSpacing(0.12f);
        tv.setPadding(dp(4), dp(22), 0, dp(8));
        return tv;
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(18));
        g.setColor(0xFF161A2B);
        card.setBackground(g);
        card.setPadding(dp(16), dp(10), dp(16), dp(10));
        return card;
    }

    private LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
        lp.topMargin = dp(2);
        return lp;
    }

    private LinearLayout.LayoutParams rowLp(boolean spaced) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
        if (spaced) {
            lp.topMargin = dp(2);
        }
        return lp;
    }

    private LinearLayout settingRow(String title, String subtitle) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        textCol.addView(t, new LinearLayout.LayoutParams(MATCH, WRAP));

        if (subtitle != null) {
            TextView s = new TextView(this);
            s.setText(subtitle);
            s.setTextColor(0xFF8A93B8);
            s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(MATCH, WRAP);
            slp.topMargin = dp(2);
            textCol.addView(s, slp);
        }

        row.addView(textCol, new LinearLayout.LayoutParams(0, WRAP, 1f));
        return row;
    }

    private View makeSwitchRow(String title, boolean checked, BoolFn onChange) {
        LinearLayout row = settingRow(title, null);
        Switch sw = new Switch(this);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> onChange.run(isChecked));
        row.addView(sw, new LinearLayout.LayoutParams(WRAP, WRAP));
        return row;
    }

    private TextView pillButton(String text, int bg, int fg, Runnable onClick) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(fg);
        b.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(22));
        g.setColor(bg);
        b.setBackground(g);
        b.setPadding(dp(18), dp(10), dp(18), dp(10));
        b.setOnClickListener(v -> onClick.run());
        return b;
    }

    private void openHomeSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) {
            }
        }
    }

    private boolean isDefaultHome() {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_HOME);
        ResolveInfo info = getPackageManager().resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
        return info != null && info.activityInfo != null
                && getPackageName().equals(info.activityInfo.packageName);
    }

    // ------------------------------------------------------------- appearance

    private int clampTheme(int index) {
        return Math.max(0, Math.min(index, THEME_COLORS.length - 1));
    }

    private int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    private void applyTheme() {
        int[] colors = THEME_COLORS[clampTheme(prefs.getTheme())];
        gradientView.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors));
        root.setBackgroundColor(colors[0]);
        getWindow().setNavigationBarColor(colors[0]);
        GradientDrawable drawerBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{
                withAlpha(colors[0], 0xF2),
                withAlpha(colors[1], 0xF2),
                withAlpha(colors[2], 0xF2)
        });
        drawerLayer.setBackground(drawerBg);
        applyWallpaperTint();
    }

    private void applyWallpaperTint() {
        boolean hasImage = wallpaperView.getDrawable() != null;
        gradientView.setAlpha(hasImage ? 0.42f : 1f);
    }

    private void applyWallpaper() {
        String uriString = prefs.getWallpaper();
        if (uriString == null) {
            wallpaperView.setImageDrawable(null);
            wallpaperView.setVisibility(View.GONE);
            applyWallpaperTint();
            return;
        }
        try {
            Uri uri = Uri.parse(uriString);
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            InputStream in = getContentResolver().openInputStream(uri);
            if (in == null) {
                throw new IOException("no stream");
            }
            try {
                BitmapFactory.decodeStream(in, null, bounds);
            } finally {
                in.close();
            }
            int sample = 1;
            int maxDim = Math.max(bounds.outWidth, bounds.outHeight);
            while (maxDim / sample > 2048) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            Bitmap bitmap;
            InputStream in2 = getContentResolver().openInputStream(uri);
            if (in2 == null) {
                throw new IOException("no stream");
            }
            try {
                bitmap = BitmapFactory.decodeStream(in2, null, opts);
            } finally {
                in2.close();
            }
            if (bitmap == null) {
                throw new IOException("decode failed");
            }
            wallpaperView.setImageBitmap(bitmap);
            wallpaperView.setVisibility(View.VISIBLE);
        } catch (Exception e) {
            prefs.setWallpaper(null);
            wallpaperView.setImageDrawable(null);
            wallpaperView.setVisibility(View.GONE);
        }
        applyWallpaperTint();
    }

    private void pickWallpaper() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQ_PICK_WALLPAPER);
        } catch (Exception e) {
            Toast.makeText(this, "No file picker available", Toast.LENGTH_SHORT).show();
        }
    }

    private void applyClockVisibility() {
        clockWidget.setVisibility(prefs.showClock() ? View.VISIBLE : View.GONE);
    }

    private void applyColumns() {
        homeGrid.setNumColumns(prefs.getColumns());
        rebuildHomePages();
    }

    // ------------------------------------------------------------------ apps

    private void loadApps() {
        PackageManager pm = getPackageManager();
        Intent intent = new Intent(Intent.ACTION_MAIN, null);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> resolved;
        try {
            resolved = pm.queryIntentActivities(intent, 0);
        } catch (Exception e) {
            resolved = new ArrayList<>();
        }

        String self = getPackageName();
        List<AppEntry> loaded = new ArrayList<>();
        for (ResolveInfo info : resolved) {
            if (info.activityInfo == null) {
                continue;
            }
            String pkg = info.activityInfo.packageName;
            if (self.equals(pkg)) {
                continue;
            }
            AppEntry entry = new AppEntry();
            entry.label = info.loadLabel(pm).toString();
            entry.component = new ComponentName(pkg, info.activityInfo.name);
            entry.icon = info.loadIcon(pm);
            loaded.add(entry);
        }
        Collections.sort(loaded, (a, b) -> a.label.compareToIgnoreCase(b.label));

        allApps.clear();
        allApps.addAll(loaded);
        appIndex.clear();
        for (AppEntry entry : allApps) {
            appIndex.put(entry.key(), entry);
        }
        loadHomeKeys();
        buildDock();
        refreshDrawer();
    }

    private void loadHomeKeys() {
        homeKeys.clear();
        if (prefs.isHomeCustomized()) {
            for (String key : prefs.getHomeComponents()) {
                if (appIndex.containsKey(key)) {
                    homeKeys.add(key);
                }
            }
        } else {
            int pageSize = prefs.getColumns() * ROWS_PER_PAGE;
            for (int i = 0; i < Math.min(pageSize, allApps.size()); i++) {
                homeKeys.add(allApps.get(i).key());
            }
        }
    }

    private void rebuildHomePages() {
        pages.clear();
        int pageSize = prefs.getColumns() * ROWS_PER_PAGE;
        List<AppEntry> current = new ArrayList<>();
        for (String key : homeKeys) {
            AppEntry entry = appIndex.get(key);
            if (entry == null) {
                continue;
            }
            current.add(entry);
            if (current.size() == pageSize) {
                pages.add(current);
                current = new ArrayList<>();
            }
        }
        if (!current.isEmpty() || pages.isEmpty()) {
            pages.add(current);
        }
        if (currentPage >= pages.size()) {
            currentPage = pages.size() - 1;
        }
        if (currentPage < 0) {
            currentPage = 0;
        }
        showPage(currentPage);
    }

    private void showPage(int page) {
        if (pages.isEmpty()) {
            return;
        }
        currentPage = Math.max(0, Math.min(page, pages.size() - 1));
        int pageSize = prefs.getColumns() * ROWS_PER_PAGE;
        List<AppEntry> items = pages.get(currentPage);
        boolean roomForAddTile = currentPage == pages.size() - 1 && items.size() < pageSize;
        homeAdapter.setItems(items, roomForAddTile);
        updateDots();
    }

    private void goToPage(int page) {
        if (page < 0 || page >= pages.size() || page == currentPage) {
            return;
        }
        showPage(page);
    }

    private void updateDots() {
        dotsRow.removeAllViews();
        if (pages.size() <= 1) {
            return;
        }
        for (int i = 0; i < pages.size(); i++) {
            View dot = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(i == currentPage ? Color.WHITE : 0x66FFFFFF);
            dot.setBackground(g);
            int size = dp(i == currentPage ? 8 : 6);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.leftMargin = dp(4);
            lp.rightMargin = dp(4);
            lp.gravity = Gravity.CENTER_VERTICAL;
            dotsRow.addView(dot, lp);
        }
    }

    private void launch(AppEntry entry) {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        intent.setComponent(entry.component);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        hideKeyboard();
        if (drawerOpen) {
            closeDrawer();
        }
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open " + entry.label, Toast.LENGTH_SHORT).show();
        }
    }

    private void addToHome(AppEntry entry) {
        if (homeKeys.contains(entry.key())) {
            Toast.makeText(this, "Already on home", Toast.LENGTH_SHORT).show();
            return;
        }
        homeKeys.add(entry.key());
        prefs.setHomeComponents(homeKeys);
        rebuildHomePages();
        Toast.makeText(this, entry.label + " added to home", Toast.LENGTH_SHORT).show();
    }

    private void showHomeAppMenu(final AppEntry entry) {
        new AlertDialog.Builder(this)
                .setTitle(entry.label)
                .setItems(new String[]{"Remove from home", "App info", "Uninstall"}, (dialog, which) -> {
                    if (which == 0) {
                        homeKeys.remove(entry.key());
                        prefs.setHomeComponents(homeKeys);
                        rebuildHomePages();
                        Toast.makeText(this, "Removed from home", Toast.LENGTH_SHORT).show();
                    } else if (which == 1) {
                        openAppInfo(entry);
                    } else {
                        uninstall(entry);
                    }
                })
                .show();
    }

    private void showDrawerAppMenu(final AppEntry entry) {
        final boolean onHome = homeKeys.contains(entry.key());
        List<String> items = new ArrayList<>();
        if (!onHome) {
            items.add("Add to home");
        }
        items.add("App info");
        items.add("Uninstall");
        final int infoIndex = onHome ? 0 : 1;

        new AlertDialog.Builder(this)
                .setTitle(entry.label)
                .setItems(items.toArray(new String[0]), (dialog, which) -> {
                    if (!onHome && which == 0) {
                        addToHome(entry);
                    } else if (which == infoIndex) {
                        openAppInfo(entry);
                    } else {
                        uninstall(entry);
                    }
                })
                .show();
    }

    private void showAppMenu(final AppEntry entry) {
        new AlertDialog.Builder(this)
                .setTitle(entry.label)
                .setItems(new String[]{"App info", "Uninstall"}, (dialog, which) -> {
                    if (which == 0) {
                        openAppInfo(entry);
                    } else {
                        uninstall(entry);
                    }
                })
                .show();
    }

    private void openAppInfo(AppEntry entry) {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", entry.component.getPackageName(), null));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Not available", Toast.LENGTH_SHORT).show();
        }
    }

    private void uninstall(AppEntry entry) {
        Intent intent = new Intent(Intent.ACTION_DELETE,
                Uri.fromParts("package", entry.component.getPackageName(), null));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Not available", Toast.LENGTH_SHORT).show();
        }
    }

    // ----------------------------------------------------------------- misc

    private void updateClock() {
        if (clockView == null) {
            return;
        }
        Date now = new Date();
        boolean h24 = DateFormat.is24HourFormat(this);
        clockView.setText((h24 ? timeFormat24 : timeFormat12).format(now));
        dateView.setText(dateFormat.format(now));
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null && search != null) {
            imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
        }
    }

    private Drawable ripple() {
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, null);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private int statusBarHeight() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : dp(24);
    }

    private interface BoolFn {
        void run(boolean value);
    }

    private static class CellHolder {
        LinearLayout cell;
        ImageView icon;
        TextView label;
    }

    private static class AddHolder {
    }

    private class GridAdapter extends BaseAdapter {
        final List<AppEntry> items = new ArrayList<>();
        final boolean homeStyle;
        boolean addTile = false;

        GridAdapter(boolean homeStyle) {
            this.homeStyle = homeStyle;
        }

        void setItems(List<AppEntry> list, boolean addTileAtEnd) {
            items.clear();
            items.addAll(list);
            addTile = addTileAtEnd;
            notifyDataSetChanged();
        }

        @Override
        public int getCount() {
            return items.size() + (addTile ? 1 : 0);
        }

        @Override
        public Object getItem(int position) {
            return position < items.size() ? items.get(position) : null;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (addTile && position >= items.size()) {
                return buildAddTile(convertView);
            }

            LinearLayout cell;
            ImageView icon;
            TextView label;

            if (convertView != null && convertView.getTag() instanceof CellHolder) {
                CellHolder holder = (CellHolder) convertView.getTag();
                cell = holder.cell;
                icon = holder.icon;
                label = holder.label;
            } else {
                cell = new LinearLayout(MainActivity.this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                cell.setPadding(0, dp(4), 0, dp(4));
                cell.setBackground(ripple());

                icon = new ImageView(MainActivity.this);
                int iconSize = dp(homeStyle ? 50 : 48);
                cell.addView(icon, new LinearLayout.LayoutParams(iconSize, iconSize));

                label = new TextView(MainActivity.this);
                label.setTextColor(Color.WHITE);
                label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                label.setGravity(Gravity.CENTER_HORIZONTAL);
                label.setSingleLine(true);
                label.setEllipsize(TextUtils.TruncateAt.END);
                label.setShadowLayer(dp(3), 0, dp(1), 0x99000000);
                LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(MATCH, WRAP);
                labelLp.topMargin = dp(5);
                labelLp.leftMargin = dp(2);
                labelLp.rightMargin = dp(2);
                cell.addView(label, labelLp);

                CellHolder holder = new CellHolder();
                holder.cell = cell;
                holder.icon = icon;
                holder.label = label;
                cell.setTag(holder);
            }

            AppEntry entry = items.get(position);
            icon.setImageDrawable(entry.icon);
            boolean showLabel = !homeStyle || prefs.showLabels();
            label.setVisibility(showLabel ? View.VISIBLE : View.GONE);
            label.setText(entry.label);
            return cell;
        }

        private View buildAddTile(View convertView) {
            if (convertView != null && convertView.getTag() instanceof AddHolder) {
                return convertView;
            }
            LinearLayout cell = new LinearLayout(MainActivity.this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setPadding(0, dp(4), 0, dp(4));
            cell.setBackground(ripple());

            TextView plus = new TextView(MainActivity.this);
            int size = dp(homeStyle ? 50 : 48);
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(16));
            g.setColor(0x26FFFFFF);
            g.setStroke(dp(1), 0x55FFFFFF);
            plus.setBackground(g);
            plus.setText("+");
            plus.setTextColor(Color.WHITE);
            plus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
            plus.setGravity(Gravity.CENTER);
            cell.addView(plus, new LinearLayout.LayoutParams(size, size));

            TextView label = new TextView(MainActivity.this);
            label.setText("Add");
            label.setTextColor(Color.WHITE);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            label.setGravity(Gravity.CENTER_HORIZONTAL);
            label.setShadowLayer(dp(3), 0, dp(1), 0x99000000);
            LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(MATCH, WRAP);
            labelLp.topMargin = dp(5);
            cell.addView(label, labelLp);

            cell.setTag(new AddHolder());
            return cell;
        }
    }
}
