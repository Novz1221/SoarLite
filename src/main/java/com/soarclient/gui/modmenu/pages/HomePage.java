package com.soarclient.gui.modmenu.pages;

import com.mojang.blaze3d.platform.InputConstants;
import com.soarclient.Soar;
import com.soarclient.gui.api.SoarGui;
import com.soarclient.gui.api.page.Page;
import com.soarclient.gui.api.page.impl.RightLeftTransition;
import com.soarclient.gui.edithud.GuiEditHUD;
import com.soarclient.management.color.api.ColorPalette;
import com.soarclient.management.mod.impl.settings.ModMenuSettings;
import com.soarclient.skia.Skia;
import com.soarclient.skia.gl.Canvas.Font;
import com.soarclient.skia.font.Fonts;
import com.soarclient.skia.font.Icon;
import com.soarclient.utils.language.I18n;
import com.soarclient.utils.mouse.MouseUtils;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.PlayerSkin;

public class HomePage extends Page {
    private static final float CARD_WIDTH = 400;
    private static final float CARD_HEIGHT = 120;
    private static final float TIPS_WIDTH = 400;
    private static final float BUTTON_HEIGHT = 44;
    private static final float GAP = 10;

    private float cardX, cardY, tipsX, tipsY;
    private final List<QuickButton> buttons = new ArrayList<>();

    public HomePage(SoarGui parent) {
        super(parent, "text.home", Icon.HOME, new RightLeftTransition(true));
    }

    private record QuickButton(String label, float x, float y, float w, float h, Runnable action) {}

    @Override
    public void init() {
        cardX = x + 20;
        cardY = y + 90;
        tipsX = cardX;
        buttons.clear();
        float w = (TIPS_WIDTH - GAP) / 2;
        int[] row = {0};
        addButton(w, row, "Mods", Icon.INVENTORY_2, () -> parent.setCurrentPage(ModsPage.class));
        addButton(w, row, "Music", Icon.MUSIC_NOTE, () -> parent.setCurrentPage(MusicPage.class));
        addButton(w, row, "Settings", Icon.SETTINGS, () -> parent.setCurrentPage(SettingsPage.class));
        addButton(w, row, "HUD Editor", Icon.EDIT,
            () -> parent.close(new GuiEditHUD(ModMenuSettings.getInstance().getModMenu()).build()));
        addButton(w, row, "Dark Mode", Icon.DARK_MODE, () -> {
            var setting = ModMenuSettings.getInstance().getDarkModeSetting();
            setting.setEnabled(!setting.isEnabled());
        });
        addButton(w, row, "Capes", Icon.STYLE, () -> parent.setCurrentPage(CapesPage.class));
        tipsY = cardY + (float) Math.ceil(buttons.size() / 2.0) * (BUTTON_HEIGHT + GAP) + 46;
    }

    private void addButton(float w, int[] row, String label, String icon, Runnable action) {
        int i = buttons.size();
        float bx = cardX + (i % 2) * (w + GAP);
        float by = cardY + (i / 2) * (BUTTON_HEIGHT + GAP);
        buttons.add(new QuickButton(label, bx, by, w, BUTTON_HEIGHT, () -> action.run()));
        row[0] = i / 2 + 1;
    }

