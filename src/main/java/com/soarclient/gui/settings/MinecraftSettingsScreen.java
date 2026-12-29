package com.soarclient.gui.settings;

import com.mojang.blaze3d.platform.InputConstants;
import com.soarclient.management.mod.impl.settings.ModMenuSettings;
import com.soarclient.skia.Skia;
import com.soarclient.skia.context.SkiaContext;
import com.soarclient.skia.font.Fonts;
import com.soarclient.skia.font.Icon;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.options.*;
import net.minecraft.client.gui.screens.options.controls.*;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

/** Independently implemented OpenGL settings UI; no PolyPlus code or UI runtime. */
public final class MinecraftSettingsScreen extends Screen {
    private static final String[] CATEGORIES = {"General", "Video", "Audio", "Controls", "Chat", "Accessibility", "Language", "Resource packs"};
    private static final String[] ICONS = {Icon.SETTINGS, Icon.MONITOR, Icon.VOLUME_UP, Icon.KEYBOARD, Icon.CHAT, Icon.ACCESSIBILITY, Icon.LANGUAGE, Icon.FOLDER};
    private static final float ROW = 58;
    private final Screen parent;
    private final List<Entry> entries = new ArrayList<>();
    private SettingsLayout layout;
    private EditBox search;
    private int category;
    private int inputTab;
    private float scroll;
    private int focus;
    private Entry dragging;
    private float dragX, dragWidth;
    private boolean changed;
    private int saveTicks;
    private boolean dark;
    private Color ink, muted, surface, card, field, border, accent, selected;

    public MinecraftSettingsScreen(Screen parent) {
        super(Component.literal("Minecraft Settings"));
        this.parent = parent;
    }

    /** A guaranteed escape hatch for settings supplied by Minecraft or other mods. */
    public static final class VanillaOptions extends OptionsScreen {
        public VanillaOptions(Screen parent, net.minecraft.client.Options options) { super(parent, options); }
    }

    @Override
    protected void init() {
        String query = search == null ? "" : search.getValue();
        layout = SettingsLayout.of(width, height);
        search = new EditBox(font, 0, 0, 190, 24, Component.literal("Search settings"));
        search.setMaxLength(64);
        search.setValue(query);
        search.setResponder(value -> { scroll = 0; focus = 0; });
        addWidget(search);
        dark = ModMenuSettings.getInstance().getDarkModeSetting().isEnabled();
        ink = color(dark ? 0xffeff1f5 : 0xff20252d);
        muted = color(dark ? 0xffa1a8b4 : 0xff6c7482);
        surface = color(dark ? 0xff181b22 : 0xfffafbfc);
        card = color(dark ? 0xff22262f : 0xffffffff);
        field = color(dark ? 0xff2c313d : 0xffedf0f4);
        border = color(dark ? 0xff373d49 : 0xffdfe3e9);
        accent = color(dark ? 0xff8aabff : 0xff426ce6);
        selected = color(dark ? 0xff2b3854 : 0xffe8eeff);
        populate();
        scroll = Math.min(scroll, maxScroll());
    }

