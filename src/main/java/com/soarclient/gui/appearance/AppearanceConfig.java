package com.soarclient.gui.appearance;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;

/** Persistent, Minecraft-independent appearance preferences. */
public final class AppearanceConfig {
    public enum Role { ACCENT, SURFACE, CARD, TEXT }
    private final Path file;
    private final EnumMap<Role, Integer> colors = new EnumMap<>(Role.class);
    private boolean customColors;
    private boolean wallpaperEverywhere = true;
    private String wallpaper = "";
    private double panelOpacity = .78, cardOpacity = .65, wallpaperDim = .22;
    private boolean dirty;

    public AppearanceConfig(Path file) {
        this.file = file;
        preset(false);
        customColors = false;
        load();
        dirty = false;
    }
    public int color(Role role) { return colors.get(role); }
    public boolean customColors() { return customColors; }
    public boolean wallpaperEverywhere() { return wallpaperEverywhere; }
    public String wallpaper() { return wallpaper; }
    public double panelOpacity() { return panelOpacity; }
    public double cardOpacity() { return cardOpacity; }
    public double wallpaperDim() { return wallpaperDim; }
    public void color(Role role, int rgb) { colors.put(role, 0xff000000 | rgb); customColors = true; dirty = true; }
    public void wallpaperEverywhere(boolean enabled) { wallpaperEverywhere = enabled; dirty = true; }
    public void wallpaper(String name) { wallpaper = safeName(name); dirty = true; }
    public void panelOpacity(double value) { panelOpacity = finite(value,.78,.05,1); dirty = true; }
    public void cardOpacity(double value) { cardOpacity = finite(value,.65,0,1); dirty = true; }
    public void wallpaperDim(double value) { wallpaperDim = finite(value,.22,0,.85); dirty = true; }
    public void preset(boolean dark) {
        colors.put(Role.ACCENT, dark ? 0xff8aabff : 0xff426ce6);
        colors.put(Role.SURFACE, dark ? 0xff181b22 : 0xfffafbfc);
        colors.put(Role.CARD, dark ? 0xff22262f : 0xffffffff);
        colors.put(Role.TEXT, dark ? 0xffeff1f5 : 0xff20252d);
        customColors = true; dirty = true;
    }
    public record ColorState(boolean custom, Map<Role, Integer> values) {}
    public ColorState snapshotColors() { return new ColorState(customColors, Map.copyOf(colors)); }
    public void restoreColors(ColorState state) {
        colors.clear(); colors.putAll(state.values()); customColors = state.custom(); dirty = true;
    }
    public static double finite(double value, double fallback, double min, double max) {
        return Double.isFinite(value) ? Math.clamp(value,min,max) : fallback;
    }
    public static String safeName(String name) {
        if (name == null || name.contains("/") || name.contains("\\") || name.equals("..")) return "";
        return name;
    }
    public static int parseHex(String value) {
        if (value == null || !value.matches("#?[0-9a-fA-F]{6}")) throw new IllegalArgumentException("Use #RRGGBB");
        return 0xff000000 | Integer.parseInt(value.replace("#",""),16);
    }
    public static String hex(int color) { return String.format(java.util.Locale.ROOT,"#%06X",color & 0xffffff); }
    public static int withAlpha(int color, double opacity) { return ((int)Math.round(Math.clamp(opacity,0,1)*255)<<24) | (color & 0xffffff); }
    public static int contrast(int color) {
        double luma = ((color>>>16)&255)*.299 + ((color>>>8)&255)*.587 + (color&255)*.114;
        return luma > 150 ? 0xff10141a : 0xffffffff;
    }
    /** Aspect-fill dimensions, centered and without stretching. */
    public static float[] cover(float imageW, float imageH, float width, float height) {
        float scale = Math.max(width / Math.max(1,imageW),height / Math.max(1,imageH));
        float w=imageW*scale,h=imageH*scale;
        return new float[] {(width-w)/2,(height-h)/2,w,h};
    }
    private void load() {
        if (!Files.isRegularFile(file)) return;
        Properties p = new Properties();
        try (var reader = Files.newBufferedReader(file)) {
            p.load(reader);
            customColors = Boolean.parseBoolean(p.getProperty("customColors","false"));
            wallpaperEverywhere = Boolean.parseBoolean(p.getProperty("wallpaperEverywhere","true"));
            wallpaper = safeName(p.getProperty("wallpaper",""));
            for (Role role : Role.values()) {
                try { colors.put(role,parseHex(p.getProperty(role.name(),hex(colors.get(role))))); }
                catch (IllegalArgumentException ignored) {}
            }
            panelOpacity = number(p,"panelOpacity",.78,.05,1);
            cardOpacity = number(p,"cardOpacity",.65,0,1);
            wallpaperDim = number(p,"wallpaperDim",.22,0,.85);
        } catch (IOException | IllegalArgumentException exception) {
            System.getLogger("SoarLite").log(System.Logger.Level.WARNING,"Could not load appearance preferences",exception);
        }
    }
    private static double number(Properties p, String key, double fallback, double min, double max) {
        try { return finite(Double.parseDouble(p.getProperty(key,"")),fallback,min,max); }
        catch (NumberFormatException ignored) { return fallback; }
    }
    public void save() {
        if (!dirty) return;
        Properties p = new Properties();
        p.setProperty("customColors",Boolean.toString(customColors));
        p.setProperty("wallpaperEverywhere",Boolean.toString(wallpaperEverywhere));
        p.setProperty("wallpaper",wallpaper);
        p.setProperty("panelOpacity",Double.toString(panelOpacity));
        p.setProperty("cardOpacity",Double.toString(cardOpacity));
        p.setProperty("wallpaperDim",Double.toString(wallpaperDim));
        colors.forEach((role,value)->p.setProperty(role.name(),hex(value)));
        Path temp = null;
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            temp = Files.createTempFile(file.toAbsolutePath().getParent(),"appearance-",".tmp");
            try (var writer = Files.newBufferedWriter(temp)) { p.store(writer,"SoarLite UI appearance"); }
            Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
        } catch (IOException exception) {
            System.getLogger("SoarLite").log(System.Logger.Level.WARNING,"Could not save appearance preferences",exception);
        } finally {
            if (temp != null) try { Files.deleteIfExists(temp); } catch (IOException ignored) {}
        }
    }
}
