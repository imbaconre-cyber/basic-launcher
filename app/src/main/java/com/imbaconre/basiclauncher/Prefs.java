package com.imbaconre.basiclauncher;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

public class Prefs {
    private final SharedPreferences sp;

    public Prefs(Context context) {
        sp = context.getSharedPreferences("launcher", Context.MODE_PRIVATE);
    }

    public int getColumns() {
        return sp.getInt("columns", 4);
    }

    public void setColumns(int value) {
        sp.edit().putInt("columns", value).apply();
    }

    public boolean showLabels() {
        return sp.getBoolean("labels", true);
    }

    public void setShowLabels(boolean value) {
        sp.edit().putBoolean("labels", value).apply();
    }

    public boolean showClock() {
        return sp.getBoolean("clock", true);
    }

    public void setShowClock(boolean value) {
        sp.edit().putBoolean("clock", value).apply();
    }

    public int getTheme() {
        return sp.getInt("theme", 0);
    }

    public void setTheme(int value) {
        sp.edit().putInt("theme", value).apply();
    }

    public String getWallpaper() {
        return sp.getString("wallpaper", null);
    }

    public void setWallpaper(String uri) {
        if (uri == null) {
            sp.edit().remove("wallpaper").apply();
        } else {
            sp.edit().putString("wallpaper", uri).apply();
        }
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
}
