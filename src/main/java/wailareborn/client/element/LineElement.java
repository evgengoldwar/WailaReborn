package wailareborn.client.element;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import wailareborn.api.Element;
import wailareborn.client.Theme;
import wailareborn.client.render.Draw;
import wailareborn.client.render.Items;

/** One line of text with small item icons in it. */
public class LineElement extends Element {

    private static final int ICON = 10;

    /** Strings and item stacks from left to right. */
    private final List<Object> parts = new ArrayList<>();

    public LineElement text(String text) {
        if (!text.isEmpty()) parts.add(text);
        return this;
    }

    public LineElement icon(ItemStack stack) {
        parts.add(stack);
        return this;
    }

    @Override
    public int getWidth() {
        int width = 0;
        for (Object part : parts) width += width(part);
        return width;
    }

    @Override
    public int getHeight() {
        return 10;
    }

    @Override
    public void draw(int x, int y, int width, float alpha) {
        for (Object part : parts) {
            if (part instanceof ItemStack) {
                // Icons cannot be made transparent, so they disappear halfway through the fade.
                if (alpha > 0.5f) Items.draw((ItemStack) part, x, y + 0.5f, 8, 1);
            } else {
                Draw.text((String) part, x, y + 1, Theme.current().text, alpha);
            }
            x += width(part);
        }
    }

    private static int width(Object part) {
        return part instanceof ItemStack ? ICON
            : Draw.font()
                .getStringWidth((String) part);
    }
}