    private void populate() {
        entries.clear();
        var o = minecraft.options;
        option(0, "Camera", "Field of view", o.fov());
        option(0, "Camera", "View bobbing", o.bobView());
        option(0, "Camera", "FOV effects", o.fovEffectScale());
        action(0, "Player", "Skin customization", "Cape, sleeves and player appearance", () -> open(new SkinCustomizationScreen(this, o)));
        action(0, "More", "All Minecraft settings", "Original settings and options added by other mods", () -> open(new VanillaOptions(this, o)));
        boolean sodium = FabricLoader.getInstance().isModLoaded("sodium");
        // Do not mirror vanilla video controls while Sodium owns this category.
        if (!sodium) {
            option(1, "Display", "Brightness", o.gamma());
            option(1, "Display", "VSync", o.enableVsync());
            option(1, "Display", "Maximum framerate", o.framerateLimit());
            option(1, "World", "Render distance", o.renderDistance());
            option(1, "World", "Simulation distance", o.simulationDistance());
            option(1, "World", "Entity distance", o.entityDistanceScaling());
            option(1, "World", "Entity shadows", o.entityShadows());
        }
        action(1, "Video settings", sodium ? "Open Sodium video settings" : "Advanced video settings", "Open the full video screen, including renderer-specific options", this::openVideo);
        for (SoundSource source : SoundSource.values())
            option(2, "Volume", Component.translatable("soundCategory." + source.getName()).getString(), o.getSoundSourceOptionInstance(source));
        option(2, "Audio", "Subtitles", o.showSubtitles());
        option(2, "Audio", "Directional audio", o.directionalAudio());
        action(2, "Audio", "Sound device and more", "Open all music and sound options", () -> open(new SoundOptionsScreen(this, o)));
        action(3, "Key binds", "Configure key binds", "Minecraft and mod key bindings", () -> open(new KeyBindsScreen(this, o)));
        option(3, "Mouse", "Mouse sensitivity", o.sensitivity());
        option(3, "Mouse", "Invert horizontal look", o.invertMouseX());
        option(3, "Mouse", "Invert vertical look", o.invertMouseY());
        option(3, "Mouse", "Scroll sensitivity", o.mouseWheelSensitivity());
        option(3, "Movement", "Auto jump", o.autoJump());
        option(3, "Movement", "Toggle crouch", o.toggleCrouch());
        option(3, "Movement", "Toggle sprint", o.toggleSprint());
        action(3, "More", "All control settings", "Open Minecraft controls", () -> open(new ControlsScreen(this, o)));
        option(4, "Messages", "Chat visibility", o.chatVisibility());
        option(4, "Messages", "Chat colors", o.chatColors());
        option(4, "Messages", "Web links", o.chatLinks());
        option(4, "Messages", "Prompt before opening links", o.chatLinksPrompt());
        option(4, "Appearance", "Chat opacity", o.chatOpacity());
        option(4, "Appearance", "Chat scale", o.chatScale());
        option(4, "Appearance", "Chat width", o.chatWidth());
        option(4, "Appearance", "Line spacing", o.chatLineSpacing());
        action(4, "More", "All chat settings", "Open Minecraft chat settings", () -> open(new ChatOptionsScreen(this, o)));
        option(5, "Visual comfort", "Screen effects", o.screenEffectScale());
        option(5, "Visual comfort", "Darkness effects", o.darknessEffectScale());
        option(5, "Visual comfort", "Damage tilt", o.damageTiltStrength());
        option(5, "Visual comfort", "Hide lightning flashes", o.hideLightningFlash());
        option(5, "Visual comfort", "Glint speed", o.glintSpeed());
        option(5, "Visual comfort", "Glint strength", o.glintStrength());
        option(5, "Reading", "Text background opacity", o.textBackgroundOpacity());
        action(5, "More", "All accessibility settings", "Narrator, contrast and additional accessibility options", () -> open(new AccessibilityOptionsScreen(this, o)));
        action(6, "Language", "Choose language", "Current: " + o.languageCode, () -> open(new LanguageSelectScreen(this, o, minecraft.getLanguageManager())));
        // Keep pack application/reloads and mod integrations in the vanilla screen.
        action(7, "Resources", "Manage resource packs", "Select packs, change their order and apply textures", () -> open(new PackSelectionScreen(
                minecraft.getResourcePackRepository(), repository -> {
                    o.updateResourcePacks(repository);
                    minecraft.gui.setScreen(this);
                }, minecraft.getResourcePackDirectory(), Component.translatable("resourcePack.title"))));
    }

    private void openVideo() {
        if (FabricLoader.getInstance().isModLoaded("sodium")) {
            // Sodium normally replaces a private OptionsScreen button supplier;
            // a custom settings screen must explicitly call its screen factory.
            for (String name : List.of("net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen",
                    "net.caffeinemc.mods.sodium.client.gui.SodiumOptionsGUI")) {
                try {
                    Object screen = Class.forName(name).getMethod("createScreen", Screen.class).invoke(null, this);
                    if (screen instanceof Screen video) { open(video); return; }
                } catch (ReflectiveOperationException | LinkageError ignored) {
                    // Try the other supported Sodium factory before falling back.
                }
            }
            org.slf4j.LoggerFactory.getLogger("SoarLite").warn("Sodium video factory unavailable; opening original settings for mod integration");
            open(new VanillaOptions(this, minecraft.options));
            return;
        }
        open(new VideoSettingsScreen(this, minecraft, minecraft.options));
    }

