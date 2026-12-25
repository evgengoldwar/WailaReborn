package wailareborn.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import wailareborn.client.Theme;

/** 2D shapes with smooth edges and text with opacity. All colours are ARGB unless stated otherwise. */
public final class Draw {

    private static final int CORNER_STEPS = 6;

    private Draw() {}

    public static FontRenderer font() {
        return Minecraft.getMinecraft().fontRenderer;
    }

    public static int fade(int argb, float alpha) {
        int a = (int) ((argb >>> 24) * MathHelper.clamp_float(alpha, 0f, 1f));
        return a << 24 | argb & 0xFFFFFF;
    }

    public static int mix(int from, int to, float t) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int a = from >>> shift & 255, b = to >>> shift & 255;
            result |= (int) (a + (b - a) * t) << shift;
        }
        return result;
    }

    /** Raises dark colours so that they stay readable on a dark background. Takes and returns RGB. */
    public static int brighten(int rgb) {
        int max = Math.max(rgb >> 16 & 255, Math.max(rgb >> 8 & 255, rgb & 255));
        if (max >= 190) return rgb & 0xFFFFFF;
        if (max < 8) return 0x9AA0B0;
        float f = 190f / max;
        return (int) ((rgb >> 16 & 255) * f) << 16 | (int) ((rgb >> 8 & 255) * f) << 8 | (int) ((rgb & 255) * f);
    }

    /** @param rgb colour without alpha */
    public static void text(String text, float x, float y, int rgb, float alpha) {
        // The font renderer treats an alpha below 4 as fully opaque.
        int a = (int) (alpha * 255);
        if (a < 5) return;
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0);
        font().drawString(text, 0, 0, a << 24 | rgb & 0xFFFFFF, Theme.current().shadow);
        GL11.glPopMatrix();
        GL11.glColor4f(1, 1, 1, 1);
    }

    public static void rounded(float x, float y, float w, float h, float r, int argb) {
        rounded(x, y, w, h, r, argb, argb);
    }

    public static void rounded(float x, float y, float w, float h, float r, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        begin();
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLE_FAN);
        color(t, mix(top, bottom, 0.5f));
        t.addVertex(x + w / 2, y + h / 2, 0);
        outline(t, x, y, w, h, r, top, bottom);
        t.draw();
        end();
        ring(x, y, w, h, r, 0, 0.4f, top, bottom, top & 0xFFFFFF, bottom & 0xFFFFFF);
    }

    /** Border of the given thickness just inside the rectangle. */
    public static void border(float x, float y, float w, float h, float r, float thickness, int top, int bottom) {
        ring(x, y, w, h, r, -thickness, 0, top, bottom, top, bottom);
        ring(x, y, w, h, r, 0, 0.4f, top, bottom, top & 0xFFFFFF, bottom & 0xFFFFFF);
        ring(x, y, w, h, r, -thickness - 0.4f, -thickness, top & 0xFFFFFF, bottom & 0xFFFFFF, top, bottom);
    }

    /** Glow or shadow that fades out over the given distance. */
    public static void glow(float x, float y, float w, float h, float r, float size, int argb) {
        ring(x, y, w, h, r, 0, size, argb, argb, argb & 0xFFFFFF, argb & 0xFFFFFF);
    }

    /** Circle that fades from the centre to the edge. */
    public static void radial(float cx, float cy, float radius, int argb) {
        begin();
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLE_FAN);
        color(t, argb);
        t.addVertex(cx, cy, 0);
        color(t, argb & 0xFFFFFF);
        for (int i = 0; i <= 32; i++) {
            double angle = Math.PI * 2 * i / 32;
            t.addVertex(cx + Math.cos(angle) * radius, cy + Math.sin(angle) * radius, 0);
        }
        t.draw();
        end();
    }

    /** Thick line, used for small symbols. */
    public static void line(float x1, float y1, float x2, float y2, float width, int argb) {
        float dx = x2 - x1, dy = y2 - y1;
        float length = Math.max(0.001f, (float) Math.sqrt(dx * dx + dy * dy));
        float nx = -dy / length * width / 2, ny = dx / length * width / 2;
        begin();
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        color(t, argb);
        t.addVertex(x1 + nx, y1 + ny, 0);
        t.addVertex(x2 + nx, y2 + ny, 0);
        t.addVertex(x2 - nx, y2 - ny, 0);
        t.addVertex(x1 - nx, y1 - ny, 0);
        t.draw();
        end();
    }

    /** Fills the rectangle with a repeated 16x16 icon of the currently bound atlas. */
    public static void tiled(IIcon icon, float x, float y, float w, float h, int rgb, float alpha) {
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(770, 771, 1, 0);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        color(t, (int) (alpha * 255) << 24 | rgb & 0xFFFFFF);
        for (float left = 0; left < w; left += 16) {
            float width = Math.min(16, w - left), height = Math.min(16, h);
            double u0 = icon.getMinU(), u1 = icon.getInterpolatedU(width);
            double v0 = icon.getMinV(), v1 = icon.getInterpolatedV(height);
            t.addVertexWithUV(x + left, y + height, 0, u0, v1);
            t.addVertexWithUV(x + left + width, y + height, 0, u1, v1);
            t.addVertexWithUV(x + left + width, y, 0, u1, v0);
            t.addVertexWithUV(x + left, y, 0, u0, v0);
        }
        t.draw();
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static void ring(float x, float y, float w, float h, float r, float inner, float outer, int innerTop,
        int innerBottom, int outerTop, int outerBottom) {
        begin();
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_QUAD_STRIP);
        for (int i = 0; i <= 4 * (CORNER_STEPS + 1); i++) {
            vertex(t, i, x, y, w, h, r, inner, innerTop, innerBottom);
            vertex(t, i, x, y, w, h, r, outer, outerTop, outerBottom);
        }
        t.draw();
        end();
    }

    private static void outline(Tessellator t, float x, float y, float w, float h, float r, int top, int bottom) {
        for (int i = 0; i <= 4 * (CORNER_STEPS + 1); i++) {
            vertex(t, i, x, y, w, h, r, 0, top, bottom);
        }
    }

    /** Point number i of the outline, grown outwards by the given amount. */
    private static void vertex(Tessellator t, int i, float x, float y, float w, float h, float r, float grow, int top,
        int bottom) {
        r = Math.min(r, Math.min(w, h) / 2);
        i %= 4 * (CORNER_STEPS + 1);
        int corner = i / (CORNER_STEPS + 1);
        double angle = Math.PI / 2 * (corner + (double) (i % (CORNER_STEPS + 1)) / CORNER_STEPS);
        float cx = corner == 0 || corner == 3 ? x + w - r : x + r;
        float cy = corner < 2 ? y + h - r : y + r;
        double radius = Math.max(0, r + grow);
        double py = cy + Math.sin(angle) * radius;
        color(t, mix(top, bottom, MathHelper.clamp_float((float) (py - y) / h, 0, 1)));
        t.addVertex(cx + Math.cos(angle) * radius, py, 0);
    }

    private static void color(Tessellator t, int argb) {
        t.setColorRGBA(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24);
    }

    private static void begin() {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(770, 771, 1, 0);
        GL11.glShadeModel(GL11.GL_SMOOTH);
    }

    private static void end() {
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
    }
}
