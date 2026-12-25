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
    /** Extra points on every straight edge, for colours that change along it. */
    private static final int EDGE_STEPS = 10;

    /** Colour for each point of a rectangle. */
    public interface Fill {

        /** @param u from 0 at the left to 1 at the right, v is the same from top to bottom */
        int at(float u, float v);
    }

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

    public static void rounded(float x, float y, float w, float h, float r, Fill fill) {
        if (w <= 0 || h <= 0) return;
        begin();
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLE_FAN);
        color(t, fill.at(0.5f, 0.5f));
        t.addVertex(x + w / 2, y + h / 2, 0);
        for (int i = 0; i <= POINTS; i++) point(t, i, x, y, w, h, r, 0, fill, 1);
        t.draw();
        end();
        ring(x, y, w, h, r, 0, 0.4f, fill, 1, 0);
    }

    public static void border(float x, float y, float w, float h, float r, float thickness, Fill fill) {
        if (thickness <= 0) return;
        ring(x, y, w, h, r, -thickness, 0, fill, 1, 1);
        ring(x, y, w, h, r, 0, 0.4f, fill, 1, 0);
        ring(x, y, w, h, r, -thickness - 0.4f, -thickness, fill, 0, 1);
    }

    public static void glow(float x, float y, float w, float h, float r, float size, Fill fill) {
        if (size > 0) ring(x, y, w, h, r, 0, size, fill, 1, 0);
    }

    /** Rectangle with evenly spaced colours from left to right. */
    public static void strip(float x, float y, float w, float h, int... colors) {
        begin();
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_QUAD_STRIP);
        for (int i = 0; i < colors.length; i++) {
            float left = x + w * i / (colors.length - 1);
            color(t, colors[i]);
            t.addVertex(left, y, 0);
            t.addVertex(left, y + h, 0);
        }
        t.draw();
        end();
    }

    /** Rounded rectangle whose colours can change in any way from left to right. */
    public static void columns(float x, float y, float w, float h, float r, Fill fill) {
        if (w <= 0 || h <= 0) return;
        r = Math.min(r, Math.min(w, h) / 2);
        int middle = Math.max(1, (int) Math.ceil(w / 3));
        float[] places = new float[(CORNER_STEPS + 1) * 2 + middle - 1];
        for (int i = 0; i <= CORNER_STEPS; i++) {
            float place = r * (1 - MathHelper.cos((float) Math.PI / 2 * i / CORNER_STEPS));
            places[i] = place;
            places[places.length - 1 - i] = w - place;
        }
        for (int i = 1; i < middle; i++) places[CORNER_STEPS + i] = r + (w - r * 2) * i / middle;
        begin();
        // The outer two bands make the edges smooth.
        for (int band = 0; band < 3; band++) {
            Tessellator t = Tessellator.instance;
            t.startDrawing(GL11.GL_QUAD_STRIP);
            for (float place : places) {
                float cut = cut(Math.min(place, w - place), r), u = place / w;
                int top = fill.at(u, 0), bottom = fill.at(u, 1);
                float from = band == 0 ? cut - 0.4f : band == 1 ? cut : h - cut;
                float to = band == 0 ? cut : band == 1 ? h - cut : h - cut + 0.4f;
                color(t, band == 0 ? top & 0xFFFFFF : band == 1 ? top : bottom);
                t.addVertex(x + place, y + from, 0);
                color(t, band == 0 ? top : band == 1 ? bottom : bottom & 0xFFFFFF);
                t.addVertex(x + place, y + to, 0);
            }
            t.draw();
        }
        end();
    }

    /** @return how much of a round corner is missing at the given distance from the edge */
    private static float cut(float distance, float r) {
        if (distance >= r) return 0;
        float side = r - distance;
        return r - (float) Math.sqrt(Math.max(0, r * r - side * side));
    }

    /**
     * Slanted stripes inside a rounded rectangle.
     *
     * @param period distance between two stripes, which are half as wide
     * @param offset how far they are moved to the right, 0..period
     */
    public static void stripes(float x, float y, float w, float h, float r, float period, float offset, int argb) {
        if (w <= 0 || h <= 0) return;
        r = Math.min(r, Math.min(w, h) / 2);
        int lines = (int) Math.ceil(h * 2);
        float line = h / lines;
        begin();
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        color(t, argb);
        for (int i = 0; i < lines; i++) {
            float top = i * line, middle = top + line / 2;
            float cut = cut(Math.min(middle, h - middle), r);
            float slant = h - middle;
            for (float start = offset - period * 2 - h; start < w; start += period) {
                float left = Math.max(cut, start + slant), right = Math.min(w - cut, start + slant + period / 2);
                if (left >= right) continue;
                t.addVertex(x + left, y + top + line, 0);
                t.addVertex(x + right, y + top + line, 0);
                t.addVertex(x + right, y + top, 0);
                t.addVertex(x + left, y + top, 0);
            }
        }
        t.draw();
        end();
    }

    /** @return hue, saturation and brightness, all 0..1 */
    public static float[] toHsv(int rgb) {
        float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), range = max - Math.min(r, Math.min(g, b));
        float hue = 0;
        if (range > 0) {
            if (max == r) hue = (g - b) / range;
            else if (max == g) hue = (b - r) / range + 2;
            else hue = (r - g) / range + 4;
            hue = (hue / 6 + 1) % 1;
        }
        return new float[] { hue, max == 0 ? 0 : range / max, max };
    }

    /** @return RGB without alpha */
    public static int hsv(float hue, float saturation, float brightness) {
        hue = (hue - (float) Math.floor(hue)) * 6;
        int result = 0;
        for (int i = 0; i < 3; i++) {
            // Red is strongest at 0, green at 2 and blue at 4.
            float distance = Math.abs(hue - i * 2);
            distance = Math.min(distance, 6 - distance);
            float pure = MathHelper.clamp_float(2 - distance, 0, 1);
            float value = brightness * (1 - saturation * (1 - pure));
            result = result << 8 | (int) (MathHelper.clamp_float(value, 0, 1) * 255);
        }
        return result;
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

    /** Same with round corners, up to 16 high. */
    public static void tiled(IIcon icon, float x, float y, float w, float h, float r, int rgb, float alpha) {
        r = Math.min(r, Math.min(w, h) / 2);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(770, 771, 1, 0);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        color(t, (int) (alpha * 255) << 24 | rgb & 0xFFFFFF);
        // In thin lines, of which those at the top and bottom are shorter.
        int lines = (int) Math.ceil(h * 2);
        float line = h / lines;
        for (int i = 0; i < lines; i++) {
            float top = i * line, middle = top + line / 2;
            float cut = cut(Math.min(middle, h - middle), r);
            double v0 = icon.getInterpolatedV(top), v1 = icon.getInterpolatedV(top + line);
            for (float tile = 0; tile < w; tile += 16) {
                float left = Math.max(cut, tile), right = Math.min(w - cut, tile + 16);
                if (left >= right) continue;
                double u0 = icon.getInterpolatedU(left - tile), u1 = icon.getInterpolatedU(right - tile);
                t.addVertexWithUV(x + left, y + top + line, 0, u0, v1);
                t.addVertexWithUV(x + right, y + top + line, 0, u1, v1);
                t.addVertexWithUV(x + right, y + top, 0, u1, v0);
                t.addVertexWithUV(x + left, y + top, 0, u0, v0);
            }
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

    private static final int POINTS = 4 * (CORNER_STEPS + 1 + EDGE_STEPS);

    private static void ring(float x, float y, float w, float h, float r, float inner, float outer, Fill fill,
        float innerAlpha, float outerAlpha) {
        begin();
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_QUAD_STRIP);
        for (int i = 0; i <= POINTS; i++) {
            point(t, i, x, y, w, h, r, inner, fill, innerAlpha);
            point(t, i, x, y, w, h, r, outer, fill, outerAlpha);
        }
        t.draw();
        end();
    }

    /** Like {@link #vertex}, but also with points along the edges. */
    private static void point(Tessellator t, int i, float x, float y, float w, float h, float r, float grow, Fill fill,
        float alpha) {
        r = Math.min(r, Math.min(w, h) / 2);
        int part = CORNER_STEPS + 1 + EDGE_STEPS;
        i %= POINTS;
        int corner = i / part, step = i % part;
        double angle = Math.PI / 2 * (corner + (double) Math.min(step, CORNER_STEPS) / CORNER_STEPS);
        float along = Math.max(0, step - CORNER_STEPS) / (EDGE_STEPS + 1f);
        // Sharp corners cannot shrink around their centre, so the centre moves inwards.
        float center = r - Math.min(0, r + grow);
        float cx = centerX(corner, x, w, center), cy = centerY(corner, y, h, center);
        if (along > 0) {
            int next = (corner + 1) % 4;
            cx += (centerX(next, x, w, center) - cx) * along;
            cy += (centerY(next, y, h, center) - cy) * along;
        }
        double radius = Math.max(0, r + grow);
        double px = cx + Math.cos(angle) * radius, py = cy + Math.sin(angle) * radius;
        float u = MathHelper.clamp_float((float) (px - x) / w, 0, 1);
        float v = MathHelper.clamp_float((float) (py - y) / h, 0, 1);
        color(t, fade(fill.at(u, v), alpha));
        t.addVertex(px, py, 0);
    }

    private static float centerX(int corner, float x, float w, float distance) {
        return corner == 0 || corner == 3 ? x + w - distance : x + distance;
    }

    private static float centerY(int corner, float y, float h, float distance) {
        return corner < 2 ? y + h - distance : y + distance;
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
