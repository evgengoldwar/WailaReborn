package wailareborn.client.element;

import java.util.List;

import net.minecraft.item.ItemStack;

import wailareborn.api.Element;
import wailareborn.client.Animation;
import wailareborn.client.Theme;
import wailareborn.client.render.Draw;

/** Ingredients, an arrow that fills up, and the outlined results. A single result also has its name. */
public class RecipeElement extends Element {

    private static final int COLUMNS = 3;
    private static final int SLOT = 18;
    private static final int GAP = 6;
    private static final int COLOR = 0xFF3FA9F5;
    private static final int MAX_NAME = 130;

    private final List<ItemStack> inputs, outputs;
    private final float progress;
    /** Two lines next to the result, null if there is no single one. */
    private final String name, amount;

    /** @param outputs not empty, the number on an icon is its stack size */
    public RecipeElement(List<ItemStack> inputs, List<ItemStack> outputs, float progress, String name, String amount) {
        this.inputs = inputs;
        this.outputs = outputs;
        this.progress = progress;
        this.name = name == null ? null
            : Draw.font()
                .trimStringToWidth(name, MAX_NAME);
        this.amount = amount;
    }

    /** Even without ingredients there is one empty slot. */
    private static int columns(List<ItemStack> stacks) {
        return Math.max(1, Math.min(COLUMNS, stacks.size()));
    }

    private static int rows(List<ItemStack> stacks) {
        return Math.max(1, (stacks.size() + COLUMNS - 1) / COLUMNS);
    }

    private int nameLeft() {
        return (columns(inputs) + columns(outputs)) * SLOT + FurnaceElement.ARROW + GAP * 2 - 1;
    }

    @Override
    public int getWidth() {
        if (name == null) return nameLeft();
        return nameLeft() + 5
            + Math.max(
                Draw.font()
                    .getStringWidth(name),
                Draw.font()
                    .getStringWidth(amount));
    }

    @Override
    public int getHeight() {
        return Math.max(rows(inputs), rows(outputs)) * SLOT + 2;
    }

    @Override
    public void draw(int x, int y, int width, float alpha) {
        int middle = y + getHeight() / 2;
        slots(inputs, x, middle, alpha, false);

        float arrow = x + columns(inputs) * SLOT + GAP - 1;
        FurnaceElement.arrow(arrow, middle, 1, Draw.fade(0x50808890, alpha));
        FurnaceElement.arrow(arrow, middle, Animation.smooth("recipe.arrow", progress, 14), Draw.fade(COLOR, alpha));

        slots(outputs, x + columns(inputs) * SLOT + FurnaceElement.ARROW + GAP * 2 - 1, middle, alpha, true);
        if (name != null) {
            Theme theme = Theme.current();
            Draw.text(name, x + nameLeft() + 5, middle - 9, theme.title, alpha);
            Draw.text(amount, x + nameLeft() + 5, middle + 1, theme.text, alpha);
        }
    }

    private static void slots(List<ItemStack> stacks, int x, int middle, float alpha, boolean outlined) {
        int top = middle - rows(stacks) * SLOT / 2;
        for (int i = 0; i < Math.max(1, stacks.size()); i++) {
            int left = x + i % COLUMNS * SLOT, y = top + i / COLUMNS * SLOT;
            FurnaceElement.slot(i < stacks.size() ? stacks.get(i) : null, left, y, alpha);
            if (outlined) {
                int color = Draw.fade(COLOR, alpha * 0.8f);
                Draw.border(left, y, SLOT - 1, SLOT - 1, 2, 0.75f, color, color);
            }
        }
    }
}
