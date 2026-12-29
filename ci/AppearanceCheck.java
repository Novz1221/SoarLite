import com.soarclient.gui.appearance.AppearanceConfig;
import com.soarclient.gui.appearance.AppearanceConfig.Role;
import java.nio.file.Files;

class AppearanceCheck {
    static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    public static void main(String[] args) throws Exception {
        var dir = Files.createTempDirectory("soar-appearance-");
        var file = dir.resolve("appearance.properties");
        try {
            var config = new AppearanceConfig(file);
            check(!config.customColors() && config.wallpaperEverywhere(), "default theme and shared wallpaper");
            config.save();
            check(!Files.exists(file), "loading defaults does not overwrite preferences");
            var original = config.snapshotColors();
            config.preset(true);
            config.color(Role.ACCENT, 0x123456);
            config.restoreColors(original);
            check(!config.customColors() && config.color(Role.ACCENT) == 0xff426ce6, "cancel restores the entire original theme");
            config.color(Role.ACCENT, AppearanceConfig.parseHex("#12aBcD"));
            config.color(Role.TEXT, AppearanceConfig.parseHex("FEED00"));
            config.wallpaper("my-wallpaper.jpeg");
            config.panelOpacity(.4); config.cardOpacity(.2); config.wallpaperDim(.3);
            config.save();
            var loaded = new AppearanceConfig(file);
            check(loaded.customColors() && loaded.color(Role.ACCENT) == 0xff12abcd, "RGB persists");
            check(loaded.color(Role.TEXT) == 0xfffeed00 && loaded.wallpaper().equals("my-wallpaper.jpeg"), "text and wallpaper persist");
            check(loaded.panelOpacity() == .4 && loaded.cardOpacity() == .2 && loaded.wallpaperDim() == .3, "opacity persists");
            loaded.panelOpacity(-5); loaded.cardOpacity(5); loaded.wallpaperDim(Double.NaN);
            check(loaded.panelOpacity() == .05 && loaded.cardOpacity() == 1 && loaded.wallpaperDim() == .22, "safe opacity limits");
            for (String unsafe : new String[] {"../outside.png", "a/b.jpg", "a\\b.png", ".."})
                check(AppearanceConfig.safeName(unsafe).isEmpty(), "wallpaper stays inside its folder");
            for (String invalid : new String[] {"", "#fff", "GG0000", "1234567"}) {
                try { AppearanceConfig.parseHex(invalid); throw new AssertionError("invalid HEX accepted"); }
                catch (IllegalArgumentException expected) {}
            }
            check(AppearanceConfig.hex(0xff12abcd).equals("#12ABCD"), "HEX formatting");
            check(AppearanceConfig.withAlpha(0xff123456, .5) == 0x80123456, "opacity retains RGB");
            check(AppearanceConfig.contrast(0xffffffff) == 0xff10141a, "light accent gets dark controls");
            check(AppearanceConfig.contrast(0xff000000) == 0xffffffff, "dark accent gets light controls");
            for (float[] size : new float[][] {{1920,1080,1080,504}, {600,1200,1920,1080}, {1920,1080,720,1280}}) {
                float[] cover = AppearanceConfig.cover(size[0],size[1],size[2],size[3]);
                check(cover[0] <= 0 && cover[1] <= 0 && cover[2] >= size[2] && cover[3] >= size[3], "wallpaper fills every aspect ratio");
                check(Math.abs(cover[2] / cover[3] - size[0] / size[1]) < .001, "wallpaper is not stretched");
            }
            Files.writeString(file,"ACCENT=invalid\npanelOpacity=NaN\ncardOpacity=999\nwallpaper=../escape.png\n");
            var recovered = new AppearanceConfig(file);
            check(recovered.panelOpacity() == .78 && recovered.cardOpacity() == 1 && recovered.wallpaper().isEmpty(), "malformed preferences recover safely");
            System.out.println("Appearance colors, cancel, persistence, opacity and wallpaper checks passed");
        } finally { Files.deleteIfExists(file); Files.deleteIfExists(dir); }
    }
}
