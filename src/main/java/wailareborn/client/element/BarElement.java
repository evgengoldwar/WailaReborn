package wailareborn.client.element;

import net.minecraft.client.Minecraft;
import net.minecraft.util.MathHelper;

import wailareborn.BarStyle;
import wailareborn.Config;
import wailareborn.api.Element;
import wailareborn.client.Animation;
import wailareborn.client.Theme;
import wailareborn.client.render.Draw;

/**
 * Progress bar that moves smoothly and, unless turned off, leaves a trail when it drops. How it looks is up to the
 * settings.
 */
public class BarElement extends Element {

    private static final int TEXT_HEIGHT = 9;
    /** Distance of the text from the ends of the bar. */
    private static final int TEXT_MARGIN = 8;
    private static final int WHITE = 0xFFFFFFFF, BLACK = 0xFF000000;

    private final String key;
    private final float progress;
    private final int rgb;
    private final String label;
    private boolean hasTrail = true;
    /** Null for that of the settings. */
    private BarStyle fixedStyle;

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

    /** Ignores the settings of this kind of bar. */
    public BarElement withStyle(BarStyle style) {
        fixedStyle = style;
        return this;
    }

    private BarStyle style() {
        return fixedStyle == null ? BarStyle.of(key) : fixedStyle;
    }

    private boolean showsLabel(BarStyle style) {
        return label != null && style.hasLabel();
    }

    /** Height of the bar itself. Only a line is not behind the text. */
    private static float barHeight(BarStyle style) {
        return style.style.equals("line") ? Math.max(2, style.height / 4f) : style.height;
    }

    /** @return height of everything without the space around it */
    private int innerHeight(BarStyle style) {
        int bar = (int) Math.ceil(barHeight(style));
        if (!showsLabel(style)) return bar;
        return style.style.equals("line") ? TEXT_HEIGHT + bar : Math.max(TEXT_HEIGHT, bar);
    }

    @Override
    public int getWidth() {
        return Math.max(
            90,
            showsLabel(style()) ? Draw.font()
                .getStringWidth(label) + TEXT_MARGIN * 2 : 0);
    }

    @Override
    public int getHeight() {
        return innerHeight(style()) + 2;
    }

    @Override
    public void draw(int x, int y, int width, float alpha) {
        y += 1;
        BarStyle style = style();
        boolean line = style.style.equals("line"), pixel = style.style.equals("pixel");
        int total = innerHeight(style);
        float height = barHeight(style);
        float top = line ? y + total - height : y + (total - height) / 2;
        float radius = pixel ? 0 : Math.min(height / 2, style.radius >= 0 ? style.radius : line ? height : 3);

        Draw.rounded(x, top, width, height, radius, Draw.fade((int) (style.background * 255) << 24, alpha));
        float fast = Animation.smooth(key, progress, 14);
        float trail = Math.max(fast, Animation.smooth(key + ".trail", progress, 2.5f));
        float border = line ? 0 : 1;
        float left = x + border, inside = width - border * 2, innerTop = top + border, inner = height - border * 2;
        float innerRadius = Math.max(0, radius - 0.5f);
        if (hasTrail && trail - fast > 0.005f) {
            Draw.rounded(left, innerTop, inside * trail, inner, innerRadius, Draw.fade(0xB0FFFFFF, alpha));
        }
        if (fast > 0.004f) fill(style, left, innerTop, inside, inner, innerRadius, fast, alpha);
        if (pixel) {
            Draw.border(x, top, width, height, 0, 1, Draw.fade(BLACK, alpha), Draw.fade(BLACK, alpha));
        } else if (!line) {
            Draw.border(x, top, width, height, radius, 0.5f, Draw.fade(Theme.current().inset, alpha), 0);
        }
        if (showsLabel(style)) text(style, x, line ? y : y + (total - 7) / 2, width, line, alpha);
    }

