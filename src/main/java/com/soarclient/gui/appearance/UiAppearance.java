package com.soarclient.gui.appearance;

import com.soarclient.Soar;
import com.soarclient.management.config.ConfigType;
import com.soarclient.utils.file.FileLocation;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class UiAppearance {
    private static AppearanceConfig config;
    private UiAppearance() {}
    public static AppearanceConfig config() {
        if (config == null) config = new AppearanceConfig(FileLocation.CONFIG_DIR.toPath().resolve("appearance.properties"));
        return config;
    }
    public static Color color(AppearanceConfig.Role role, Color fallback) {
        return config().customColors() ? new Color(config().color(role),true) : fallback;
    }
    public static Color alpha(Color color, double opacity) { return new Color(AppearanceConfig.withAlpha(color.getRGB(),opacity),true); }
    public static Color mix(Color a, Color b, double t) {
        return new Color((int)(a.getRed()*(1-t)+b.getRed()*t),(int)(a.getGreen()*(1-t)+b.getGreen()*t),(int)(a.getBlue()*(1-t)+b.getBlue()*t));
    }
    public static String wallpaperName() {
        if (!config().wallpaper().isEmpty()) return config().wallpaper();
        var soar = Soar.getInstance();
        if (soar != null && soar.getConfigManager() != null) {
            var json = soar.getConfigManager().getConfig(ConfigType.MOD).getJsonObject();
            if (json.has("mainmenu.background") && json.get("mainmenu.background").isJsonPrimitive()) {
                String name = AppearanceConfig.safeName(json.get("mainmenu.background").getAsString());
                if (!name.isEmpty()) return name;
            }
        }
        return "Background.png";
    }
    public static List<String> wallpapers() {
        List<String> names = new ArrayList<>();
        names.add("Background.png");
        var files = FileLocation.BACKGROUND_DIR.listFiles(file -> file.isFile() &&
                (file.getName().toLowerCase(Locale.ROOT).endsWith(".png") || file.getName().toLowerCase(Locale.ROOT).endsWith(".jpg") || file.getName().toLowerCase(Locale.ROOT).endsWith(".jpeg")));
        if (files != null) Arrays.stream(files).map(java.io.File::getName).filter(name -> !names.contains(name)).sorted().forEach(names::add);
        return names;
    }
}
