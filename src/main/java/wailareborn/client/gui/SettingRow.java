package wailareborn.client.gui;

import java.util.Locale;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.config.Property;

import wailareborn.Config;
import wailareborn.client.Animation;
import wailareborn.client.render.Draw;

/** One line of the settings panel. Reads and writes the config directly. */
abstract class SettingRow {

    protected static final int ACCENT = 0xFF7D9BFF;
    protected static final int TEXT = 0xFFE6E9F2;
    protected static final int DIM = 0xFF9AA2B8;

    protected final String category;
    protected final String name;
    final int height;

    private SettingRow(String category, String name, int height) {
        this.category = category;
        this.name = name;
        this.height = height;
    }

    /** Text shown while the mouse is over the row, or null. */
    String description() {
        return I18n.format("wailareborn.config." + name + ".tooltip");
    }

    /** Coordinates of the mouse are relative to the row. */
    abstract void draw(FontRenderer font, int x, int y, int width, boolean hovered);

    /** @return whether the value changed */
    abstract boolean click(int mouseX, int width);

    /** Mouse moved with the button held after a click on this row. */
    boolean drag(int mouseX, int width) {
        return false;
    }

    protected String label() {
        return I18n.format("wailareborn.config." + name);
    }

    protected Property property() {
        return Config.property(category, name);
    }

    protected void set(String value) {
        Config.set(category, name, value);
    }

    protected static void drawLabel(FontRenderer font, String text, int x, int y, int width, int color) {
        if (font.getStringWidth(text) > width) {
            text = font.trimStringToWidth(text, width - font.getStringWidth("...")) + "...";
        }
        font.drawStringWithShadow(text, x, y, color);
    }

    static final class Title extends SettingRow {

        Title(String name) {
            super(null, name, 18);
        }

        @Override
        String description() {
            return null;
        }

        @Override
        void draw(FontRenderer font, int x, int y, int width, boolean hovered) {
            drawLabel(font, I18n.format("wailareborn.gui." + name), x, y + 7, width, ACCENT);
        }

        @Override
        boolean click(int mouseX, int width) {
            return false;
        }
    }

    /** Opens another screen. */
    static final class Link extends SettingRow {

        private final Runnable action;

        Link(String name, Runnable action) {
            super(null, name, 22);
            this.action = action;
        }

        @Override
        void draw(FontRenderer font, int x, int y, int width, boolean hovered) {
            Draw.rounded(x, y + 3, width, 16, 3, hovered ? 0xFF5A74DC : 0xFF4A62C0);
            String text = font.trimStringToWidth(label(), width - 8);
            font.drawStringWithShadow(text, x + (width - font.getStringWidth(text)) / 2, y + 7, 0xFFFFFFFF);
        }

        @Override
        boolean click(int mouseX, int width) {
            action.run();
            return false;
        }
    }

    static final class Toggle extends SettingRow {

        private static final int KNOB = 20;

        Toggle(String category, String name) {
            super(category, name, 16);
        }

        @Override
        void draw(FontRenderer font, int x, int y, int width, boolean hovered) {
            float on = Animation.smooth("setting." + name, property().getBoolean() ? 1 : 0, 16);
            drawLabel(font, label(), x, y + 4, width - KNOB - 6, hovered ? 0xFFFFFFFF : TEXT);
            int left = x + width - KNOB;
            Draw.rounded(left, y + 3, KNOB, 10, 5, Draw.mix(0xFF3A3F4F, ACCENT, on));
            Draw.rounded(left + 1 + on * 10, y + 4, 8, 8, 4, 0xFFFFFFFF);
        }

        @Override
        boolean click(int mouseX, int width) {
            set(Boolean.toString(!property().getBoolean()));
            return true;
        }
    }

    static final class Choice extends SettingRow {

        private static final int BOX = 66;

        Choice(String category, String name) {
            super(category, name, 18);
        }

        @Override
        void draw(FontRenderer font, int x, int y, int width, boolean hovered) {
            drawLabel(font, label(), x, y + 5, width - BOX - 6, hovered ? 0xFFFFFFFF : TEXT);
            int left = x + width - BOX;
            Draw.rounded(left, y + 2, BOX, 14, 3, hovered ? 0xFF3A4054 : 0xFF2C3040);
            font.drawStringWithShadow("<", left + 4, y + 5, DIM);
            font.drawStringWithShadow(">", left + BOX - 9, y + 5, DIM);
            String value = I18n.format("wailareborn.config." + name + "." + property().getString());
            value = font.trimStringToWidth(value, BOX - 22);
            font.drawStringWithShadow(value, left + (BOX - font.getStringWidth(value)) / 2, y + 5, 0xFFFFFFFF);
        }

        @Override
        boolean click(int mouseX, int width) {
            String[] values = property().getValidValues();
            int index = 0;
            for (int i = 0; i < values.length; i++) {
                if (values[i].equals(property().getString())) index = i;
            }
            // The left half of the box goes back, everything else forward.
            int left = width - BOX;
            int step = mouseX >= left && mouseX < left + BOX / 2 ? values.length - 1 : 1;
            set(values[(index + step) % values.length]);
            return true;
        }
    }

    static final class Slider extends SettingRow {

        private final double step;
        private final String format;
        private final double shownFactor;

        /**
         * @param format      how the value is shown
         * @param shownFactor the value is multiplied by this before it is shown
         */
        Slider(String category, String name, double step, String format, double shownFactor) {
            super(category, name, 24);
            this.step = step;
            this.format = format;
            this.shownFactor = shownFactor;
        }

        @Override
        void draw(FontRenderer font, int x, int y, int width, boolean hovered) {
            double min = min(), max = max();
            double value = Math.max(min, Math.min(max, property().getDouble(min)));
            String text = String.format(Locale.ROOT, format, value * shownFactor);
            int textWidth = font.getStringWidth(text);
            drawLabel(font, label(), x, y + 3, width - textWidth - 6, hovered ? 0xFFFFFFFF : TEXT);
            font.drawStringWithShadow(text, x + width - textWidth, y + 3, DIM);

            float part = (float) ((value - min) / (max - min));
            float knob = x + part * (width - 8);
            Draw.rounded(x, y + 16, width, 3, 1.5f, 0xFF3A3F4F);
            Draw.rounded(x, y + 16, knob - x + 4, 3, 1.5f, ACCENT);
            Draw.rounded(knob, y + 13.5f, 8, 8, 4, 0xFFFFFFFF);
        }

        @Override
        boolean click(int mouseX, int width) {
            return drag(mouseX, width);
        }

        @Override
        boolean drag(int mouseX, int width) {
            double min = min(), max = max();
            double part = MathHelper.clamp_double((mouseX - 4) / (double) (width - 8), 0, 1);
            double value = Math.min(max, Math.round((min + part * (max - min)) / step) * step);
            // Whole numbers must not have a decimal point, or they cannot be read back.
            set(
                step >= 1 && property().isIntValue() ? Long.toString(Math.round(value))
                    : String.format(Locale.ROOT, "%.4f", value));
            return true;
        }

        private double min() {
            return Double.parseDouble(property().getMinValue());
        }

        private double max() {
            return Double.parseDouble(property().getMaxValue());
        }
    }
}
