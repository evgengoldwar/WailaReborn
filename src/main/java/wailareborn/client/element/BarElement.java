package wailareborn.client.element;

import net.minecraft.util.MathHelper;

import wailareborn.api.Element;
import wailareborn.client.Animation;
import wailareborn.client.Theme;
import wailareborn.client.render.Draw;

/** Progress bar that moves smoothly and, unless turned off, leaves a trail when it drops. */
public class BarElement extends Element {

    protected static final int HEIGHT = 11;

    private final String key;
    private final float progress;
    private final int rgb;
    private final String label;
    private boolean hasTrail = true;

    public BarElement(String key, float progress, int rgb, String label) {
        this.key = key;
        this.progress = Float.isNaN(progress) ? 0 : MathHelper.clamp_float(progress, 0, 1);
        this.rgb = rgb & 0xFFFFFF;
        this.label = label;
    }

    /** For values that drop all the time, where the trail would only distract. */
    public BarElement withoutTrail() {
        hasTrail = false;
        return this;
    }

    @Override
    public int getWidth() {
        return Math.max(
            90,
            label == null ? 0
                : Draw.font()
                    .getStringWidth(label) + 10);
    }

    @Override
    public int getHeight() {
        return HEIGHT + 2;
    }

    @Override
    public void draw(int x, int y, int width, float alpha) {
        y += 1;
        Draw.rounded(x, y, width, HEIGHT, 3, Draw.fade(0x90000000, alpha));
        float fast = Animation.smooth(key, progress, 14);
        float trail = Math.max(fast, Animation.smooth(key + ".trail", progress, 2.5f));
        if (hasTrail && trail - fast > 0.005f) {
            Draw.rounded(x + 1, y + 1, (width - 2) * trail, HEIGHT - 2, 2.5f, Draw.fade(0xB0FFFFFF, alpha));
        }
        if (fast > 0.004f) fill(x + 1, y + 1, (width - 2) * fast, HEIGHT - 2, alpha);
        Draw.border(x, y, width, HEIGHT, 3, 0.5f, Draw.fade(Theme.current().inset, alpha), 0);
        if (label != null) {
            int textX = x + (width - Draw.font()
                .getStringWidth(label)) / 2;
            // Bars are dark in every theme, so the text needs a shadow even where the theme has none.
            if (!Theme.current().shadow) Draw.text(label, textX + 0.6f, y + 2.6f, 0x101010, alpha * 0.75f);
            Draw.text(label, textX, y + 2, 0xFFFFFF, alpha);
        }
    }

    protected void fill(float x, float y, float width, float height, float alpha) {
        int color = 0xFF000000 | rgb;
        Draw.rounded(
            x,
            y,
            width,
            height,
            2.5f,
            Draw.fade(Draw.mix(color, 0xFFFFFFFF, 0.25f), alpha),
            Draw.fade(Draw.mix(color, 0xFF000000, 0.3f), alpha));
    }
}
