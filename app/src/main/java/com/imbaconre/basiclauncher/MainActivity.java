package com.imbaconre.basiclauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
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
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int COLUMNS = 4;

    private final List<AppEntry> allApps = new ArrayList<>();
    private final List<AppEntry> shownApps = new ArrayList<>();

    private AppAdapter adapter;
    private GridView grid;
    private EditText search;
    private TextView clockView;
    private TextView dateView;

    private Handler handler;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault());

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            Date now = new Date();
            clockView.setText(timeFormat.format(now));
            dateView.setText(dateFormat.format(now));
            handler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Window window = getWindow();
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.parseColor("#0B1026"));
        window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);

        FrameLayout root = new FrameLayout(this);
        root.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{
                        Color.parseColor("#0B1026"),
                        Color.parseColor("#1B2140"),
                        Color.parseColor("#2B1A4A")
                }));

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(16), statusBarHeight() + dp(20), dp(16), dp(16));
        root.addView(column, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        clockView = new TextView(this);
        clockView.setTextColor(Color.WHITE);
        clockView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 62);
        clockView.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        clockView.setGravity(Gravity.CENTER_HORIZONTAL);
        clockView.setIncludeFontPadding(false);
        column.addView(clockView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dateView = new TextView(this);
        dateView.setTextColor(Color.parseColor("#B9C2E6"));
        dateView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        dateView.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams dateParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dateParams.topMargin = dp(2);
        column.addView(dateView, dateParams);

        grid = new GridView(this);
        grid.setNumColumns(COLUMNS);
        grid.setVerticalSpacing(dp(16));
        grid.setHorizontalSpacing(dp(4));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setSelector(new ColorDrawable(Color.TRANSPARENT));
        grid.setClipToPadding(false);
        grid.setVerticalScrollBarEnabled(false);
        grid.setOverScrollMode(View.OVER_SCROLL_NEVER);
        grid.setPadding(0, dp(20), 0, dp(8));
        adapter = new AppAdapter();
        grid.setAdapter(adapter);

        grid.setOnItemClickListener((parent, view, position, id) -> launch(shownApps.get(position)));
        grid.setOnItemLongClickListener((parent, view, position, id) -> {
            showAppMenu(shownApps.get(position));
            return true;
        });

        LinearLayout.LayoutParams gridParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        column.addView(grid, gridParams);

        search = new EditText(this);
        search.setHint("Search apps");
        search.setHintTextColor(Color.parseColor("#80FFFFFF"));
        search.setTextColor(Color.WHITE);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        search.setSingleLine(true);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);

        GradientDrawable pill = new GradientDrawable();
        pill.setShape(GradientDrawable.RECTANGLE);
        pill.setColor(Color.parseColor("#26FFFFFF"));
        pill.setCornerRadius(dp(26));
        pill.setStroke(dp(1), Color.parseColor("#33FFFFFF"));
        search.setBackground(pill);
        search.setPadding(dp(18), dp(12), dp(18), dp(12));

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        column.addView(search, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(root);

        handler = new Handler(Looper.getMainLooper());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadApps();
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        resetSearch();
        grid.setSelection(0);
    }

    @Override
    protected void onDestroy() {
        if (handler != null) {
            handler.removeCallbacks(ticker);
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (search.getText().length() > 0) {
            resetSearch();
            return;
        }
        // A home screen does not go anywhere on back.
    }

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
        applyFilter(search.getText().toString());
    }

    private void applyFilter(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.getDefault());
        shownApps.clear();
        for (AppEntry entry : allApps) {
            if (q.isEmpty() || entry.label.toLowerCase(Locale.getDefault()).contains(q)) {
                shownApps.add(entry);
            }
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
        if (grid != null) {
            grid.setSelection(0);
        }
    }

    private void resetSearch() {
        if (search == null) {
            return;
        }
        search.setText("");
        search.clearFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
        }
    }

    private void launch(AppEntry entry) {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        intent.setComponent(entry.component);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        resetSearch();
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open " + entry.label, Toast.LENGTH_SHORT).show();
        }
    }

    private void showAppMenu(AppEntry entry) {
        final String pkg = entry.component.getPackageName();
        new AlertDialog.Builder(this)
                .setTitle(entry.label)
                .setItems(new String[]{"App info", "Uninstall"}, (dialog, which) -> {
                    Intent intent;
                    if (which == 0) {
                        intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", pkg, null));
                    } else {
                        intent = new Intent(Intent.ACTION_DELETE,
                                Uri.fromParts("package", pkg, null));
                    }
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try {
                        startActivity(intent);
                    } catch (Exception e) {
                        Toast.makeText(this, "Not available", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private int statusBarHeight() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : dp(24);
    }

    private static class AppEntry {
        String label;
        ComponentName component;
        Drawable icon;
    }

    private class AppAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return shownApps.size();
        }

        @Override
        public Object getItem(int position) {
            return shownApps.get(position);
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

            if (convertView == null) {
                cell = new LinearLayout(MainActivity.this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                cell.setPadding(0, dp(4), 0, dp(4));

                icon = new ImageView(MainActivity.this);
                int iconSize = dp(52);
                cell.addView(icon, new LinearLayout.LayoutParams(iconSize, iconSize));

                label = new TextView(MainActivity.this);
                label.setTextColor(Color.WHITE);
                label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                label.setGravity(Gravity.CENTER_HORIZONTAL);
                label.setSingleLine(true);
                label.setEllipsize(android.text.TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                labelParams.topMargin = dp(6);
                cell.addView(label, labelParams);
            } else {
                cell = (LinearLayout) convertView;
                icon = (ImageView) cell.getChildAt(0);
                label = (TextView) cell.getChildAt(1);
            }

            AppEntry entry = shownApps.get(position);
            icon.setImageDrawable(entry.icon);
            label.setText(entry.label);
            return cell;
        }
    }
}
