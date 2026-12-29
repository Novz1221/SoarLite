package com.soarclient.skia.context;

import com.mojang.renderpearl.backend.opengl.GlTexture;
import com.mojang.blaze3d.systems.RenderSystem;
import com.soarclient.skia.gl.Canvas;
import java.util.ArrayDeque;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

public final class SkiaContext {
    private static final ArrayDeque<Consumer<Canvas>> pending = new ArrayDeque<>();
    private static final Canvas canvas = new Canvas();
    private static boolean active;

    public static void queue(Consumer<Canvas> draw) { pending.add(draw); }
    public static void draw(Consumer<Canvas> draw) {
        if (active) draw.accept(canvas); else queue(draw);
    }
    public static boolean beginFrame() {
        RenderSystem.assertOnRenderThread();
        var renderer = Minecraft.getInstance().gameRenderer;
        if (active || renderer == null) return false;
        var target = renderer.mainRenderTarget();
        if (!(target.getColorTexture() instanceof GlTexture texture) || target.width <= 0 || target.height <= 0) return false;
        canvas.begin(texture.glId(), target.width, target.height);
        return active = true;
    }
    public static void discardPending() { pending.clear(); }
    public static void drawPending() {
        while (active && !pending.isEmpty()) pending.remove().accept(canvas);
    }
    public static void endFrame() {
        if (!active) return;
        try { canvas.end(); } finally { active = false; }
    }
    public static Canvas getCanvas() { return canvas; }
    public static void invalidate() { discardPending(); } // Target is reattached each frame.
    public static void close() { discardPending(); endFrame(); canvas.close(); }
}
