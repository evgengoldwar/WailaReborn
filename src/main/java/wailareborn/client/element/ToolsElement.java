package wailareborn.client.element;

import java.util.List;

import net.minecraft.item.ItemStack;

import wailareborn.api.Element;
import wailareborn.client.HarvestTool;
import wailareborn.client.render.Draw;

/** Warning with the tools that solve the problem. */
public class ToolsElement extends Element {

    private static final int RED = 0xFF5F5F;
    private static final int SLOT = 16;

    private final String label;
    private final List<ItemStack> tools;

    public ToolsElement(String label, List<ItemStack> tools) {
        this.label = label;
        this.tools = tools;
    }

    private int labelWidth() {
        return Draw.font()
            .getStringWidth(label) + 5;
    }

    @Override
    public int getWidth() {
        return labelWidth() + tools.size() * SLOT;
    }

    @Override
    public int getHeight() {
        return SLOT + 2;
    }

    @Override
    public void draw(int x, int y, int width, float alpha) {
        Draw.text(label, x, y + 5, RED, alpha);
        x += labelWidth();
        int border = Draw.fade(0xFF000000 | RED, alpha * 0.7f);
        for (ItemStack tool : tools) {
            Draw.rounded(x, y + 1, SLOT - 1, SLOT - 1, 2, Draw.fade(0x40000000 | RED, alpha));
            Draw.border(x, y + 1, SLOT - 1, SLOT - 1, 2, 0.5f, border, border);
            if (alpha > 0.5f) HarvestTool.draw(tool, x + 1.5f, y + 2.5f, 12);
            x += SLOT;
        }
    }
}
