package wailareborn.client.provider;

import static wailareborn.client.Numbers.compact;
import static wailareborn.client.provider.VanillaBlockProvider.seconds;
import static wailareborn.client.provider.VanillaBlockProvider.tr;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fluids.FluidStack;

import wailareborn.api.BlockContext;
import wailareborn.api.IBlockProvider;
import wailareborn.api.Tooltip;
import wailareborn.client.Numbers;
import wailareborn.client.element.BarElement;
import wailareborn.client.element.CellsElement;
import wailareborn.client.element.IconElement;
import wailareborn.client.element.LineElement;

/** Channels, cells, energy and crafting of ME networks. Does not use any classes of Applied Energistics. */
public class NetworkProvider implements IBlockProvider {

    /** Name of the tag from the server. */
    private static final String TAG = "ae2";
    /** Networks without a limit still have a number for it. */
    private static final int MOST_CHANNELS = 1024;
    private static final int GOOD = 0x5BE06B, BAD = 0xFF5F5F, BUSY = 0xFFC857;

    @Override
    public void append(BlockContext context, Tooltip tooltip) {
        NBTTagCompound data = context.serverData.getCompoundTag(TAG);
        if (data.hasNoTags()) return;
        if (data.hasKey("channels")) channels(data.getInteger("channels"), data.getInteger("maxChannels"), tooltip);
        if (data.hasKey("energy")) energy(data.getCompoundTag("energy"), tooltip);
        if (data.hasKey("devices")) devices(data, tooltip);
        if (data.hasKey("cells")) cells(data.getTagList("cells", Constants.NBT.TAG_COMPOUND), tooltip);
        if (data.hasKey("cpu")) cpu(data.getCompoundTag("cpu"), tooltip);
        if (data.getInteger("cpus") > 0) jobs(data, tooltip);
    }

    /** Whether the cells are drawn here and not as a plain grid of items. */
    static boolean showsCells(NBTTagCompound serverData) {
        return serverData.getCompoundTag(TAG)
            .hasKey("cells");
    }

    public static void channels(int used, int max, Tooltip tooltip) {
        tooltip.row("channels");
        if (max <= 0 || max > MOST_CHANNELS) {
            tooltip.property(tr("channels"), Integer.toString(used));
            return;
        }
        float part = (float) used / max;
        String label = tr("channels") + ": " + used + " / " + max;
        tooltip.add(new BarElement("ae.channels", part, CellsElement.color(part), label).withoutTrail());
    }

    private static void energy(NBTTagCompound energy, Tooltip tooltip) {
        double stored = energy.getDouble("stored"), max = energy.getDouble("max");
        if (max > 0) {
            String label = tr("network") + ": " + Numbers.of("network", (long) stored, (long) max) + " AE";
            tooltip.row("aeEnergy")
                .add(new BarElement("ae.energy", (float) (stored / max), 0x9B6BFF, label).withoutTrail());
        }
        usage(energy.getDouble("usage"), energy.getDouble("income"), tooltip);
    }

    public static void usage(double usage, double income, Tooltip tooltip) {
        tooltip.row("aeUsage")
            .property(tr("usage"), rate(usage))
            .property(tr("income"), rate(income), income + 0.05 < usage ? BAD : GOOD);
    }

    private static String rate(double value) {
        return (value < 100 ? String.format("%.1f", value) : compact((long) value)) + " AE/t";
    }

    private static void devices(NBTTagCompound data, Tooltip tooltip) {
        tooltip.row("aeNetwork");
        if (data.getBoolean("conflict")) tooltip.property(tr("network"), tr("conflict"), BAD);
        else if (data.getBoolean("booting")) tooltip.property(tr("network"), tr("booting"), BUSY);
        devices(data.getInteger("devices"), data.getInteger("missing"), tooltip);
    }

    public static void devices(int devices, int missing, Tooltip tooltip) {
        tooltip.row("aeNetwork")
            .property(tr("devices"), Integer.toString(devices));
        if (missing > 0) tooltip.property(tr("withoutChannel"), Integer.toString(missing), BAD);
    }

