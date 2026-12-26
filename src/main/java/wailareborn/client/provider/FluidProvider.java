package wailareborn.client.provider;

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
        // The altar also exposes its Life Essence as a Forge tank.
        if (context.serverData.getCompoundTag("bloodMagic")
            .hasKey("max")) return;
        NBTTagList tanks = context.serverData.getTagList("tanks", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < tanks.tagCount(); i++) {
            NBTTagCompound tag = tanks.getCompoundTagAt(i);
            FluidStack fluid = FluidStack.loadFluidStackFromNBT(tag);
            tooltip.row("fluids")
                .add(FluidElement.tank("tank" + i, fluid, tag.getInteger("capacity")));
        }
    }
}
