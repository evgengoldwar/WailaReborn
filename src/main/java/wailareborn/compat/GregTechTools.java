package wailareborn.compat;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import gregtech.GTMod;
import gregtech.api.enums.Materials;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.common.items.IDMetaTool01;
import gregtech.common.items.ItemGTToolbox;
import gregtech.common.items.MetaGeneratedTool01;
import wailareborn.client.render.Items;

/** Asks the tools of GregTech which blocks they are for. Only loaded together with GregTech. */
public final class GregTechTools {

    private static final int[] TOOLS = { IDMetaTool01.WIRECUTTER.ID, IDMetaTool01.WRENCH.ID };

    private GregTechTools() {}

    /** @return the wire cutter or wrench of the simplest sufficient material, or null if neither is for this block */
    public static ItemStack find(Block block, int meta) {
        MetaGeneratedTool item = MetaGeneratedTool01.INSTANCE;
        if (item == null) return null;
        Materials[] materials = { Materials.Iron, Materials.Steel, Materials.TungstenSteel };
        for (int tool : TOOLS) {
            for (Materials material : materials) {
                ItemStack stack = item.getToolWithStats(tool, 1, material, material, null);
                if (canDig(stack, block, meta)) return stack;
            }
        }
        return null;
    }

    /**
     * Forge only compares the level of these tools and not their type, so that a good pickaxe would seem to suit
     * cables.
     *
     * @return false if the item is a GregTech tool that does not suit the block
     */
    public static boolean allows(ItemStack held, Block block, int meta) {
        boolean isTool = held.getItem() instanceof MetaGeneratedTool || held.getItem() instanceof ItemGTToolbox;
        return !isTool || canDig(held, block, meta);
    }

    /** Draws the icon without the durability bar, which means nothing for an example. */
    public static void draw(ItemStack stack, float x, float y, float size) {
        boolean bar = GTMod.proxy.mRenderItemDurabilityBar;
        GTMod.proxy.mRenderItemDurabilityBar = false;
        try {
            Items.draw(stack, x, y, size, 1);
        } finally {
            GTMod.proxy.mRenderItemDurabilityBar = bar;
        }
    }

    /** The check of GregTech itself. It covers the type of the tool, its level and whether it is broken. */
    private static boolean canDig(ItemStack stack, Block block, int meta) {
        return stack.getItem()
            .getDigSpeed(stack, block, meta) > 0;
    }
}
