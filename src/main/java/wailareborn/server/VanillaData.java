package wailareborn.server;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockJukebox;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.tileentity.TileEntityNote;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import wailareborn.Config;
import wailareborn.Errors;

/** Data of vanilla tile entities and of everything that uses the vanilla inventory and Forge fluid interfaces. */
public final class VanillaData {

    private static final int MAX_ITEMS = 108;
    /** Items can carry a lot of data, such as filled backpacks. */
    private static final int MAX_ITEM_BYTES = 11000;
    private static final int MAX_TANKS = 4;

    private VanillaData() {}

    public static void writeTile(TileEntity tile, EntityPlayerMP player, NBTTagCompound data) {
        if (tile instanceof TileEntityFurnace) {
            TileEntityFurnace furnace = (TileEntityFurnace) tile;
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("cook", furnace.furnaceCookTime);
            tag.setInteger("burn", furnace.furnaceBurnTime);
            tag.setInteger("fuel", furnace.currentItemBurnTime);
            for (int slot = 0; Config.sendInventories && slot < 3; slot++) {
                ItemStack stack = furnace.getStackInSlot(slot);
                if (stack != null) tag.setTag("slot" + slot, stack.writeToNBT(new NBTTagCompound()));
            }
            data.setTag("furnace", tag);
        } else if (tile instanceof TileEntityBrewingStand) {
            data.setInteger("brewing", ((TileEntityBrewingStand) tile).getBrewTime());
        } else if (tile instanceof TileEntityNote) {
            data.setInteger("note", ((TileEntityNote) tile).note);
        } else if (tile instanceof BlockJukebox.TileEntityJukebox) {
            ItemStack record = ((BlockJukebox.TileEntityJukebox) tile).func_145856_a();
            if (record != null) data.setTag("record", record.writeToNBT(new NBTTagCompound()));
        }
        // Drives already sent their cells, without everything that is stored in them.
        boolean cells = data.getCompoundTag("ae2")
            .hasKey("cells");
        if (Config.sendInventories && !cells && tile instanceof IInventory && !(tile instanceof TileEntityFurnace)) {
            writeInventory(resolveChest(tile), data);
        }
        if (tile instanceof IFluidHandler) {
            writeTanks((IFluidHandler) tile, data);
        }
    }

    /** Both halves of a double chest. Only the given half if something keeps the chest from opening. */
    private static IInventory resolveChest(TileEntity tile) {
        Block block = tile.getBlockType();
        if (block instanceof BlockChest) {
            IInventory whole = ((BlockChest) block)
                .func_149951_m(tile.getWorldObj(), tile.xCoord, tile.yCoord, tile.zCoord);
            if (whole != null) return whole;
        }
        return (IInventory) tile;
    }

    private static void writeInventory(IInventory inventory, NBTTagCompound data) {
        List<ItemStack> merged = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        int size = inventory.getSizeInventory();
        int used = 0, more = 0;
        for (int slot = 0; slot < size; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack == null || stack.getItem() == null || stack.stackSize <= 0) continue;
            used++;
            int same = -1;
            for (int i = 0; i < merged.size() && same < 0; i++) {
                if (merged.get(i)
                    .isItemEqual(stack) && ItemStack.areItemStackTagsEqual(merged.get(i), stack)) same = i;
            }
            if (same >= 0) {
                // Debug buses have more than two billion of each item.
                counts.set(same, (int) Math.min(Integer.MAX_VALUE, (long) counts.get(same) + stack.stackSize));
            } else if (merged.size() < MAX_ITEMS) {
                merged.add(stack);
                counts.add(stack.stackSize);
            } else {
                more++;
            }
        }
        NBTTagList items = new NBTTagList();
        for (int i = 0; i < merged.size(); i++) {
            NBTTagCompound tag = merged.get(i)
                .writeToNBT(new NBTTagCompound());
            // The vanilla count is a byte, which is too small for the sum of several stacks.
            tag.setInteger("total", counts.get(i));
            items.appendTag(tag);
        }
        while (items.tagCount() > 1 && size(items) > MAX_ITEM_BYTES) {
            for (int i = items.tagCount() / 2; i > 0; i--) {
                items.removeTag(items.tagCount() - 1);
                more++;
            }
        }
        data.setTag("items", items);
        data.setInteger("more", more);
        data.setInteger("used", used);
        data.setInteger("size", size);
    }

    private static int size(NBTTagList items) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("items", items);
        try {
            return CompressedStreamTools.compress(tag).length;
        } catch (IOException e) {
            Errors.report("size of an inventory", e);
            return 0;
        }
    }

    private static void writeTanks(IFluidHandler handler, NBTTagCompound data) {
        FluidTankInfo[] infos = handler.getTankInfo(ForgeDirection.UNKNOWN);
        if (infos == null) return;
        NBTTagList tanks = new NBTTagList();
        for (FluidTankInfo info : infos) {
            if (info == null || tanks.tagCount() >= MAX_TANKS) continue;
            NBTTagCompound tag = new NBTTagCompound();
            if (info.fluid != null) info.fluid.writeToNBT(tag);
            tag.setInteger("capacity", info.capacity);
            tanks.appendTag(tag);
        }
        data.setTag("tanks", tanks);
    }

    public static void writeEntity(Entity entity, EntityPlayerMP player, NBTTagCompound data) {
        if (Config.sendAnimals && entity instanceof EntityAnimal) {
            if (((EntityAnimal) entity).isInLove()) data.setBoolean("love", true);
            if (entity instanceof EntityChicken && !((EntityChicken) entity).isChild()
                && !((EntityChicken) entity).func_152116_bZ()) {
                data.setInteger("egg", ((EntityChicken) entity).timeUntilNextEgg);
            }
        }
        // Effects of players are left out, they would be an unfair advantage in PvP.
        if (!Config.sendEffects || !(entity instanceof EntityLivingBase) || entity instanceof EntityPlayer) return;
        NBTTagList effects = new NBTTagList();
        for (Object o : ((EntityLivingBase) entity).getActivePotionEffects()) {
            effects.appendTag(((PotionEffect) o).writeCustomPotionEffectToNBT(new NBTTagCompound()));
        }
        data.setTag("effects", effects);
    }
}
