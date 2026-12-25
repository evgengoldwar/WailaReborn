package wailareborn.client.element;

import java.util.List;

import net.minecraft.item.ItemStack;

import wailareborn.api.Element;
import wailareborn.client.Animation;
import wailareborn.client.render.Draw;

/**
 * Same look as {@link FurnaceElement} for any number of slots: circuit and energy, input, an arrow that fills up,
 * output.
 */
public class MachineElement extends Element {

    private static final int COLUMNS = 3;
    private static final int SLOT = 18;
    private static final int GAP = 4;
    /** Same as the energy bar. */
    private static final int ENERGY = 0xFFE8B923;

    /** In front of the input, from top to bottom. */
    private final List<ItemStack> extras;
    /** The one of the extras that is outlined, may be null. */
    private final ItemStack power;
    /** Empty slots are null. */
    private final ItemStack[] inputs, outputs;
    private final float progress;

    public MachineElement(List<ItemStack> extras, ItemStack power, ItemStack[] inputs, ItemStack[] outputs,
        float progress) {
        this.extras = extras;
        this.power = power;
        this.inputs = inputs;
        this.outputs = outputs;
        this.progress = progress;
    }

    private static int width(ItemStack[] slots) {
        return Math.min(COLUMNS, slots.length) * SLOT;
    }

    private static int rows(ItemStack[] slots) {
        return (slots.length + COLUMNS - 1) / COLUMNS;
    }

    private int inputLeft() {
        return extras.isEmpty() ? 0 : (extras.size() + rows() - 1) / rows() * SLOT + GAP;
    }

    private int rows() {
        return Math.max(1, Math.max(rows(inputs), rows(outputs)));
    }

    private int arrowLeft() {
        return inputLeft() + width(inputs) + (inputs.length == 0 ? 0 : GAP);
    }

    private int outputLeft() {
        return arrowLeft() + FurnaceElement.ARROW + GAP;
    }

    @Override
    public int getWidth() {
        return outputLeft() + width(outputs);
    }

    @Override
    public int getHeight() {
        return rows() * SLOT + 2;
    }

    @Override
    public void draw(int x, int y, int width, float alpha) {
        int middle = y + getHeight() / 2;
        int extraTop = middle - Math.min(rows(), extras.size()) * SLOT / 2;
        for (int i = 0; i < extras.size(); i++) {
            int slotX = x + i / rows() * SLOT, slotY = extraTop + i % rows() * SLOT;
            FurnaceElement.slot(extras.get(i), slotX, slotY, alpha);
            if (extras.get(i) == power) {
                int color = Draw.fade(ENERGY, alpha * 0.8f);
                Draw.border(slotX, slotY, SLOT - 1, SLOT - 1, 2, 0.75f, color, color);
            }
        }
        slots(inputs, x + inputLeft(), middle, alpha);
        float left = x + arrowLeft();
        FurnaceElement.arrow(left, middle, 1, Draw.fade(0x50808890, alpha));
        FurnaceElement
            .arrow(left, middle, Animation.smooth("machine.arrow", progress, 10), Draw.fade(0xFFFFA63D, alpha));
        slots(outputs, x + outputLeft(), middle, alpha);
    }

    private static void slots(ItemStack[] slots, int x, int middle, float alpha) {
        int top = middle - rows(slots) * SLOT / 2;
        for (int i = 0; i < slots.length; i++) {
            FurnaceElement.slot(slots[i], x + i % COLUMNS * SLOT, top + i / COLUMNS * SLOT, alpha);
        }
    }
}
