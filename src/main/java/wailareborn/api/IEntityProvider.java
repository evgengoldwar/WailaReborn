package wailareborn.api;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;

/** Client side: adds rows to the tooltip of an entity. */
public interface IEntityProvider {

    /** @param serverData data sent by the server, empty when unavailable */
    void append(Entity entity, NBTTagCompound serverData, Tooltip tooltip);
}
