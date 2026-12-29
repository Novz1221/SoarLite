package com.soarclient.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.soarclient.Soar;
import com.soarclient.event.EventBus;
import com.soarclient.event.client.ClientTickEvent;
import com.soarclient.event.client.RenderSkiaEvent;
import com.soarclient.gui.mainmenu.MainMenuGui;
import com.soarclient.management.mod.impl.settings.ModMenuSettings;
import com.soarclient.skia.Skia;
import com.soarclient.skia.font.Fonts;
import com.soarclient.skia.font.Icon;
import com.soarclient.utils.mouse.MouseUtils;
import java.awt.Color;
import net.minecraft.client.Minecraft;

/** Clickable Soar Menu button available on the main menu and in game. */
public final class SoarMenuButton {

    public final EventBus.EventListener<RenderSkiaEvent> onRenderSkia = event -> {
        if (inMenu()) return;
        updateBounds();
        draw();
    };

    public final EventBus.EventListener<ClientTickEvent> onClientTick = event -> {
        if (inMenu()) {
            hovered = false;
            down = false;
            return;
        }
        double mx = client.mouseHandler.xpos();
        double my = client.mouseHandler.ypos();
        hovered = MouseUtils.isInside(mx, my, x, y, size, size);
        boolean pressed = hovered && InputConstants.isKeyDown(InputConstants.MOUSE_BUTTON_LEFT);
        if (pressed && !down) openMenu();
        down = pressed;
    };

    private static final Minecraft client = Minecraft.getInstance();
    private static final SoarMenuButton INSTANCE = new SoarMenuButton();
    private static float x, y, size;
    private static boolean hovered, down;

    private SoarMenuButton() {}

    public static void register() {
        EventBus.getInstance().register(INSTANCE);
    }

    private static boolean inMenu() {
        var screen = client.gui.getScreen();
        return screen instanceof MainMenuGui || screen.getClass().getSimpleName().contains("ModMenu")
            || screen.getClass().getSimpleName().contains("GuiModMenu");
    }

    private static void updateBounds() {
        size = 40;
        x = client.getWindow().getScreenWidth() - size - 12;
        y = 12;
    }

    private static void draw() {
        boolean dark = ModMenuSettings.getInstance().getDarkModeSetting().isEnabled();
        Color bg = dark ? new Color(48, 52, 58, 225) : new Color(255, 255, 255, 235);
        Color fg = dark ? Color.WHITE : Color.BLACK;
        Color border = dark ? new Color(90, 95, 104) : new Color(210, 214, 220);
        Skia.drawRoundedRect(x, y, size, size, 10, bg);
        Skia.drawOutline(x, y, size, size, 10, 1, border);
        if (hovered) Skia.drawRoundedRect(x, y, size, size, 10,
            dark ? new Color(255, 255, 255, 20) : new Color(0, 0, 0, 15));
        Skia.drawFullCenteredText(Icon.SETTINGS, x + size / 2, y + size / 2, fg, Fonts.getIcon(22));
    }

    public static void openMenu() {
        ModMenuSettings settings = Soar.getInstance().getModManager().getMod(ModMenuSettings.class);
        if (settings != null) client.gui.setScreen(settings.getModMenu());
    }
}