    private static void cells(NBTTagList tags, Tooltip tooltip) {
        List<CellsElement.Cell> cells = new ArrayList<>();
        long used = 0, total = 0, types = 0, maxTypes = 0;
        for (int i = 0; i < tags.tagCount(); i++) {
            NBTTagCompound tag = tags.getCompoundTagAt(i);
            long bytes = tag.getLong("total"), most = tag.getLong("maxTypes");
            cells.add(
                new CellsElement.Cell(
                    ItemStack.loadItemStackFromNBT(tag),
                    bytes <= 0 ? -1 : (float) ((double) tag.getLong("used") / bytes),
                    most <= 0 ? 0 : (float) tag.getLong("types") / most));
            used += tag.getLong("used");
            total += bytes;
            types += tag.getLong("types");
            maxTypes += most;
        }
        if (cells.isEmpty()) {
            tooltip.row("cells")
                .text(tr("noCells"));
            return;
        }
        if (total > 0) {
            bytes(used, total, tooltip);
            types(types, maxTypes, tooltip);
        }
        tooltip.row("cellSlots")
            .add(new CellsElement(cells));
    }

    public static void bytes(long used, long total, Tooltip tooltip) {
        float part = (float) ((double) used / total);
        String label = I18n.format("wailareborn.bytes", Numbers.of("cells", used), Numbers.whole("cells", total));
        tooltip.row("cells")
            .add(new BarElement("ae.cells", part, CellsElement.color(part), label).withoutTrail());
    }

    public static void types(long types, long maxTypes, Tooltip tooltip) {
        tooltip.row("cellTypes")
            .property(tr("types"), types + " / " + maxTypes, types >= maxTypes ? BAD : 0);
    }

    private static void cpu(NBTTagCompound cpu, Tooltip tooltip) {
        tooltip.row("crafting");
        if (!cpu.getBoolean("busy")) {
            tooltip.property(tr("cpu"), tr("idle"), GOOD);
        } else {
            tooltip.add(output(cpu));
            if (cpu.getBoolean("suspended")) tooltip.property(tr("cpu"), tr("suspended"), BUSY);
            long start = cpu.getLong("start"), remaining = cpu.getLong("remaining");
            if (start > 0) {
                float part = Math.max(0, 1 - (float) ((double) remaining / start));
                progress(part, cpu.getLong("elapsed"), tooltip);
            }
        }
        info(cpu.getLong("storage"), cpu.getLong("usedStorage"), cpu.getInteger("processors"), tooltip);
    }

    /** @param elapsed milliseconds */
    public static void progress(float part, long elapsed, Tooltip tooltip) {
        String label = (int) (part * 100) + "%";
        // What is left takes as long as what is done. Too early this would only be a guess.
        if (part > 0.02f && part < 1) {
            long left = (long) (elapsed * (1 - part) / part / 50);
            label += " \u00b7 "
                + I18n.format("wailareborn.left", seconds((int) Math.min(Integer.MAX_VALUE - 20, left)));
        }
        tooltip.row("crafting")
            .add(new BarElement("ae.crafting", part, 0x3FA9F5, label).withoutTrail());
    }

    public static void info(long storage, long used, int processors, Tooltip tooltip) {
        tooltip.row("cpu");
        tooltip.property(tr("memory"), used > 0 ? compact(used) + " / " + compact(storage) : compact(storage));
        if (processors > 0) tooltip.property(tr("processors"), Integer.toString(processors));
    }

    private static void jobs(NBTTagCompound data, Tooltip tooltip) {
        int busy = data.getInteger("busy");
        jobs(busy, data.getInteger("cpus"), tooltip);
        NBTTagList jobs = data.getTagList("jobs", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < jobs.tagCount(); i++) tooltip.add(output(jobs.getCompoundTagAt(i)));
        if (busy > jobs.tagCount() && jobs.tagCount() > 0) {
            tooltip.text(I18n.format("wailareborn.items.more", busy - jobs.tagCount()));
        }
    }

    public static void jobs(int busy, int cpus, Tooltip tooltip) {
        tooltip.row("jobs")
            .property(tr("busy"), busy + " / " + cpus, busy >= cpus ? BUSY : GOOD);
    }

    /** What is crafted and how much of it. */
    private static LineElement output(NBTTagCompound tag) {
        long amount = tag.getLong("amount");
        ItemStack stack = tag.hasKey("item") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("item")) : null;
        if (stack != null) return output(stack, amount);
        FluidStack fluid = tag.hasKey("fluid") ? FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("fluid")) : null;
        if (fluid != null) return new LineElement().part(new IconElement(null, fluid))
            .text(fluid.getLocalizedName() + " \u00a77" + compact(amount) + " L");
        return new LineElement().text(tag.getString("name") + " \u00a77x" + compact(amount));
    }

    public static LineElement output(ItemStack stack, long amount) {
        return new LineElement().part(new IconElement(stack, null))
            .text(stack.getDisplayName() + " \u00a77x" + compact(amount));
    }
}
