package wailareborn.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.ItemStack;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import wailareborn.Errors;

public final class Items {

    private Items() {}

    /** Draws an item icon. The count is drawn when it is not 1. */
    public static void draw(ItemStack stack, float x, float y, float size, int count) {
        Minecraft mc = Minecraft.getMinecraft();
        RenderItem renderer = RenderItem.getInstance();
        GlGuard guard = new GlGuard();
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0);
        GL11.glScalef(size / 16, size / 16, 1);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        RenderHelper.enableGUIStandardItemLighting();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        try {
            renderer.renderItemAndEffectIntoGUI(mc.fontRenderer, mc.getTextureManager(), stack, 0, 0);
            renderer.renderItemOverlayIntoGUI(
                mc.fontRenderer,
                mc.getTextureManager(),
                stack,
                0,
                0,
                // With null the game would write the stack size, which can differ from the count.
                count == 1 || count > 64 ? "" : Integer.toString(count));
            if (count > 64) smallCount(mc.fontRenderer, shorten(count));
        } catch (Exception | LinkageError e) {
            Errors.report("icon of " + stack.getItem(), e);
        } finally {
            guard.restore();
        }
    }

    /** Runs drawing code of another mod at a position and cleans up after it. */
    public static void guarded(String source, float x, float y, Runnable drawing) {
        GlGuard guard = new GlGuard();
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0);
        try {
            drawing.run();
        } catch (Exception | LinkageError e) {
            Errors.report(source, e);
            GlGuard.resetTessellator();
        } finally {
            guard.restore();
        }
    }

    /** Half the usual size, like in the terminals of Applied Energistics, so that large numbers fit into a slot. */
    private static void smallCount(FontRenderer font, String text) {
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glScalef(0.5f, 0.5f, 1);
        font.drawStringWithShadow(text, 32 - font.getStringWidth(text), 23, 0xFFFFFF);
    }

    /** At most four characters. Rounds down, so that there is never less than shown. */
    private static String shorten(int n) {
        if (n < 10000) return Integer.toString(n);
        if (n < 1000000) return n / 1000 + "K";
        if (n < 10000000) return n / 1000000 + "." + n % 1000000 / 100000 + "M";
        if (n < 1000000000) return n / 1000000 + "M";
        return n / 1000000000 + "." + n % 1000000000 / 100000000 + "G";
    }
}
