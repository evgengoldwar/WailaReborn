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
import mcp.mobius.waila.api.IWailaEntityAccessor;

/** Describes the entity we look at to code written for Waila. */
final class WailaEntityAccessor implements IWailaEntityAccessor, IWailaCommonAccessor {

    private final Entity entity;
    private final EntityPlayer player;
    private final NBTTagCompound data;

    WailaEntityAccessor(Entity entity, EntityPlayer player, NBTTagCompound data) {
        this.entity = entity;
        this.player = player;
        this.data = data;
    }

    @Override
    public World getWorld() {
        return entity.worldObj;
    }

    @Override
    public EntityPlayer getPlayer() {
        return player;
    }

    @Override
    public Entity getEntity() {
        return entity;
    }

    @Override
    public MovingObjectPosition getPosition() {
        return new MovingObjectPosition(entity);
    }

    @Override
    public Vec3 getRenderingPosition() {
        return Vec3.createVectorHelper(entity.posX, entity.posY, entity.posZ);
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

    // There is no block.

    @Override
    public Block getBlock() {
        return null;
    }

    @Override
    public int getBlockID() {
        return 0;
    }

    @Override
    public String getBlockQualifiedName() {
        return "";
    }

    @Override
    public int getMetadata() {
        return 0;
    }

    @Override
    public TileEntity getTileEntity() {
        return null;
    }

    @Override
    public ForgeDirection getSide() {
        return ForgeDirection.UNKNOWN;
    }

    @Override
    public ItemStack getStack() {
        return null;
    }
}
