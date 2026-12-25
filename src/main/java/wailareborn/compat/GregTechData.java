package wailareborn.compat;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicBatteryBuffer;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.util.GTUtility;
import gregtech.common.tileentities.machines.multi.MTEBrickedBlastFurnace;
import wailareborn.Config;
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
            if (base.isActive() && !basic.mStuttering) {
                progress(tag, basic.mProgresstime, basic.mMaxProgresstime);
                if (Config.sendInventories) outputs(tag, basic);
            }
        } else if (machine instanceof MTEMultiBlockBase || machine instanceof MTEBrickedBlastFurnace) {
            progress(tag, base.getProgress(), base.getMaxProgress());
        }
        data.setTag(TAG, tag);
    }

    /** What the running recipe will give. Chances are already rolled when a recipe starts, so this is exact. */
    private static void outputs(NBTTagCompound tag, MTEBasicMachine machine) {
        List<ItemStack> merged = new ArrayList<>();
        for (ItemStack output : machine.mOutputItems) {
            if (output == null || output.getItem() == null || output.stackSize <= 0) continue;
            ItemStack same = null;
            for (ItemStack other : merged) {
                if (other.isItemEqual(output) && ItemStack.areItemStackTagsEqual(other, output)) same = other;
            }
            if (same == null) {
                merged.add(output.copy());
            } else {
                same.stackSize += output.stackSize;
            }
        }
        NBTTagList items = new NBTTagList();
        for (ItemStack stack : merged) {
            NBTTagCompound item = stack.writeToNBT(new NBTTagCompound());
            // The vanilla count is a byte.
            item.setInteger("amount", stack.stackSize);
            items.appendTag(item);
        }
        if (items.tagCount() > 0) tag.setTag("outputs", items);

        FluidStack fluid = machine.mOutputFluid;
        if (fluid == null || fluid.amount <= 0) return;
        tag.setTag("outputFluid", fluid.writeToNBT(new NBTTagCompound()));
        ItemStack icon = GTUtility.getFluidDisplayStack(fluid, false);
        if (icon != null) tag.setTag("outputFluidIcon", icon.writeToNBT(new NBTTagCompound()));
    }

    private static void progress(NBTTagCompound tag, int progress, int max) {
        // Losing power sets the progress to -100, which is a delay before the recipe starts over.
        if (max <= 0 || progress < 0) return;
        tag.setInteger("progress", progress);
        tag.setInteger("maxProgress", max);
    }
}
