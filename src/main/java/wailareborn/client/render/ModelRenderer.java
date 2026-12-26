package wailareborn.client.render;

import java.nio.FloatBuffer;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.ForgeHooksClient;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import wailareborn.Config;
import wailareborn.Errors;

/** Draws the real block or the living entity inside a square of the interface. */
public final class ModelRenderer {

    private static final float PITCH = 28f;

    /** Set while an entity is drawn here, so that its name tag can be suppressed. */
    public static boolean renderingEntity;

    private static final Set<Object> BROKEN = Collections.newSetFromMap(new WeakHashMap<>());

    private static final FloatBuffer AMBIENT = BufferUtils.createFloatBuffer(4);
    private static final FloatBuffer GUI_TRANSFORM = BufferUtils.createFloatBuffer(16);

    /** Set while a model is drawn for its colours, which must not depend on the moment. */
    public static boolean still;

    private ModelRenderer() {}

    /** @param x centre of the square, in the current coordinates */
    public static void block(IsolatedBlocks blocks, ItemStack fallback, float x, float y, float size, float partial) {
        Block target = blocks.parts.values()
            .iterator()
            .next().block;
        boolean drawn = false;
        if (!BROKEN.contains(target)) {
            GlGuard guard = new GlGuard();
            try {
                drawn = drawBlocks(blocks, x, y, size, partial);
            } catch (Exception | LinkageError e) {
                BROKEN.add(target);
                Errors.report("model of " + target.getUnlocalizedName(), e);
                GlGuard.resetTessellator();
            } finally {
                ForgeHooksClient.setRenderPass(-1);
                Tessellator.instance.setTranslation(0, 0, 0);
                guard.restore();
            }
        }
        if (!drawn && fallback != null) {
            float icon = size * 0.8f;
            Items.draw(fallback, x - icon / 2, y - icon / 2, icon, 1);
        }
    }

