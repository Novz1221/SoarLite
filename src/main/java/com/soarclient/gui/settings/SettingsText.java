package com.soarclient.gui.settings;

import com.soarclient.skia.gl.Canvas;
import com.soarclient.skia.gl.Canvas.Font;
import com.soarclient.skia.gl.Canvas.Paint;

/** Settings coordinates describe text baselines, unlike Skia.drawText's top edge. */
public final class SettingsText {
    private SettingsText() {}

    public static void baseline(Canvas canvas, String text, float x, float baseline, Font font, int argb) {
        Paint paint = new Paint();
        paint.setColor(argb);
        canvas.drawString(text, x - font.measureText(text).getLeft(), baseline, font, paint);
    }
}
