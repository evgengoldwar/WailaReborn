package wailareborn.client.element;

import wailareborn.api.Element;
import wailareborn.client.Theme;
import wailareborn.client.render.Draw;

public class TextElement extends Element {

    private final String text;
    private final String value;
    private final int valueColor;

    /**
     * @param value      highlighted text after the first one, may be null
     * @param valueColor RGB, or 0 for the colour of the theme
     */
    public TextElement(String text, String value, int valueColor) {
        this.text = text;
        this.value = value;
        this.valueColor = valueColor;
    }

    @Override
    public int getWidth() {
        return Draw.font()
            .getStringWidth(text)
            + (value == null ? 0
                : Draw.font()
                    .getStringWidth(value));
    }

    @Override
    public int getHeight() {
        return 10;
    }

    @Override
    public void draw(int x, int y, int width, float alpha) {
        Theme theme = Theme.current();
        Draw.text(text, x, y + 1, theme.text, alpha);
        if (value != null) {
            Draw.text(
                value,
                x + Draw.font()
                    .getStringWidth(text),
                y + 1,
                valueColor == 0 ? theme.title : valueColor,
                alpha);
        }
    }
}
