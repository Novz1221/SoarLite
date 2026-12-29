import com.soarclient.gui.settings.SettingsLayout;

class SettingsCheck {
    static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    public static void main(String[] args) {
        for (int[] size : new int[][] {{320,180}, {480,270}, {854,480}, {1920,1080}, {720,1280}}) {
            var l = SettingsLayout.of(size[0],size[1]);
            check(l.x() >= 0 && l.y() >= 0, "panel origin");
            check((l.x()+l.width())*l.scale() <= size[0], "panel width");
            check((l.y()+l.height())*l.scale() <= size[1], "panel height");
            check(l.contentWidth() > 450 && l.contentHeight() > 180, "usable content area");
            check(153+7*32+30 < l.height()-58, "all sidebar categories above footer");
        }
        check(SettingsLayout.matches("  VIDEO distance ", "Video", "Render distance"), "case-insensitive multiword search");
        check(!SettingsLayout.matches("audio gamma", "Video", "Gamma"), "all search terms required");
        check(SettingsLayout.matches("", "Audio"), "empty query");
        check(SettingsLayout.inside(10,10,10,10,20,20), "inclusive origin");
        check(!SettingsLayout.inside(30,10,10,10,20,20), "exclusive end");
        System.out.println("Settings layout, hit testing and search checks passed");
    }
}
