package wailareborn.client.provider;

import static wailareborn.client.provider.VanillaBlockProvider.tr;

import java.util.Locale;

import net.minecraft.client.resources.I18n;
import net.minecraft.nbt.NBTTagCompound;

import wailareborn.api.BlockContext;
import wailareborn.api.IBlockProvider;
import wailareborn.api.Tooltip;
import wailareborn.client.element.BarElement;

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
        }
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
