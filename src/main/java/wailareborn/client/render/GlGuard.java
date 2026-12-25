package wailareborn.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * Brings OpenGL back to the state of the 2D interface after foreign renderers, including ones that crashed halfway
 * and left matrices on the stack or the tessellator running.
 */
final class GlGuard {

    private final int depth = GL11.glGetInteger(GL11.GL_MODELVIEW_STACK_DEPTH);

    /** Stops a drawing that was interrupted by an exception. */
    static void resetTessellator() {
        try {
            Tessellator.instance.draw();
        } catch (IllegalStateException ignored) {
            // It was not drawing, which is the normal case.
        }
        Tessellator.instance.setTranslation(0, 0, 0);
    }

    void restore() {
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        for (int i = GL11.glGetInteger(GL11.GL_MODELVIEW_STACK_DEPTH); i > depth; i--) {
            GL11.glPopMatrix();
        }
        OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(true);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1f);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(770, 771, 1, 0);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glColor4f(1, 1, 1, 1);
    }
}
