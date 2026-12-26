package wailareborn.client;

import wailareborn.Config;

/** Colours are ARGB. A border of 0 means that the border takes the accent colour of the target. */
public enum Theme {

    DARK(0xE61B1D26, 0xE6101118, 0, 0xFFFFFF, 0xA9AFC0, 0x7D9BFF, 0x40FFFFFF, 5f, true),
    VANILLA(0xF0100010, 0xF0100010, 0xFF5000FF, 0xFFFFFF, 0xAAAAAA, 0x5555FF, 0x30FFFFFF, 2f, true),
    LIGHT(0xF2FAFBFF, 0xF2E3E7F1, 0, 0x20242F, 0x5B6275, 0x3E5BD6, 0x28000000, 5f, false),
    NEON(0xD8140A2A, 0xD8061B2E, 0xFF29F0E0, 0xF4F0FF, 0xB59CFF, 0xFF5CE1, 0x4029F0E0, 7f, true);

    public final int top, bottom, border, title, text, mod, inset;
    public final float radius;
    public final boolean shadow;

    Theme(int top, int bottom, int border, int title, int text, int mod, int inset, float radius, boolean shadow) {
        this.top = top;
        this.bottom = bottom;
        this.border = border;
        this.title = title;
        this.text = text;
        this.mod = mod;
        this.inset = inset;
        this.radius = radius;
        this.shadow = shadow;
    }

    public static Theme current() {
        for (Theme theme : values()) {
            if (theme.name()
                .equalsIgnoreCase(Config.theme)) return theme;
        }
        return DARK;
    }
}
