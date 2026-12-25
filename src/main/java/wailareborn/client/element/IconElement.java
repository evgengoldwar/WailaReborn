package wailareborn.client.element;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.fluids.FluidStack;

import wailareborn.api.Element;
import wailareborn.client.render.Draw;
import wailareborn.client.render.Items;

/** Small picture of an item or a fluid for the start of a line. */
public class IconElement extends Element {

    private static final int SIZE = 10;

    /** At most one of them is set. */
    private final ItemStack stack;
    private final FluidStack fluid;

    public IconElement(ItemStack stack, FluidStack fluid) {
        this.stack = stack;
        this.fluid = fluid;
    }

    @Override
    public int getWidth() {
        return SIZE + 3;
    }

    @Override
    public int getHeight() {
        return SIZE + 2;
    }

    @Override
    public void draw(int x, int y, int width, float alpha) {
        // Icons cannot be made transparent, so they disappear halfway through the fade.
        if (stack != null) {
            if (alpha > 0.5f) Items.draw(stack, x, y, SIZE, 1);
            return;
        }
        IIcon icon = fluid == null ? null
            : fluid.getFluid()
                .getIcon(fluid);
        if (icon == null) return;
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);
        Draw.tiled(
            icon,
            x,
            y,
            SIZE,
            SIZE,
            fluid.getFluid()
                .getColor(fluid),
            alpha);
    }
}
