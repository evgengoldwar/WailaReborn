package wailareborn.client;

import java.nio.ByteBuffer;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.entity.EntityLivingBase;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import wailareborn.Errors;
import wailareborn.client.render.Draw;
import wailareborn.client.render.ModelRenderer;

/**
 * The two main colours of a block or mob. They are read from a small invisible picture of its model, because many mods
 * draw their blocks without a normal texture.
 */
final class Palette {

    private static final int SIZE = 32;
    /** Machines change their look and some tile entities get their data late. */
    private static final long MAX_AGE = 3000;
    private static final int MAX_ENTRIES = 200;
    private static final int HUES = 24;
    /** Same value in OpenGL 3.0 and in the extensions that came before. */
    private static final int GL_FRAMEBUFFER_BINDING = 0x8CA6;

    private static final Map<String, Palette> CACHE = new LinkedHashMap<String, Palette>(16, 0.75f, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Palette> eldest) {
            return size() > MAX_ENTRIES;
        }
    };
    private static Framebuffer buffer;
    private static ByteBuffer pixels;
    private static boolean broken;

    /** RGB. */
    final int first, second;
    private final long time = System.currentTimeMillis();

    private Palette(int first, int second) {
        this.first = first;
        this.second = second;
    }

    /** @return null if the colours cannot be found out */
    static Palette of(Target target, float partial) {
        Palette known = CACHE.get(target.look);
        if (known != null) {
            boolean red = target.entity instanceof EntityLivingBase && ((EntityLivingBase) target.entity).hurtTime > 0;
            if (red || System.currentTimeMillis() - known.time < MAX_AGE) return known;
        }
        if (broken || !OpenGlHelper.isFramebufferEnabled()) return null;
        try {
            picture(target, partial);
        } catch (Exception | LinkageError e) {
            broken = true;
            Errors.report("colours of " + target.look, e);
            return null;
        }
        Palette palette = analyze();
        CACHE.put(target.look, palette);
        return palette;
    }

    /** Draws the model into our own buffer and reads the result. */
    private static void picture(Target target, float partial) {
        int before = GL11.glGetInteger(GL_FRAMEBUFFER_BINDING);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glOrtho(0, SIZE, SIZE, 0, 1000, 3000);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glTranslatef(0, 0, -2000);
        ModelRenderer.still = true;
        try {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDepthMask(true);
            GL11.glColorMask(true, true, true, true);
            if (buffer == null) {
                buffer = new Framebuffer(SIZE, SIZE, true);
                buffer.setFramebufferColor(0, 0, 0, 0);
                pixels = BufferUtils.createByteBuffer(SIZE * SIZE * 4);
            }
            buffer.framebufferClear();
            buffer.bindFramebuffer(true);
            float middle = SIZE / 2f, size = SIZE - 2;
            if (target.entity != null) {
                ModelRenderer.entity(target.entity, middle, middle, size, partial);
            } else {
                ModelRenderer.block(target.blocks, target.stack, middle, middle, size, partial);
            }
            pixels.clear();
            GL11.glReadPixels(0, 0, SIZE, SIZE, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        } finally {
            ModelRenderer.still = false;
            OpenGlHelper.func_153171_g(OpenGlHelper.field_153198_e, before);
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static Palette analyze() {
        // Weight, red, green and blue for every range of hues.
        float[][] hues = new float[HUES][4];
        float[] all = new float[4];
        float colorful = 0;
        for (int i = 0; i < SIZE * SIZE; i++) {
            int alpha = pixels.get(i * 4 + 3) & 255;
            if (alpha < 40) continue;
            int r = channel(i * 4, alpha), g = channel(i * 4 + 1, alpha), b = channel(i * 4 + 2, alpha);
            add(all, 1, r, g, b);
            float[] hsv = Draw.toHsv(r << 16 | g << 8 | b);
            if (hsv[1] < 0.15f || hsv[2] < 0.12f) continue;
            float weight = hsv[1] * hsv[2];
            colorful += weight;
            add(hues[(int) (hsv[0] * HUES) % HUES], weight, r, g, b);
        }
        if (all[0] == 0) return new Palette(0xC8CCD8, 0x5B6275);

        float[] average = Draw.toHsv(rgb(all));
        // Slightly cold like polished stone if there is no colour at all.
        int silver = average[1] < 0.03f ? Draw.hsv(0.62f, 0.07f, 0.85f)
            : Draw.hsv(average[0], Math.min(0.3f, average[1]), 0.85f);
        if (colorful < all[0] * 0.04f) return new Palette(silver, Draw.mix(silver, 0x15171F, 0.65f));

        int best = strongest(hues, -1);
        int first = vivid(around(hues, best));
        int other = strongest(hues, best);
        if (other >= 0 && around(hues, other)[0] > around(hues, best)[0] * 0.15f) {
            return new Palette(first, vivid(around(hues, other)));
        }
        if (colorful < all[0] * 0.12f) return new Palette(first, silver);
        float[] hsv = Draw.toHsv(first);
        return new Palette(first, Draw.hsv(hsv[0] + 0.07f, hsv[1], hsv[2] * 0.6f));
    }

    /** Transparent pixels were mixed with black, this takes the black out again. */
    private static int channel(int index, int alpha) {
        return Math.min(255, (pixels.get(index) & 255) * 255 / alpha);
    }

    private static void add(float[] sum, float weight, float r, float g, float b) {
        sum[0] += weight;
        sum[1] += r * weight;
        sum[2] += g * weight;
        sum[3] += b * weight;
    }

    private static int rgb(float[] sum) {
        return (int) (sum[1] / sum[0]) << 16 | (int) (sum[2] / sum[0]) << 8 | (int) (sum[3] / sum[0]);
    }

    /** @param except hue that the result must be clearly different from, or -1 */
    private static int strongest(float[][] hues, int except) {
        int best = -1;
        float weight = 0;
        for (int i = 0; i < HUES; i++) {
            int distance = Math.abs(i - except);
            if (except >= 0 && Math.min(distance, HUES - distance) < 3) continue;
            float next = around(hues, i)[0];
            if (next > weight) {
                weight = next;
                best = i;
            }
        }
        return best;
    }

    /** Sum of a range and its neighbours, so that a colour between two ranges is not split. */
    private static float[] around(float[][] hues, int index) {
        float[] sum = new float[4];
        for (int i = -1; i <= 1; i++) {
            float[] part = hues[(index + i + HUES) % HUES];
            for (int j = 0; j < 4; j++) sum[j] += part[j];
        }
        return sum;
    }

    private static int vivid(float[] sum) {
        float[] hsv = Draw.toHsv(rgb(sum));
        return Draw.hsv(hsv[0], Math.min(1, hsv[1] * 1.2f), Math.max(0.8f, hsv[2]));
    }
}
