package wailareborn.compat;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import WayofTime.alchemicalWizardry.api.altarRecipeRegistry.AltarRecipe;
import WayofTime.alchemicalWizardry.api.altarRecipeRegistry.AltarRecipeRegistry;
import WayofTime.alchemicalWizardry.api.tile.IBloodAltar;
import WayofTime.alchemicalWizardry.common.tileEntity.TEAltar;
import wailareborn.Config;
import wailareborn.api.ITileDataProvider;

/** Life essence in the main tank of a blood altar. Only loaded together with Blood Magic. */
public class BloodMagicData implements ITileDataProvider {

    public static final String TAG = "bloodMagic";

    public static boolean handles(TileEntity tile) {
        return tile instanceof IBloodAltar;
    }

    @Override
    public void write(TileEntity tile, EntityPlayerMP player, NBTTagCompound data) {
        if (!Config.sendBloodMagic || !(tile instanceof IBloodAltar)) return;
        IBloodAltar altar = (IBloodAltar) tile;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("stored", altar.getCurrentBlood());
        tag.setInteger("max", altar.getCapacity());
        tag.setInteger("tier", altar.getTier());
        data.setTag(TAG, tag);
        if (tile instanceof TEAltar) progress((TEAltar) tile, tag);
    }

    private static void progress(TEAltar altar, NBTTagCompound tag) {
        int progress = altar.getProgress();
        if (progress <= 0 || !altar.isActive()) return;
        ItemStack input = altar.getStackInSlot(0);
        if (input == null || input.stackSize <= 0) return;
        AltarRecipe recipe = AltarRecipeRegistry.getAltarRecipeForItemAndTier(input, altar.getTier());
        // Charging an orb has no fixed cost. Crafting consumes the recipe's LP for each item in the stack.
        if (recipe == null || recipe.getCanBeFilled() || recipe.getLiquidRequired() <= 0) return;
        tag.setLong("progress", progress);
        tag.setLong("maxProgress", (long) recipe.getLiquidRequired() * input.stackSize);
    }
}
