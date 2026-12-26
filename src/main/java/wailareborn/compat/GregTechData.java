package wailareborn.compat;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;

import gregtech.api.interfaces.IConfigurationCircuitSupport;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicBatteryBuffer;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.common.tileentities.machines.multi.MTEBrickedBlastFurnace;
import wailareborn.Config;
import wailareborn.api.ITileDataProvider;
import wailareborn.server.ItemPreview;

/** Server side: energy and recipe progress of GregTech machines. Only loaded together with GregTech. */
public class GregTechData implements ITileDataProvider {

    public static final String TAG = "gregtech";

    public static boolean canUseInventory(TileEntity tile, EntityPlayerMP player) {
        if (tile instanceof BaseMetaTileEntity) {
            BaseMetaTileEntity base = (BaseMetaTileEntity) tile;
            if (base.privateAccess() && !player.getUniqueID()
                .equals(base.getOwnerUuid())) return false;
            // GT's isUseableByPlayer assigns ownership to the first person who checks an unowned machine.
            // Looking at the machine must not claim it. Use the same non-mutating checks in that case.
            if ("Player".equals(base.getOwnerName())) {
                IMetaTileEntity machine = base.getMetaTileEntity();
                return machine != null && base.getTimer() > 1
                    && player.getDistanceSq(tile.xCoord + 0.5, tile.yCoord + 0.5, tile.zCoord + 0.5) < 64
                    && machine.isAccessAllowed(player);
            }
        }
        return ((IInventory) tile).isUseableByPlayer(player);
    }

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
            }
            if (Config.sendInventories) slots(tag, basic);
        } else if (machine instanceof MTEMultiBlockBase || machine instanceof MTEBrickedBlastFurnace) {
            progress(tag, base.getProgress(), base.getMaxProgress());
            if (machine instanceof MTEMultiBlockBase) problems(tag, (MTEMultiBlockBase) machine);
        }
        if (Config.sendInventories) circuit(tag, machine);
        data.setTag(TAG, tag);
    }

    /** One bit for each tool that is needed for repairs, in the order of {@link GregTechTools#maintenance}. */
    private static void problems(NBTTagCompound tag, MTEMultiBlockBase machine) {
        if (!machine.mMachine || machine.getRepairStatus() == machine.getIdealStatus()) return;
        int problems = (machine.mWrench ? 0 : 1) | (machine.mScrewdriver ? 0 : 2)
            | (machine.mSoftMallet ? 0 : 4)
            | (machine.mHardHammer ? 0 : 8)
            | (machine.mSolderingTool ? 0 : 16)
            | (machine.mCrowbar ? 0 : 32);
        if (problems != 0) tag.setInteger("problems", problems);
    }

    /** Contents of the input and output slots, in order and with the empty ones. */
    private static void slots(NBTTagCompound tag, MTEBasicMachine machine) {
        tag.setTag("inputs", slots(machine, machine.getInputSlot(), machine.mInputSlotCount));
        // These two are only shown when there is something in them. The first is for data sticks and the like.
        single(tag, "special", machine.getStackInSlot(machine.getSpecialSlotIndex()));
        single(tag, "power", machine.getStackInSlot(machine.dechargerSlotStartIndex()));
        tag.setTag("outputs", slots(machine, machine.getOutputSlot(), machine.mOutputItems.length));
    }

    private static void single(NBTTagCompound tag, String key, ItemStack stack) {
        if (stack == null || stack.getItem() == null || stack.stackSize <= 0) return;
        tag.setTag(key, ItemPreview.of(stack));
    }

    private static NBTTagList slots(IMetaTileEntity machine, int first, int count) {
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < count; i++) {
            ItemStack stack = machine.getStackInSlot(first + i);
            NBTTagCompound slot = stack != null && stack.getItem() != null && stack.stackSize > 0
                ? ItemPreview.of(stack)
                : new NBTTagCompound();
            list.appendTag(slot);
        }
        return list;
    }

    /** The circuit chosen in the GUI of a machine or an input bus. Its stack size is 0, because it is no real item. */
    private static void circuit(NBTTagCompound tag, IMetaTileEntity machine) {
        if (!(machine instanceof IConfigurationCircuitSupport)) return;
        IConfigurationCircuitSupport support = (IConfigurationCircuitSupport) machine;
        if (!support.allowSelectCircuit()) return;
        tag.setBoolean("circuitSlot", true);
        int slot = support.getCircuitSlot();
        // The debug bus has one of its items at this number and keeps the circuit only in its real inventory.
        ItemStack[] inventory = machine.getRealInventory();
        ItemStack circuit = inventory != null && slot >= 0 && slot < inventory.length ? inventory[slot] : null;
        if (circuit == null) {
            circuit = machine.getStackInSlot(slot);
            if (circuit != null && circuit.stackSize > 0) return;
        }
        if (circuit == null || circuit.getItem() == null) return;
        circuit = circuit.copy();
        circuit.stackSize = 1;
        tag.setTag("circuit", ItemPreview.of(circuit));
    }

    private static void progress(NBTTagCompound tag, int progress, int max) {
        // Losing power sets the progress to -100, which is a delay before the recipe starts over.
        if (max <= 0 || progress < 0) return;
        tag.setInteger("progress", progress);
        tag.setInteger("maxProgress", max);
    }
}
