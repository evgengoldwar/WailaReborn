package wailareborn.client.provider;

import static wailareborn.client.provider.VanillaBlockProvider.tr;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCocoa;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockNetherWart;
import net.minecraft.block.BlockSapling;
import net.minecraft.block.BlockStem;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.util.ForgeDirection;

import wailareborn.api.BlockContext;
import wailareborn.api.IBlockProvider;
import wailareborn.api.Tooltip;

/** How far plants have grown, how long they still need and what keeps them from growing. */
public class PlantProvider implements IBlockProvider {

    /** Average time until the game picks a certain block: 3 of the 4096 blocks of a section in every tick. */
    private static final float UPDATE_TICKS = 4096 / 3f;
    private static final int MIN_LIGHT = 9;
    private static final int MAX_HEIGHT = 3;
    private static final int RED = 0xFF5F5F, ORANGE = 0xFFB347;

    @Override
    public void append(BlockContext c, Tooltip tooltip) {
        Block block = c.block;
        // Plants of other mods have their own rules, there only the stage is certain.
        boolean vanilla = block.getClass()
            .getName()
            .startsWith("net.minecraft.block.");
        if (block instanceof BlockCrops || block instanceof BlockStem) {
            int stage = Math.min(7, c.meta);
            stage(stage, 7, tooltip);
            if (!vanilla || stage == 7) return;
            boolean bright = light(c, tooltip);
            // Both use the same formula.
            int tries = (int) (25 / speed(c.world, c.x, c.y, c.z, block)) + 1;
            if (bright) time((7 - stage) * tries * UPDATE_TICKS, tooltip);
            Block ground = c.world.getBlock(c.x, c.y - 1, c.z);
            if (!ground.isFertile(c.world, c.x, c.y - 1, c.z)) problem("dry", ORANGE, tooltip);
        } else if (block instanceof BlockNetherWart) {
            int stage = Math.min(3, c.meta);
            stage(stage, 3, tooltip);
            if (vanilla && stage < 3) time((3 - stage) * 10 * UPDATE_TICKS, tooltip);
        } else if (block instanceof BlockCocoa) {
            int stage = Math.min(2, c.meta >> 2 & 3);
            stage(stage, 2, tooltip);
            if (vanilla && stage < 2) time((2 - stage) * 5 * UPDATE_TICKS, tooltip);
        } else if (block == Blocks.reeds || block == Blocks.cactus) {
            int height = 1;
            for (int y = c.y - 1; c.world.getBlock(c.x, y, c.z) == block; y--) height++;
            for (int y = c.y + 1; c.world.getBlock(c.x, y, c.z) == block; y++) height++;
            height(height, tooltip);
        } else if (block instanceof BlockSapling && vanilla) {
            // The game does not tell the client how far it is.
            light(c, tooltip);
        }
    }

    public static void stage(int stage, int last, Tooltip tooltip) {
        float part = (float) stage / last;
        String label = tr("growth") + ": " + (int) (part * 100) + "% (" + stage + " / " + last + ")";
        bar(part, stage >= last ? tr("mature") : label, tooltip);
    }

    /** Placed by hand they can be higher than they would grow. */
    private static void height(int height, Tooltip tooltip) {
        bar(
            Math.min(1, (float) height / MAX_HEIGHT),
            height >= MAX_HEIGHT ? tr("mature") : tr("height") + ": " + height + " / " + MAX_HEIGHT,
            tooltip);
    }

    private static void bar(float part, String label, Tooltip tooltip) {
        tooltip.row("growth")
            .bar("growth", part, part >= 1 ? 0x5BC236 : 0xC9A227, label);
    }

    /** @param ticks average, single plants can take much more or less */
    public static void time(float ticks, Tooltip tooltip) {
        float minutes = ticks / 1200;
        String text = minutes < 90 ? I18n.format("wailareborn.minutes", Math.max(1, Math.round(minutes)))
            : I18n.format("wailareborn.hours", String.format("%.1f", minutes / 60));
        tooltip.row("growthTime")
            .property(tr("growthTime"), "~" + text);
    }

    public static void problem(String key, int color, Tooltip tooltip) {
        tooltip.row("growthProblem")
            .property(tr("growthProblem"), tr("growthProblem." + key), color);
    }

    /** @return whether there is enough light to grow */
    private static boolean light(BlockContext c, Tooltip tooltip) {
        World world = c.world;
        int block = world.getSavedLightValue(EnumSkyBlock.Block, c.x, c.y + 1, c.z);
        int sky = world.provider.hasNoSky ? 0 : world.getSavedLightValue(EnumSkyBlock.Sky, c.x, c.y + 1, c.z);
        // The client does not keep the brightness of the sky up to date, so it is calculated here.
        if (Math.max(block, sky - world.calculateSkylightSubtracted(1)) >= MIN_LIGHT) return true;
        problem(sky >= MIN_LIGHT ? "night" : "dark", RED, tooltip);
        return false;
    }

    /** Same as in the game: wet ground around the plant is good, other plants of its kind can be bad. */
    private static float speed(World world, int x, int y, int z, Block plant) {
        float speed = 1;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Block ground = world.getBlock(x + dx, y - 1, z + dz);
                float value = 0;
                if (ground.canSustainPlant(world, x + dx, y - 1, z + dz, ForgeDirection.UP, (IPlantable) plant)) {
                    value = ground.isFertile(world, x + dx, y - 1, z + dz) ? 3 : 1;
                }
                speed += dx == 0 && dz == 0 ? value : value / 4;
            }
        }
        boolean alongX = world.getBlock(x - 1, y, z) == plant || world.getBlock(x + 1, y, z) == plant;
        boolean alongZ = world.getBlock(x, y, z - 1) == plant || world.getBlock(x, y, z + 1) == plant;
        boolean corner = world.getBlock(x - 1, y, z - 1) == plant || world.getBlock(x + 1, y, z - 1) == plant
            || world.getBlock(x + 1, y, z + 1) == plant
            || world.getBlock(x - 1, y, z + 1) == plant;
        return corner || alongX && alongZ ? speed / 2 : speed;
    }
}
