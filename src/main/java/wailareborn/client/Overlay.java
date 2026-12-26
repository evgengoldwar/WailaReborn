package wailareborn.client;

import java.util.Collections;
import java.util.List;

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
    private static final int TOOL_WIDTH = 14;
    /** Ticks to wait for the data of a target that looks like the previous one. */
    private static final int MAX_WAIT = 5;
    /** Leaves room for the shadow at the edge of the screen. */
    private static final int MARGIN = 4;
    /** Height of the line below the title with the space around it. */
    private static final int SEPARATOR = 6;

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
    private final Frame frame = new Frame();
    private List<Element> elements = Collections.emptyList();

    private String title;
    private int textWidth, textHeight;
    /** Space on screen, excluding the boss bar or the controls around the preview. */
    private float marginLeft, marginTop, availableWidth, availableHeight;
    /** Place of the panel at its fitted size, and how far it can move on the screen. */
    private float left, top, freeX, freeY, fittedScale;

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

    /** Appears again, to see a changed animation. */
    void replay() {
        visibility = 0;
        appear = 0;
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
        return width * fittedScale;
    }

    float getHeight() {
        return height * fittedScale;
    }

    /** Value of {@link Config#anchorX} that puts the panel at the given position. */
    float anchorX(float left) {
        return freeX < 1 ? Config.anchorX : MathHelper.clamp_float((left - marginLeft) / freeX, 0, 1);
    }

    /** Value of {@link Config#anchorY} that puts the panel at the given position. */
    float anchorY(float top) {
        return freeY < 1 ? Config.anchorY : MathHelper.clamp_float((top - marginTop) / freeY, 0, 1);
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
                frame.reset();
            }
        }
        shown = next;
    }

    void draw(ScaledResolution resolution, float partial) {
        Animation.nextFrame();
        visibility = Animation
            .approach(visibility, target == null ? 0 : 1, (target == null ? 16 : 12) * Config.animationSpeed);
        if (target == null && visibility < 0.03f) {
            visibility = 0;
            shown = null;
        }
        if (shown == null) return;

        Theme theme = Theme.current();
        Target t = shown;
        appear = Animation.approach(appear, 1, 9 * Config.animationSpeed);
        accent = Draw.mix(accent, t.accent, Config.animations ? Math.min(1, Animation.delta() * 12) : 1);

        frame.update(t, theme, accent, partial);
        layout(t, resolution);
        int model = Config.showModel ? Config.modelSize : 0;
        float alpha = visibility;
        float grow = 1, moveX = 0, moveY = 0;
        // Part of the height that is already unfolded.
        float open = 1;
        float hidden = 1 - visibility;
        switch (Config.appearance) {
            case "fade":
                break;
            case "slide":
                moveX = (this.left + getWidth() / 2 > resolution.getScaledWidth() * 0.51f ? 60 : -60) * hidden;
                break;
            case "drop":
                moveY = (this.top + getHeight() / 2 > resolution.getScaledHeight() / 2f ? 30 : -30) * hidden;
                break;
            case "unfold":
                open = visibility;
                alpha = Math.min(1, visibility * 2);
                break;
            case "bounce":
                grow = Math.max(0.05f, overshoot(visibility));
                break;
            default:
                grow = 0.9f + 0.1f * visibility;
        }
        // Grow from the middle. Bounce and slide must stay inside the same area as the resting panel.
        float scale = Math.min(fittedScale * grow, maxScale());
        float left = marginLeft + MathHelper.clamp_float(
            this.left - marginLeft + moveX + width * (fittedScale - scale) / 2,
            0,
            Math.max(0, availableWidth - width * scale));
        float top = marginTop + MathHelper.clamp_float(
            this.top - marginTop + moveY + height * (fittedScale - scale) / 2,
            0,
            Math.max(0, availableHeight - height * scale));
        float openTop = height * (1 - open) / 2, openHeight = height * open;

        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        try {
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glTranslatef(left, top, 0);
            GL11.glScalef(scale, scale, 1);

            panel(theme, openTop, openHeight, alpha);
            // Contents are cut at the edge of the panel while it is still growing.
            ModelRenderer.clip(resolution, left, top + openTop * scale, width * scale, openHeight * scale);

            float textX = PADDING;
            if (model > 0) {
                float middle = height / 2;
                Draw.radial(PADDING + model / 2f, middle, model * 0.62f, Draw.fade(0x58000000 | accent, alpha));
                if (Config.modelFrame) modelFrame(PADDING, middle - model / 2f, model, alpha);
                model(t, PADDING + model / 2f, middle, model, alpha, partial);
                textX += model + GAP;
            }

            float y = (height - textHeight) / 2;
            GL11.glPushMatrix();
            GL11.glTranslatef(textX, y, 0);
            text(theme, t, alpha);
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
        bounds(resolution);
        int model = Config.showModel ? Config.modelSize : 0;
        int sides = PADDING * 2 + (model == 0 ? 0 : model + GAP);
        // Reflow large inventories before shrinking the entire panel, keeping normal-sized text where possible.
        int rowWidth = Math.max(1, (int) (availableWidth / Math.min(1, Config.scale)) - sides);
        title = trim(t.title);
        textWidth = Draw.font()
            .getStringWidth(title) + (t.tool == null ? 0 : TOOL_WIDTH + 4);
        textHeight = t.tool == null ? 10 : 12;
        elements = t.tooltip.getElements();
        if (hasSeparator()) textHeight += SEPARATOR;
        for (Element element : elements) {
            element.fitWidth(rowWidth);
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

        float targetWidth = textWidth + sides;
        float targetHeight = Math.max(textHeight, model) + PADDING * 2;
        if (width == 0) {
            width = targetWidth;
            height = targetHeight;
        }
        width = Animation.approach(width, targetWidth, 18);
        height = Animation.approach(height, targetHeight, 18);

        // Fit the animated dimensions, including when a large panel is still shrinking after a target change.
        fittedScale = Math.min(Config.scale, maxScale());
        freeX = Math.max(0, availableWidth - getWidth());
        freeY = Math.max(0, availableHeight - getHeight());
        left = marginLeft + freeX * (fixed ? 0.5f : Config.anchorX);
        top = marginTop + freeY * (fixed ? 0.5f : Config.anchorY);
    }

    private float maxScale() {
        return Math.min(availableWidth / width, availableHeight / height);
    }

    private void bounds(ScaledResolution resolution) {
        int screenWidth = resolution.getScaledWidth(), screenHeight = resolution.getScaledHeight();
        marginLeft = MARGIN;
        marginTop = MARGIN;
        // Not in the settings, where the panel would jump while it is dragged across the limit.
        if (!preview && BossStatus.bossName != null && BossStatus.statusBarTime > 0 && Config.anchorY < 0.15f) {
            marginTop += 20;
        }
        if (fixed) {
            // The row editor centres the preview between its sidebar and the right edge, above the hints.
            marginLeft = Math.max(MARGIN, middleX * 2 - screenWidth + MARGIN);
            marginTop = Math.max(MARGIN, middleY * 2 - screenHeight + MARGIN);
        }
        availableWidth = Math.max(1, fixed ? 2 * (middleX - marginLeft) : screenWidth - marginLeft - MARGIN);
        availableHeight = Math.max(1, fixed ? 2 * (middleY - marginTop) : screenHeight - marginTop - MARGIN);
    }

    private boolean hasSeparator() {
        return Config.separator && (Config.showModName || !elements.isEmpty());
    }

    private void panel(Theme theme, float y, float h, float alpha) {
        if (h < 1) return;
        float radius = frame.radius(theme);
        Draw.glow(0, y, width, h, radius, 4, Draw.fade(0x60000000, alpha * Config.backgroundOpacity));
        Draw.glow(0, y, width, h, radius, Config.borderGlow, frame.border(alpha * 0.45f));
        Draw.rounded(0, y, width, h, radius, frame.background(theme, alpha));
        Draw.border(0, y, width, h, radius, Config.borderWidth, frame.border(alpha));
    }

    private void modelFrame(float x, float y, float size, float alpha) {
        float radius = Math.min(4, frame.radius(Theme.current()));
        Draw.rounded(x, y, size, size, radius, Draw.fade(0x30000000, alpha));
        Draw.border(x, y, size, size, radius, 0.6f, frame.border(alpha * 0.8f));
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

    private void text(Theme theme, Target t, float alpha) {
        int width = textWidth, lines = elements.size() + 2, line = 0;
        int y = 0;
        float title = begin(line++, lines);
        Draw.text(this.title, 0, t.tool == null ? 0 : 1, theme.title, alpha * title);
        end();
        if (t.tool != null) {
            int left = width - TOOL_WIDTH;
            if (alpha > 0.5f) HarvestTool.draw(t.tool, left, -1, 12);
            // The dark lines below keep the mark readable on top of the icon.
            mark(t.harvestable, left + 7.5f, 6, 2.4f, Draw.fade(0xE0101010, alpha));
            mark(t.harvestable, left + 7.5f, 6, 1.1f, Draw.fade(t.harvestable ? 0xFF5BE06B : 0xFFFF5F5F, alpha));
        }
        y += t.tool == null ? 10 : 12;
        if (hasSeparator()) {
            Draw.strip(
                0,
                y + 1.5f,
                width * (0.4f + 0.6f * appear),
                0.8f,
                frame.first() & 0xFFFFFF,
                Draw.fade(frame.first(), alpha),
                Draw.fade(frame.second(), alpha),
                frame.second() & 0xFFFFFF);
            y += SEPARATOR;
        }
        for (Element element : elements) {
            float part = begin(line++, lines);
            element.draw(0, y, width, alpha * part);
            end();
            y += element.getHeight();
        }
        if (Config.showModName) {
            float part = begin(line, lines);
            Draw.text(EnumChatFormatting.ITALIC + t.modName, 0, y + 1, theme.mod, alpha * part);
            end();
        }
    }

    /** Small check mark or cross in the corner of the tool. */
    private static void mark(boolean check, float x, float y, float thickness, int color) {
        if (check) {
            Draw.line(x, y + 2.5f, x + 2, y + 4.5f, thickness, color);
            Draw.line(x + 1.6f, y + 4.5f, x + 5.5f, y + 0.5f, thickness, color);
        } else {
            Draw.line(x + 0.8f, y + 0.5f, x + 5, y + 4.7f, thickness, color);
            Draw.line(x + 5, y + 0.5f, x + 0.8f, y + 4.7f, thickness, color);
        }
    }

    /**
     * Moves one line of the text to where it is in the animation after a change of the target.
     *
     * @return opacity of the line
     */
    private float begin(int line, int lines) {
        float part = appear, distance = 0;
        switch (Config.contentAnimation) {
            case "none":
                part = 1;
                break;
            case "fade":
                break;
            case "cascade":
                // Each line starts a bit later than the one above.
                part = MathHelper.clamp_float(appear * (1 + 0.4f * lines) - 0.4f * line, 0, 1);
                distance = 14;
                break;
            default:
                distance = 6;
        }
        GL11.glPushMatrix();
        GL11.glTranslatef((1 - part) * distance, 0, 0);
        return "cascade".equals(Config.contentAnimation) ? part : 0.25f + 0.75f * part;
    }

    private static void end() {
        GL11.glPopMatrix();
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
