package com.soarclient.gui;

import com.soarclient.Soar;
import com.soarclient.gui.modmenu.GuiModMenu;
import com.soarclient.management.mod.impl.settings.ModMenuSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class SoarMenuButton {

    private SoarMenuButton() {}

    public static Screen getMenu() {
        ModMenuSettings settings = Soar.getInstance().getModManager().getMod(ModMenuSettings.class);
        if (settings == null) return new GuiModMenu().build();
        return settings.getModMenu();
    }

    public static void openMenu() {
        Minecraft.getInstance().gui.setScreen(getMenu());
    }
}
