package wailareborn.client.gui;

import net.minecraft.client.gui.FontRenderer;

import wailareborn.client.render.Draw;

/** Parts that the screens of the settings have in common. */
final class Widgets {

    static final int BUTTON_HEIGHT = 15;

    private Widgets() {}

    static boolean over(int x, int y, int w, int mouseX, int mouseY) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + BUTTON_HEIGHT;
    }

    static void button(FontRenderer font, String text, int x, int y, int w, int mouseX, int mouseY, boolean active,
        boolean enabled) {
        boolean hovered = enabled && over(x, y, w, mouseX, mouseY);
        int color = active ? 0xFF4A62C0 : 0xFF2C3040;
        if (hovered) color = Draw.mix(color, 0xFFFFFFFF, 0.15f);
        Draw.rounded(x, y, w, BUTTON_HEIGHT, 3, color);
        text = font.trimStringToWidth(text, w - 4);
        font.drawStringWithShadow(
            text,
            x + (w - font.getStringWidth(text)) / 2,
            y + 4,
            enabled ? 0xFFFFFFFF : 0xFF5C6275);
    }
}
