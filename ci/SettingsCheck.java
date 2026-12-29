import com.soarclient.gui.settings.SettingsLayout;

class SettingsCheck {
    static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    public static void main(String[] args) {
        for (int[] size : new int[][] {{320,180}, {480,270}, {854,480}, {1080,504}, {1920,1080}, {720,1280}}) {
            var l = SettingsLayout.of(size[0],size[1]);
            check(l.x() >= 0 && l.y() >= 0, "panel origin");
            check((l.x()+l.width())*l.scale() <= size[0], "panel width");
            check((l.y()+l.height())*l.scale() <= size[1], "panel height");
            check(l.contentWidth() > 450 && l.contentHeight() > 180, "usable content area");
            check(153+8*32+30 < l.height()-58, "all nine sidebar categories above footer");
            centerHits(l, l.search());
            centerHits(l, l.done());
            for (int i=0;i<9;i++) centerHits(l,l.category(i));
            for (int i=0;i<2;i++) centerHits(l,l.tab(i));
            for (float scroll : new float[] {0,17,80}) {
                for (int i=0;i<5;i++) {
                    var row=l.row(i,scroll);
                    double mx=row.x()+row.width()/2, my=row.y()+row.height()/2;
                    if (l.content().contains(mx,my))
                        check(l.rowAt(l.logical(mx*l.scale()), l.logical(my*l.scale()),5,scroll)==i,"visible row click");
                }
            }
            check(l.rowAt(l.contentX()+20,l.contentY()+2,5,0)==-1,"row gap not clickable");
            check(l.rowAt(l.contentX()+20,l.contentY()-1,5,17)==-1,"clipped row cannot receive clicks");
            check(l.rowAt(l.contentX()+20,l.contentY()+l.contentHeight(),20,0)==-1,"footer cannot activate scrolled rows");
            check(l.sliderX()>=l.contentX() && l.sliderX()+l.sliderWidth()<l.contentX()+l.contentWidth(),"slider within card");
            for (int count : new int[] {0, 1, 5, 20}) {
                float max = Math.max(0, count * SettingsLayout.ROW_HEIGHT - l.contentHeight());
                var top = l.scrollThumb(count,0);
                var bottom = l.scrollThumb(count,max);
                centerHits(l,top);
                check(l.scrollTrack().contains(top.x()+top.width()/2,top.y()+top.height()/2),"touch area contains scroll thumb");
                check(Math.abs(top.y()-l.contentY())<.01,"thumb starts at content top");
                check(Math.abs(bottom.y()+bottom.height()-l.contentY()-l.contentHeight())<.01,"thumb reaches content bottom");
                check(l.scrollTrack().x()>=l.content().x()+l.content().width(),"scrolling cannot activate a setting");
            }
        }
        check(SettingsLayout.matches("  VIDEO distance ", "Video", "Render distance"), "case-insensitive multiword search");
        check(!SettingsLayout.matches("audio gamma", "Video", "Gamma"), "all search terms required");
        check(SettingsLayout.matches("", "Audio"), "empty query");
        check(SettingsLayout.inside(10,10,10,10,20,20), "inclusive origin");
        check(!SettingsLayout.inside(30,10,10,10,20,20), "exclusive end");
        System.out.println("Settings layout, scaled control clicks, scrolling and search checks passed");
    }
    static void centerHits(SettingsLayout l, SettingsLayout.Bounds bounds) {
        double mx=(bounds.x()+bounds.width()/2)*l.scale();
        double my=(bounds.y()+bounds.height()/2)*l.scale();
        check(bounds.contains(l.logical(mx),l.logical(my)),"drawn control and input use same bounds");
    }
}
