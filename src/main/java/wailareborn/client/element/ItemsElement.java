package wailareborn.client.element;

import java.util.List;

import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;

import wailareborn.Config;
import wailareborn.api.Element;
import wailareborn.client.DetailsKey;
import wailareborn.client.Theme;
import wailareborn.client.render.Draw;
import wailareborn.client.render.Items;

/** Grid of item slots. */
public class ItemsElement extends Element {

    private static final int COLUMNS = 9;
    private static final int HINT = 10;
    private static final int SLOT = 18;

    private final List<ItemStack> stacks;
    /** How many there are besides the stacks. */
    private final int more;
    private int maxColumns = COLUMNS * 2;

    public ItemsElement(List<ItemStack> stacks) {
        this(stacks, 0);
    }

    public ItemsElement(List<ItemStack> stacks, int more) {
        this.stacks = stacks;
        this.more = more;
    }

    /** Everything while the details key is held, otherwise as many rows as the settings allow. */
    private int shown() {
        return DetailsKey.held() ? stacks.size() : Math.min(stacks.size(), Config.itemRows * COLUMNS);
    }

    @Override
    public void fitWidth(int availableWidth) {
        maxColumns = Math.max(COLUMNS, Math.min(COLUMNS * 2, availableWidth / SLOT));
    }

    /** Expand beyond nine columns only as needed for six rows, and only if there is room. */
    private int columns() {
        return Math.max(COLUMNS, Math.min(maxColumns, (shown() + 5) / 6));
    }

    /** @return null if everything is visible */
    private String hint() {
        int hidden = stacks.size() - shown();
        if (hidden + more <= 0) return null;
        return hidden > 0 ? I18n.format("wailareborn.items.shift", DetailsKey.label(), hidden + more)
            : I18n.format("wailareborn.items.more", more);
    }

    @Override
    public int getWidth() {
        String hint = hint();
        return Math.max(
            Math.min(columns(), shown()) * SLOT,
            hint == null ? 0
                : Draw.font()
                    .getStringWidth(hint));
    }

    @Override
    public int getHeight() {
        return gridHeight() + (hint() == null ? 0 : HINT);
    }

    private int gridHeight() {
        return (shown() + columns() - 1) / columns() * SLOT + 2;
    }

    @Override
    public void draw(int x, int y, int width, float alpha) {
        int columns = columns(), visible = shown();
        for (int i = 0; i < visible; i++) {
            int left = x + i % columns * SLOT, top = y + i / columns * SLOT + 1;
            Draw.rounded(left, top, SLOT - 1, SLOT - 1, 2, Draw.fade(Theme.current().inset, alpha * 0.5f));
            ItemStack stack = stacks.get(i);
            // Icons cannot be made transparent, so they disappear halfway through the fade.
            if (alpha > 0.5f) Items.draw(stack, left + 0.5f, top + 0.5f, 16, stack.stackSize);
        }
        String hint = hint();
        if (hint != null) Draw.text(hint, x, y + gridHeight() + 1, Theme.current().text, alpha * 0.8f);
    }
}
