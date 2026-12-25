package wailareborn.client.element;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraftforge.fluids.FluidStack;

import wailareborn.client.render.Draw;

/** Tank filled with the texture of the fluid. */
public class FluidElement extends BarElement {

    private final FluidStack fluid;

    public FluidElement(String key, FluidStack fluid, int capacity, String label) {
        super(key, (float) fluid.amount / Math.max(1, capacity), 0x3F76E4, label);
        this.fluid = fluid;
    }

    @Override
    protected void fill(float x, float y, float width, float height, float alpha) {
        IIcon icon = fluid.getFluid()
            .getIcon(fluid);
        if (icon == null) {
            super.fill(x, y, width, height, alpha);
            return;
        }
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);
        Draw.tiled(
            icon,
            x,
            y,
            width,
            height,
            fluid.getFluid()
                .getColor(fluid),
            alpha);
    }
}
