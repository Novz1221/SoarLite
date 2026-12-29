package com.soarclient.gui.settings;

import com.mojang.blaze3d.platform.InputConstants;
import com.soarclient.management.mod.impl.settings.ModMenuSettings;
import com.soarclient.skia.Skia;
import com.soarclient.skia.context.SkiaContext;
import com.soarclient.skia.font.Fonts;
import com.soarclient.skia.font.Icon;
import com.soarclient.gui.appearance.AppearanceConfig;
import com.soarclient.gui.appearance.UiAppearance;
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
    private static final String[] CATEGORIES = {"General", "Video", "Audio", "Controls", "Chat", "Accessibility", "Language", "Resource packs", "Appearance"};
    private static final String[] ICONS = {Icon.SETTINGS, Icon.MONITOR, Icon.VOLUME_UP, Icon.KEYBOARD, Icon.CHAT, Icon.ACCESSIBILITY, Icon.LANGUAGE, Icon.FOLDER, Icon.PALETTE};
    private static final int ROW_FOCUS = CATEGORIES.length + 1;
    private static final float ROW = SettingsLayout.ROW_HEIGHT;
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
    private boolean draggingScroll;
    private double scrollGrab;
    private boolean changed;
    private int saveTicks;
    private boolean dark;
    private String appearanceNotice = "PNG/JPG/JPEG from your device";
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
        applyTheme();
        populate();
        scroll = Math.min(scroll, maxScroll());
    }

    private void applyTheme() {
        dark = ModMenuSettings.getInstance().getDarkModeSetting().isEnabled();
        ink = color(dark ? 0xffeff1f5 : 0xff20252d);
        muted = color(dark ? 0xffa1a8b4 : 0xff6c7482);
        surface = color(dark ? 0xff181b22 : 0xfffafbfc);
        card = color(dark ? 0xff22262f : 0xffffffff);
        field = color(dark ? 0xff2c313d : 0xffedf0f4);
        border = color(dark ? 0xff373d49 : 0xffdfe3e9);
        accent = color(dark ? 0xff8aabff : 0xff426ce6);
        selected = color(dark ? 0xff2b3854 : 0xffe8eeff);
        var appearance = UiAppearance.config();
        ink = UiAppearance.color(AppearanceConfig.Role.TEXT,ink);
        surface = UiAppearance.color(AppearanceConfig.Role.SURFACE,surface);
        card = UiAppearance.color(AppearanceConfig.Role.CARD,card);
        accent = UiAppearance.color(AppearanceConfig.Role.ACCENT,accent);
        muted = UiAppearance.mix(ink,surface,.40);
        field = UiAppearance.mix(card,ink,.08);
        border = UiAppearance.mix(surface,ink,.16);
        selected = UiAppearance.mix(surface,accent,.20);
        if (appearance.wallpaperEverywhere()) {
            surface = UiAppearance.alpha(surface,appearance.panelOpacity());
            card = UiAppearance.alpha(card,appearance.cardOpacity());
            field = UiAppearance.alpha(field,Math.max(.3,appearance.cardOpacity()));
        }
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
        var appearance = UiAppearance.config();
        action(8,"Presets","Light theme","Reset colors to the light preset",()-> { appearance.preset(false); applyTheme(); });
        action(8,"Presets","Dark theme","Reset colors to the dark preset",()-> { appearance.preset(true); applyTheme(); });
        for (var role : AppearanceConfig.Role.values()) entries.add(new ColorEntry(role));
        entries.add(new PreferenceToggle("Wallpaper everywhere","Singleplayer, Multiplayer, Options and other menu backgrounds",appearance::wallpaperEverywhere,
                ()->{ appearance.wallpaperEverywhere(!appearance.wallpaperEverywhere()); applyTheme(); }));
        entries.add(new PreferenceChoice("Wallpaper","Click to cycle images from soar/Background",UiAppearance::wallpaperName,()-> {
            var names=UiAppearance.wallpapers();
            int index=names.indexOf(UiAppearance.wallpaperName());
            appearance.wallpaper(names.get(Math.floorMod(index+1,names.size())));
        }));
        action(8,"Wallpaper","Import wallpaper",appearanceNotice,this::importWallpaper);
        entries.add(new PreferenceRange("Wallpaper dimming",appearance::wallpaperDim,appearance::wallpaperDim,.85));
        entries.add(new PreferenceRange("Panel opacity",appearance::panelOpacity,appearance::panelOpacity,1));
        entries.add(new PreferenceRange("Card opacity",appearance::cardOpacity,appearance::cardOpacity,1));
    }

    private void importWallpaper() {
        com.soarclient.utils.Multithreading.runAsync(()-> {
            try {
                var result=com.soarclient.utils.file.dialog.SoarFileDialog.chooseFile("Wallpaper","png","jpg","jpeg");
                if(!result.left()) return;
                var file=result.right();
                String name=file.getName().replace(' ','_');
                if(!name.toLowerCase(java.util.Locale.ROOT).matches(".*\\.(png|jpe?g)$") || java.nio.file.Files.size(file.toPath())>32L*1024*1024)
                    throw new java.io.IOException("Choose a PNG/JPG smaller than 32 MB");
                String imported="wallpaper-"+java.util.UUID.randomUUID().toString().substring(0,8)+"-"+name;
                var folder=com.soarclient.utils.file.FileLocation.BACKGROUND_DIR.toPath();
                java.nio.file.Files.createDirectories(folder);
                java.nio.file.Files.copy(file.toPath(),folder.resolve(imported));
                minecraft.execute(()-> {
                    UiAppearance.config().wallpaper(imported); UiAppearance.config().save();
                    appearanceNotice="Imported: "+name;
                    if(minecraft.gui.screen()==this) populate();
                });
            } catch(Exception | LinkageError exception) {
                org.slf4j.LoggerFactory.getLogger("SoarLite").warn("Wallpaper import failed",exception);
                minecraft.execute(()-> { appearanceNotice="Import unavailable: copy PNG/JPG into soar/Background"; if(minecraft.gui.screen()==this) populate(); });
            }
        });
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
    private void save() { if (changed) { minecraft.options.save(); changed = false; } UiAppearance.config().save(); }
    @Override public void removed() { dragging = null; draggingScroll = false; save(); }
    @Override public void onClose() { save(); minecraft.gui.setScreen(parent); }
    @Override public void tick() { if (++saveTicks >= 20) { saveTicks = 0; if (dragging == null) save(); } }
    private boolean searching() { return !search.getValue().isBlank(); }
    private List<Entry> visibleEntries() {
        return entries.stream().filter(e -> searching()
                ? SettingsLayout.matches(search.getValue(), e.label, e.section, CATEGORIES[e.category], e.hint)
                : e.category == category && (category != 3 || (inputTab == 0 ? !e.section.equals("Mouse") : e.section.equals("Mouse")))).toList();
    }
    private float maxScroll() { return Math.max(0, visibleEntries().size() * ROW - layout.contentHeight()); }
    private void pick(int next) { save(); category = next; search.setValue(""); search.setFocused(false); scroll = 0; dragging = null; draggingScroll = false; focus = 0; }

    @Override public void extractBackground(GuiGraphicsExtractor graphics, int mx, int my, float delta) {
        SkiaContext.draw(canvas -> {
            Skia.save();
            try {
                Skia.scale((float) minecraft.getWindow().getGuiScale() * layout.scale());
                paint(layout.logical(mx), layout.logical(my));
            } finally { Skia.restore(); }
        });
    }
    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float delta) {}

    private void paint(double mx, double my) {
        float x = layout.x(), y = layout.y(), w = layout.width(), h = layout.height();
        if(!UiAppearance.config().wallpaperEverywhere()) Skia.drawRect(0, 0, width / layout.scale(), height / layout.scale(), color(0xc0131720));
        box(x, y, w, h, 18, surface);
        Skia.drawOutline(x, y, w, h, 18, 1, border);
        icon(Icon.SETTINGS, x + 23, y + 35, ink);
        text("Settings", x + 53, y + 36, 21, ink);
        text("Minecraft", x + w - 125, y + 34, 12, muted);
        Skia.drawRect(x, y + 58, w, 1, border);
        Skia.drawRect(x + 226, y + 74, 1, h - 148, border);
        box(layout.search(), 8, field);
        icon(Icon.SEARCH, x + 27, y + 100, muted);
        if (search.isFocused()) Skia.drawOutline(x + 16, y + 76, 194, 36, 8, 1, accent);
        String query = search.getValue();
        String shown = query.isEmpty() && !search.isFocused() ? "Search settings" : query + (search.isFocused() && System.currentTimeMillis() % 1000 < 500 ? "|" : "");
        text(Skia.getLimitText(shown, Fonts.getRegular(12), 153), x + 50, y + 99, 12, query.isEmpty() ? muted : ink);
        text("GAME", x + 26, y + 142, 10, muted);
        for (int i = 0; i < CATEGORIES.length; i++) {
            float ry = y + 153 + i * 32;
            boolean active = !searching() && i == category;
            if (active || layout.category(i).contains(mx, my)) box(layout.category(i), 7, active ? selected : field);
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
            var row = layout.row(i, scroll);
            float ry = row.y() - 4;
            if (ry + ROW < layout.contentY() || ry > layout.contentY() + layout.contentHeight()) continue;
            Entry entry = shownEntries.get(i);
            box(row, 10, card);
            if (focus == ROW_FOCUS + i || row.contains(mx, my))
                Skia.drawOutline(cx, ry + 4, cw - 10, ROW - 6, 10, 1, focus == ROW_FOCUS + i ? accent : border);
            entry.paint(cx + 13, ry, cw - 36);
        }
        if (shownEntries.isEmpty()) text("No settings found. Try another search.", cx + 20, layout.contentY() + 42, 13, muted);
        Skia.restore();
        float max = maxScroll();
        if (max > 0) {
            var thumb = layout.scrollThumb(shownEntries.size(), scroll);
            box(thumb, 3, draggingScroll ? accent : muted);
        }
        Skia.drawRect(x, y + h - 58, w, 1, border);
        String version = FabricLoader.getInstance().getModContainer("soarclient")
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString().split("\\+")[0]).orElse("dev");
        text("SoarLite " + version + "  /  Minecraft 26.3", x + 23, y + h - 23, 11, muted);
        text("Tab to navigate · Esc to return", cx, y + h - 23, 10, muted);
        box(layout.done(), 8, accent);
        if (focus == ROW_FOCUS + shownEntries.size()) Skia.drawOutline(x + w - 118, y + h - 46, 98, 34, 9, 1, ink);
        var done = layout.done();
        Skia.drawFullCenteredText("Done", done.x() + done.width() / 2, done.y() + done.height() / 2, color(AppearanceConfig.contrast(accent.getRGB())), Fonts.getRegular(12));
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        // 26.3 uses SDL button IDs, not GLFW's zero-based button numbers.
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        dragging = null;
        draggingScroll = false;
        double mx = layout.logical(event.x()), my = layout.logical(event.y());
        search.setFocused(layout.search().contains(mx, my));
        if (search.isFocused()) { focus = 0; return true; }
        for (int i = 0; i < CATEGORIES.length; i++)
            if (layout.category(i).contains(mx, my)) { pick(i); return true; }
        if (layout.done().contains(mx, my)) { onClose(); return true; }
        if (!searching() && category == 3) {
            for (int i = 0; i < 2; i++) if (layout.tab(i).contains(mx, my)) {
                inputTab = i; scroll = 0; dragging = null; return true;
            }
        }
        if (maxScroll() > 0 && layout.scrollTrack().contains(mx, my)) {
            var thumb = layout.scrollThumb(visibleEntries().size(), scroll);
            scrollGrab = my >= thumb.y() && my < thumb.y() + thumb.height() ? my - thumb.y() : thumb.height() / 2;
            draggingScroll = true;
            scrollTo(my);
            return true;
        }
        if (layout.content().contains(mx, my)) {
            List<Entry> rows = visibleEntries();
            int i = layout.rowAt(mx, my, rows.size(), scroll);
            if (i >= 0 && i < rows.size()) {
                Entry entry = rows.get(i); focus = ROW_FOCUS + i;
                dragX = layout.sliderX();
                dragWidth = layout.sliderWidth();
                if (entry.slider()) {
                    if (mx >= dragX - 8) { dragging = entry; entry.slide((mx - dragX) / dragWidth); }
                } else entry.activate(event);
                return true;
            }
        }
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        if (draggingScroll) { scrollTo(layout.logical(event.y())); return true; }
        if (dragging == null) return false;
        dragging.slide((layout.logical(event.x()) - dragX) / dragWidth); return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        boolean handled = dragging != null || draggingScroll;
        dragging = null; draggingScroll = false; save(); return handled;
    }
    private void scrollTo(double my) {
        float travel = layout.contentHeight() - layout.scrollThumb(visibleEntries().size(), scroll).height();
        scroll = travel <= 0 ? 0 : (float) Math.clamp((my - layout.contentY() - scrollGrab) / travel * maxScroll(), 0, maxScroll());
    }
    @Override public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (!layout.content().contains(layout.logical(mx), layout.logical(my))) return false;
        scroll = (float) Math.clamp(scroll - vertical * 32, 0, maxScroll()); return true;
    }
    @Override public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (key == InputConstants.KEY_ESCAPE) {
            if (searching()) { search.setValue(""); return true; }
            onClose(); return true;
        }
        if (key == InputConstants.KEY_TAB) {
            int count = ROW_FOCUS + 1 + visibleEntries().size();
            focus = Math.floorMod(focus + (event.hasShiftDown() ? -1 : 1), count);
            search.setFocused(focus == 0);
            revealFocused(); return true;
        }
        if (search.isFocused() && search.keyPressed(event)) return true;
        if (key == InputConstants.KEY_DOWN || key == InputConstants.KEY_UP) {
            focus = Math.floorMod(focus + (key == InputConstants.KEY_DOWN ? 1 : -1), ROW_FOCUS + 1 + visibleEntries().size());
            search.setFocused(focus == 0); revealFocused(); return true;
        }
        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_SPACE || key == InputConstants.KEY_LEFT || key == InputConstants.KEY_RIGHT) {
            if (focus > 0 && focus <= CATEGORIES.length) { int picked = focus; pick(picked - 1); focus = picked; return true; }
            List<Entry> rows = visibleEntries();
            int i = focus - ROW_FOCUS;
            if (i >= 0 && i < rows.size()) {
                Entry e = rows.get(i);
                if (e.slider()) e.slide(e.fraction() + (key == InputConstants.KEY_LEFT ? -0.02 : 0.02));
                else e.activate(event);
                return true;
            }
            if (focus == ROW_FOCUS + rows.size()) { onClose(); return true; }
        }
        return super.keyPressed(event);
    }
    private void revealFocused() {
        int i = focus - ROW_FOCUS;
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
    private final class ColorEntry extends Entry {
        final AppearanceConfig.Role role;
        ColorEntry(AppearanceConfig.Role role) { super(8,"Colors",role.name().toLowerCase(java.util.Locale.ROOT)+" color","RGB sliders and #RRGGBB",null); this.role=role; }
        int current() { return switch(role) { case ACCENT->accent.getRGB(); case SURFACE->surface.getRGB(); case CARD->card.getRGB(); case TEXT->ink.getRGB(); }; }
        @Override void activate(net.minecraft.client.input.InputWithModifiers event) {
            var config=UiAppearance.config();
            var before=config.snapshotColors();
            open(new ColorPickerScreen(MinecraftSettingsScreen.this,label,current(),rgb-> {
                if(!config.customColors()) config.preset(dark);
                config.color(role,rgb); applyTheme();
            },()-> { config.restoreColors(before); applyTheme(); }));
        }
        @Override void paint(float x,float y,float w) {
            text(Skia.getLimitText(label,Fonts.getRegular(13),w-175),x,y+25,13,ink);
            text(Skia.getLimitText(hint,Fonts.getRegular(10),w-175),x,y+43,10,muted);
            box(x+w-155,y+16,24,24,6,color(current()|0xff000000));
            text(AppearanceConfig.hex(current()),x+w-121,y+33,11,muted);
            icon(Icon.CHEVRON_RIGHT,x+w-20,y+32,muted);
        }
    }
    private class PreferenceChoice extends Entry {
        final java.util.function.Supplier<String> value;
        PreferenceChoice(String label,String hint,java.util.function.Supplier<String> value,Runnable action) { super(8,"Wallpaper",label,hint,action); this.value=value; }
        @Override void paint(float x,float y,float w) {
            text(Skia.getLimitText(label,Fonts.getRegular(12),w-190),x,y+24,12,ink);
            text(Skia.getLimitText(hint,Fonts.getRegular(10),w-190),x,y+42,10,muted);
            box(layout.sliderX(),y+14,172,30,7,field);
            text(Skia.getLimitText(value.get(),Fonts.getRegular(10),148),layout.sliderX()+9,y+33,10,ink);
        }
    }
    private final class PreferenceToggle extends PreferenceChoice {
        PreferenceToggle(String label,String hint,java.util.function.BooleanSupplier value,Runnable action) { super(label,hint,()->value.getAsBoolean()?"On":"Off",action); }
    }
    private final class PreferenceRange extends Entry {
        final java.util.function.DoubleSupplier value;
        final java.util.function.DoubleConsumer setter;
        final double max;
        PreferenceRange(String label,java.util.function.DoubleSupplier value,java.util.function.DoubleConsumer setter,double max) {
            super(8,"Transparency",label,"Changes apply immediately",null); this.value=value; this.setter=setter; this.max=max;
        }
        @Override boolean slider() { return true; }
        @Override double fraction() { return value.getAsDouble()/max; }
        @Override void slide(double fraction) { setter.accept(Math.clamp(fraction,0,1)*max); applyTheme(); }
        @Override void paint(float x,float y,float w) {
            text(Skia.getLimitText(label,Fonts.getRegular(12),w-190),x,y+24,12,ink);
            text(Skia.getLimitText(hint,Fonts.getRegular(10),w-190),x,y+42,10,muted);
            float sx=layout.sliderX();
            text(Math.round(value.getAsDouble()*100)+"%",sx,y+23,10,muted);
            box(sx,y+37,layout.sliderWidth(),4,2,field);
            box(sx,y+37,Math.max(1,(float)fraction()*layout.sliderWidth()),4,2,accent);
            Skia.drawCircle(sx+(float)fraction()*layout.sliderWidth(),y+39,5,accent);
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
            if (!widget.active) return;
            option.set(range().fromSliderValue(Math.clamp(value, 0, 1))); refresh(); changed = true;
        }
        @Override void activate(net.minecraft.client.input.InputWithModifiers event) {
            if (!widget.active) return;
            if (widget instanceof CycleButton<?> button) { button.onPress(event); changed = true; }
        }
        @Override void paint(float x, float y, float w) {
            String description = searching() ? CATEGORIES[category] + " / " + section : section;
            text(Skia.getLimitText(label, Fonts.getMedium(12), w - 190), x, y + 24, 12, ink);
            text(description, x, y + 42, 10, muted);
            float controlX = layout.sliderX();
            if (option.get() instanceof Boolean on) {
                text(on ? "On" : "Off", x + w - 82, y + 34, 11, muted);
                box(x + w - 43, y + 18, 36, 20, 10, on ? accent : field);
                Skia.drawCircle(x + w - (on ? 17 : 33), y + 28, 7, on ? color(AppearanceConfig.contrast(accent.getRGB())) : muted);
            } else if (slider()) {
                text(Skia.getLimitText(widget.getMessage().getString(), Fonts.getRegular(10), 170), controlX, y + 23, 10, muted);
                box(controlX, y + 37, layout.sliderWidth(), 4, 2, field);
                box(controlX, y + 37, Math.max(1, (float) fraction() * layout.sliderWidth()), 4, 2, accent);
                Skia.drawCircle(controlX + (float) fraction() * layout.sliderWidth(), y + 39, 5, accent);
            } else {
                box(controlX, y + 14, 172, 30, 7, field);
                text(Skia.getLimitText(widget.getMessage().getString(), Fonts.getRegular(10), 146), controlX + 9, y + 33, 10, ink);
                icon(Icon.EXPAND_MORE, controlX + 150, y + 34, muted);
            }
        }
    }
    private static Color color(int argb) { return new Color(argb, true); }
    private static void box(SettingsLayout.Bounds b, float r, Color color) { box(b.x(), b.y(), b.width(), b.height(), r, color); }
    private static void box(float x, float y, float w, float h, float r, Color color) { Skia.drawRoundedRect(x, y, w, h, r, color); }
    // All positions in this screen are baselines. Skia.drawText uses top-left
    // bounds, which shifts labels below their clickable rectangles.
    private static void text(String s, float x, float baseline, float size, Color color) {
        baselineText(s, x, baseline, Fonts.getRegular(size), color);
    }
    private static void icon(String s, float x, float baseline, Color color) {
        baselineText(s, x, baseline, Fonts.getIcon(18), color);
    }
    private static void baselineText(String s, float x, float baseline, com.soarclient.skia.gl.Canvas.Font font, Color color) {
        SettingsText.baseline(Skia.getCanvas(), s, x, baseline, font, color.getRGB());
    }
}
