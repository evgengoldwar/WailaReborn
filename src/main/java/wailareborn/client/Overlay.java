package wailareborn.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import wailareborn.Config;
import wailareborn.api.Element;
import wailareborn.client.render.Draw;
import wailareborn.client.render.ModelRenderer;
import wailareborn.mixins.early.AccessorPlayerControllerMP;

/** Lays out and draws the tooltip panel. */
final class Overlay {

    private static final int PADDING = 6;
    private static final int GAP = 7;
    private static final int TOOL_WIDTH = 22;
    /** Ticks to wait for the data of a target that looks like the previous one. */
    private static final int MAX_WAIT = 5;
    /** Leaves room for the shadow at the edge of the screen. */
    private static final int MARGIN = 4;

    /** Shown in the settings instead of the game. */
    private final boolean preview;

    /** What is looked at now, or null. */
    private Target target;
    /** What is drawn. Stays after the target is gone until the panel has faded out. */
    private Target shown;

    private int waited;
    private float visibility;
    private float width, height;
    /** Time since the target changed, 0..1. */
    private float appear;
    private int accent;
    private float mining;

    private String title;
    private int textWidth, textHeight;
    /** Place of the panel at full size, and how far it can move on the screen. */
    private float left, top, freeX, freeY, marginTop;

    /** Middle of the panel, if it is not where the settings say. */
    private float middleX, middleY;
    private boolean fixed;

    Overlay(boolean preview) {
        this.preview = preview;
    }

    void fixAt(float x, float y) {
        middleX = x;
        middleY = y;
        fixed = true;
    }

    boolean isVisible() {
        return shown != null;
    }

    float getLeft() {
        return left;
    }

    float getTop() {
        return top;
    }

    float getWidth() {
        return width * Config.scale;
    }

    float getHeight() {
        return height * Config.scale;
    }

    /** Value of {@link Config#anchorX} that puts the panel at the given position. */
    float anchorX(float left) {
        return freeX <= 0 ? 0.5f : MathHelper.clamp_float((left - MARGIN) / freeX, 0, 1);
    }

    /** Value of {@link Config#anchorY} that puts the panel at the given position. */
    float anchorY(float top) {
        return freeY <= 0 ? 0 : MathHelper.clamp_float((top - marginTop) / freeY, 0, 1);
    }

    void setTarget(Target next) {
        target = next;
        if (next == null) {
            waited = 0;
            return;
        }
        boolean moved = shown == null || !shown.key.equals(next.key);
        boolean sameLook = shown != null && shown.look.equals(next.look);
        if (moved && sameLook && waited < MAX_WAIT && next.isWaitingForServer()) {
            // Without its data the panel would shrink for a moment and grow again.
            waited++;
            return;
        }
        waited = 0;
        if (moved) {
            Animation.clear();
            mining = 0;
        }
        if (!sameLook) {
            appear = 0;
            if (shown == null || visibility < 0.05f) {
                // Nothing to morph from.
                width = 0;
                accent = next.accent;
            }
        }
        shown = next;
    }

