package wailareborn.client.provider;

import static wailareborn.client.provider.VanillaBlockProvider.tr;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fluids.FluidStack;

import wailareborn.api.BlockContext;
import wailareborn.api.IBlockProvider;
import wailareborn.api.Tooltip;
import wailareborn.client.element.FluidElement;

/** Tanks of any block. Separate from the rest, so that they are above everything else. */
public class FluidProvider implements IBlockProvider {

    @Override
    public void append(BlockContext context, Tooltip tooltip) {
        NBTTagList tanks = context.serverData.getTagList("tanks", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < tanks.tagCount(); i++) {
            NBTTagCompound tag = tanks.getCompoundTagAt(i);
            int capacity = tag.getInteger("capacity");
            FluidStack fluid = FluidStack.loadFluidStackFromNBT(tag);
            if (fluid == null || fluid.amount <= 0) {
                tooltip.bar("tank" + i, 0, 0, tr("empty") + ", " + capacity + " mB");
            } else {
                String label = fluid.getLocalizedName() + " " + fluid.amount + " / " + capacity + " mB";
                tooltip.add(new FluidElement("tank" + i, fluid, capacity, label));
            }
        }
    }
}
