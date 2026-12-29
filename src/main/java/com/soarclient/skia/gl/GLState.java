package com.soarclient.skia.gl;

import static org.lwjgl.opengl.GL33C.*;
import static org.lwjgl.opengl.ARBClipControl.glClipControl;
import org.lwjgl.opengl.GL;
import org.lwjgl.BufferUtils;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

final class GLState {
    private static final int[] CAPS = {GL_DEPTH_TEST, GL_CULL_FACE, GL_SCISSOR_TEST, GL_STENCIL_TEST, GL_COLOR_LOGIC_OP, GL_RASTERIZER_DISCARD};
    private static final int[] UNPACK = {GL_UNPACK_ALIGNMENT, GL_UNPACK_SKIP_PIXELS, GL_UNPACK_SKIP_ROWS, GL_UNPACK_ROW_LENGTH};
    private final int[] viewport = new int[4], scissor = new int[4], unpack = new int[4];
    private final boolean[] enabled = new boolean[CAPS.length];
    private final ByteBuffer mask = ByteBuffer.allocateDirect(4);
    private final FloatBuffer blendColor = BufferUtils.createFloatBuffer(4);
    private int fbo, vao, program, buffer, unit, texture, sampler, src, dst, srcA, dstA, eq, eqA, origin, depth, pbo;
    private boolean depthMask, blendEnabled;

    void capture() {
        fbo = glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        depthMask = glGetBoolean(GL_DEPTH_WRITEMASK);
        vao = glGetInteger(GL_VERTEX_ARRAY_BINDING);
        buffer = glGetInteger(GL_ARRAY_BUFFER_BINDING);
        program = glGetInteger(GL_CURRENT_PROGRAM);
        glGetIntegerv(GL_VIEWPORT, viewport);
        glGetIntegerv(GL_SCISSOR_BOX, scissor);
        glGetBooleani_v(GL_COLOR_WRITEMASK, 0, mask);
        blendEnabled = glIsEnabledi(GL_BLEND, 0);
        glGetFloatv(GL_BLEND_COLOR, blendColor);
        src = glGetInteger(GL_BLEND_SRC_RGB); dst = glGetInteger(GL_BLEND_DST_RGB);
        srcA = glGetInteger(GL_BLEND_SRC_ALPHA); dstA = glGetInteger(GL_BLEND_DST_ALPHA);
        eq = glGetInteger(GL_BLEND_EQUATION_RGB); eqA = glGetInteger(GL_BLEND_EQUATION_ALPHA);
        for (int i=0;i<CAPS.length;i++) enabled[i] = glIsEnabled(CAPS[i]);
        for (int i=0;i<UNPACK.length;i++) unpack[i] = glGetInteger(UNPACK[i]);
        pbo = glGetInteger(GL_PIXEL_UNPACK_BUFFER_BINDING);
        unit = glGetInteger(GL_ACTIVE_TEXTURE);
        glActiveTexture(GL_TEXTURE0);
        texture = glGetInteger(GL_TEXTURE_BINDING_2D);
        sampler = glGetInteger(GL_SAMPLER_BINDING);
        if (GL.getCapabilities().GL_ARB_clip_control) {
            origin = glGetInteger(org.lwjgl.opengl.ARBClipControl.GL_CLIP_ORIGIN);
            depth = glGetInteger(org.lwjgl.opengl.ARBClipControl.GL_CLIP_DEPTH_MODE);
            glClipControl(org.lwjgl.opengl.ARBClipControl.GL_LOWER_LEFT, org.lwjgl.opengl.ARBClipControl.GL_NEGATIVE_ONE_TO_ONE);
        }
        glBindSampler(0,0);
        glBindBuffer(GL_PIXEL_UNPACK_BUFFER,0);
        for (int key: UNPACK) glPixelStorei(key, key == GL_UNPACK_ALIGNMENT ? 1 : 0);
        for (int cap: CAPS) glDisable(cap);
        glDepthMask(false);
        // Only our color attachment is writable; leave Minecraft's other MRT slots alone.
        glColorMaski(0,true,true,true,true);
        glEnablei(GL_BLEND,0);
        glBlendEquation(GL_FUNC_ADD);
        glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
    }

    void restore() {
        if (GL.getCapabilities().GL_ARB_clip_control) glClipControl(origin,depth);
        glDepthMask(depthMask);
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER,fbo);
        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER,buffer);
        glBindBuffer(GL_PIXEL_UNPACK_BUFFER,pbo);
        glUseProgram(program);
        glViewport(viewport[0],viewport[1],viewport[2],viewport[3]);
        glScissor(scissor[0],scissor[1],scissor[2],scissor[3]);
        glColorMaski(0,mask.get(0)!=0, mask.get(1)!=0, mask.get(2)!=0, mask.get(3)!=0);
        if (blendEnabled) glEnablei(GL_BLEND,0); else glDisablei(GL_BLEND,0);
        glBlendColor(blendColor.get(0),blendColor.get(1),blendColor.get(2),blendColor.get(3));
        glBlendFuncSeparate(src,dst,srcA,dstA);
        glBlendEquationSeparate(eq,eqA);
        for (int i=0;i<CAPS.length;i++) if (enabled[i]) glEnable(CAPS[i]); else glDisable(CAPS[i]);
        for (int i=0;i<UNPACK.length;i++) glPixelStorei(UNPACK[i],unpack[i]);
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D,texture);
        glBindSampler(0,sampler);
        glActiveTexture(unit);
    }
}
