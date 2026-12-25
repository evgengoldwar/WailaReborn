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

import wailareborn.api.BlockContext;
import wailareborn.api.IBlockProvider;
import wailareborn.api.Tooltip;
import wailareborn.client.HarvestTool;
import wailareborn.client.element.BarElement;
import wailareborn.client.element.MachineElement;
import wailareborn.client.element.ToolsElement;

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
            tooltip.row("energy")
                .add(new BarElement("eu", (float) ((double) stored / capacity), 0xE8B923, label).withoutTrail());
        }

        int problems = data.getInteger("problems");
        if (problems != 0) {
            tooltip.row("problems")
                .add(new ToolsElement(tr("problems"), HarvestTool.maintenance(problems)));
        }

        int max = data.getInteger("maxProgress");
        int progress = Math.min(max, data.getInteger("progress"));
        // Also checked here, because servers with an older version send recipes that are not running.
        if (progress > 0) {
            String label = tr("recipe") + ": "
                + seconds(progress)
                + " / "
                + I18n.format("wailareborn.seconds", seconds(max));
            tooltip.row("recipe")
                .add(new BarElement("recipe", (float) progress / max, 0x3FA9F5, label).withoutTrail());
        }

        if (showsSlots(context.serverData)) {
            ItemStack[] inputs = slots(data, "inputs"), outputs = slots(data, "outputs");
            List<ItemStack> extras = new ArrayList<>();
            ItemStack circuit = circuit(context.serverData), special = single(data, "special"),
                power = single(data, "power");
            if (circuit != null) extras.add(circuit);
            if (special != null) extras.add(special);
            if (power != null) extras.add(power);
            if (inputs.length + outputs.length + extras.size() > 0) {
                float part = progress > 0 ? (float) progress / max : 0;
                tooltip.row("machine")
                    .add(new MachineElement(extras, power, inputs, outputs, part));
            }
        }
    }

    /** Whether the contents of the machine are drawn here and not as a plain grid of items. */
    static boolean showsSlots(NBTTagCompound serverData) {
        return serverData.getCompoundTag("gregtech")
            .hasKey("inputs");
    }

    static boolean hasCircuitSlot(NBTTagCompound serverData) {
        return serverData.getCompoundTag("gregtech")
            .getBoolean("circuitSlot");
    }

    /** @return the circuit chosen in the GUI, or null */
    static ItemStack circuit(NBTTagCompound serverData) {
        return single(serverData.getCompoundTag("gregtech"), "circuit");
    }

    private static ItemStack single(NBTTagCompound data, String key) {
        return data.hasKey(key) ? ItemStack.loadItemStackFromNBT(data.getCompoundTag(key)) : null;
    }

    private static ItemStack[] slots(NBTTagCompound data, String key) {
        NBTTagList tags = data.getTagList(key, Constants.NBT.TAG_COMPOUND);
        ItemStack[] slots = new ItemStack[tags.tagCount()];
        for (int i = 0; i < slots.length; i++) {
            NBTTagCompound tag = tags.getCompoundTagAt(i);
            if (!tag.hasNoTags()) slots[i] = ItemStack.loadItemStackFromNBT(tag);
        }
        return slots;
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
