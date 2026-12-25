package wailareborn.client;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Picks the icon of the simplest vanilla tool that suits a block. */
final class HarvestTool {

    private static final Item[] PICKAXES = { Items.wooden_pickaxe, Items.stone_pickaxe, Items.iron_pickaxe,
        Items.diamond_pickaxe };
    private static final Item[] AXES = { Items.wooden_axe, Items.stone_axe, Items.iron_axe, Items.diamond_axe };
    private static final Item[] SHOVELS = { Items.wooden_shovel, Items.stone_shovel, Items.iron_shovel,
        Items.diamond_shovel };

    private HarvestTool() {}

    static ItemStack find(Block block, int meta) {
        String tool = block.getHarvestTool(meta);
        int level = Math.max(0, Math.min(3, block.getHarvestLevel(meta)));
        Material material = block.getMaterial();
        if (tool == null) {
            if (material == Material.rock || material == Material.iron || material == Material.anvil) {
                tool = "pickaxe";
            } else if (material == Material.wood) {
                tool = "axe";
            } else if (material == Material.ground || material == Material.grass
                || material == Material.sand
                || material == Material.clay
                || material == Material.snow
                || material == Material.craftedSnow) {
                    tool = "shovel";
                }
        }
        if (material == Material.leaves || material == Material.web || block == Blocks.wool) {
            return new ItemStack(Items.shears);
        }
        if ("pickaxe".equals(tool)) return new ItemStack(PICKAXES[level]);
        if ("axe".equals(tool)) return new ItemStack(AXES[level]);
        if ("shovel".equals(tool)) return new ItemStack(SHOVELS[level]);
        return null;
    }
}
