package wailareborn.client.render;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * The world with everything but the target cut out and fully lit, so that all sides of the model are drawn. Blocks
 * made of several parts, such as doors, beds and double chests, are kept whole. It is a snapshot: the model stays
 * the same while the tooltip fades out after the block was broken.
 */
public final class IsolatedBlocks implements IBlockAccess {

    private static final int FULL_LIGHT = 15 << 20 | 15 << 4;

    static final class Part {

        final Block block;
        final int meta;
        final TileEntity tile;

        Part(Block block, int meta, TileEntity tile) {
            this.block = block;
            this.meta = meta;
            this.tile = tile;
        }
    }

    final Map<ChunkCoordinates, Part> parts = new LinkedHashMap<>();
    /** Null for a block that is not from a world. */
    private final World world;
    private final ChunkCoordinates lookup = new ChunkCoordinates();

    /** A single block that does not exist in any world. */
    public IsolatedBlocks(Block block, int meta) {
        world = null;
        parts.put(new ChunkCoordinates(0, 0, 0), new Part(block, meta, null));
    }

    public IsolatedBlocks(World world, int x, int y, int z) {
        this.world = world;
        Block block = world.getBlock(x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        add(x, y, z);
        if (block instanceof BlockDoor || block instanceof BlockDoublePlant) {
            addSame(block, x, (meta & 8) != 0 ? y - 1 : y + 1, z);
        } else if (block instanceof BlockBed) {
            int[] toHead = BlockBed.field_149981_a[meta & 3];
            int sign = (meta & 8) != 0 ? -1 : 1;
            addSame(block, x + toHead[0] * sign, y, z + toHead[1] * sign);
        } else if (block instanceof BlockChest) {
            addSame(block, x - 1, y, z);
            addSame(block, x + 1, y, z);
            addSame(block, x, y, z - 1);
            addSame(block, x, y, z + 1);
        }
    }

    private void addSame(Block block, int x, int y, int z) {
        if (world.getBlock(x, y, z) == block) add(x, y, z);
    }

    private void add(int x, int y, int z) {
        parts.put(
            new ChunkCoordinates(x, y, z),
            new Part(world.getBlock(x, y, z), world.getBlockMetadata(x, y, z), world.getTileEntity(x, y, z)));
    }

    private Part at(int x, int y, int z) {
        lookup.set(x, y, z);
        return parts.get(lookup);
    }

    @Override
    public Block getBlock(int x, int y, int z) {
        Part part = at(x, y, z);
        return part == null ? Blocks.air : part.block;
    }

    @Override
    public TileEntity getTileEntity(int x, int y, int z) {
        Part part = at(x, y, z);
        return part == null ? null : part.tile;
    }

    @Override
    public int getBlockMetadata(int x, int y, int z) {
        Part part = at(x, y, z);
        return part == null ? 0 : part.meta;
    }

    @Override
    public int getLightBrightnessForSkyBlocks(int x, int y, int z, int min) {
        return FULL_LIGHT;
    }

    @Override
    public int isBlockProvidingPowerTo(int x, int y, int z, int side) {
        return 0;
    }

    @Override
    public boolean isAirBlock(int x, int y, int z) {
        return at(x, y, z) == null;
    }

    @Override
    public BiomeGenBase getBiomeGenForCoords(int x, int z) {
        return world == null ? BiomeGenBase.plains : world.getBiomeGenForCoords(x, z);
    }

    @Override
    public int getHeight() {
        return world == null ? 256 : world.getHeight();
    }

    @Override
    public boolean extendedLevelsInChunkCache() {
        return false;
    }

    @Override
    public boolean isSideSolid(int x, int y, int z, ForgeDirection side, boolean fallback) {
        Part part = at(x, y, z);
        return part != null && part.block.isSideSolid(this, x, y, z, side);
    }
}
