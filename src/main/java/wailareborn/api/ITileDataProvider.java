package wailareborn.api;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

/** Server side: writes the data that an {@link IBlockProvider} needs. Runs on the server thread. */
public interface ITileDataProvider {

    void write(TileEntity tile, EntityPlayerMP player, NBTTagCompound data);
}
