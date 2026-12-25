package wailareborn.compat;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import mcp.mobius.waila.api.IWailaCommonAccessor;
import mcp.mobius.waila.api.IWailaDataAccessor;
import wailareborn.api.BlockContext;

/** Describes the block we look at to code written for Waila. */
final class WailaAccessor implements IWailaDataAccessor, IWailaCommonAccessor {

    private final BlockContext context;
    private final NBTTagCompound data;

    WailaAccessor(BlockContext context, NBTTagCompound data) {
        this.context = context;
        this.data = data;
    }

    @Override
    public World getWorld() {
        return context.world;
    }

    @Override
    public EntityPlayer getPlayer() {
        return context.player;
    }

    @Override
    public Block getBlock() {
        return context.block;
    }

    @Override
    public int getBlockID() {
        return Block.getIdFromBlock(context.block);
    }

    @Override
    public String getBlockQualifiedName() {
        return Block.blockRegistry.getNameForObject(context.block);
    }

    @Override
    public int getMetadata() {
        return context.meta;
    }

    @Override
    public TileEntity getTileEntity() {
        return context.tile;
    }

    @Override
    public Entity getEntity() {
        return null;
    }

    @Override
    public MovingObjectPosition getPosition() {
        return new MovingObjectPosition(context.x, context.y, context.z, context.side, getRenderingPosition());
    }

    @Override
    public Vec3 getRenderingPosition() {
        return Vec3.createVectorHelper(context.x, context.y, context.z);
    }

    @Override
    public NBTTagCompound getNBTData() {
        return data;
    }

    @Override
    public int getNBTInteger(NBTTagCompound tag, String key) {
        return tag.getInteger(key);
    }

    @Override
    public double getPartialFrame() {
        return 0;
    }

    @Override
    public ForgeDirection getSide() {
        return ForgeDirection.getOrientation(context.side);
    }

    @Override
    public ItemStack getStack() {
        return context.stack;
    }
}
