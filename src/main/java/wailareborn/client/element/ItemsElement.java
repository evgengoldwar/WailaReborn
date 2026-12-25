package wailareborn.client.element;

import java.util.List;

import net.minecraft.item.ItemStack;

import wailareborn.api.Element;
import wailareborn.client.Theme;
import wailareborn.client.render.Draw;
import wailareborn.client.render.Items;

/** Grid of item slots. */
public class ItemsElement extends Element {

    private static final int COLUMNS = 9;
    private static final int SLOT = 18;

    private final List<ItemStack> stacks;

    public ItemsElement(List<ItemStack> stacks) {
        this.stacks = stacks;
    }

    @Override
    public int getWidth() {
        return Math.min(COLUMNS, stacks.size()) * SLOT;
    }

    @Override
    public int getHeight() {
        return (stacks.size() + COLUMNS - 1) / COLUMNS * SLOT + 2;
    }

    @Override
    public void draw(int x, int y, int width, float alpha) {
        for (int i = 0; i < stacks.size(); i++) {
            int left = x + i % COLUMNS * SLOT, top = y + i / COLUMNS * SLOT + 1;
            Draw.rounded(left, top, SLOT - 1, SLOT - 1, 2, Draw.fade(Theme.current().inset, alpha * 0.5f));
            ItemStack stack = stacks.get(i);
            // Icons cannot be made transparent, so they disappear halfway through the fade.
            if (alpha > 0.5f) Items.draw(stack, left + 0.5f, top + 0.5f, 16, stack.stackSize);
        }
    }
}