    private <T> void option(int category, String section, String label, OptionInstance<T> option) {
        entries.add(new OptionEntry<>(category, section, label, option));
    }
    private void action(int category, String section, String label, String hint, Runnable action) {
        entries.add(new Entry(category, section, label, hint, action));
    }
    private void open(Screen screen) { save(); minecraft.gui.setScreen(screen); }
    private void save() { if (changed) { minecraft.options.save(); changed = false; } }
    @Override public void removed() { dragging = null; save(); }
    @Override public void onClose() { save(); minecraft.gui.setScreen(parent); }
    @Override public void tick() { if (++saveTicks >= 20) { saveTicks = 0; if (dragging == null) save(); } }
    private boolean searching() { return !search.getValue().isBlank(); }
    private List<Entry> visibleEntries() {
        return entries.stream().filter(e -> searching()
                ? SettingsLayout.matches(search.getValue(), e.label, e.section, CATEGORIES[e.category], e.hint)
                : e.category == category && (category != 3 || (inputTab == 0 ? !e.section.equals("Mouse") : e.section.equals("Mouse")))).toList();
    }
    private float maxScroll() { return Math.max(0, visibleEntries().size() * ROW - layout.contentHeight()); }
    private void pick(int next) { save(); category = next; search.setValue(""); search.setFocused(false); scroll = 0; dragging = null; focus = 0; }

