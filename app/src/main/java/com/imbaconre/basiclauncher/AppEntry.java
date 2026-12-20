package com.imbaconre.basiclauncher;

import android.content.ComponentName;
import android.graphics.drawable.Drawable;

public class AppEntry {
    public String label;
    public ComponentName component;
    public Drawable icon;

    public String key() {
        return component.flattenToString();
    }
}
