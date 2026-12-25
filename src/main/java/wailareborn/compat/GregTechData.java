package wailareborn.compat;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicBatteryBuffer;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.common.tileentities.machines.multi.MTEBrickedBlastFurnace;
import wailareborn.api.ITileDataProvider;

/** Server side: energy and recipe progress of GregTech machines. Only loaded together with GregTech. */
public class GregTechData implements ITileDataProvider {

    public static final String TAG = "gregtech";

    @Override
    public void write(TileEntity tile, EntityPlayerMP player, NBTTagCompound data) {
        if (!(tile instanceof IGregTechTileEntity)) return;
        IGregTechTileEntity base = (IGregTechTileEntity) tile;
        IMetaTileEntity machine = base.getMetaTileEntity();
        if (machine == null) return;

        NBTTagCompound tag = new NBTTagCompound();
        long stored = base.getStoredEU(), capacity = base.getEUCapacity();
        if (machine instanceof MTEBasicBatteryBuffer) {
            // The buffer itself holds little, most of the energy is in its batteries.
            long[] total = ((MTEBasicBatteryBuffer) machine).getStoredEnergy();
            stored = total[0];
            capacity = total[1];
        }
        if (capacity > 0) {
            tag.setLong("eu", stored);
            tag.setLong("maxEu", capacity);
        }
        // Other blocks use the progress for their charge, temperature or number of items.
        if (machine instanceof MTEBasicMachine) {
            MTEBasicMachine basic = (MTEBasicMachine) machine;
            // Out of energy the recipe stands still, but the machine keeps its duration.
            if (base.isActive() && !basic.mStuttering) progress(tag, basic.mProgresstime, basic.mMaxProgresstime);
        } else if (machine instanceof MTEMultiBlockBase || machine instanceof MTEBrickedBlastFurnace) {
            progress(tag, base.getProgress(), base.getMaxProgress());
        }
        data.setTag(TAG, tag);
    }

    private static void progress(NBTTagCompound tag, int progress, int max) {
        // Losing power sets the progress to -100, which is a delay before the recipe starts over.
        if (max <= 0 || progress < 0) return;
        tag.setInteger("progress", progress);
        tag.setInteger("maxProgress", max);
    }
}
