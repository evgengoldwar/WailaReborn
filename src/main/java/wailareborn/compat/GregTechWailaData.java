package wailareborn.compat;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.interfaces.tileentity.IGregtechWailaProvider;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import wailareborn.api.ITileDataProvider;

/**
 * Server side: the data that GregTech multiblocks and their hatches prepare for Waila. Only loaded together with
 * GregTech and Waila.
 */
public class GregTechWailaData implements ITileDataProvider {

    static final String TAG = "gregtechWaila";

    /** Other machines are left out, their energy, recipe and contents are already in our tooltip. */
    static boolean isSupported(TileEntity tile) {
        if (!(tile instanceof IGregTechTileEntity) || !(tile instanceof IGregtechWailaProvider)) return false;
        IMetaTileEntity machine = ((IGregTechTileEntity) tile).getMetaTileEntity();
        return machine instanceof MTEMultiBlockBase || machine instanceof MTEHatch;
    }

    @Override
    public void write(TileEntity tile, EntityPlayerMP player, NBTTagCompound data) {
        if (!isSupported(tile)) return;
        NBTTagCompound tag = new NBTTagCompound();
        ((IGregtechWailaProvider) tile)
            .getWailaNBTData(player, tile, tag, tile.getWorldObj(), tile.xCoord, tile.yCoord, tile.zCoord);
        data.setTag(TAG, tag);
    }
}
