package com.imbaconre.basiclauncher;

import android.content.ComponentName;
import android.graphics.drawable.Drawable;

public class AppEntry {
    public String label;
    public ComponentName component;
    public Drawable icon;
    public boolean synthetic;
    public String key;

    public String pkg() {
        return component != null ? component.getPackageName() : "com.imbaconre.basiclauncher";
    }
}
