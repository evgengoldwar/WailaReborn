package wailareborn.client.render;

import net.minecraft.client.Minecraft;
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
                count == 1 ? null : shorten(count));
        } catch (Exception | LinkageError e) {
            Errors.report("icon of " + stack.getItem(), e);
        } finally {
            guard.restore();
        }
    }

    public static String shorten(int n) {
        if (n < 1000) return Integer.toString(n);
        if (n < 10000) return n / 1000 + "." + n % 1000 / 100 + "k";
        if (n < 1000000) return n / 1000 + "k";
        return n / 1000000 + "M";
    }
}
