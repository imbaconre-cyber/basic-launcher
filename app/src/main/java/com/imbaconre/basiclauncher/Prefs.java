package com.imbaconre.basiclauncher;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

public class Prefs {
    private final SharedPreferences sp;

    public Prefs(Context context) {
        sp = context.getSharedPreferences("launcher2", Context.MODE_PRIVATE);
    }

    public int getWallpaperIndex() {
        return sp.getInt("wp_index", 0);
    }

    public void setWallpaperIndex(int value) {
        sp.edit().putInt("wp_index", value).apply();
    }

    public String getCustomWallpaper() {
        return sp.getString("wp_custom", null);
    }

    public void setCustomWallpaper(String uri) {
        if (uri == null) {
            sp.edit().remove("wp_custom").apply();
        } else {
            sp.edit().putString("wp_custom", uri).apply();
        }
    }

    public boolean isDark() {
        return sp.getBoolean("dark", false);
    }

    public void setDark(boolean value) {
        sp.edit().putBoolean("dark", value).apply();
    }

    /** 0 = ultraclear, 100 = fully tinted, 50 = iOS default. */
    public int getGlassLevel() {
        return sp.getInt("glass_level", 50);
    }

    public void setGlassLevel(int value) {
        sp.edit().putInt("glass_level", Math.max(0, Math.min(100, value))).apply();
    }

    /** 0 = default, 1 = dark, 2 = tinted. */
    public int getIconStyle() {
        return sp.getInt("icon_style", 0);
    }

    public void setIconStyle(int value) {
        sp.edit().putInt("icon_style", value).apply();
    }

    public boolean isLargeIcons() {
        return sp.getBoolean("large_icons", false);
    }

    public void setLargeIcons(boolean value) {
        sp.edit().putBoolean("large_icons", value).apply();
    }

    public boolean showLabels() {
        return sp.getBoolean("labels", true);
    }

    public void setShowLabels(boolean value) {
        sp.edit().putBoolean("labels", value).apply();
    }

    public boolean showSearchPill() {
        return sp.getBoolean("search_pill", true);
    }

    public void setShowSearchPill(boolean value) {
        sp.edit().putBoolean("search_pill", value).apply();
    }

    public boolean showDots() {
        return sp.getBoolean("dots", true);
    }

    public void setShowDots(boolean value) {
        sp.edit().putBoolean("dots", value).apply();
    }

    public boolean isHomeCustomized() {
        return sp.getBoolean("home_custom", false);
    }

    public List<String> getHomeComponents() {
        List<String> out = new ArrayList<>();
        String raw = sp.getString("home_apps", "");
        if (raw != null && !raw.isEmpty()) {
            for (String part : raw.split("\\|")) {
                if (!part.isEmpty()) {
                    out.add(part);
                }
            }
        }
        return out;
    }

    public void setHomeComponents(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append('|');
            }
            sb.append(list.get(i));
        }
        sp.edit().putString("home_apps", sb.toString()).putBoolean("home_custom", true).apply();
    }

    public void resetHome() {
        sp.edit().remove("home_apps").putBoolean("home_custom", false).apply();
    }

    public int getUsage(String key) {
        return sp.getInt("use_" + key, 0);
    }

    public void recordUsage(String key) {
        sp.edit().putInt("use_" + key, getUsage(key) + 1).apply();
    }
}
