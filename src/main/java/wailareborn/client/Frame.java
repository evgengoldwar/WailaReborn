package wailareborn.client;

import net.minecraft.client.Minecraft;

import wailareborn.Config;
import wailareborn.client.render.Draw;

/** Colours of the border and the background as chosen in the settings. Glides from one target to the next. */
final class Frame {

    private static final float TWO_PI = (float) Math.PI * 2;

    /** ARGB, opaque. */
    private int first, second;
    private boolean known;

    /** The next colours apply at once. */
    void reset() {
        known = false;
    }

    /** Call once per frame. */
    void update(Target target, Theme theme, int accent, float partial) {
        int a, b;
        switch (Config.borderMode) {
            case "texture":
                Palette palette = Palette.of(target, partial);
                a = palette == null ? accent : palette.first;
                b = palette == null ? Draw.mix(accent, theme.bottom, 0.65f) : palette.second;
                break;
            case "custom":
                a = Config.borderColor1;
                b = Config.borderColor2;
                break;
            case "rainbow":
                a = Draw.hsv(time(), 0.75f, 1);
                b = Draw.hsv(time() + 0.3f, 0.75f, 1);
                break;
            case "fire":
                a = 0xFFC83D;
                b = 0xE0301E;
                break;
            case "ice":
                a = 0xC9F4FF;
                b = 0x3A7BE0;
                break;
            case "gold":
                a = 0xFFE9A0;
                b = 0xA8701A;
                break;
            case "amethyst":
                a = 0xFF7AE0;
                b = 0x5A35E0;
                break;
            default:
                a = theme.border == 0 ? accent : theme.border;
                b = Draw.mix(a, theme.bottom, 0.65f);
        }
        a |= 0xFF000000;
        b |= 0xFF000000;
        float speed = known && Config.animations ? Math.min(1, Animation.delta() * 10) : 1;
        first = Draw.mix(first, a, speed);
        second = Draw.mix(second, b, speed);
        known = true;
    }

    int first() {
        return first;
    }

    int second() {
        return second;
    }

    float radius(Theme theme) {
        return Config.cornerRadius < 0 ? theme.radius : Config.cornerRadius;
    }

    Draw.Fill border(float alpha) {
        boolean rainbow = "rainbow".equals(Config.borderMode);
        // The themes are made for a border that gets darker towards the bottom.
        String direction = "theme".equals(Config.borderMode) ? "vertical" : Config.borderDirection;
        boolean around = "around".equals(direction);
        float time = time();
        return (u, v) -> {
            float place;
            if (around) {
                place = (float) Math.atan2(v - 0.5f, u - 0.5f) / TWO_PI + 1 - time;
            } else {
                place = "vertical".equals(direction) ? v : "horizontal".equals(direction) ? u : (u + v) / 2;
            }
            int color;
            if (rainbow) {
                color = 0xFF000000 | Draw.hsv(around ? place : place * 0.8f - time, 0.75f, 1);
            } else {
                // Back to the first colour at the end, or there would be an edge where the circle closes.
                if (around) place = 1 - Math.abs(2 * (place - (float) Math.floor(place)) - 1);
                color = Draw.mix(first, second, place);
            }
            return Draw.fade(color, alpha);
        };
    }

    Draw.Fill background(Theme theme, float alpha) {
        float tint = "theme".equals(Config.borderMode) ? 0 : Config.backgroundTint;
        float visible = alpha * Config.backgroundOpacity;
        return (u, v) -> {
            int plain = Draw.mix(theme.top, theme.bottom, v);
            int tinted = Draw.mix(plain, Draw.mix(first, second, (u + v) / 2), tint);
            return Draw.fade(plain & 0xFF000000 | tinted & 0xFFFFFF, visible);
        };
    }

    /** 0..1, over and over again. */
    private static float time() {
        return Config.animations ? Minecraft.getSystemTime() % 6000L / 6000f : 0;
    }
}
