package wailareborn.server;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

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
            if (!Config.sendInventories) tag.setBoolean("itemsHidden", true);
            for (int slot = 0; Config.sendInventories && slot < 3; slot++) {
                ItemStack stack = furnace.getStackInSlot(slot);
                if (stack != null) tag.setTag("slot" + slot, ItemPreview.of(stack));
            }
            data.setTag("furnace", tag);
        } else if (tile instanceof TileEntityBrewingStand) {
            data.setInteger("brewing", ((TileEntityBrewingStand) tile).getBrewTime());
        } else if (tile instanceof TileEntityNote) {
            data.setInteger("note", ((TileEntityNote) tile).note);
        } else if (Config.sendInventories && tile instanceof BlockJukebox.TileEntityJukebox) {
            ItemStack record = ((BlockJukebox.TileEntityJukebox) tile).func_145856_a();
            if (record != null) data.setTag("record", ItemPreview.of(record));
        }
        // Machines already sent the ordered input and output slots. Do not send a second, merged copy.
        if (Config.sendInventories && tile instanceof IInventory
            && !(tile instanceof TileEntityFurnace)
            && !data.getCompoundTag("gregtech")
                .hasKey("inputs")) {
            IInventory inventory = TileAccess.inventory(tile, player);
            if (inventory != null) writeInventory(inventory, data);
        }
        if (tile instanceof IFluidHandler) {
            writeTanks((IFluidHandler) tile, data);
        }
    }

    /** Preserve first-slot order and compare the complete server stack before reducing its tag for display. */
    private static final class Group {

        final ItemStack stack;
        int total;

        Group(ItemStack stack) {
            this.stack = stack;
            this.total = stack.stackSize;
        }

        @Override
        public int hashCode() {
            int hash = 31 * System.identityHashCode(stack.getItem()) + stack.getItemDamage();
            return 31 * hash + (stack.getTagCompound() == null ? 0
                : stack.getTagCompound()
                    .hashCode());
        }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof Group)) return false;
            ItemStack other = ((Group) obj).stack;
            return stack.isItemEqual(other) && ItemStack.areItemStackTagsEqual(stack, other);
        }
    }

    private static void writeInventory(IInventory inventory, NBTTagCompound data) {
        Map<Group, Group> merged = new LinkedHashMap<>();
        int size = inventory.getSizeInventory();
        int used = 0, more = 0;
        for (int slot = 0; slot < size; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack == null || stack.getItem() == null || stack.stackSize <= 0) continue;
            used++;
            Group key = new Group(stack);
            Group same = merged.get(key);
            if (same != null) {
                // Debug buses have more than two billion of each item.
                same.total = (int) Math.min(Integer.MAX_VALUE, (long) same.total + stack.stackSize);
            } else if (merged.size() < MAX_ITEMS) {
                merged.put(key, key);
            } else {
                more++;
            }
        }
        NBTTagList items = new NBTTagList();
        boolean hasTags = false;
        for (Group group : merged.values()) {
            NBTTagCompound tag = ItemPreview.of(group.stack);
            hasTags |= tag.hasKey("tag");
            // The vanilla count is a byte, which is too small for the sum of several stacks.
            tag.setInteger("total", group.total);
            items.appendTag(tag);
        }
        // Even 108 plain stacks fit comfortably. Only run an extra compression pass for custom tags.
        while (hasTags && items.tagCount() > 1 && size(items) > MAX_ITEM_BYTES) {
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
