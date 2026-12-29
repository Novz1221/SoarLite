package com.soarclient.gui.settings;

import java.util.Locale;

/** Logical coordinates keep the settings usable at small Minecraft GUI sizes. */
public record SettingsLayout(float scale, float x, float y, float width, float height) {
    public static SettingsLayout of(int width, int height) {
        float scale = Math.min(1.5f, Math.min(width / 760f, height / 540f));
        scale = Math.max(0.01f, scale);
        float w = Math.min(1040, width / scale - 32);
        float h = Math.min(700, height / scale - 24);
        return new SettingsLayout(scale, (width / scale - w) / 2, (height / scale - h) / 2, w, h);
    }
    public float contentX() { return x + 244; }
    public float contentY() { return y + 162; }
    public float contentWidth() { return width - 268; }
    public float contentHeight() { return height - 226; }
    public static boolean matches(String query, String... terms) {
        String haystack = String.join(" ", terms).toLowerCase(Locale.ROOT);
        for (String word : query.strip().toLowerCase(Locale.ROOT).split("\\s+"))
            if (!haystack.contains(word)) return false;
        return true;
    }
    public static boolean inside(double mx, double my, float x, float y, float w, float h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }
}
