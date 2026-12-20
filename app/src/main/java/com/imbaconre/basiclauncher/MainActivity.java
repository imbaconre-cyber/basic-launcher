package com.imbaconre.basiclauncher;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Insets;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MainActivity extends Activity {

    private static final int COLS = 4;
    private static final int ROWS = 6;
    private static final int REQ_PICK_WALLPAPER = 2001;
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private static final String[] CATEGORY_ORDER = {
            "Suggestions", "Social", "Games", "Entertainment", "Creativity", "Productivity", "Utilities", "Other"
    };
    private static final String[][] CATEGORY_RULES = {
            {"Social", "discord|facebook|instagram|whatsapp|messenger|snapchat|twitter|tiktok|telegram|reddit|linkedin|threads|signal|social|meet|zoom|skype|viber|wechat"},
            {"Games", "game|roblox|minecraft|fortnite|pubg|clash|candy|chess|solitaire|pokemon|genshin|free fire|call of duty|subway|sonic|mario|among us|stumble|brawl|8 ball|pool"},
            {"Entertainment", "youtube|netflix|spotify|music|video|player|movie|disney|hbo|prime video|twitch|soundcloud|podcast|gallery|photos|photo|camera|reels|shorts|vlc|mx player|film"},
            {"Creativity", "canva|capcut|lightroom|snapseed|picsart|ibis|sketch|paint|recorder|inshot|vn|photo editor|collage|editor"},
            {"Productivity", "calendar|clock|calculator|notes|keep|drive|docs|sheets|slides|gmail|mail|outlook|office|word|excel|powerpoint|todo|tasks|notion|slack|teams|files|file manager|cx file|my files|contacts"},
            {"Utilities", "settings|chrome|browser|firefox|edge|safari|maps|weather|phone|dialer|messages|sms|store|play|f-droid|apk|installer|vpn|scanner|qr|translate|keyboard|launcher|shell|terminal|adb|shizuku|signer|magisk|gboard|swift|backup|deepseek|gemini|chatgpt|assistant"}
    };

    Prefs prefs;

    private FrameLayout root;
    private ImageView wallpaperView;
    private FrameLayout homeLayer;
    private Pager pager;
    private final List<GridView> homeGrids = new ArrayList<>();
    private final List<PageAdapter> pageAdapters = new ArrayList<>();
    private ScrollView libraryPage;
    private LinearLayout libraryContent;
    private LinearLayout bottomArea;
    private LinearLayout searchPill;
    private ImageView searchIcon;
    private TextView searchText;
    private LinearLayout dotsRow;
    private LinearLayout dockRow;
    private TextView doneButton;

    private FrameLayout spotlightLayer;
    private LinearLayout spotlightColumn;
    private LinearLayout spotlightField;
    private EditText spotlightInput;
    private ImageView spotlightSearchIcon;
    private ImageView spotlightMicIcon;
    private TextView spotlightTitle;
    private GridView spotlightGrid;
    private PageAdapter spotlightAdapter;
    private boolean spotlightOpen = false;

    private FrameLayout folderLayer;
    private LinearLayout folderPanel;
    private TextView folderTitle;
    private TextView folderDone;
    private GridView folderGrid;
    private PageAdapter folderAdapter;
    private boolean folderOpen = false;

    private FrameLayout contextLayer;
    private boolean contextOpen = false;

    private ScrollView settingsLayer;
    private LinearLayout settingsContent;
    private boolean settingsOpen = false;
    private final SettingsPanel settingsPanel = new SettingsPanel(this);

    private boolean jiggleMode = false;

    private final List<View> glassViews = new ArrayList<>();
    private final List<Integer> glassRadii = new ArrayList<>();
    private final List<View> panelGlassViews = new ArrayList<>();
    private Bitmap wallpaperBlurred;

    private final List<AppEntry> allApps = new ArrayList<>();
    private final Map<String, AppEntry> appIndex = new HashMap<>();
    private final List<String> homeKeys = new ArrayList<>();
    private final List<List<AppEntry>> pages = new ArrayList<>();
    private final List<AppEntry> dockApps = new ArrayList<>();
    private AppEntry settingsEntry;

    private int currentPage = 0;
    private boolean onLibrary = false;
    private boolean wallpaperDarkIcons = false;
    private boolean libraryBlurActive = false;

    private int insetTop = 0;
    private int insetBottom = 0;
    private int insetIme = 0;

    private float downX;
    private float downY;

    // ------------------------------------------------------------ lifecycle

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        insetTop = systemBarHeight("status_bar_height", 28);
        insetBottom = systemBarHeight("navigation_bar_height", 0);

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        wallpaperView = new ImageView(this);
        wallpaperView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(wallpaperView, new FrameLayout.LayoutParams(MATCH, MATCH));

        homeLayer = buildHomeLayer();
        root.addView(homeLayer, new FrameLayout.LayoutParams(MATCH, MATCH));

        spotlightLayer = buildSpotlightLayer();
        root.addView(spotlightLayer, new FrameLayout.LayoutParams(MATCH, MATCH));

        folderLayer = buildFolderLayer();
        root.addView(folderLayer, new FrameLayout.LayoutParams(MATCH, MATCH));

        contextLayer = new FrameLayout(this);
        contextLayer.setBackgroundColor(0x40000000);
        contextLayer.setVisibility(View.GONE);
        contextLayer.setClickable(true);
        contextLayer.setOnClickListener(v -> dismissContextMenu());
        root.addView(contextLayer, new FrameLayout.LayoutParams(MATCH, MATCH));

        settingsLayer = buildSettingsLayer();
        root.addView(settingsLayer, new FrameLayout.LayoutParams(MATCH, MATCH));

        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top;
            int bottom;
            int ime = 0;
            if (Build.VERSION.SDK_INT >= 30) {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                top = bars.top;
                bottom = bars.bottom;
                ime = insets.getInsets(WindowInsets.Type.ime()).bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            if (top != insetTop || bottom != insetBottom || ime != insetIme) {
                insetTop = top;
                insetBottom = bottom;
                insetIme = ime;
                applyInsets();
            }
            if (Build.VERSION.SDK_INT >= 30) {
                return WindowInsets.CONSUMED;
            }
            return insets.consumeSystemWindowInsets();
        });

        setContentView(root);
        applyEdgeToEdge();
        applyInsets();
        applyWallpaper();
    }

    private void applyEdgeToEdge() {
        Window window = getWindow();
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 29) {
            window.setStatusBarContrastEnforced(false);
            window.setNavigationBarContrastEnforced(false);
            window.setNavigationBarDividerColor(Color.TRANSPARENT);
        }
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
        } else {
            window.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            window.setAttributes(lp);
        }
    }

    private void applyInsets() {
        for (GridView grid : homeGrids) {
            applyGridMetrics(grid);
        }
        if (libraryContent != null) {
            libraryContent.setPadding(dp(14), insetTop + dp(8), dp(14), insetBottom + dp(28));
        }
        if (bottomArea != null) {
            bottomArea.setPadding(dp(12), 0, dp(12), insetBottom + dp(12));
        }
        if (doneButton != null && doneButton.getLayoutParams() instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) doneButton.getLayoutParams();
            lp.topMargin = insetTop + dp(8);
            doneButton.setLayoutParams(lp);
        }
        if (spotlightColumn != null) {
            spotlightColumn.setPadding(dp(14), insetTop + dp(8), dp(14), insetIme);
        }
        if (folderPanel != null && folderPanel.getLayoutParams() instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) folderPanel.getLayoutParams();
            lp.topMargin = insetTop + dp(34);
            lp.bottomMargin = insetBottom + dp(46);
            folderPanel.setLayoutParams(lp);
        }
        if (settingsContent != null) {
            settingsContent.setPadding(dp(16), insetTop + dp(4), dp(16), insetBottom + dp(40));
        }
        if (root != null) {
            root.requestLayout();
        }
    }

    private void applySystemBarAppearance() {
        boolean darkIcons = settingsOpen ? !prefs.isDark() : wallpaperDarkIcons;
        Window window = getWindow();
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                int appearance = 0;
                if (darkIcons) {
                    appearance = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                }
                controller.setSystemBarsAppearance(appearance,
                        WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
            }
        } else {
            int flags = window.getDecorView().getSystemUiVisibility();
            flags &= ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
            if (darkIcons) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            window.getDecorView().setSystemUiVisibility(flags);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            applySystemBarAppearance();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadApps();
        rebuildHomePages();
        applyAppearance();
    }

    @Override
    protected void onPause() {
        super.onPause();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        closeOverlaysImmediate();
        exitJiggle();
        if (!pages.isEmpty()) {
            showPage(0);
        }
        applySystemBarAppearance();
    }

    @Override
    public void onBackPressed() {
        if (contextOpen) {
            dismissContextMenu();
            return;
        }
        if (folderOpen) {
            closeFolder();
            return;
        }
        if (spotlightOpen) {
            closeSpotlight(true);
            return;
        }
        if (settingsOpen) {
            closeSettings();
            return;
        }
        if (jiggleMode) {
            exitJiggle();
            return;
        }
        if (onLibrary) {
            prevPage();
            return;
        }
        if (currentPage > 0) {
            showPage(0);
        }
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
            prefs.setCustomWallpaper(uri.toString());
            onWallpaperSelected();
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            downX = ev.getX();
            downY = ev.getY();
        } else if (action == MotionEvent.ACTION_UP) {
            float dx = ev.getX() - downX;
            float dy = ev.getY() - downY;
            float slop = dp(48);
            if (!(settingsOpen || contextOpen || folderOpen || spotlightOpen) && !jiggleMode
                    && dy > slop && Math.abs(dy) > Math.abs(dx) * 1.2f) {
                openSpotlight();
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    private void closeOverlaysImmediate() {
        if (spotlightOpen) {
            closeSpotlight(false);
        }
        if (folderOpen) {
            closeFolderImmediate();
        }
        if (contextOpen) {
            contextOpen = false;
            contextLayer.animate().cancel();
            contextLayer.setVisibility(View.GONE);
            contextLayer.removeAllViews();
        }
        if (settingsOpen) {
            settingsOpen = false;
            settingsLayer.animate().cancel();
            settingsLayer.setTranslationY(0f);
            settingsLayer.setVisibility(View.GONE);
        }
        applySystemBarAppearance();
        updateBlur();
    }

    // ------------------------------------------------------------ home layer

    private FrameLayout buildHomeLayer() {
        FrameLayout layer = new FrameLayout(this);

        pager = new Pager(this);
        pager.setListener(new Pager.Listener() {
            @Override
            public void onPageSelected(int index) {
                onPagerPageSelected(index);
            }

            @Override
            public void onScrollPosition(int index, float offset) {
                onPagerScroll(index, offset);
            }
        });
        layer.addView(pager, new FrameLayout.LayoutParams(MATCH, MATCH));

        libraryPage = new ScrollView(this);
        libraryPage.setClipToPadding(false);
        libraryPage.setVerticalScrollBarEnabled(false);
        libraryPage.setOverScrollMode(View.OVER_SCROLL_NEVER);
        libraryPage.setBackgroundColor(0x14000000);
        libraryContent = new LinearLayout(this);
        libraryContent.setOrientation(LinearLayout.VERTICAL);
        libraryPage.addView(libraryContent, new FrameLayout.LayoutParams(MATCH, WRAP));

        bottomArea = new LinearLayout(this);
        bottomArea.setOrientation(LinearLayout.VERTICAL);
        bottomArea.setGravity(Gravity.CENTER_HORIZONTAL);
        bottomArea.setPadding(dp(12), 0, dp(12), insetBottom + dp(12));

        searchPill = new LinearLayout(this);
        searchPill.setOrientation(LinearLayout.HORIZONTAL);
        searchPill.setGravity(Gravity.CENTER_VERTICAL);
        searchPill.setClickable(true);
        searchPill.setPadding(dp(12), dp(7), dp(14), dp(7));
        registerGlass(searchPill, 20);

        searchIcon = new ImageView(this);
        searchIcon.setImageResource(R.drawable.ic_search);
        searchPill.addView(searchIcon, new LinearLayout.LayoutParams(dp(15), dp(15)));

        searchText = new TextView(this);
        searchText.setText("Search");
        searchText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        searchText.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(WRAP, WRAP);
        stlp.leftMargin = dp(6);
        searchPill.addView(searchText, stlp);

        searchPill.setOnClickListener(v -> {
            if (!jiggleMode) {
                openSpotlight();
            }
        });
        searchPill.setOnLongClickListener(v -> {
            enterJiggle();
            return true;
        });

        dotsRow = new LinearLayout(this);
        dotsRow.setOrientation(LinearLayout.HORIZONTAL);
        dotsRow.setGravity(Gravity.CENTER);
        dotsRow.setMinimumHeight(dp(18));
        dotsRow.setPadding(0, dp(2), 0, dp(6));
        dotsRow.setOnLongClickListener(v -> {
            enterJiggle();
            return true;
        });
        bottomArea.addView(dotsRow, new LinearLayout.LayoutParams(WRAP, WRAP));

        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(WRAP, WRAP);
        pillLp.bottomMargin = dp(12);
        bottomArea.addView(searchPill, pillLp);

        dockRow = new LinearLayout(this);
        dockRow.setOrientation(LinearLayout.HORIZONTAL);
        dockRow.setGravity(Gravity.CENTER_VERTICAL);
        dockRow.setPadding(dp(12), dp(12), dp(12), dp(12));
        registerGlass(dockRow, 38);
        dockRow.setOnLongClickListener(v -> {
            enterJiggle();
            return true;
        });
        bottomArea.addView(dockRow, new LinearLayout.LayoutParams(MATCH, WRAP));

        layer.addView(bottomArea, new FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM));

        doneButton = new TextView(this);
        doneButton.setText("Done");
        doneButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        doneButton.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        doneButton.setPadding(dp(18), dp(8), dp(18), dp(8));
        doneButton.setClickable(true);
        doneButton.setVisibility(View.GONE);
        doneButton.setOnClickListener(v -> exitJiggle());
        registerGlass(doneButton, 20);
        FrameLayout.LayoutParams doneLp = new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP | Gravity.END);
        doneLp.topMargin = insetTop + dp(8);
        doneLp.rightMargin = dp(14);
        layer.addView(doneButton, doneLp);

        return layer;
    }

    private GridView createHomeGrid() {
        GridView grid = new GridView(this);
        grid.setNumColumns(COLS);
        grid.setVerticalSpacing(dp(10));
        grid.setHorizontalSpacing(0);
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setSelector(new ColorDrawable(Color.TRANSPARENT));
        grid.setClipToPadding(false);
        grid.setVerticalScrollBarEnabled(false);
        grid.setOverScrollMode(View.OVER_SCROLL_NEVER);
        grid.setPadding(0, insetTop + dp(4), 0, insetBottom + dp(168));
        grid.setFocusable(false);
        grid.setFocusableInTouchMode(false);
        final PageAdapter adapter = new PageAdapter(true);
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((parent, view, position, id) -> {
            if (jiggleMode) {
                return;
            }
            if (position < adapter.items.size()) {
                launch(adapter.items.get(position));
            }
        });
        grid.setOnItemLongClickListener((parent, view, position, id) -> {
            if (!jiggleMode && position < adapter.items.size()) {
                showContextMenu(adapter.items.get(position), true);
            }
            return true;
        });
        applyGridMetrics(grid);
        return grid;
    }

    /** Evenly distributes the six icon rows between the status bar and the dock, like iOS. */
    private void applyGridMetrics(GridView grid) {
        int icon = dp(prefs.isLargeIcons() ? 72 : 64);
        boolean labels = prefs.showLabels() && !prefs.isLargeIcons();
        int cell = icon + dp(12) + (labels ? dp(19) : 0);
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int top = insetTop + dp(10);
        int bottom = insetBottom + dp(172);
        int avail = screenH - top - bottom;
        int spacing = (avail - ROWS * cell) / Math.max(1, ROWS - 1);
        spacing = Math.max(dp(8), Math.min(dp(38), spacing));
        grid.setVerticalSpacing(spacing);
        grid.setPadding(0, top, 0, bottom);
    }

    private void registerGlass(View view, int radiusDp) {
        glassViews.add(view);
        glassRadii.add(radiusDp);
    }

    private Drawable glass(View host, float radiusPx) {
        return new Glass.Backdrop(host, wallpaperView, wallpaperBlurred, prefs, radiusPx, false);
    }

    private Drawable solidGlass(View host, float radiusPx) {
        return new Glass.Backdrop(host, wallpaperView, wallpaperBlurred, prefs, radiusPx, true);
    }

    /** Glass for controls inside the Settings panel; tracked so scroll invalidates the backdrop. */
    Drawable glassFor(View host, float radiusDp) {
        if (!panelGlassViews.contains(host)) {
            panelGlassViews.add(host);
        }
        return glass(host, dp(radiusDp));
    }

    private void invalidatePanelGlass() {
        for (View v : panelGlassViews) {
            v.invalidate();
        }
    }

    /** Icon style: 0 = Default, 1 = Dark, 2 = Tinted. */
    ColorFilter iconFilter() {
        int style = prefs.getIconStyle();
        if (style == 1) {
            ColorMatrix m = new ColorMatrix();
            m.setSaturation(0.5f);
            ColorMatrix scale = new ColorMatrix(new float[]{
                    0.62f, 0, 0, 0, 0,
                    0, 0.62f, 0, 0, 0,
                    0, 0, 0.62f, 0, 0,
                    0, 0, 0, 1, 0
            });
            m.postConcat(scale);
            return new ColorMatrixColorFilter(m);
        }
        if (style == 2) {
            ColorMatrix m = new ColorMatrix();
            m.setSaturation(0f);
            ColorMatrix tint = new ColorMatrix(new float[]{
                    0.12f, 0.12f, 0.12f, 0, 18,
                    0.38f, 0.38f, 0.38f, 0, 38,
                    0.92f, 0.92f, 0.92f, 0, 64,
                    0, 0, 0, 1, 0
            });
            m.postConcat(tint);
            return new ColorMatrixColorFilter(m);
        }
        return null;
    }

    private GradientDrawable rounded(int color, float radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(radiusPx);
        g.setColor(color);
        return g;
    }

    // ------------------------------------------------------------- pages

    private void showPage(int page) {
        if (pages.isEmpty()) {
            return;
        }
        int target = Math.max(0, Math.min(page, pages.size() - 1));
        pager.setCurrentItem(target, true);
    }

    private void prevPage() {
        if (onLibrary) {
            showPage(pages.size() - 1);
            return;
        }
        if (currentPage > 0) {
            showPage(currentPage - 1);
        }
    }

    private void onPagerPageSelected(int index) {
        boolean library = index >= pages.size();
        if (library) {
            if (jiggleMode) {
                exitJiggle();
            }
            onLibrary = true;
            currentPage = Math.max(0, pages.size() - 1);
            bottomArea.setVisibility(View.GONE);
            rebuildLibrary();
            libraryPage.scrollTo(0, 0);
        } else {
            onLibrary = false;
            currentPage = index;
            bottomArea.setVisibility(View.VISIBLE);
        }
        updateDots();
        updateBlur();
        applySystemBarAppearance();
    }

    private void onPagerScroll(int index, float offset) {
        boolean blur = index >= pages.size() || (index == pages.size() - 1 && offset > 0.03f);
        if (blur != libraryBlurActive) {
            libraryBlurActive = blur;
            updateBlur();
        }
    }

    private void updateDots() {
        dotsRow.removeAllViews();
        if (!prefs.showDots() || pages.size() <= 1) {
            dotsRow.setVisibility(View.GONE);
            return;
        }
        dotsRow.setVisibility(View.VISIBLE);
        int active = homeLabelColor();
        int inactive = Drawables.withAlpha(homeLabelColor(), 0x59);
        for (int i = 0; i < pages.size(); i++) {
            View dot = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(i == currentPage ? active : inactive);
            dot.setBackground(g);
            int size = dp(i == currentPage ? 7 : 6);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.leftMargin = dp(4);
            lp.rightMargin = dp(4);
            lp.gravity = Gravity.CENTER_VERTICAL;
            dotsRow.addView(dot, lp);
        }
    }

    private void updateBottomVisibility() {
        searchPill.setVisibility(prefs.showSearchPill() ? View.VISIBLE : View.GONE);
    }

    private void updateBlur() {
        if (Build.VERSION.SDK_INT < 31) {
            return;
        }
        boolean blurHome = spotlightOpen || folderOpen || contextOpen;
        boolean blurWallpaper = blurHome || libraryBlurActive || settingsOpen;
        wallpaperView.setRenderEffect(blurWallpaper
                ? RenderEffect.createBlurEffect(dp(26), dp(26), Shader.TileMode.CLAMP) : null);
        homeLayer.setRenderEffect(blurHome
                ? RenderEffect.createBlurEffect(dp(12), dp(12), Shader.TileMode.CLAMP) : null);
    }

    // ------------------------------------------------------------- app data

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
            entry.key = entry.component.flattenToString();
            entry.icon = Drawables.roundIcon(info.loadIcon(pm), 0.225f);
            loaded.add(entry);
        }
        Collections.sort(loaded, (a, b) -> a.label.compareToIgnoreCase(b.label));

        if (settingsEntry == null) {
            settingsEntry = new AppEntry();
            settingsEntry.label = "Launcher Settings";
            settingsEntry.synthetic = true;
            settingsEntry.key = "app://launcher-settings";
            settingsEntry.icon = Drawables.roundIcon(Drawables.makeSettingsIcon(this, dp(128)), 0.225f);
        }
        loaded.add(settingsEntry);

        allApps.clear();
        allApps.addAll(loaded);
        appIndex.clear();
        for (AppEntry entry : allApps) {
            appIndex.put(entry.key, entry);
        }
        loadHomeKeys();
        buildDock();
        if (spotlightOpen) {
            refreshSpotlight();
        }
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
            for (AppEntry entry : allApps) {
                if (!entry.synthetic) {
                    homeKeys.add(entry.key);
                }
            }
            if (settingsEntry != null) {
                homeKeys.add(settingsEntry.key);
            }
        }
    }

    private void rebuildHomePages() {
        boolean wasLibrary = onLibrary;
        pages.clear();
        int pageSize = COLS * ROWS;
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

        pager.removeAllViews();
        homeGrids.clear();
        pageAdapters.clear();
        for (List<AppEntry> pageApps : pages) {
            GridView grid = createHomeGrid();
            PageAdapter adapter = (PageAdapter) grid.getAdapter();
            adapter.setItems(pageApps);
            adapter.jiggle = jiggleMode;
            homeGrids.add(grid);
            pageAdapters.add(adapter);
            pager.addView(grid);
        }
        pager.addView(libraryPage);

        int target = wasLibrary ? pages.size() : currentPage;
        pager.setCurrentItem(target, false);
    }

    private void buildDock() {
        dockRow.removeAllViews();
        dockApps.clear();

        List<Intent> intents = new ArrayList<>();
        intents.add(new Intent(Intent.ACTION_DIAL));
        Intent browser = new Intent(Intent.ACTION_MAIN);
        browser.addCategory(Intent.CATEGORY_APP_BROWSER);
        intents.add(browser);
        Intent messaging = new Intent(Intent.ACTION_MAIN);
        messaging.addCategory(Intent.CATEGORY_APP_MESSAGING);
        intents.add(messaging);
        intents.add(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
        Intent music = new Intent(Intent.ACTION_MAIN);
        music.addCategory(Intent.CATEGORY_APP_MUSIC);
        intents.add(music);

        PackageManager pm = getPackageManager();
        Set<String> seen = new HashSet<>();
        for (Intent intent : intents) {
            if (dockApps.size() >= 4) {
                break;
            }
            List<ResolveInfo> resolved;
            try {
                resolved = pm.queryIntentActivities(intent, 0);
            } catch (Exception e) {
                resolved = null;
            }
            if (resolved == null || resolved.isEmpty() || resolved.get(0).activityInfo == null) {
                continue;
            }
            String pkg = resolved.get(0).activityInfo.packageName;
            if (getPackageName().equals(pkg) || seen.contains(pkg)) {
                continue;
            }
            AppEntry entry = findByPackage(pkg);
            if (entry != null) {
                seen.add(pkg);
                dockApps.add(entry);
            }
        }
        for (AppEntry entry : allApps) {
            if (dockApps.size() >= 4) {
                break;
            }
            if (entry.synthetic) {
                continue;
            }
            boolean dup = false;
            for (AppEntry existing : dockApps) {
                if (existing.key.equals(entry.key)) {
                    dup = true;
                    break;
                }
            }
            if (!dup) {
                dockApps.add(entry);
            }
        }

        for (final AppEntry entry : dockApps) {
            FrameLayout slot = new FrameLayout(this);
            ImageView icon = new ImageView(this);
            icon.setImageDrawable(entry.icon);
            icon.setColorFilter(iconFilter());
            slot.addView(icon, new FrameLayout.LayoutParams(dp(60), dp(60), Gravity.CENTER));
            attachPressScale(slot);
            slot.setOnClickListener(v -> {
                if (!jiggleMode) {
                    launch(entry);
                }
            });
            slot.setOnLongClickListener(v -> {
                if (!jiggleMode) {
                    showContextMenu(entry, false);
                }
                return true;
            });
            dockRow.addView(slot, new LinearLayout.LayoutParams(0, dp(62), 1f));
        }
    }

    private AppEntry findByPackage(String pkg) {
        for (AppEntry entry : allApps) {
            if (entry.component != null && entry.component.getPackageName().equals(pkg)) {
                return entry;
            }
        }
        return null;
    }

    private void launch(final AppEntry entry) {
        if (entry.synthetic) {
            if (spotlightOpen) {
                closeSpotlight(false);
            }
            if (folderOpen) {
                closeFolderImmediate();
            }
            openSettings();
            return;
        }
        prefs.recordUsage(entry.key);
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        intent.setComponent(entry.component);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        hideKeyboard(spotlightInput);
        if (spotlightOpen) {
            closeSpotlight(false);
        }
        if (folderOpen) {
            closeFolderImmediate();
        }
        if (jiggleMode) {
            exitJiggle();
        }
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open " + entry.label, Toast.LENGTH_SHORT).show();
        }
    }

    // ------------------------------------------------------------- colors

    int labelColor() {
        return prefs.isDark() ? 0xFFFFFFFF : 0xFF000000;
    }

    int secondaryLabelColor() {
        return prefs.isDark() ? 0xFF98989F : 0xFF8A8A8E;
    }

    int cardColor() {
        return prefs.isDark() ? 0xFF1C1C1E : 0xFFFFFFFF;
    }

    int settingsBg() {
        return prefs.isDark() ? 0xFF000000 : 0xFFF2F2F7;
    }

    int separatorColor() {
        return prefs.isDark() ? 0xFF38383A : 0xFFC6C6C8;
    }

    int accentColor() {
        return prefs.isDark() ? 0xFF0A84FF : 0xFF007AFF;
    }

    private int homeLabelColor() {
        return wallpaperDarkIcons ? 0xFF000000 : 0xFFFFFFFF;
    }

    // ------------------------------------------------------------- appearance

    void applyAppearance() {
        for (int i = 0; i < glassViews.size(); i++) {
            View gv = glassViews.get(i);
            float r = dp(glassRadii.get(i));
            gv.setBackground(gv == doneButton ? solidGlass(gv, r) : glass(gv, r));
        }
        if (dockRow != null) {
            for (int i = 0; i < dockRow.getChildCount(); i++) {
                View slot = dockRow.getChildAt(i);
                if (slot instanceof FrameLayout) {
                    View child = ((FrameLayout) slot).getChildAt(0);
                    if (child instanceof ImageView) {
                        ((ImageView) child).setColorFilter(iconFilter());
                    }
                }
            }
        }
        int homeLc = homeLabelColor();
        if (searchIcon != null) {
            searchIcon.setColorFilter(homeLc);
        }
        if (searchText != null) {
            searchText.setTextColor(homeLc);
        }
        if (doneButton != null) {
            doneButton.setTextColor(homeLc);
        }
        if (spotlightInput != null) {
            spotlightInput.setTextColor(labelColor());
            spotlightInput.setHintTextColor(secondaryLabelColor());
        }
        if (spotlightTitle != null) {
            spotlightTitle.setTextColor(secondaryLabelColor());
        }
        if (spotlightSearchIcon != null) {
            spotlightSearchIcon.setColorFilter(secondaryLabelColor());
        }
        if (spotlightMicIcon != null) {
            spotlightMicIcon.setColorFilter(secondaryLabelColor());
        }
        if (folderTitle != null) {
            folderTitle.setTextColor(labelColor());
        }
        if (folderDone != null) {
            folderDone.setTextColor(labelColor());
        }
        updateBottomVisibility();
        for (PageAdapter adapter : pageAdapters) {
            adapter.notifyDataSetChanged();
        }
        if (spotlightAdapter != null) {
            spotlightAdapter.notifyDataSetChanged();
        }
        if (folderAdapter != null) {
            folderAdapter.notifyDataSetChanged();
        }
        updateDots();
        if (onLibrary && !settingsOpen && libraryPage != null && libraryPage.getParent() != null) {
            rebuildLibrary();
        }
        applySystemBarAppearance();
    }

    void onSettingsChanged() {
        applyAppearance();
        rebuildSettings();
    }

    /** Called while dragging the Liquid Glass slider: refresh glass without rebuilding the panel. */
    void onGlassChanged() {
        invalidatePanelGlass();
        applyAppearance();
    }

    private void applyWallpaper() {
        int w = getResources().getDisplayMetrics().widthPixels;
        int h = getResources().getDisplayMetrics().heightPixels;
        Bitmap bitmap = null;
        boolean darkIcons;
        String custom = prefs.getCustomWallpaper();
        if (custom != null) {
            bitmap = decodeWallpaper(Uri.parse(custom), w, h);
            if (bitmap == null) {
                prefs.setCustomWallpaper(null);
            }
        }
        if (bitmap != null) {
            darkIcons = Drawables.averageLuminance(bitmap) > 0.62f;
        } else {
            int index = Math.max(0, Math.min(prefs.getWallpaperIndex(), Drawables.wallpaperCount() - 1));
            bitmap = Drawables.makeWallpaper(index, w, h);
            darkIcons = Drawables.isLightWallpaper(index);
        }
        wallpaperDarkIcons = darkIcons;
        wallpaperBlurred = Glass.makeBackdrop(bitmap, 120);
        wallpaperView.setImageBitmap(bitmap);
        wallpaperView.setAlpha(0f);
        wallpaperView.animate().alpha(1f).setDuration(280).start();
        applyAppearance();
    }

    void onWallpaperSelected() {
        applyWallpaper();
        if (settingsOpen) {
            rebuildSettings();
        }
    }

    private Bitmap decodeWallpaper(Uri uri, int targetW, int targetH) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            InputStream in = getContentResolver().openInputStream(uri);
            if (in == null) {
                return null;
            }
            try {
                BitmapFactory.decodeStream(in, null, bounds);
            } finally {
                in.close();
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= targetW && bounds.outHeight / (sample * 2) >= targetH) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            InputStream in2 = getContentResolver().openInputStream(uri);
            if (in2 == null) {
                return null;
            }
            try {
                return BitmapFactory.decodeStream(in2, null, opts);
            } finally {
                in2.close();
            }
        } catch (Exception e) {
            return null;
        }
    }

    void pickWallpaper() {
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

    // ------------------------------------------------------------- helpers

    private void attachPressScale(final View view) {
        view.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().cancel();
                    v.animate().scaleX(0.88f).scaleY(0.88f).setDuration(90).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().cancel();
                    v.animate().scaleX(1f).scaleY(1f).setDuration(180)
                            .setInterpolator(new OvershootInterpolator(1.6f)).start();
                    break;
                default:
                    break;
            }
            return false;
        });
    }

    private void hideKeyboard(View view) {
        if (view == null) {
            return;
        }
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    float density() {
        return getResources().getDisplayMetrics().density;
    }

    int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private int systemBarHeight(String name, int fallbackDp) {
        int id = getResources().getIdentifier(name, "dimen", "android");
        int h = id > 0 ? getResources().getDimensionPixelSize(id) : dp(fallbackDp);
        return Math.max(0, h);
    }

    // ------------------------------------------------------------- spotlight

    private FrameLayout buildSpotlightLayer() {
        FrameLayout layer = new FrameLayout(this);
        layer.setBackgroundColor(0x33000000);
        layer.setVisibility(View.GONE);
        layer.setClickable(true);
        layer.setOnClickListener(v -> closeSpotlight(true));

        spotlightColumn = new LinearLayout(this);
        spotlightColumn.setOrientation(LinearLayout.VERTICAL);
        spotlightColumn.setPadding(dp(14), insetTop + dp(8), dp(14), insetIme);
        spotlightColumn.setClickable(true);
        layer.addView(spotlightColumn, new FrameLayout.LayoutParams(MATCH, MATCH));

        spotlightField = new LinearLayout(this);
        spotlightField.setOrientation(LinearLayout.HORIZONTAL);
        spotlightField.setGravity(Gravity.CENTER_VERTICAL);
        spotlightField.setPadding(dp(12), 0, dp(12), 0);
        registerGlass(spotlightField, 16);

        spotlightSearchIcon = new ImageView(this);
        spotlightSearchIcon.setImageResource(R.drawable.ic_search);
        spotlightField.addView(spotlightSearchIcon, new LinearLayout.LayoutParams(dp(18), dp(18)));

        spotlightInput = new EditText(this);
        spotlightInput.setHint("Search");
        spotlightInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        spotlightInput.setSingleLine(true);
        spotlightInput.setBackground(null);
        spotlightInput.setPadding(dp(8), dp(11), dp(8), dp(11));
        spotlightInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        spotlightInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                refreshSpotlight();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        spotlightField.addView(spotlightInput, new LinearLayout.LayoutParams(0, WRAP, 1f));

        spotlightMicIcon = new ImageView(this);
        spotlightMicIcon.setImageResource(R.drawable.ic_mic);
        spotlightField.addView(spotlightMicIcon, new LinearLayout.LayoutParams(dp(18), dp(18)));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        topRow.addView(spotlightField, new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView cancel = new TextView(this);
        cancel.setText("Cancel");
        cancel.setTextColor(labelColor());
        cancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        cancel.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        cancel.setPadding(dp(14), dp(10), dp(4), dp(10));
        cancel.setOnClickListener(v -> closeSpotlight(true));
        topRow.addView(cancel);
        spotlightColumn.addView(topRow, new LinearLayout.LayoutParams(MATCH, WRAP));

        spotlightTitle = new TextView(this);
        spotlightTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        spotlightTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        spotlightTitle.setPadding(dp(8), dp(16), dp(8), dp(8));
        spotlightColumn.addView(spotlightTitle, new LinearLayout.LayoutParams(MATCH, WRAP));

        spotlightGrid = new GridView(this);
        spotlightGrid.setNumColumns(COLS);
        spotlightGrid.setVerticalSpacing(dp(12));
        spotlightGrid.setHorizontalSpacing(0);
        spotlightGrid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        spotlightGrid.setSelector(new ColorDrawable(Color.TRANSPARENT));
        spotlightGrid.setClipToPadding(false);
        spotlightGrid.setVerticalScrollBarEnabled(false);
        spotlightGrid.setOverScrollMode(View.OVER_SCROLL_NEVER);
        spotlightGrid.setPadding(0, 0, 0, dp(24));
        spotlightAdapter = new PageAdapter(false);
        spotlightGrid.setAdapter(spotlightAdapter);
        spotlightGrid.setOnItemClickListener((parent, view, position, id) -> {
            if (position < spotlightAdapter.items.size()) {
                launch(spotlightAdapter.items.get(position));
            }
        });
        spotlightGrid.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position < spotlightAdapter.items.size()) {
                showContextMenu(spotlightAdapter.items.get(position), false);
            }
            return true;
        });
        spotlightColumn.addView(spotlightGrid, new LinearLayout.LayoutParams(MATCH, 0, 1f));

        return layer;
    }

    private void openSpotlight() {
        if (spotlightOpen) {
            return;
        }
        exitJiggle();
        spotlightOpen = true;
        spotlightLayer.animate().cancel();
        spotlightColumn.animate().cancel();
        spotlightLayer.setVisibility(View.VISIBLE);
        spotlightLayer.setAlpha(0f);
        spotlightLayer.animate().alpha(1f).setDuration(180).start();
        spotlightColumn.setTranslationY(-dp(18));
        spotlightColumn.animate().translationY(0f).setDuration(240)
                .setInterpolator(new DecelerateInterpolator(1.6f)).start();
        spotlightInput.setText("");
        refreshSpotlight();
        updateBlur();
        spotlightInput.requestFocus();
        spotlightInput.postDelayed(() -> {
            if (spotlightOpen) {
                InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showSoftInput(spotlightInput, InputMethodManager.SHOW_IMPLICIT);
                }
            }
        }, 180);
    }

    private void closeSpotlight(boolean animate) {
        if (!spotlightOpen) {
            return;
        }
        spotlightOpen = false;
        hideKeyboard(spotlightInput);
        spotlightInput.clearFocus();
        spotlightLayer.animate().cancel();
        spotlightColumn.animate().cancel();
        if (animate) {
            spotlightLayer.animate().alpha(0f).setDuration(140)
                    .withEndAction(() -> {
                        if (!spotlightOpen) {
                            spotlightLayer.setVisibility(View.GONE);
                            spotlightColumn.setTranslationY(0f);
                        }
                    }).start();
        } else {
            spotlightLayer.setVisibility(View.GONE);
            spotlightColumn.setTranslationY(0f);
        }
        updateBlur();
    }

    private void refreshSpotlight() {
        if (spotlightAdapter == null || spotlightInput == null) {
            return;
        }
        String q = spotlightInput.getText().toString().trim().toLowerCase(Locale.US);
        List<AppEntry> out = new ArrayList<>();
        if (q.isEmpty()) {
            spotlightTitle.setText("Siri Suggestions");
            List<AppEntry> sorted = new ArrayList<>(allApps);
            Collections.sort(sorted, (a, b) -> Integer.compare(prefs.getUsage(b.key), prefs.getUsage(a.key)));
            for (int i = 0; i < Math.min(8, sorted.size()); i++) {
                out.add(sorted.get(i));
            }
        } else {
            spotlightTitle.setText("Applications");
            for (AppEntry entry : allApps) {
                if (entry.label.toLowerCase(Locale.US).contains(q)) {
                    out.add(entry);
                }
            }
        }
        spotlightAdapter.setItems(out);
        spotlightGrid.setSelection(0);
    }

    // ------------------------------------------------------------- folder

    private FrameLayout buildFolderLayer() {
        FrameLayout layer = new FrameLayout(this);
        layer.setBackgroundColor(0x4D000000);
        layer.setVisibility(View.GONE);
        layer.setClickable(true);
        layer.setOnClickListener(v -> closeFolder());

        folderPanel = new LinearLayout(this);
        folderPanel.setOrientation(LinearLayout.VERTICAL);
        folderPanel.setClickable(true);
        folderPanel.setPadding(dp(14), dp(16), dp(14), dp(14));
        registerGlass(folderPanel, 34);
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(MATCH, MATCH);
        plp.topMargin = insetTop + dp(34);
        plp.bottomMargin = insetBottom + dp(46);
        plp.leftMargin = dp(16);
        plp.rightMargin = dp(16);
        layer.addView(folderPanel, plp);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(8), 0, 0, dp(10));

        folderTitle = new TextView(this);
        folderTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        folderTitle.setTypeface(Typeface.DEFAULT_BOLD);
        folderTitle.setSingleLine(true);
        folderTitle.setEllipsize(TextUtils.TruncateAt.END);
        header.addView(folderTitle, new LinearLayout.LayoutParams(0, WRAP, 1f));

        folderDone = new TextView(this);
        folderDone.setText("Done");
        folderDone.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        folderDone.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        folderDone.setPadding(dp(16), dp(7), dp(16), dp(7));
        folderDone.setClickable(true);
        folderDone.setOnClickListener(v -> closeFolder());
        registerGlass(folderDone, 18);
        header.addView(folderDone);
        folderPanel.addView(header, new LinearLayout.LayoutParams(MATCH, WRAP));

        folderGrid = new GridView(this);
        folderGrid.setNumColumns(COLS);
        folderGrid.setVerticalSpacing(dp(12));
        folderGrid.setHorizontalSpacing(0);
        folderGrid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        folderGrid.setSelector(new ColorDrawable(Color.TRANSPARENT));
        folderGrid.setClipToPadding(false);
        folderGrid.setVerticalScrollBarEnabled(false);
        folderGrid.setOverScrollMode(View.OVER_SCROLL_NEVER);
        folderGrid.setPadding(0, dp(4), 0, dp(8));
        folderAdapter = new PageAdapter(false);
        folderGrid.setAdapter(folderAdapter);
        folderGrid.setOnItemClickListener((parent, view, position, id) -> {
            if (position < folderAdapter.items.size()) {
                launch(folderAdapter.items.get(position));
            }
        });
        folderGrid.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position < folderAdapter.items.size()) {
                showContextMenu(folderAdapter.items.get(position), false);
            }
            return true;
        });
        folderPanel.addView(folderGrid, new LinearLayout.LayoutParams(MATCH, 0, 1f));

        return layer;
    }

    private void openFolder(Category cat) {
        folderOpen = true;
        folderTitle.setText(cat.name);
        folderTitle.setTextColor(labelColor());
        folderDone.setTextColor(labelColor());
        folderAdapter.setItems(cat.apps);
        folderGrid.setSelection(0);
        folderLayer.animate().cancel();
        folderPanel.animate().cancel();
        folderLayer.setVisibility(View.VISIBLE);
        folderLayer.setAlpha(0f);
        folderLayer.animate().alpha(1f).setDuration(200).start();
        folderPanel.setScaleX(0.86f);
        folderPanel.setScaleY(0.86f);
        folderPanel.setAlpha(0f);
        folderPanel.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(250)
                .setInterpolator(new DecelerateInterpolator(1.8f)).start();
        updateBlur();
    }

    private void closeFolder() {
        if (!folderOpen) {
            return;
        }
        folderOpen = false;
        folderLayer.animate().cancel();
        folderPanel.animate().cancel();
        folderLayer.animate().alpha(0f).setDuration(150).start();
        folderPanel.animate().scaleX(0.9f).scaleY(0.9f).alpha(0f).setDuration(150)
                .withEndAction(() -> {
                    if (!folderOpen) {
                        folderLayer.setVisibility(View.GONE);
                        folderPanel.setScaleX(1f);
                        folderPanel.setScaleY(1f);
                        folderPanel.setAlpha(1f);
                    }
                }).start();
        updateBlur();
    }

    private void closeFolderImmediate() {
        if (!folderOpen) {
            return;
        }
        folderOpen = false;
        folderLayer.animate().cancel();
        folderPanel.animate().cancel();
        folderPanel.setScaleX(1f);
        folderPanel.setScaleY(1f);
        folderPanel.setAlpha(1f);
        folderLayer.setVisibility(View.GONE);
        updateBlur();
    }

    // ------------------------------------------------------------- context menu

    private void showContextMenu(final AppEntry entry, final boolean onHomePage) {
        contextLayer.removeAllViews();
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(glass(card, dp(28)));
        card.setPadding(dp(14), dp(14), dp(14), dp(10));
        card.setClickable(true);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(4), dp(2), dp(4), dp(12));

        ImageView icon = new ImageView(this);
        icon.setImageDrawable(entry.icon);
        icon.setColorFilter(iconFilter());
        top.addView(icon, new LinearLayout.LayoutParams(dp(56), dp(56)));

        TextView name = new TextView(this);
        name.setText(entry.label);
        name.setTextColor(labelColor());
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        nlp.leftMargin = dp(12);
        top.addView(name, nlp);
        card.addView(top, new LinearLayout.LayoutParams(MATCH, WRAP));

        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        if (entry.synthetic) {
            labels.add("Open Settings");
            actions.add(this::openSettings);
        } else {
            if (homeKeys.contains(entry.key)) {
                labels.add("Remove from Home");
                actions.add(() -> removeFromHome(entry));
            } else {
                labels.add("Add to Home Screen");
                actions.add(() -> addToHome(entry));
            }
            labels.add("App Info");
            actions.add(() -> openAppInfo(entry));
            labels.add("Uninstall");
            actions.add(() -> uninstall(entry));
            if (onHomePage) {
                labels.add("Edit Home Screen");
                actions.add(this::enterJiggle);
            }
        }

        for (int i = 0; i < labels.size(); i++) {
            if (i > 0) {
                View divider = new View(this);
                divider.setBackgroundColor(separatorColor());
                card.addView(divider, new LinearLayout.LayoutParams(MATCH, Math.max(1, dp(0.5f))));
            }
            final String label = labels.get(i);
            final Runnable action = actions.get(i);
            TextView row = new TextView(this);
            row.setText(label);
            row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
            row.setTextColor("Uninstall".equals(label) ? 0xFFFF3B30 : labelColor());
            row.setPadding(dp(6), dp(13), dp(6), dp(13));
            row.setOnClickListener(v -> {
                dismissContextMenu();
                action.run();
            });
            card.addView(row, new LinearLayout.LayoutParams(MATCH, WRAP));
        }

        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(dp(300), WRAP, Gravity.CENTER);
        contextLayer.addView(card, clp);
        contextOpen = true;
        contextLayer.animate().cancel();
        card.animate().cancel();
        contextLayer.setVisibility(View.VISIBLE);
        contextLayer.setAlpha(0f);
        contextLayer.animate().alpha(1f).setDuration(160).start();
        card.setScaleX(0.85f);
        card.setScaleY(0.85f);
        card.setAlpha(0f);
        card.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(230)
                .setInterpolator(new DecelerateInterpolator(1.8f)).start();
        updateBlur();
    }

    private void dismissContextMenu() {
        if (!contextOpen) {
            return;
        }
        contextOpen = false;
        contextLayer.animate().cancel();
        contextLayer.setVisibility(View.GONE);
        contextLayer.removeAllViews();
        updateBlur();
    }

    private void addToHome(AppEntry entry) {
        if (homeKeys.contains(entry.key)) {
            return;
        }
        homeKeys.add(entry.key);
        prefs.setHomeComponents(homeKeys);
        rebuildHomePages();
        if (onLibrary) {
            rebuildLibrary();
        }
        Toast.makeText(this, entry.label + " added to Home", Toast.LENGTH_SHORT).show();
    }

    private void removeFromHome(AppEntry entry) {
        homeKeys.remove(entry.key);
        prefs.setHomeComponents(homeKeys);
        rebuildHomePages();
        if (onLibrary) {
            rebuildLibrary();
        }
    }

    private void openAppInfo(AppEntry entry) {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", entry.pkg(), null));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Not available", Toast.LENGTH_SHORT).show();
        }
    }

    private void uninstall(AppEntry entry) {
        Intent intent = new Intent(Intent.ACTION_DELETE, Uri.fromParts("package", entry.pkg(), null));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Not available", Toast.LENGTH_SHORT).show();
        }
    }

    // ------------------------------------------------------------- jiggle

    private void enterJiggle() {
        if (jiggleMode || onLibrary || pages.isEmpty()) {
            return;
        }
        jiggleMode = true;
        for (PageAdapter adapter : pageAdapters) {
            adapter.jiggle = true;
            adapter.notifyDataSetChanged();
        }
        doneButton.setTextColor(homeLabelColor());
        doneButton.setBackground(solidGlass(doneButton, dp(20)));
        doneButton.setVisibility(View.VISIBLE);
        doneButton.animate().cancel();
        doneButton.setAlpha(0f);
        doneButton.setScaleX(0.8f);
        doneButton.setScaleY(0.8f);
        doneButton.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(200)
                .setInterpolator(new OvershootInterpolator(1.4f)).start();
    }

    private void exitJiggle() {
        if (!jiggleMode) {
            return;
        }
        jiggleMode = false;
        stopWiggles();
        for (PageAdapter adapter : pageAdapters) {
            adapter.jiggle = false;
            adapter.notifyDataSetChanged();
        }
        doneButton.animate().cancel();
        doneButton.setVisibility(View.GONE);
    }

    private void stopWiggles() {
        for (GridView grid : homeGrids) {
            for (int i = 0; i < grid.getChildCount(); i++) {
                View child = grid.getChildAt(i);
                Object tag = child.getTag();
                if (tag instanceof CellTag) {
                    CellTag ct = (CellTag) tag;
                    if (ct.animator != null) {
                        ct.animator.cancel();
                        ct.animator = null;
                    }
                }
                child.setRotation(0f);
            }
        }
    }

    // ------------------------------------------------------------- settings

    private ScrollView buildSettingsLayer() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setClipToPadding(false);
        sv.setVerticalScrollBarEnabled(false);
        sv.setVisibility(View.GONE);
        settingsContent = new LinearLayout(this);
        settingsContent.setOrientation(LinearLayout.VERTICAL);
        settingsContent.setPadding(dp(16), insetTop + dp(4), dp(16), insetBottom + dp(40));
        sv.addView(settingsContent, new FrameLayout.LayoutParams(MATCH, WRAP));
        sv.setOnScrollChangeListener((v, scrollX, scrollY, oldScrollX, oldScrollY) -> invalidatePanelGlass());
        return sv;
    }

    private void openSettings() {
        exitJiggle();
        if (spotlightOpen) {
            closeSpotlight(false);
        }
        if (folderOpen) {
            closeFolderImmediate();
        }
        rebuildSettings();
        settingsOpen = true;
        settingsLayer.animate().cancel();
        settingsLayer.setVisibility(View.VISIBLE);
        settingsLayer.setAlpha(0f);
        settingsLayer.setTranslationY(dp(56));
        settingsLayer.animate().alpha(1f).translationY(0f).setDuration(280)
                .setInterpolator(new DecelerateInterpolator(1.6f))
                .withEndAction(this::invalidatePanelGlass).start();
        updateBlur();
        applySystemBarAppearance();
    }

    void closeSettings() {
        if (!settingsOpen) {
            return;
        }
        settingsOpen = false;
        settingsLayer.animate().cancel();
        settingsLayer.animate().alpha(0f).translationY(dp(56)).setDuration(190)
                .withEndAction(() -> {
                    if (!settingsOpen) {
                        settingsLayer.setVisibility(View.GONE);
                        settingsLayer.setTranslationY(0f);
                    }
                }).start();
        updateBlur();
        applySystemBarAppearance();
        loadApps();
        rebuildHomePages();
    }

    private void rebuildSettings() {
        panelGlassViews.clear();
        settingsLayer.setBackgroundColor(prefs.isDark() ? 0xE0000000 : 0xE0F2F2F7);
        settingsPanel.build(settingsContent);
    }

    void resetHomeLayout() {
        prefs.resetHome();
        loadHomeKeys();
        rebuildHomePages();
        if (onLibrary) {
            rebuildLibrary();
        }
        rebuildSettings();
        Toast.makeText(this, "Home layout reset", Toast.LENGTH_SHORT).show();
    }

    int homeAppCount() {
        return homeKeys.size();
    }

    boolean isDefaultHome() {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_HOME);
        ResolveInfo info = getPackageManager().resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
        return info != null && info.activityInfo != null
                && getPackageName().equals(info.activityInfo.packageName);
    }

    void openHomeSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) {
            }
        }
    }

    // ------------------------------------------------------------- app library

    private void rebuildLibrary() {
        libraryContent.removeAllViews();

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(4), 0, 0, dp(4));

        TextView title = new TextView(this);
        title.setText("App Library");
        title.setTextColor(homeLabelColor());
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, WRAP, 1f));

        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackground(glass(pill, dp(17)));
        pill.setPadding(dp(11), dp(7), dp(13), dp(7));
        pill.setClickable(true);
        ImageView searchIconSmall = new ImageView(this);
        searchIconSmall.setImageResource(R.drawable.ic_search);
        searchIconSmall.setColorFilter(homeLabelColor());
        pill.addView(searchIconSmall, new LinearLayout.LayoutParams(dp(14), dp(14)));
        TextView searchLabel = new TextView(this);
        searchLabel.setText("Search");
        searchLabel.setTextColor(homeLabelColor());
        searchLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(WRAP, WRAP);
        slp.leftMargin = dp(5);
        pill.addView(searchLabel, slp);
        pill.setOnClickListener(v -> openSpotlight());
        header.addView(pill, new LinearLayout.LayoutParams(WRAP, WRAP));
        libraryContent.addView(header, new LinearLayout.LayoutParams(MATCH, WRAP));

        List<Category> categories = buildCategories();
        for (int i = 0; i < categories.size(); i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0, WRAP, 1f);
            llp.rightMargin = dp(7);
            row.addView(buildCategoryCard(categories.get(i)), llp);
            if (i + 1 < categories.size()) {
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, WRAP, 1f);
                rlp.leftMargin = dp(7);
                row.addView(buildCategoryCard(categories.get(i + 1)), rlp);
            } else {
                row.addView(new View(this), new LinearLayout.LayoutParams(0, WRAP, 1f));
            }
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(MATCH, WRAP);
            rowLp.topMargin = dp(14);
            libraryContent.addView(row, rowLp);
        }
    }

    private List<Category> buildCategories() {
        List<AppEntry> sorted = new ArrayList<>(allApps);
        Collections.sort(sorted, (a, b) -> Integer.compare(prefs.getUsage(b.key), prefs.getUsage(a.key)));
        List<AppEntry> suggestions = new ArrayList<>();
        for (AppEntry entry : sorted) {
            if (suggestions.size() >= 4) {
                break;
            }
            if (prefs.getUsage(entry.key) > 0) {
                suggestions.add(entry);
            }
        }
        if (suggestions.isEmpty()) {
            for (int i = 0; i < Math.min(4, allApps.size()); i++) {
                suggestions.add(allApps.get(i));
            }
        }

        Map<String, List<AppEntry>> groups = new LinkedHashMap<>();
        for (String name : CATEGORY_ORDER) {
            groups.put(name, new ArrayList<>());
        }
        groups.get("Suggestions").addAll(suggestions);
        for (AppEntry entry : allApps) {
            String lower = entry.label.toLowerCase(Locale.US);
            String pkg = entry.pkg().toLowerCase(Locale.US);
            String target = "Other";
            for (String[] rule : CATEGORY_RULES) {
                if (matchesKeyword(lower, pkg, rule[1])) {
                    target = rule[0];
                    break;
                }
            }
            groups.get(target).add(entry);
        }

        List<Category> out = new ArrayList<>();
        for (String name : CATEGORY_ORDER) {
            List<AppEntry> apps = groups.get(name);
            if (apps != null && !apps.isEmpty()) {
                Category category = new Category(name);
                category.apps.addAll(apps);
                out.add(category);
            }
        }
        return out;
    }

    private boolean matchesKeyword(String label, String pkg, String keywords) {
        for (String kw : keywords.split("\\|")) {
            if (!kw.isEmpty() && (label.contains(kw) || pkg.contains(kw))) {
                return true;
            }
        }
        return false;
    }

    private View buildCategoryCard(final Category category) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(glass(card, dp(26)));
        card.setPadding(dp(10), dp(10), dp(10), dp(10));
        card.setClickable(true);
        card.setOnClickListener(v -> openFolder(category));
        attachPressScale(card);

        int total = category.apps.size();
        boolean plusSlot = total > 9;
        int show = plusSlot ? 8 : total;
        int idx = 0;
        for (int r = 0; r < 3; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            for (int c = 0; c < 3; c++) {
                FrameLayout slot = new FrameLayout(this);
                if (idx < show) {
                    final AppEntry entry = category.apps.get(idx);
                    ImageView iv = new ImageView(this);
                    iv.setImageDrawable(entry.icon);
                    iv.setColorFilter(iconFilter());
                    iv.setClickable(true);
                    iv.setOnClickListener(v -> launch(entry));
                    slot.addView(iv, new FrameLayout.LayoutParams(dp(38), dp(38), Gravity.CENTER));
                } else if (plusSlot && idx == 8) {
                    TextView more = new TextView(this);
                    more.setText("+" + (total - 8));
                    more.setTextColor(labelColor());
                    more.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                    more.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                    more.setGravity(Gravity.CENTER);
                    slot.addView(more, new FrameLayout.LayoutParams(dp(38), dp(38), Gravity.CENTER));
                }
                row.addView(slot, new LinearLayout.LayoutParams(0, dp(38), 1f));
                idx++;
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(MATCH, WRAP);
            if (r > 0) {
                rlp.topMargin = dp(7);
            }
            card.addView(row, rlp);
        }
        wrap.addView(card, new LinearLayout.LayoutParams(MATCH, WRAP));

        TextView label = new TextView(this);
        label.setText(category.name);
        label.setTextColor(homeLabelColor());
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        label.setPadding(dp(6), dp(6), dp(6), 0);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        wrap.addView(label, new LinearLayout.LayoutParams(MATCH, WRAP));
        return wrap;
    }

    // ------------------------------------------------------------- adapter

    private static class CellTag {
        LinearLayout cell;
        ImageView icon;
        TextView label;
        TextView minus;
        FrameLayout iconWrap;
        ObjectAnimator animator;
    }

    private static class Category {
        final String name;
        final List<AppEntry> apps = new ArrayList<>();

        Category(String name) {
            this.name = name;
        }
    }

    private class PageAdapter extends BaseAdapter {
        final List<AppEntry> items = new ArrayList<>();
        final boolean homeStyle;
        boolean jiggle = false;

        PageAdapter(boolean homeStyle) {
            this.homeStyle = homeStyle;
        }

        void setItems(List<AppEntry> list) {
            items.clear();
            items.addAll(list);
            notifyDataSetChanged();
        }

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public Object getItem(int position) {
            return items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout cell;
            ImageView icon;
            TextView label;
            TextView minus;
            FrameLayout iconWrap;
            CellTag tag;

            if (convertView != null && convertView.getTag() instanceof CellTag) {
                tag = (CellTag) convertView.getTag();
                cell = tag.cell;
                icon = tag.icon;
                label = tag.label;
                minus = tag.minus;
                iconWrap = tag.iconWrap;
            } else {
                cell = new LinearLayout(MainActivity.this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                cell.setPadding(0, dp(8), 0, dp(4));

                iconWrap = new FrameLayout(MainActivity.this);
                icon = new ImageView(MainActivity.this);
                iconWrap.addView(icon, new FrameLayout.LayoutParams(MATCH, MATCH));
                attachPressScale(iconWrap);

                minus = new TextView(MainActivity.this);
                GradientDrawable badge = new GradientDrawable();
                badge.setShape(GradientDrawable.OVAL);
                badge.setColor(0xFFE5E5EA);
                minus.setBackground(badge);
                minus.setText("\u2212");
                minus.setTextColor(0xFF1C1C1E);
                minus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                minus.setTypeface(Typeface.DEFAULT_BOLD);
                minus.setGravity(Gravity.CENTER);
                minus.setIncludeFontPadding(false);
                FrameLayout.LayoutParams mlp = new FrameLayout.LayoutParams(dp(20), dp(20));
                mlp.gravity = Gravity.TOP | Gravity.START;
                mlp.leftMargin = -dp(6);
                mlp.topMargin = -dp(6);
                iconWrap.addView(minus, mlp);

                cell.addView(iconWrap, new LinearLayout.LayoutParams(WRAP, WRAP));

                label = new TextView(MainActivity.this);
                label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                label.setGravity(Gravity.CENTER_HORIZONTAL);
                label.setSingleLine(true);
                label.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(MATCH, WRAP);
                llp.topMargin = dp(4);
                llp.leftMargin = dp(2);
                llp.rightMargin = dp(2);
                cell.addView(label, llp);

                tag = new CellTag();
                tag.cell = cell;
                tag.icon = icon;
                tag.label = label;
                tag.minus = minus;
                tag.iconWrap = iconWrap;
                cell.setTag(tag);
            }

            final AppEntry entry = items.get(position);
            int iconSize = dp(homeStyle && prefs.isLargeIcons() ? 72 : 64);
            ViewGroup.LayoutParams ilp = iconWrap.getLayoutParams();
            if (ilp.width != iconSize || ilp.height != iconSize) {
                ilp.width = iconSize;
                ilp.height = iconSize;
                iconWrap.setLayoutParams(ilp);
            }
            icon.setImageDrawable(entry.icon);
            icon.setColorFilter(iconFilter());

            boolean showLabel = homeStyle ? (!prefs.isLargeIcons() && prefs.showLabels()) : true;
            label.setVisibility(showLabel ? View.VISIBLE : View.GONE);
            label.setText(entry.label);
            int lc = homeStyle ? homeLabelColor() : labelColor();
            label.setTextColor(lc);
            if (lc == 0xFFFFFFFF) {
                label.setShadowLayer(dp(3), 0, dp(1), 0x66000000);
            } else {
                label.setShadowLayer(0, 0, 0, 0);
            }

            boolean showMinus = homeStyle && jiggleMode;
            minus.setVisibility(showMinus ? View.VISIBLE : View.GONE);
            if (showMinus) {
                minus.setOnClickListener(v -> removeFromHome(entry));
            } else {
                minus.setOnClickListener(null);
            }

            if (tag.animator != null) {
                tag.animator.cancel();
                tag.animator = null;
            }
            cell.setRotation(0f);
            if (homeStyle && jiggleMode) {
                ObjectAnimator animator = ObjectAnimator.ofFloat(cell, "rotation", -1.8f, 1.8f);
                animator.setDuration(150);
                animator.setRepeatCount(ObjectAnimator.INFINITE);
                animator.setRepeatMode(ObjectAnimator.REVERSE);
                animator.setStartDelay((position % 4) * 30);
                animator.start();
                tag.animator = animator;
            }
            return cell;
        }
    }
}
