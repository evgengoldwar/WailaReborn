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

    /** Strings, item stacks and other elements from left to right. */
    private final List<Object> parts = new ArrayList<>();

    public LineElement text(String text) {
        if (!text.isEmpty()) parts.add(text);
        return this;
    }

    public LineElement icon(ItemStack stack) {
        parts.add(stack);
        return this;
    }

    public LineElement part(Element element) {
        parts.add(element);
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
        int height = 10;
        for (Object part : parts) {
            if (part instanceof Element) height = Math.max(height, ((Element) part).getHeight());
        }
        return height;
    }

    @Override
    public void draw(int x, int y, int width, float alpha) {
        for (Object part : parts) {
            if (part instanceof ItemStack) {
                // Icons cannot be made transparent, so they disappear halfway through the fade.
                if (alpha > 0.5f) Items.draw((ItemStack) part, x, y + 0.5f, 8, 1);
            } else if (part instanceof Element) {
                ((Element) part).draw(x, y, width(part), alpha);
            } else {
                Draw.text((String) part, x, y + 1, Theme.current().text, alpha);
            }
            x += width(part);
        }
    }

    private static int width(Object part) {
        if (part instanceof Element) return ((Element) part).getWidth();
        return part instanceof ItemStack ? ICON
            : Draw.font()
                .getStringWidth((String) part);
    }
}
