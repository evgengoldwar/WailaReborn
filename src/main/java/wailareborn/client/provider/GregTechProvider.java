package wailareborn.client.provider;

import static wailareborn.client.provider.VanillaBlockProvider.tr;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fluids.FluidStack;

import wailareborn.api.BlockContext;
import wailareborn.api.IBlockProvider;
import wailareborn.api.Tooltip;
import wailareborn.client.element.BarElement;
import wailareborn.client.element.LineElement;
import wailareborn.client.element.RecipeElement;
import wailareborn.client.render.Items;

/** Bars for the energy and recipe of GregTech machines. Does not use any GregTech classes. */
public class GregTechProvider implements IBlockProvider {

    private static final String[] SUFFIXES = { "", "k", "M", "G", "T", "P", "E" };

    @Override
    public void append(BlockContext context, Tooltip tooltip) {
        NBTTagCompound data = context.serverData.getCompoundTag("gregtech");
        long stored = data.getLong("eu"), capacity = data.getLong("maxEu");
        if (capacity > 0) {
            // Steam is not here, steam machines already show it as a fluid.
            boolean exact = capacity < 100000;
            String label = (exact ? stored + " / " + capacity : compact(stored) + " / " + compact(capacity)) + " EU";
            tooltip.add(new BarElement("eu", (float) ((double) stored / capacity), 0xE8B923, label).withoutTrail());
        }

        int max = data.getInteger("maxProgress");
        int progress = Math.min(max, data.getInteger("progress"));
        // Also checked here, because servers with an older version send recipes that are not running.
        if (progress > 0) {
            String label = tr("recipe") + ": "
                + seconds(progress)
                + " / "
                + I18n.format("wailareborn.seconds", seconds(max));
            tooltip.add(new BarElement("recipe", (float) progress / max, 0x3FA9F5, label).withoutTrail());
            if (showsRecipe(context.serverData)) recipe(data, (float) progress / max, tooltip);
        }
    }

    /** Whether the contents of the machine are already part of the recipe. */
    static boolean showsRecipe(NBTTagCompound serverData) {
        NBTTagCompound data = serverData.getCompoundTag("gregtech");
        return data.getInteger("progress") > 0 && (data.hasKey("outputs") || data.hasKey("outputFluid"));
    }

    private static void recipe(NBTTagCompound data, float progress, Tooltip tooltip) {
        List<ItemStack> outputs = stacks(data, "outputs");
        FluidStack fluid = FluidStack.loadFluidStackFromNBT(data.getCompoundTag("outputFluid"));
        ItemStack icon = ItemStack.loadItemStackFromNBT(data.getCompoundTag("outputFluidIcon"));
        boolean hasFluid = fluid != null && icon != null;
        if (hasFluid) {
            icon.stackSize = fluid.amount;
            outputs.add(icon);
        }

        if (outputs.size() == 1) {
            ItemStack only = outputs.get(0);
            String name = hasFluid ? fluid.getLocalizedName() : only.getDisplayName();
            String amount = hasFluid ? fluid.amount + " mB" : "x " + only.stackSize;
            // The amount is written next to the icon.
            only.stackSize = 1;
            tooltip.add(new RecipeElement(stacks(data, "inputs"), outputs, progress, name, amount));
        } else if (!outputs.isEmpty()) {
            tooltip.add(new RecipeElement(stacks(data, "inputs"), outputs, progress, null, null));
        }

        List<ItemStack> ready = stacks(data, "ready");
        if (ready.isEmpty()) return;
        LineElement line = new LineElement().text(tr("ready") + ": ");
        for (ItemStack stack : ready) {
            line.icon(stack)
                .text(Items.shorten(stack.stackSize) + "  ");
        }
        tooltip.add(line);
    }

    private static List<ItemStack> stacks(NBTTagCompound data, String key) {
        NBTTagList tags = data.getTagList(key, Constants.NBT.TAG_COMPOUND);
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < tags.tagCount(); i++) {
            NBTTagCompound tag = tags.getCompoundTagAt(i);
            ItemStack stack = ItemStack.loadItemStackFromNBT(tag);
            if (stack == null) continue;
            stack.stackSize = tag.getInteger("amount");
            stacks.add(stack);
        }
        return stacks;
    }

    private static String seconds(int ticks) {
        return String.format(Locale.ROOT, "%.1f", ticks / 20f);
    }

    /** Short form such as 1.25M. Rounds down, so that only a full storage looks full. */
    static String compact(long value) {
        if (value < 1000) return Long.toString(value);
        int power = 0;
        long unit = 1;
        while (power < SUFFIXES.length - 1 && value / unit >= 1000) {
            unit *= 1000;
            power++;
        }
        long hundredths = value / (unit / 100);
        String text = String.format(Locale.ROOT, "%d.%02d", hundredths / 100, hundredths % 100);
        return text.replaceAll("\\.?0+$", "") + SUFFIXES[power];
    }
}
