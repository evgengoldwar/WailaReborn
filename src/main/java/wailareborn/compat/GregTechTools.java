package wailareborn.compat;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import gregtech.GTMod;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.common.items.IDMetaTool01;
import gregtech.common.items.ItemGTToolbox;
import gregtech.common.items.MetaGeneratedTool01;
import wailareborn.client.render.Items;

/** Asks the tools of GregTech which blocks they are for. Only loaded together with GregTech. */
public final class GregTechTools {

    private static final int[] TOOLS = { IDMetaTool01.WIRECUTTER.ID, IDMetaTool01.WRENCH.ID };

    private static final int[] MAINTENANCE = { IDMetaTool01.WRENCH.ID, IDMetaTool01.SCREWDRIVER.ID,
        IDMetaTool01.SOFTMALLET.ID, IDMetaTool01.HARDHAMMER.ID, IDMetaTool01.SOLDERING_IRON_LV.ID,
        IDMetaTool01.CROWBAR.ID };

    private GregTechTools() {}

    /** The inventory renderer needs the registered machine id in the stack's damage value. */
    public static ItemStack exampleMachine() {
        ItemList assembler = ItemList.Machine_LV_Assembler;
        return assembler.hasBeenSet() ? assembler.get(1L) : null;
    }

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

    /** @param problems one bit for each tool, as sent by {@link GregTechData} */
    public static List<ItemStack> maintenance(int problems) {
        List<ItemStack> tools = new ArrayList<>();
        MetaGeneratedTool item = MetaGeneratedTool01.INSTANCE;
        if (item == null) return tools;
        for (int i = 0; i < MAINTENANCE.length; i++) {
            if ((problems >> i & 1) == 0) continue;
            Materials material = MAINTENANCE[i] == IDMetaTool01.SOFTMALLET.ID ? Materials.Rubber : Materials.Steel;
            tools.add(item.getToolWithStats(MAINTENANCE[i], 1, material, material, null));
        }
        return tools;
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
