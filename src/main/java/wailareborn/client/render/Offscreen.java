package wailareborn.client.render;

import java.nio.ByteBuffer;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.Framebuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/** Small invisible picture that can be drawn and read back in the middle of a frame. */
public final class Offscreen {

    /** Same value in OpenGL 3.0 and in the extensions that came before. */
    private static final int GL_FRAMEBUFFER_BINDING = 0x8CA6;

    private final int size;
    private Framebuffer buffer;
    private ByteBuffer pixels;

    /** @param size width and height, one unit of the interface is one pixel */
    public Offscreen(int size) {
        this.size = size;
    }

    public static boolean isSupported() {
        return OpenGlHelper.isFramebufferEnabled();
    }

    /** @return RGBA from bottom to top. The same buffer is used again by the next call. */
    public ByteBuffer draw(Runnable drawing) {
        int before = GL11.glGetInteger(GL_FRAMEBUFFER_BINDING);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glOrtho(0, size, size, 0, 1000, 3000);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glTranslatef(0, 0, -2000);
        try {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDepthMask(true);
            GL11.glColorMask(true, true, true, true);
            if (buffer == null) {
                buffer = new Framebuffer(size, size, true);
                buffer.setFramebufferColor(0, 0, 0, 0);
                pixels = BufferUtils.createByteBuffer(size * size * 4);
            }
            buffer.framebufferClear();
            buffer.bindFramebuffer(true);
            drawing.run();
            pixels.clear();
            GL11.glReadPixels(0, 0, size, size, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
            return pixels;
        } finally {
            OpenGlHelper.func_153171_g(OpenGlHelper.field_153198_e, before);
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
