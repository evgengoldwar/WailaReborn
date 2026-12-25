package wailareborn.compat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import mcp.mobius.waila.api.IWailaBlock;
import mcp.mobius.waila.api.impl.ModuleRegistrar;
import wailareborn.api.BlockContext;
import wailareborn.client.Rows;

/**
 * Asks every mod for its Waila lines without having to look at each block: once for every kind of block and mob, and
 * for the real machines nearby. Only loaded together with Waila.
 */
public final class WailaScanner {

    private static final int MAX_TILES = 3000;

    private WailaScanner() {}

    /** @return small pieces of work, so that the game does not freeze */
    public static List<Runnable> jobs() {
        List<Runnable> jobs = new ArrayList<>();
        World world = Minecraft.getMinecraft().theWorld;
        // Machines in the world know more about themselves than new ones.
        int tiles = 0;
        for (Object o : new ArrayList<Object>(world.loadedTileEntityList)) {
            if (tiles++ >= MAX_TILES) break;
            TileEntity tile = (TileEntity) o;
            jobs.add(
                () -> learn(tile.getBlockType(), tile.getBlockMetadata(), tile, tile.xCoord, tile.yCoord, tile.zCoord));
        }
        for (Object o : Block.blockRegistry) {
            Block block = (Block) o;
            if (block != Blocks.air) jobs.add(() -> scan(block, world));
        }
        for (Object name : EntityList.stringToClassMapping.keySet()) {
            jobs.add(() -> scan((String) name, world));
        }
        return jobs;
    }

    private static void scan(Block block, World world) {
        Set<Class<?>> seen = new HashSet<>();
        for (int meta = 0; meta < 16; meta++) {
            TileEntity tile = block.hasTileEntity(meta) ? block.createTileEntity(world, meta) : null;
            if (!seen.add(tile == null ? null : tile.getClass())) continue;
            int x = (int) Minecraft.getMinecraft().thePlayer.posX, z = (int) Minecraft.getMinecraft().thePlayer.posZ;
            if (tile != null) {
                tile.setWorldObj(world);
                tile.xCoord = x;
                tile.zCoord = z;
                // Otherwise it would ask the world for the block at its position.
                tile.blockType = block;
                tile.blockMetadata = meta;
            }
            learn(block, meta, tile, x, 0, z);
        }
    }

    private static void learn(Block block, int meta, TileEntity tile, int x, int y, int z) {
        ModuleRegistrar registrar = ModuleRegistrar.instance();
        if (!(block instanceof IWailaBlock) && !registrar.hasBodyProviders(block)
            && !registrar.hasTailProviders(block)
            && (tile == null || !registrar.hasBodyProviders(tile) && !registrar.hasTailProviders(tile))) return;
        Minecraft mc = Minecraft.getMinecraft();
        ItemStack stack = Item.getItemFromBlock(block) == null ? null : new ItemStack(block, 1, meta);
        BlockContext context = new BlockContext(
            mc.thePlayer,
            mc.theWorld,
            x,
            y,
            z,
            1,
            block,
            meta,
            tile,
            stack,
            new NBTTagCompound());
        for (WailaLine line : WailaProvider.lines(context, new NBTTagCompound(), true)) line.learn(Rows.kindOf(block));
    }

    private static void scan(String name, World world) {
        Entity entity = EntityList.createEntityByName(name, world);
        if (entity == null) return;
        for (WailaLine line : WailaProvider.lines(entity, new NBTTagCompound(), true)) line.learn(Rows.Kind.MOB);
    }
}
