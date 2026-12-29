package com.soarclient.gui.settings;

import java.util.Locale;

/** Logical coordinates keep the settings usable at small Minecraft GUI sizes. */
public record SettingsLayout(float scale, float x, float y, float width, float height) {
    public static final float ROW_HEIGHT = 58;
    public record Bounds(float x, float y, float width, float height) {
        public boolean contains(double mx, double my) { return inside(mx, my, x, y, width, height); }
    }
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
    public double logical(double guiCoordinate) { return guiCoordinate / scale; }
    public Bounds search() { return new Bounds(x + 16, y + 76, 194, 36); }
    public Bounds category(int index) { return new Bounds(x + 16, y + 153 + index * 32, 194, 30); }
    public Bounds done() { return new Bounds(x + width - 116, y + height - 44, 94, 30); }
    public Bounds tab(int index) { return new Bounds(contentX() + index * 165, y + 140, 165, 22); }
    public Bounds content() { return new Bounds(contentX(), contentY(), contentWidth() - 10, contentHeight()); }
    public Bounds row(int index, float scroll) {
        return new Bounds(contentX(), contentY() + index * ROW_HEIGHT - scroll + 4, contentWidth() - 10, ROW_HEIGHT - 6);
    }
    public float sliderX() { return contentX() + contentWidth() - 203; }
    public float sliderWidth() { return 154; }
    /** A wider invisible hit area makes the scroll thumb usable on touchscreens. */
    public Bounds scrollTrack() { return new Bounds(contentX() + contentWidth() - 10, contentY(), 18, contentHeight()); }
    public Bounds scrollThumb(int count, float scroll) {
        float total = Math.max(contentHeight(), count * ROW_HEIGHT);
        float thumb = Math.min(contentHeight(), Math.max(24, contentHeight() * contentHeight() / total));
        float max = total - contentHeight();
        float offset = max <= 0 ? 0 : (contentHeight() - thumb) * Math.max(0, Math.min(scroll, max)) / max;
        return new Bounds(contentX() + contentWidth() - 4, contentY() + offset, 4, thumb);
    }
    public int rowAt(double mx, double my, int count, float scroll) {
        if (!content().contains(mx, my)) return -1;
        int index = (int) Math.floor((my - contentY() + scroll) / ROW_HEIGHT);
        return index >= 0 && index < count && row(index, scroll).contains(mx, my) ? index : -1;
    }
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
