package wailareborn.client.gui;

import java.util.Locale;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.config.Property;

import wailareborn.BarStyle;
import wailareborn.Config;
import wailareborn.client.Animation;
import wailareborn.client.DetailsKey;
import wailareborn.client.element.BarElement;
import wailareborn.client.render.Draw;

/** One line of the settings panel. Reads and writes the config directly. */
abstract class SettingRow {

    protected static final int ACCENT = 0xFF7D9BFF;
    protected static final int TEXT = 0xFFE6E9F2;
    protected static final int DIM = 0xFF9AA2B8;

    protected final String category;
    protected final String name;
    final int height;
    /** Height of the last click, relative to the row. */
    int mouseY;
    private boolean allBars;

    private SettingRow(String category, String name, int height) {
        this.category = category;
        this.name = name;
        this.height = height;
    }

    /** Text shown while the mouse is over the row, or null. */
    String description() {
        String key = "wailareborn.config." + textKey() + ".tooltip";
        if ("rows".equals(name) || "itemRows".equals(name)) return I18n.format(key, DetailsKey.label());
        return I18n.format(key);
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
        return I18n.format("wailareborn.config." + textKey());
    }

    /** All bars have the same settings, so they share their texts. */
    protected final String textKey() {
        return Config.BARS.equals(category) ? "bar." + name.substring(name.indexOf('.') + 1) : name;
    }

    protected Property property() {
        return Config.property(category, name);
    }

    /** Makes this the setting of all bars at once. It shows the value of the one that it was made for. */
    SettingRow forAllBars() {
        allBars = true;
        return this;
    }