    @Override public void extractBackground(GuiGraphicsExtractor graphics, int mx, int my, float delta) {
        SkiaContext.draw(canvas -> {
            Skia.save();
            try {
                Skia.scale((float) minecraft.getWindow().getGuiScale() * layout.scale());
                paint(mx / layout.scale(), my / layout.scale());
            } finally { Skia.restore(); }
        });
    }
    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float delta) {}

    private void paint(double mx, double my) {
        float x = layout.x(), y = layout.y(), w = layout.width(), h = layout.height();
        Skia.drawRect(0, 0, width / layout.scale(), height / layout.scale(), color(0xc0131720));
        box(x, y, w, h, 18, surface);
        Skia.drawOutline(x, y, w, h, 18, 1, border);
        icon(Icon.SETTINGS, x + 23, y + 35, ink);
        text("Settings", x + 53, y + 36, 21, ink);
        text("Minecraft", x + w - 125, y + 34, 12, muted);
        Skia.drawRect(x, y + 58, w, 1, border);
        Skia.drawRect(x + 226, y + 74, 1, h - 148, border);
        box(x + 16, y + 76, 194, 36, 8, field);
        icon(Icon.SEARCH, x + 27, y + 100, muted);
        if (search.isFocused()) Skia.drawOutline(x + 16, y + 76, 194, 36, 8, 1, accent);
        String query = search.getValue();
        String shown = query.isEmpty() && !search.isFocused() ? "Search settings" : query + (search.isFocused() && System.currentTimeMillis() % 1000 < 500 ? "|" : "");
        text(Skia.getLimitText(shown, Fonts.getRegular(12), 153), x + 50, y + 99, 12, query.isEmpty() ? muted : ink);
        text("GAME", x + 26, y + 142, 10, muted);
        for (int i = 0; i < CATEGORIES.length; i++) {
            float ry = y + 153 + i * 32;
            boolean active = !searching() && i == category;
            if (active || SettingsLayout.inside(mx, my, x + 16, ry, 194, 30)) box(x + 16, ry, 194, 30, 7, active ? selected : field);
            if (focus == i + 1) Skia.drawOutline(x + 16, ry, 194, 30, 7, 1, accent);
            icon(ICONS[i], x + 27, ry + 22, active ? accent : muted);
            text(CATEGORIES[i], x + 55, ry + 21, 12, active ? accent : ink);
        }
        float cx = layout.contentX(), cw = layout.contentWidth();
        text("MINECRAFT", cx, y + 88, 10, muted);
        text(searching() ? "Search results" : CATEGORIES[category], cx, y + 115, 23, ink);
        text(searching() ? "Settings from every category" : "Changes apply as you make them.", cx, y + 136, 11, muted);
        if (!searching() && category == 3) {
            for (int i = 0; i < 2; i++) {
                text(i == 0 ? "Key binds & movement" : "Mouse", cx + i * 165, y + 156, 11, inputTab == i ? accent : muted);
                if (inputTab == i) Skia.drawRect(cx + i * 165, y + 160, 145, 2, accent);
            }
        }
        List<Entry> shownEntries = visibleEntries();
        Skia.save();
        Skia.clip(cx - 2, layout.contentY(), cw + 4, layout.contentHeight(), 0);
        for (int i = 0; i < shownEntries.size(); i++) {
            float ry = layout.contentY() + i * ROW - scroll;
            if (ry + ROW < layout.contentY() || ry > layout.contentY() + layout.contentHeight()) continue;
            Entry entry = shownEntries.get(i);
            box(cx, ry + 4, cw - 10, ROW - 6, 10, card);
            if (focus == 9 + i || SettingsLayout.inside(mx, my, cx, ry + 4, cw - 10, ROW - 6))
                Skia.drawOutline(cx, ry + 4, cw - 10, ROW - 6, 10, 1, focus == 9 + i ? accent : border);
            entry.paint(cx + 13, ry, cw - 36);
        }
        if (shownEntries.isEmpty()) text("No settings found. Try another search.", cx + 20, layout.contentY() + 42, 13, muted);
        Skia.restore();
        float max = maxScroll();
        if (max > 0) {
            float bar = Math.max(24, layout.contentHeight() * layout.contentHeight() / (shownEntries.size() * ROW));
            box(cx + cw - 4, layout.contentY() + (layout.contentHeight() - bar) * scroll / max, 3, bar, 2, muted);
        }
        Skia.drawRect(x, y + h - 58, w, 1, border);
        text("SoarLite 8.0.3  /  Minecraft 26.3", x + 23, y + h - 23, 11, muted);
        text("Tab to navigate · Esc to return", cx, y + h - 23, 10, muted);
        box(x + w - 116, y + h - 44, 94, 30, 8, accent);
        if (focus == 9 + shownEntries.size()) Skia.drawOutline(x + w - 118, y + h - 46, 98, 34, 9, 1, ink);
        text("Done", x + w - 86, y + h - 24, 12, Color.WHITE);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return false;
        double mx = event.x() / layout.scale(), my = event.y() / layout.scale();
        float x = layout.x(), y = layout.y();
        search.setFocused(SettingsLayout.inside(mx, my, x + 16, y + 76, 194, 36));
        if (search.isFocused()) { focus = 0; return true; }
        for (int i = 0; i < CATEGORIES.length; i++)
            if (SettingsLayout.inside(mx, my, x + 16, y + 153 + i * 32, 194, 30)) { pick(i); return true; }
        if (SettingsLayout.inside(mx, my, x + layout.width() - 116, y + layout.height() - 44, 94, 30)) { onClose(); return true; }
        if (!searching() && category == 3 && SettingsLayout.inside(mx, my, layout.contentX(), y + 140, 330, 22)) {
            inputTab = mx < layout.contentX() + 165 ? 0 : 1; scroll = 0; return true;
        }
        if (SettingsLayout.inside(mx, my, layout.contentX(), layout.contentY(), layout.contentWidth() - 10, layout.contentHeight())) {
            List<Entry> rows = visibleEntries();
            int i = (int) ((my - layout.contentY() + scroll) / ROW);
            if (i >= 0 && i < rows.size()) {
                Entry entry = rows.get(i); focus = 9 + i;
                dragX = layout.contentX() + layout.contentWidth() - 206;
                dragWidth = 154;
                if (entry.slider()) {
                    if (mx >= dragX - 8) { dragging = entry; entry.slide((mx - dragX) / dragWidth); }
                } else entry.activate(event);
                return true;
            }
        }
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return false;
        dragging.slide((event.x() / layout.scale() - dragX) / dragWidth); return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging != null) { dragging = null; save(); return true; } return false;
    }
    @Override public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scroll = (float) Math.clamp(scroll - vertical * 32, 0, maxScroll()); return true;
    }
    @Override public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (key == InputConstants.KEY_ESCAPE) {
            if (searching()) { search.setValue(""); return true; }
            onClose(); return true;
        }
        if (key == InputConstants.KEY_TAB) {
            int count = 10 + visibleEntries().size();
            focus = Math.floorMod(focus + (event.hasShiftDown() ? -1 : 1), count);
            search.setFocused(focus == 0);
            revealFocused(); return true;
        }
        if (search.isFocused() && search.keyPressed(event)) return true;
        if (key == InputConstants.KEY_DOWN || key == InputConstants.KEY_UP) {
            focus = Math.floorMod(focus + (key == InputConstants.KEY_DOWN ? 1 : -1), 10 + visibleEntries().size());
            search.setFocused(focus == 0); revealFocused(); return true;
        }
        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_SPACE || key == InputConstants.KEY_LEFT || key == InputConstants.KEY_RIGHT) {
            if (focus > 0 && focus <= 8) { int picked = focus; pick(picked - 1); focus = picked; return true; }
            List<Entry> rows = visibleEntries();
            int i = focus - 9;
            if (i >= 0 && i < rows.size()) {
                Entry e = rows.get(i);
                if (e.slider()) e.slide(e.fraction() + (key == InputConstants.KEY_LEFT ? -0.02 : 0.02));
                else e.activate(event);
                return true;
            }
            if (focus == 9 + rows.size()) { onClose(); return true; }
        }
        return super.keyPressed(event);
    }
    private void revealFocused() {
        int i = focus - 9;
        if (i < 0 || i >= visibleEntries().size()) return;
        scroll = (float) Math.clamp(Math.max(i * ROW - layout.contentHeight() + ROW, Math.min(scroll, i * ROW)), 0, maxScroll());
    }
    @Override public boolean charTyped(CharacterEvent event) { return search.isFocused() && search.charTyped(event); }

    private class Entry {
        final int category;
        final String section, label, hint;
        final Runnable action;
        Entry(int category, String section, String label, String hint, Runnable action) {
            this.category = category; this.section = section; this.label = label; this.hint = hint; this.action = action;
        }
        boolean slider() { return false; }
        double fraction() { return 0; }
        void slide(double value) {}
        void activate(net.minecraft.client.input.InputWithModifiers event) { action.run(); }
        void paint(float x, float y, float w) {
            text(Skia.getLimitText(label, Fonts.getMedium(13), w - 35), x, y + 25, 13, ink);
            text(Skia.getLimitText(searching() ? CATEGORIES[category] + " / " + section : hint, Fonts.getRegular(10), w - 35), x, y + 43, 10, muted);
            icon(Icon.CHEVRON_RIGHT, x + w - 20, y + 32, muted);
        }
    }
    private final class OptionEntry<T> extends Entry {
        final OptionInstance<T> option;
        AbstractWidget widget;
        OptionEntry(int category, String section, String label, OptionInstance<T> option) {
            super(category, section, label, "", null); this.option = option; refresh();
        }
        void refresh() { widget = option.createButton(minecraft.options); }
        @Override boolean slider() { return !(option.get() instanceof Boolean) && option.values() instanceof OptionInstance.SliderableValueSet<?>; }
        @SuppressWarnings("unchecked")
        private OptionInstance.SliderableValueSet<T> range() { return (OptionInstance.SliderableValueSet<T>) option.values(); }
        @Override double fraction() { return slider() ? Math.clamp(range().toSliderValue(option.get()), 0, 1) : 0; }
        @Override void slide(double value) {
            option.set(range().fromSliderValue(Math.clamp(value, 0, 1))); refresh(); changed = true;
        }
        @Override void activate(net.minecraft.client.input.InputWithModifiers event) {
            if (widget instanceof CycleButton<?> button) { button.onPress(event); changed = true; }
        }
        @Override void paint(float x, float y, float w) {
            String description = searching() ? CATEGORIES[category] + " / " + section : section;
            text(Skia.getLimitText(label, Fonts.getMedium(12), w - 190), x, y + 24, 12, ink);
            text(description, x, y + 42, 10, muted);
            float controlX = x + w - 180;
            if (option.get() instanceof Boolean on) {
                text(on ? "On" : "Off", x + w - 82, y + 34, 11, muted);
                box(x + w - 43, y + 18, 36, 20, 10, on ? accent : field);
                Skia.drawCircle(x + w - (on ? 17 : 33), y + 28, 7, on ? Color.WHITE : muted);
            } else if (slider()) {
                text(Skia.getLimitText(widget.getMessage().getString(), Fonts.getRegular(10), 170), controlX, y + 23, 10, muted);
                box(controlX, y + 37, 154, 4, 2, field);
                box(controlX, y + 37, Math.max(1, (float) fraction() * 154), 4, 2, accent);
                Skia.drawCircle(controlX + (float) fraction() * 154, y + 39, 5, accent);
            } else {
                box(controlX, y + 14, 172, 30, 7, field);
                text(Skia.getLimitText(widget.getMessage().getString(), Fonts.getRegular(10), 146), controlX + 9, y + 33, 10, ink);
                icon(Icon.EXPAND_MORE, controlX + 150, y + 34, muted);
            }
        }
    }
    private static Color color(int argb) { return new Color(argb, true); }
    private static void box(float x, float y, float w, float h, float r, Color color) { Skia.drawRoundedRect(x, y, w, h, r, color); }
    private static void text(String s, float x, float y, float size, Color color) { Skia.drawText(s, x, y, color, Fonts.getRegular(size)); }
    private static void icon(String s, float x, float y, Color color) { Skia.drawText(s, x, y, color, Fonts.getIcon(18)); }
}
