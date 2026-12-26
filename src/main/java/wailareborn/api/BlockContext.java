package wailareborn.api;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

public final class BlockContext {

    public final EntityPlayer player;
    public final World world;
    public final int x, y, z, side, meta;
    public final Block block;
    /** May be null. */
    public final TileEntity tile;
    /** Item form of the block, may be null. */
    public final ItemStack stack;
    /** Data sent by the server. Empty when it has not arrived or the server does not have the mod. */
    public final NBTTagCompound serverData;

    public BlockContext(EntityPlayer player, World world, int x, int y, int z, int side, Block block, int meta,
        TileEntity tile, ItemStack stack, NBTTagCompound serverData) {
        this.player = player;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.side = side;
        this.block = block;
        this.meta = meta;
        this.tile = tile;
        this.stack = stack;
        this.serverData = serverData;
    }
}
