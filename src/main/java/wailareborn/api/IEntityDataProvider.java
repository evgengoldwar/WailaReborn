package wailareborn.api;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

/** Server side: writes the data that an {@link IEntityProvider} needs. Runs on the server thread. */
public interface IEntityDataProvider {

    void write(Entity entity, EntityPlayerMP player, NBTTagCompound data);
}
