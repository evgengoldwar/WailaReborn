package wailareborn.compat;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaEntityProvider;
import mcp.mobius.waila.api.impl.ModuleRegistrar;
import mcp.mobius.waila.utils.AccessHelper;
import mcp.mobius.waila.utils.NBTUtil;
import wailareborn.Errors;

/** Server side: the data that other mods prepare for Waila. Only loaded together with Waila. */
public final class WailaData {

    static final String TAG = "waila";
    /** More would use up the space for our own data. */
    private static final int MAX_BYTES = 20000;

    private WailaData() {}

    /** Whether the lines of a block would be wrong without data from the server. */
    static boolean isNeeded(Block block, TileEntity tile) {
        ModuleRegistrar registrar = ModuleRegistrar.instance();
        return tile != null && (registrar.hasNBTProviders(block) || registrar.hasNBTProviders(tile)
            || registrar.hasSyncedNBTKeys(block)
            || registrar.hasSyncedNBTKeys(tile));
    }

    static boolean isNeeded(Entity entity) {
        ModuleRegistrar registrar = ModuleRegistrar.instance();
        return registrar.hasNBTEntityProviders(entity) || registrar.hasSyncedNBTKeys(entity);
    }

    public static void writeTile(TileEntity tile, EntityPlayerMP player, NBTTagCompound data) {
        Block block = tile.getBlockType();
        if (!isNeeded(block, tile)) return;
        ModuleRegistrar registrar = ModuleRegistrar.instance();
        NBTTagCompound tag = new NBTTagCompound();
        if (registrar.hasNBTProviders(block) || registrar.hasNBTProviders(tile)) {
            tag.setInteger("x", tile.xCoord);
            tag.setInteger("y", tile.yCoord);
            tag.setInteger("z", tile.zCoord);
            for (List<IWailaDataProvider> providers : registrar.getNBTProviders(block)
                .values()) {
                for (IWailaDataProvider provider : providers) tag = write(provider, tile, player, tag);
            }
            for (List<IWailaDataProvider> providers : registrar.getNBTProviders(tile)
                .values()) {
                for (IWailaDataProvider provider : providers) tag = write(provider, tile, player, tag);
            }
        } else {
            HashSet<String> keys = new HashSet<>(registrar.getSyncedNBTKeys(block));
            keys.addAll(registrar.getSyncedNBTKeys(tile));
            tile.writeToNBT(tag);
            tag = NBTUtil.createTag(tag, keys);
        }
        add(tag, data, tile.getClass());
    }

    private static NBTTagCompound write(IWailaDataProvider provider, TileEntity tile, EntityPlayerMP player,
        NBTTagCompound tag) {
        World world = tile.getWorldObj();
        int x = tile.xCoord, y = tile.yCoord, z = tile.zCoord;
        try {
            NBTTagCompound result;
            try {
                result = provider.getNBTData(player, tile, tag, world, x, y, z);
            } catch (AbstractMethodError | NoSuchMethodError e) {
                // Written for a version of Waila from before the player was passed on.
                result = AccessHelper.getNBTData(provider, tile, tag, world, x, y, z);
            }
            return result == null ? tag : result;
        } catch (Exception | LinkageError e) {
            Errors.report("Waila data from " + provider.getClass(), e);
            return tag;
        }
    }

    public static void writeEntity(Entity entity, EntityPlayerMP player, NBTTagCompound data) {
        if (!isNeeded(entity)) return;
        ModuleRegistrar registrar = ModuleRegistrar.instance();
        NBTTagCompound tag = new NBTTagCompound();
        if (registrar.hasNBTEntityProviders(entity)) {
            for (List<IWailaEntityProvider> providers : registrar.getNBTEntityProviders(entity)
                .values()) {
                for (IWailaEntityProvider provider : providers) tag = write(provider, entity, player, tag);
            }
        } else {
            entity.writeToNBT(tag);
            tag = NBTUtil.createTag(tag, registrar.getSyncedNBTKeys(entity));
        }
        add(tag, data, entity.getClass());
    }

    private static NBTTagCompound write(IWailaEntityProvider provider, Entity entity, EntityPlayerMP player,
        NBTTagCompound tag) {
        try {
            NBTTagCompound result;
            try {
                result = provider.getNBTData(player, entity, tag, entity.worldObj);
            } catch (AbstractMethodError | NoSuchMethodError e) {
                result = AccessHelper.getNBTData(provider, entity, tag);
            }
            return result == null ? tag : result;
        } catch (Exception | LinkageError e) {
            Errors.report("Waila data from " + provider.getClass(), e);
            return tag;
        }
    }

    private static void add(NBTTagCompound tag, NBTTagCompound data, Class<?> source) {
        try {
            if (CompressedStreamTools.compress(tag).length <= MAX_BYTES) data.setTag(TAG, tag);
            else data.setBoolean("wailaRebornPartial", true);
        } catch (IOException e) {
            Errors.report("Waila data of " + source, e);
        }
    }
}