    private void text(BarStyle style, int x, int y, int width, boolean line, float alpha) {
        int free = width - Draw.font()
            .getStringWidth(label);
        // Without a bar behind it there is no need for space at the ends.
        int margin = line ? 0 : TEXT_MARGIN;
        int textX = x + (style.label.equals("left") ? margin : style.label.equals("right") ? free - margin : free / 2);
        // A line and a bar without a background leave the text on the background of the tooltip.
        if (line || style.background < 0.3f && !Theme.current().shadow) {
            Draw.text(label, textX, y, Theme.current().title, alpha);
            return;
        }
        // Bars are dark in every theme, so the text needs a shadow even where the theme has none.
        if (!Theme.current().shadow) Draw.text(label, textX + 0.6f, y + 0.6f, 0x101010, alpha * 0.75f);
        Draw.text(label, textX, y, 0xFFFFFF, alpha);
    }

    /** @param width of the whole bar, of which only a part is filled */
    private void fill(BarStyle style, float x, float y, float width, float height, float radius, float part,
        float alpha) {
        float filled = width * part;
        float time = Config.animations ? Minecraft.getSystemTime() % 1000000L / 1000f : 0;
        if (style.style.equals("neon")) {
            Draw.glow(
                x,
                y,
                filled,
                height,
                radius,
                3,
                (u, v) -> Draw.fade(color(style, u * part, part, time), alpha * 0.55f));
        }
        boolean textured = style.colors.equals("auto") && texture(x, y, filled, height, radius, alpha);
        if (!textured && style.style.equals("pixel")) {
            // Two flat halves instead of a smooth change.
            Draw.columns(x, y, filled, height / 2, 0, (u, v) -> {
                int color = color(style, u * part, part, time);
                return Draw.fade(Draw.mix(color, WHITE, 0.25f), alpha);
            });
            Draw.columns(x, y + height / 2, filled, height / 2, 0, (u, v) -> {
                int color = color(style, u * part, part, time);
                return Draw.fade(Draw.mix(color, BLACK, 0.25f), alpha);
            });
        } else if (!textured) {
            Draw.columns(
                x,
                y,
                filled,
                height,
                radius,
                (u, v) -> Draw.fade(shade(style.style, color(style, u * part, part, time), v), alpha));
        }

        switch (style.style) {
            case "segments":
                // At the same places however full the bar is.
                int count = Math.max(4, Math.round(width / 9));
                for (int i = 1; i < count; i++) {
                    float left = width * i / count - 0.5f;
                    if (left < filled) {
                        Draw.rounded(x + left, y, Math.min(1, filled - left), height, 0, Draw.fade(0xB0000000, alpha));
                    }
                }
                break;
            case "stripes":
                Draw.stripes(x, y, filled, height, radius, 10, time * 8 % 10, Draw.fade(0x38FFFFFF, alpha));
                break;
            case "wave":
                Draw.columns(x, y, filled, height, radius, (u, v) -> {
                    float light = MathHelper.sin(u * filled * 0.13f - time * 4);
                    return Draw.fade((int) (Math.max(0, light) * 0.45f * 255) << 24 | 0xFFFFFF, alpha);
                });
                break;
            default:
        }
    }

    /**
     * @param place  0..1 along the whole bar
     * @param filled how full it is, 0..1
     */
    private int color(BarStyle style, float place, float filled, float time) {
        int color;
        switch (style.colors) {
            case "custom":
                color = style.color1;
                break;
            case "gradient":
                color = Draw.mix(style.color1, style.color2, place);
                break;
            case "level":
                color = Draw.mix(style.color1, style.color2, filled);
                break;
            case "rainbow":
                color = Draw.hsv(place - time * 0.15f, 0.75f, 1);
                break;
            default:
                color = rgb;
        }
        return BLACK | color;
    }

    /** Light from above, stronger in some styles. */
    private static int shade(String style, int color, float v) {
        switch (style) {
            case "flat":
            case "line":
                return color;
            case "neon":
                return Draw.mix(Draw.mix(color, WHITE, 0.5f), color, v);
            default:
                return v < 0.5f ? Draw.mix(color, WHITE, 0.25f - v * 0.5f) : Draw.mix(color, BLACK, (v - 0.5f) * 0.6f);
        }
    }

    /**
     * Draws something else than a colour as long as the player did not choose any colours.
     *
     * @return false if there is nothing else
     */
    protected boolean texture(float x, float y, float width, float height, float radius, float alpha) {
        return false;
    }
}