    @Override
    public void draw(double mouseX, double mouseY) {
        ColorPalette palette = Soar.getInstance().getColorManager().getPalette();
        boolean dark = palette.isDarkMode();

        Skia.drawText(I18n.get("text.home"), x + 32, y + 30,
            palette.getOnSurface(), Fonts.getRegular(32));

        for (QuickButton b : buttons) {
            boolean hovered = MouseUtils.isInside(mouseX, mouseY, b.x, b.y, b.w, b.h);
            Color bg = dark ? new Color(hovered ? 68 : 52, hovered ? 73 : 56, hovered ? 82 : 62)
                            : new Color(hovered ? 235 : 255, hovered ? 238 : 255, hovered ? 243 : 255);
            Color border = dark ? new Color(90, 95, 104) : new Color(210, 214, 220);
            Skia.drawRoundedRect(b.x, b.y, b.w, b.h, 10, bg);
            Skia.drawOutline(b.x, b.y, b.w, b.h, 10, 1, border);
            String text = b.label;
            if (text.equals("Dark Mode")) {
                text += ": " + (dark ? "ON" : "OFF");
            }
            Skia.drawFullCenteredText(text, b.x + b.w / 2, b.y + b.h / 2,
                dark ? Color.WHITE : Color.BLACK, Fonts.getRegular(15));
        }

        Skia.drawText("SoarLite GL 8.0.3 · MC 26.3 · OpenGL", cardX, tipsY - 28,
            palette.getOnSurfaceVariant(), Fonts.getRegular(12));

        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            float profileY = tipsY;
            Skia.drawRoundedRect(cardX, profileY, CARD_WIDTH, CARD_HEIGHT, 10, palette.getSurface());

            float avatarSize = 90;
            float avatarX = cardX + 20;
            float avatarY = profileY + (CARD_HEIGHT - avatarSize) / 2;
            Skia.drawRoundedRect(avatarX, avatarY, avatarSize, avatarSize, 8, palette.getSurfaceContainerHighest());

            PlayerSkin skinTextures = player.getSkin();
            if (skinTextures != null) {
                Skia.drawPlayerHead(skinTextures.body().texturePath(), avatarX, avatarY, avatarSize, avatarSize, 8);
            }

            float textX = avatarX + avatarSize + 15;
            Skia.drawText(player.getName().getString(), textX, profileY + CARD_HEIGHT / 2 - 33,
                palette.getOnSurface(), Fonts.getRegular(24));
            drawTipsCard(palette, profileY + CARD_HEIGHT + 20);
        }
    }

    @Override
    public void mousePressed(double mouseX, double mouseY, int button) {}

    @Override
    public void mouseReleased(double mouseX, double mouseY, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return;
        for (QuickButton b : buttons) {
            if (MouseUtils.isInside(mouseX, mouseY, b.x, b.y, b.w, b.h)) {
                b.action.run();
                return;
            }
        }
    }

    @Override
    public void charTyped(char chr, int modifiers) {}

    @Override
    public void keyPressed(int keyCode, int scanCode, int modifiers) {}

    @Override
    public void mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {}

    private void drawTipsCard(ColorPalette palette, float tipsY) {
        String tipsTitle = I18n.get("tips.oldanimations.title");
        String tipsContent = I18n.get("tips.oldanimations.content");

        Font titleFont = Fonts.getMedium(16);
        Font contentFont = Fonts.getRegular(14);
        Font iconFont = Fonts.getIcon(20);

        float contentWidth = TIPS_WIDTH - 60;
        List<String> wrappedLines = wrapTextWithMeasurement(tipsContent, contentWidth, contentFont);

        float lineHeight = 18;
        float titleHeight = 25;
        float iconHeight = 20;
        float padding = 15;
        float totalHeight = padding + Math.max(iconHeight, titleHeight) + (wrappedLines.size() * lineHeight) + padding;

        Skia.drawRoundedRect(tipsX, tipsY, TIPS_WIDTH, totalHeight, 10, palette.getSurface());

        float iconX = tipsX + padding;
        float iconY = tipsY + padding;
        Skia.drawText(Icon.WARNING, iconX, iconY, palette.getOnSurfaceVariant(), iconFont);

        float titleX = iconX + 30;
        float titleY = tipsY + padding + 5;
        Skia.drawText(tipsTitle, titleX, titleY, palette.getOnSurface(), titleFont);

        float contentX = titleX;
        float contentY = titleY + titleHeight;

        for (int i = 0; i < wrappedLines.size(); i++) {
            Skia.drawText(wrappedLines.get(i), contentX, contentY + (i * lineHeight),
                palette.getOnSurfaceVariant(), contentFont);
        }
    }

    private List<String> wrapTextWithMeasurement(String text, float maxWidth, Font font) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) return lines;
        String[] words = text.split(" ");
        StringBuilder currentLine = new StringBuilder();
        for (String word : words) {
            String testLine = currentLine.length() == 0 ? word : currentLine + " " + word;
            float testWidth = Skia.getTextBounds(testLine, font).getWidth();
            if (testWidth <= maxWidth) {
                if (currentLine.length() > 0) currentLine.append(" ");
                currentLine.append(word);
            } else {
                if (currentLine.length() > 0) {
                    lines.add(currentLine.toString());
                    currentLine = new StringBuilder(word);
                } else {
                    List<String> brokenWord = breakLongWord(word, maxWidth, font);
                    lines.addAll(brokenWord.subList(0, brokenWord.size() - 1));
                    currentLine = new StringBuilder(brokenWord.get(brokenWord.size() - 1));
                }
            }
        }
        if (currentLine.length() > 0) lines.add(currentLine.toString());
        return lines;
    }

    private List<String> breakLongWord(String word, float maxWidth, Font font) {
        List<String> parts = new ArrayList<>();
        StringBuilder currentPart = new StringBuilder();
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            String testPart = currentPart.toString() + c;
            if (Skia.getTextBounds(testPart, font).getWidth() <= maxWidth) {
                currentPart.append(c);
            } else {
                if (currentPart.length() > 0) parts.add(currentPart.toString());
                currentPart = new StringBuilder(String.valueOf(c));
            }
        }
        if (currentPart.length() > 0) parts.add(currentPart.toString());
        return parts;
    }
}
