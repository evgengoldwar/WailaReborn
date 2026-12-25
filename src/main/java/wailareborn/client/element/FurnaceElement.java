package wailareborn.client.element;

import net.minecraft.item.ItemStack;

import wailareborn.api.Element;
import wailareborn.client.Animation;
import wailareborn.client.Theme;
import wailareborn.client.render.Draw;
import wailareborn.client.render.Items;

/** Input and fuel, an arrow that fills up, and the output. */
public class FurnaceElement extends Element {

    private static final int ARROW = 24;

    private final ItemStack[] slots;
    private final float progress;

    /** @param slots input, fuel and output, any of them may be null */
    public FurnaceElement(ItemStack[] slots, float progress) {
        this.slots = slots;
        this.progress = progress;
    }

    @Override
    public int getWidth() {
        return 18 * 3 + ARROW + 6;
    }

    @Override
    public int getHeight() {
        return 19;
    }

    @Override
    public void draw(int x, int y, int width, float alpha) {
        slot(slots[0], x, y + 1, alpha);
        slot(slots[1], x + 18, y + 1, alpha);
        float left = x + 39, middle = y + 9.5f;
        arrow(left, middle, 1, Draw.fade(0x50808890, alpha));
        arrow(left, middle, Animation.smooth("furnace", progress, 10), Draw.fade(0xFFFFA63D, alpha));
        slot(slots[2], x + 36 + ARROW + 6, y + 1, alpha);
    }

    private static void arrow(float x, float y, float progress, int argb) {
        float end = ARROW * progress;
        float shaft = ARROW - 8;
        if (end > 0.2f) Draw.line(x, y, x + Math.min(end, shaft), y, 3, argb);
        // The head is made of thin slices, so that it can be cut at any point.
        for (float i = shaft; i < end; i += 0.5f) {
            Draw.line(x + i, y, x + Math.min(end, i + 0.5f), y, (ARROW - i) * 1.4f, argb);
        }
    }

    private static void slot(ItemStack stack, int x, int y, float alpha) {
        Draw.rounded(x, y, 17, 17, 2, Draw.fade(Theme.current().inset, alpha * 0.5f));
        if (stack != null && alpha > 0.5f) Items.draw(stack, x + 0.5f, y + 0.5f, 16, stack.stackSize);
    }
}
