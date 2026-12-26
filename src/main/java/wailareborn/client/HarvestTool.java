package wailareborn.client;

import java.util.Arrays;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.Loader;
import wailareborn.Errors;
import wailareborn.compat.GregTechTools;

/** Picks the icon of the simplest tool that suits a block, from vanilla or else from GregTech. */
public final class HarvestTool {

    private static final boolean GREGTECH = Loader.isModLoaded("gregtech");

    private static final Item[] PICKAXES = { Items.wooden_pickaxe, Items.stone_pickaxe, Items.iron_pickaxe,
        Items.diamond_pickaxe };
    private static final Item[] AXES = { Items.wooden_axe, Items.stone_axe, Items.iron_axe, Items.diamond_axe };
    private static final Item[] SHOVELS = { Items.wooden_shovel, Items.stone_shovel, Items.iron_shovel,
        Items.diamond_shovel };

    // A single entry also caches misses. In GregTech a miss can mean constructing and testing six tools.
    private static Block lastBlock;
    private static int lastMeta;
    private static ItemStack lastTool;

    private HarvestTool() {}

    static ItemStack find(Block block, int meta) {
        if (block != lastBlock || meta != lastMeta) {
            lastTool = resolve(block, meta);
            lastBlock = block;
            lastMeta = meta;
        }
        return lastTool;
    }

    private static ItemStack resolve(Block block, int meta) {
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
        if (!GREGTECH) return null;
        try {
            return GregTechTools.find(block, meta);
        } catch (Exception | LinkageError e) {
            Errors.report("GregTech tool for " + block.getUnlocalizedName(), e);
            return null;
        }
    }

    /** @return the tools that a GregTech multiblock has to be repaired with, or some example without GregTech */
    public static List<ItemStack> maintenance(int problems) {
        return GREGTECH ? GregTechTools.maintenance(problems)
            : Arrays.asList(new ItemStack(Items.iron_axe), new ItemStack(Items.iron_pickaxe));
    }

    public static void draw(ItemStack tool, float x, float y, float size) {
        if (GREGTECH) {
            GregTechTools.draw(tool, x, y, size);
        } else {
            wailareborn.client.render.Items.draw(tool, x, y, size, 1);
        }
    }

    /** @return false if the held item is a GregTech tool that is not for this block */
    static boolean allows(ItemStack held, Block block, int meta) {
        return !GREGTECH || held == null || GregTechTools.allows(held, block, meta);
    }
}
