package com.soarclient.gui.appearance;

import com.soarclient.skia.Skia;
import com.soarclient.skia.gl.Canvas.Image;
import com.soarclient.skia.gl.Canvas.Rect;
import com.soarclient.skia.image.ImageHelper;
import com.soarclient.utils.file.FileLocation;
import java.awt.Color;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.PauseScreen;

/** Wallpaper is drawn before GuiRenderer, never on top of vanilla buttons/lists. */
public final class MenuWallpaper {
    private static final ImageHelper images = new ImageHelper();
    private static volatile Screen requested;
    private static String loadedName;
    private MenuWallpaper() {}

    public static boolean replaces(Screen screen) {
        if (screen == null || !UiAppearance.config().wallpaperEverywhere()) return false;
        var mc = Minecraft.getInstance();
        String name = screen.getClass().getName();
        return mc.level == null || screen instanceof PauseScreen
                || name.startsWith("com.soarclient.gui.settings.")
                || name.startsWith("net.minecraft.client.gui.screens.options.")
                || name.startsWith("net.minecraft.client.gui.screens.worldselection.")
                || name.startsWith("net.minecraft.client.gui.screens.multiplayer.")
                || name.startsWith("net.minecraft.client.gui.screens.packs.");
    }
    public static boolean replacesCurrent() { return replaces(Minecraft.getInstance().gui.screen()); }
    public static void prepare(Screen screen) { requested = replaces(screen) ? screen : null; }
    public static void renderRequested() {
        Screen screen = requested;
        requested = null;
        var mc = Minecraft.getInstance();
        if (screen != mc.gui.screen() || !replaces(screen)) return;
        var target = mc.gameRenderer.mainRenderTarget();
        draw(target.width,target.height);
    }
    public static void draw(float width, float height) {
        String name = UiAppearance.wallpaperName();
        // Keep only the current image in memory, especially on low-RAM devices.
        if (!name.equals(loadedName)) { images.close(); loadedName = name; }
        Image image = null;
        if (!name.equals("Background.png")) {
            File file = new File(FileLocation.BACKGROUND_DIR,name);
            if (file.isFile() && images.load(file)) image = images.get(file);
        }
        if (image == null && images.load("/assets/soar/Background.png")) image = images.get("/assets/soar/Background.png");
        Skia.drawRect(0,0,width,height,new Color(0xff171c26,true));
        if (image != null) {
            float[] cover = AppearanceConfig.cover(image.getWidth(),image.getHeight(),width,height);
            Skia.getCanvas().drawImageRect(image,Rect.makeXYWH(cover[0],cover[1],cover[2],cover[3]));
        }
        Skia.drawRect(0,0,width,height,new Color(AppearanceConfig.withAlpha(0xff000000,UiAppearance.config().wallpaperDim()),true));
    }
}