    void draw(ScaledResolution resolution, float partial) {
        Animation.nextFrame();
        visibility = Animation.approach(visibility, target == null ? 0 : 1, target == null ? 16 : 12);
        if (target == null && visibility < 0.03f) {
            visibility = 0;
            shown = null;
        }
        if (shown == null) return;

        Theme theme = Theme.current();
        Target t = shown;
        appear = Animation.approach(appear, 1, 9);
        accent = Draw.mix(accent, t.accent, Config.animations ? Math.min(1, Animation.delta() * 12) : 1);

        layout(t, resolution);
        int model = Config.showModel ? Config.modelSize : 0;
        float alpha = visibility;
        float scale = Config.scale * (0.9f + 0.1f * visibility);
        // The panel grows from its middle.
        float left = this.left + width * (Config.scale - scale) / 2;
        float top = this.top + height * (Config.scale - scale) / 2;

        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        try {
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glTranslatef(left, top, 0);
            GL11.glScalef(scale, scale, 1);

            panel(theme, alpha);
            // Contents are cut at the edge of the panel while it is still growing.
            ModelRenderer.clip(resolution, left, top, width * scale, height * scale);

            float textX = PADDING;
            if (model > 0) {
                float middle = height / 2;
                Draw.radial(PADDING + model / 2f, middle, model * 0.62f, Draw.fade(0x58000000 | accent, alpha));
                model(t, PADDING + model / 2f, middle, model, alpha, partial);
                textX += model + GAP;
            }

            float slide = (1 - appear) * 6;
            float textAlpha = alpha * (0.25f + 0.75f * appear);
            float y = (height - textHeight) / 2;
            GL11.glPushMatrix();
            GL11.glTranslatef(textX + slide, y, 0);
            text(theme, t, title, textWidth, textAlpha);
            GL11.glPopMatrix();
            miningBar(alpha);
        } finally {
            ModelRenderer.endClip();
            GL11.glPopAttrib();
            GL11.glPopMatrix();
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    /** Measures the panel and finds its place. Has to be called once per frame. */
    void layout(Target t, ScaledResolution resolution) {
        title = trim(t.title);
        textWidth = Draw.font()
            .getStringWidth(title) + (t.tool == null ? 0 : TOOL_WIDTH + 4);
        textHeight = t.tool == null ? 10 : 12;
        for (Element element : t.tooltip.getElements()) {
            textWidth = Math.max(textWidth, element.getWidth());
            textHeight += element.getHeight();
        }
        if (Config.showModName) {
            textWidth = Math.max(
                textWidth,
                Draw.font()
                    .getStringWidth(t.modName));
            textHeight += 10;
        }

        int model = Config.showModel ? Config.modelSize : 0;
        float targetWidth = textWidth + PADDING * 2 + (model == 0 ? 0 : model + GAP);
        float targetHeight = Math.max(textHeight, model) + PADDING * 2;
        if (width == 0) {
            width = targetWidth;
            height = targetHeight;
        }
        width = Animation.approach(width, targetWidth, 18);
        height = Animation.approach(height, targetHeight, 18);

        marginTop = MARGIN;
        // Not in the settings, where the panel would jump while it is dragged across the limit.
        if (!preview && BossStatus.bossName != null && BossStatus.statusBarTime > 0 && Config.anchorY < 0.15f) {
            marginTop += 20;
        }
        freeX = resolution.getScaledWidth() - getWidth() - MARGIN * 2;
        freeY = resolution.getScaledHeight() - getHeight() - marginTop - MARGIN;
        left = MARGIN + freeX * Config.anchorX;
        top = marginTop + freeY * Config.anchorY;
        if (fixed) {
            left = middleX - getWidth() / 2;
            top = Math.max(MARGIN, middleY - getHeight() / 2);
        }
    }

    private void panel(Theme theme, float alpha) {
        Draw.glow(0, 0, width, height, theme.radius, 4, Draw.fade(0x60000000, alpha));
        Draw.rounded(0, 0, width, height, theme.radius, Draw.fade(theme.top, alpha), Draw.fade(theme.bottom, alpha));
        int color = theme.border == 0 ? 0xFF000000 | accent : theme.border;
        Draw.border(
            0,
            0,
            width,
            height,
            theme.radius,
            0.75f,
            Draw.fade(color, alpha),
            Draw.fade(Draw.mix(color, theme.bottom, 0.65f), alpha));
    }

    private void model(Target t, float x, float y, float size, float alpha, float partial) {
        // Models cannot be made transparent, so they grow and shrink instead.
        float grow = Config.animations ? overshoot(appear) * MathHelper.clamp_float(alpha * 1.3f - 0.3f, 0, 1) : 1;
        if (grow < 0.05f) return;
        // Every model is drawn in front of the previous depth values, such as those of the hotbar.
        GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
        if (t.entity != null) {
            ModelRenderer.entity(t.entity, x, y, size * grow, partial);
        } else {
            ModelRenderer.block(t.blocks, t.stack, x, y, size * grow, partial);
        }
        GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
    }

    private static void text(Theme theme, Target t, String title, int width, float alpha) {
        int y = 0;
        Draw.text(title, 0, t.tool == null ? 0 : 1, theme.title, alpha);
        if (t.tool != null) {
            int left = width - TOOL_WIDTH;
            if (alpha > 0.5f) HarvestTool.draw(t.tool, left, -1, 11);
            if (t.harvestable) {
                int green = Draw.fade(0xFF5BE06B, alpha);
                Draw.line(left + 13, 5, left + 15.7f, 8, 1.5f, green);
                Draw.line(left + 15, 8, left + 20, 2, 1.5f, green);
            } else {
                int red = Draw.fade(0xFFFF5F5F, alpha);
                Draw.line(left + 14, 2, left + 20, 8, 1.5f, red);
                Draw.line(left + 20, 2, left + 14, 8, 1.5f, red);
            }
        }
        y += t.tool == null ? 10 : 12;
        for (Element element : t.tooltip.getElements()) {
            element.draw(0, y, width, alpha);
            y += element.getHeight();
        }
        if (Config.showModName) {
            Draw.text(EnumChatFormatting.ITALIC + t.modName, 0, y + 1, theme.mod, alpha);
        }
    }

    private void miningBar(float alpha) {
        if (!Config.showBreakProgress || shown.blocks == null) return;
        float damage = preview ? Minecraft.getSystemTime() % 3000L / 3000f
            : ((AccessorPlayerControllerMP) Minecraft.getMinecraft().playerController).wailareborn$getBlockDamage();
        mining = Animation.approach(mining, target == null ? 0 : MathHelper.clamp_float(damage, 0, 1), 20);
        if (mining < 0.01f) return;
        float full = width - 8;
        Draw.rounded(4, height - 3.5f, full, 1.6f, 0.8f, Draw.fade(0x70000000, alpha));
        Draw.rounded(
            4,
            height - 3.5f,
            full * mining,
            1.6f,
            0.8f,
            Draw.fade(Draw.mix(0xFFFF6B5F, 0xFF5BE06B, mining), alpha));
    }

    private static String trim(String title) {
        if (Draw.font()
            .getStringWidth(title) <= 200) return title;
        return Draw.font()
            .trimStringToWidth(title, 194) + "...";
    }

    /** Eases out and goes slightly above 1 before settling. */
    private static float overshoot(float t) {
        float s = t - 1;
        return 1 + 2.2f * s * s * s + 1.2f * s * s;
    }
}