    private static boolean drawBlocks(IsolatedBlocks blocks, float x, float y, float size, float partial) {
        int minX = Integer.MAX_VALUE, minY = minX, minZ = minX;
        int maxX = Integer.MIN_VALUE, maxY = maxX, maxZ = maxX;
        boolean special = false;
        for (Map.Entry<ChunkCoordinates, IsolatedBlocks.Part> entry : blocks.parts.entrySet()) {
            ChunkCoordinates c = entry.getKey();
            if (!special) special = hasRenderer(entry.getValue());
            minX = Math.min(minX, c.posX);
            minY = Math.min(minY, c.posY);
            minZ = Math.min(minZ, c.posZ);
            maxX = Math.max(maxX, c.posX + 1);
            maxY = Math.max(maxY, c.posY + 1);
            maxZ = Math.max(maxZ, c.posZ + 1);
        }
        // Largest scale at which the spinning box stays inside the square.
        double diagonal = Math.hypot(maxX - minX, maxZ - minZ);
        double pitch = Math.toRadians(PITCH);
        double height = (maxY - minY) * Math.cos(pitch) + diagonal * Math.sin(pitch);
        float scale = (float) (size / Math.max(diagonal, height));
        double centerX = (minX + maxX) / 2.0, centerY = (minY + maxY) / 2.0, centerZ = (minZ + maxZ) / 2.0;

        boolean spin = !still && Config.animations && "spin".equals(Config.blockRotation);
        float yaw = spin ? (Minecraft.getSystemTime() % 12000L) * 360f / 12000f : 45f;

        position(x, y, scale);
        if (special) {
            // Storage Drawers disables normal correction when drawing items on the front of a drawer.
            // Move the GUI scale into the projection so scaling the preview cannot dim their lighting.
            GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, GUI_TRANSFORM);
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPushMatrix();
            GL11.glMultMatrix(GUI_TRANSFORM);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glLoadIdentity();
        }
        try {
            orient(PITCH);
            GL11.glRotatef(yaw, 0, 1, 0);
            boolean drawn = renderBlocks(blocks, centerX, centerY, centerZ);
            if (special) drawn |= renderTiles(blocks, centerX, centerY, centerZ, partial);
            return drawn;
        } finally {
            if (special) {
                GL11.glMatrixMode(GL11.GL_PROJECTION);
                GL11.glPopMatrix();
                GL11.glMatrixMode(GL11.GL_MODELVIEW);
            }
        }
    }

    private static boolean hasRenderer(IsolatedBlocks.Part part) {
        // The renderer of the beacon only draws the beam, which is 256 blocks high.
        return part.tile != null && !part.tile.isInvalid()
            && !(part.tile instanceof TileEntityBeacon)
            && TileEntityRendererDispatcher.instance.hasSpecialRenderer(part.tile);
    }

    private static boolean renderBlocks(IsolatedBlocks blocks, double centerX, double centerY, double centerZ) {
        boolean drawn = false;
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);
        RenderHelper.disableStandardItemLighting();
        GL11.glShadeModel(GL11.GL_SMOOTH);
        RenderBlocks renderer = new RenderBlocks(blocks);
        Tessellator t = Tessellator.instance;
        for (int pass = 0; pass < 2; pass++) {
            ForgeHooksClient.setRenderPass(pass);
            if (pass == 1) {
                GL11.glEnable(GL11.GL_BLEND);
                OpenGlHelper.glBlendFunc(770, 771, 1, 0);
            } else {
                GL11.glDisable(GL11.GL_BLEND);
            }
            t.startDrawingQuads();
            t.setTranslation(-centerX, -centerY, -centerZ);
            for (Map.Entry<ChunkCoordinates, IsolatedBlocks.Part> e : blocks.parts.entrySet()) {
                ChunkCoordinates c = e.getKey();
                Block block = e.getValue().block;
                if (block.canRenderInPass(pass)) {
                    drawn |= renderer.renderBlockByRenderType(block, c.posX, c.posY, c.posZ);
                }
            }
            t.draw();
            t.setTranslation(0, 0, 0);
        }
        return drawn;
    }

    private static boolean renderTiles(IsolatedBlocks blocks, double centerX, double centerY, double centerZ,
        float partial) {
        boolean drawn = false;
        TileEntityRendererDispatcher dispatcher = TileEntityRendererDispatcher.instance;
        for (Map.Entry<ChunkCoordinates, IsolatedBlocks.Part> e : blocks.parts.entrySet()) {
            IsolatedBlocks.Part part = e.getValue();
            if (!hasRenderer(part)) continue;
            ChunkCoordinates c = e.getKey();
            lighting(PITCH);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glColor4f(1, 1, 1, 1);
            for (int pass = 0; pass < 2; pass++) {
                if (!part.tile.shouldRenderInPass(pass)) continue;
                ForgeHooksClient.setRenderPass(pass);
                dispatcher.renderTileEntityAt(part.tile, c.posX - centerX, c.posY - centerY, c.posZ - centerZ, partial);
            }
            drawn = true;
        }
        return drawn;
    }

    /** Finds out the size of the model, which must not happen while another picture is drawn. */
    public static void measure(Entity entity, float partial) {
        EntityFit.of(entity, partial);
    }

    /** @return false if the entity cannot be drawn */
    public static boolean entity(Entity entity, float x, float y, float size, float partial) {
        if (BROKEN.contains(entity.getClass())) return false;
        float time = (Minecraft.getSystemTime() % 8000L) / 8000f * (float) Math.PI * 2;
        float sway = Config.animations && !still ? MathHelper.sin(time) : 0;
        EntityFit fit = EntityFit.of(entity, partial);
        if (fit == null) {
            // Hitboxes are often smaller than the model.
            float scale = size * Math.min(0.8f / Math.max(entity.height, 0.3f), 0.6f / Math.max(entity.width, 0.3f));
            return draw(entity, x, y, scale, sway, partial);
        }
        if (!still) fit.follow();
        float scale = fit.scale(size);
        return draw(entity, x - fit.middleX() * scale, y + fit.middleY() * scale, scale, sway, partial);
    }

    /**
     * @param x     where the middle of the hitbox is
     * @param scale pixels per block
     * @param sway  -1..1, how far it is turned to one side
     */
    static boolean draw(Entity entity, float x, float y, float scale, float sway, float partial) {
        Render render = RenderManager.instance.getEntityRenderObject(entity);
        if (render == null || BROKEN.contains(entity.getClass())) return false;
        float height = Math.max(entity.height, 0.3f);
        EntityHanging hanging = entity instanceof EntityHanging ? (EntityHanging) entity : null;
        // The leash would go across the whole tooltip.
        EntityLiving leashed = entity instanceof EntityLiving && ((EntityLiving) entity).getLeashed()
            ? (EntityLiving) entity
            : null;
        Entity holder = leashed == null ? null : leashed.getLeashedToEntity();

        float yaw = entity.rotationYaw, prevYaw = entity.prevRotationYaw;
        float pitch = entity.rotationPitch, prevPitch = entity.prevRotationPitch;
        float viewX = RenderManager.instance.playerViewX, viewY = RenderManager.instance.playerViewY;
        EntityLivingBase living = entity instanceof EntityLivingBase ? (EntityLivingBase) entity : null;
        float body = 0, prevBody = 0, head = 0, prevHead = 0;

        GlGuard guard = new GlGuard();
        renderingEntity = true;
        try {
            if (leashed != null) leashed.setLeashedToEntity(null, false);
            position(x, y, scale);
            orient(12f);
            lighting(12f);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glColor4f(1, 1, 1, 1);
            RenderManager.instance.playerViewX = 0;
            RenderManager.instance.playerViewY = 180;
            if (living != null) {
                body = living.renderYawOffset;
                prevBody = living.prevRenderYawOffset;
                head = living.rotationYawHead;
                prevHead = living.prevRotationYawHead;
                float bodyYaw = -28f + sway * 10f;
                living.renderYawOffset = living.prevRenderYawOffset = bodyYaw;
                living.rotationYawHead = living.prevRotationYawHead = bodyYaw + 14f + sway * 8f;
                entity.rotationYaw = entity.prevRotationYaw = bodyYaw;
                entity.rotationPitch = entity.prevRotationPitch = 0;
            } else {
                // Frames and paintings look away from their wall, turn them towards the viewer.
                float facing = hanging != null ? hanging.hangingDirection * 90f : 0;
                GL11.glRotatef(facing - 28f + sway * 10f, 0, 1, 0);
            }
            // Position of living entities is at their feet, of hanging ones in the middle, others have an offset.
            float feet = living != null ? -height / 2 : hanging != null ? 0 : -height / 2 + entity.yOffset;
            // Not through RenderManager.renderEntity, which would add a shadow and fire.
            render.doRender(entity, 0, feet, 0, 0, partial);
            return true;
        } catch (Exception | LinkageError e) {
            BROKEN.add(entity.getClass());
            Errors.report("model of " + entity.getClass(), e);
            GlGuard.resetTessellator();
            return false;
        } finally {
            renderingEntity = false;
            if (leashed != null) leashed.setLeashedToEntity(holder, false);
            entity.rotationYaw = yaw;
            entity.prevRotationYaw = prevYaw;
            entity.rotationPitch = pitch;
            entity.prevRotationPitch = prevPitch;
            if (living != null) {
                living.renderYawOffset = body;
                living.prevRenderYawOffset = prevBody;
                living.rotationYawHead = head;
                living.prevRotationYawHead = prevHead;
            }
            RenderManager.instance.playerViewX = viewX;
            RenderManager.instance.playerViewY = viewY;
            guard.restore();
        }
    }

    /** Limits drawing to a rectangle given in unscaled interface coordinates. */
    public static void clip(ScaledResolution resolution, float x, float y, float w, float h) {
        Minecraft mc = Minecraft.getMinecraft();
        int f = resolution.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(
            (int) (x * f),
            (int) (mc.displayHeight - (y + h) * f),
            Math.max(0, (int) Math.ceil(w * f)),
            Math.max(0, (int) Math.ceil(h * f)));
    }

    public static void endClip() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    /** The guard restores the previous model-view matrix even if a renderer throws. */
    private static void position(float x, float y, float scale) {
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 200);
        GL11.glScalef(scale, scale, scale);
    }

    /** Moves to a space with y up and z towards the viewer. */
    private static void orient(float pitch) {
        GL11.glScalef(1, -1, 1);
        GL11.glRotatef(pitch, 1, 0, 0);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(true);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_COLOR_MATERIAL);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
    }

    private static void lighting(float pitch) {
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        // In the interface y points down. Without turning it around the light would come from below.
        GL11.glScalef(1, -1, 1);
        GL11.glRotatef(pitch, 1, 0, 0);
        RenderHelper.enableStandardItemLighting();
        GL11.glPopMatrix();
        // A bit brighter than usual, so that the sides look like those of normal blocks.
        AMBIENT.clear();
        AMBIENT.put(0.5f)
            .put(0.5f)
            .put(0.5f)
            .put(1)
            .flip();
        GL11.glLightModel(GL11.GL_LIGHT_MODEL_AMBIENT, AMBIENT);
    }
}
