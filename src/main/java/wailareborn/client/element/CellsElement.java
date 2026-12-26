package wailareborn.client.element;

import java.util.List;

import net.minecraft.item.ItemStack;

import wailareborn.api.Element;
import wailareborn.client.Animation;
import wailareborn.client.render.Draw;

/** Storage cells, each with a bar for its bytes and a thinner one for its types. */
public class CellsElement extends Element {

    /** One storage cell and how full it is. */
    public static final class Cell {

        private final ItemStack stack;
        private final float bytes, types;

        /**
         * @param bytes 0..1, or negative if the cell has no limit
         * @param types 0..1
         */
        public Cell(ItemStack stack, float bytes, float types) {
            this.stack = stack;
            this.bytes = bytes;
            this.types = types;
        }
    }

    private static final int COLUMNS = 5;
    private static final int SLOT = 18, ROW = 25;
    private static final int TYPES = 0xFF6FA8FF;

    private final List<Cell> cells;

    public CellsElement(List<Cell> cells) {
        this.cells = cells;
    }

    @Override
    public int getWidth() {
        return Math.min(COLUMNS, cells.size()) * SLOT;
    }

    @Override
    public int getHeight() {
        return (cells.size() + COLUMNS - 1) / COLUMNS * ROW;
    }

    @Override
    public void draw(int x, int y, int width, float alpha) {
        for (int i = 0; i < cells.size(); i++) {
            Cell cell = cells.get(i);
            int left = x + i % COLUMNS * SLOT, top = y + i / COLUMNS * ROW + 1;
            FurnaceElement.slot(cell.stack, left, top, alpha);
            if (cell.bytes < 0) continue;
            bar("cell.bytes" + i, cell.bytes, left, top + 18, 2.5f, 0xFF000000 | color(cell.bytes), alpha);
            bar("cell.types" + i, cell.types, left, top + 21, 1.5f, TYPES, alpha);
        }
    }

    private static void bar(String key, float part, float x, float y, float height, int color, float alpha) {
        float w = SLOT - 1;
        Draw.rounded(x, y, w, height, height / 2, Draw.fade(0x90000000, alpha));
        float filled = w * Math.min(1, Animation.smooth(key, part, 10));
        if (filled > 0.3f) Draw.rounded(x, y, filled, height, height / 2, Draw.fade(color, alpha));
    }

    /** @return RGB from green for empty to red for full */
    public static int color(float part) {
        if (part < 0.6f) return 0x4CC94A;
        return part < 0.85f ? Draw.mix(0x4CC94A, 0xF2C230, (part - 0.6f) * 4)
            : Draw.mix(0xF2C230, 0xE5383B, Math.min(1, (part - 0.85f) / 0.15f));
    }
}