    protected void set(String value) {
        if (allBars) {
            Config.setAllBars(name.substring(name.indexOf('.') + 1), value);
        } else {
            Config.set(category, name, value);
        }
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
            String value = I18n.format("wailareborn.config." + textKey() + "." + property().getString());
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

    /** Small examples of all looks of a bar to choose from. */
    static final class Styles extends SettingRow {

        private static final int COLUMNS = 4, GAP = 4, TOP = 17, LINE = 16;

        private final String kind;

        Styles(String category, String name, String kind) {
            super(category, name, TOP + (BarStyle.STYLES.length + COLUMNS - 1) / COLUMNS * LINE + 2);
            this.kind = kind;
        }

        private static float cellWidth(int width) {
            return (width - GAP * (COLUMNS - 1)) / (float) COLUMNS;
        }

        @Override
        void draw(FontRenderer font, int x, int y, int width, boolean hovered) {
            BarStyle current = BarStyle.get(kind);
            String value = I18n.format("wailareborn.config.bar.style." + current.style);
            int valueWidth = font.getStringWidth(value);
            drawLabel(font, label(), x, y + 4, width - valueWidth - 6, hovered ? 0xFFFFFFFF : TEXT);
            font.drawStringWithShadow(value, x + width - valueWidth, y + 4, DIM);
            float w = cellWidth(width);
            for (int i = 0; i < BarStyle.STYLES.length; i++) {
                String style = BarStyle.STYLES[i];
                int left = Math.round(x + i % COLUMNS * (w + GAP)), top = y + TOP + i / COLUMNS * LINE;
                boolean active = style.equals(current.style);
                Draw.rounded(left - 1, top - 1, w + 2, LINE - 2, 3, active ? ACCENT : 0xFF2C3040);
                Draw.rounded(left, top, w, LINE - 4, 2.5f, 0xFF1B1D26);
                BarElement bar = new BarElement("choice." + style, 0.7f, BarStyle.standardColor(kind), null)
                    .withStyle(current.example(style));
                bar.draw(left + 2, top + (LINE - 4 - bar.getHeight()) / 2, (int) w - 4, 1);
            }
        }

        @Override
        boolean click(int mouseX, int width) {
            int column = (int) (mouseX / (cellWidth(width) + GAP)), line = (mouseY - TOP + 1) / LINE;
            int index = line * COLUMNS + column;
            if (mouseY < TOP - 1 || mouseX < 0 || column >= COLUMNS || index >= BarStyle.STYLES.length) return false;
            set(BarStyle.STYLES[index]);
            return true;
        }
    }

    /** Colour with a bar each for hue, saturation and brightness. */
    static final class Color extends SettingRow {

        private static final int GAP = 5;
        private static final int BARS = 16;

        private float[] hsv = new float[3];
        /** Colour that {@link #hsv} is for. Grey has no hue, so it cannot be computed again every time. */
        private int known = -1;
        private int bar;

        Color(String category, String name) {
            super(category, name, 28);
        }

        private int read() {
            int color = Config.color(property().getString(), 0);
            if (color != known) {
                known = color;
                hsv = Draw.toHsv(color);
            }
            return color;
        }

        private static float barWidth(int width) {
            return (width - GAP * 2) / 3f;
        }

        @Override
        void draw(FontRenderer font, int x, int y, int width, boolean hovered) {
            int color = 0xFF000000 | read();
            drawLabel(font, label(), x, y + 4, width - 30, hovered ? 0xFFFFFFFF : TEXT);
            Draw.rounded(x + width - 24, y + 2, 24, 11, 3, color);

            int[] rainbow = new int[7];
            for (int i = 0; i < rainbow.length; i++) rainbow[i] = 0xFF000000 | Draw.hsv(i / 6f, 1, 1);
            float w = barWidth(width);
            for (int i = 0; i < 3; i++) {
                float left = x + i * (w + GAP);
                if (i == 0) {
                    Draw.strip(left, y + BARS, w, 7, rainbow);
                } else {
                    int from = i == 1 ? Draw.hsv(hsv[0], 0, hsv[2]) : 0;
                    int to = i == 1 ? Draw.hsv(hsv[0], 1, hsv[2]) : Draw.hsv(hsv[0], hsv[1], 1);
                    Draw.strip(left, y + BARS, w, 7, 0xFF000000 | from, 0xFF000000 | to);
                }
                Draw.rounded(left + hsv[i] * w - 1.5f, y + BARS - 1.5f, 3, 10, 1.5f, 0xFFFFFFFF);
            }
        }

        @Override
        boolean click(int mouseX, int width) {
            bar = mouseY < BARS - 3 ? -1 : Math.min(2, (int) (mouseX / (barWidth(width) + GAP)));
            return drag(mouseX, width);
        }

        @Override
        boolean drag(int mouseX, int width) {
            if (bar < 0) return false;
            read();
            float w = barWidth(width);
            float[] next = hsv.clone();
            // The end of the hues is the same red as the start.
            next[bar] = MathHelper.clamp_float((mouseX - bar * (w + GAP)) / w, 0, bar == 0 ? 0.999f : 1);
            int color = Draw.hsv(next[0], next[1], next[2]);
            // Before the config changes, so that the hue of grey and black stays.
            known = color;
            hsv = next;
            set(String.format(Locale.ROOT, "#%06X", color));
            useColors();
            return true;
        }

        /** Makes sure that the chosen colour can be seen. */
        private void useColors() {
            if (!Config.BARS.equals(category)) {
                if (!"custom".equals(Config.borderMode)) Config.set(category, "borderMode", "custom");
                return;
            }
            String mode = name.substring(0, name.indexOf('.')) + ".colors";
            String now = Config.property(category, mode)
                .getString();
            boolean both = now.equals("gradient") || now.equals("level");
            if (name.endsWith("2")) {
                if (!both) Config.set(category, mode, "gradient");
            } else if (!both && !now.equals("custom")) {
                Config.set(category, mode, "custom");
            }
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
            String text = value < 0 ? I18n.format("wailareborn.gui.auto")
                : String.format(Locale.ROOT, format, value * shownFactor);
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
