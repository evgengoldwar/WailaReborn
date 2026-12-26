package wailareborn.client.provider;

import static wailareborn.client.provider.VanillaBlockProvider.tr;

import net.minecraft.block.material.Material;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import wailareborn.api.BlockContext;
import wailareborn.api.IBlockProvider;
import wailareborn.api.Tooltip;

/** Properties of a fluid in the world. */
public class FluidBlockProvider implements IBlockProvider {

    @Override
    public void append(BlockContext context, Tooltip tooltip) {
        Fluid fluid = FluidRegistry.lookupFluidForBlock(context.block);
        // Only the still blocks of the vanilla fluids are registered.
        if (fluid == null && context.block.getMaterial() == Material.water) fluid = FluidRegistry.WATER;
        if (fluid == null && context.block.getMaterial() == Material.lava) fluid = FluidRegistry.LAVA;
        if (fluid == null) return;
        tooltip.row("temperature")
            .property(tr("temperature"), temperature(fluid.getTemperature()), color(fluid.getTemperature()));
        tooltip.row("density")
            .property(tr("density"), Integer.toString(fluid.getDensity()));
        tooltip.row("viscosity")
            .property(tr("viscosity"), Integer.toString(fluid.getViscosity()));
        tooltip.row("light")
            .property(tr("light"), Integer.toString(fluid.getLuminosity()));
    }

    public static String temperature(int kelvin) {
        return kelvin + " K (" + (kelvin - 273) + " \u00b0C)";
    }

    private static int color(int kelvin) {
        return kelvin > 400 ? 0xFF8A4C : kelvin < 250 ? 0x7FD4FF : 0;
    }
}
