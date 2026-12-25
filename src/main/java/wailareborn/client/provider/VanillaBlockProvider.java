package wailareborn.client.provider;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.BlockCocoa;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockNetherWart;
import net.minecraft.block.BlockRedstoneComparator;
import net.minecraft.block.BlockRedstoneRepeater;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.BlockStem;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemRecord;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fluids.FluidStack;

import wailareborn.api.BlockContext;
import wailareborn.api.IBlockProvider;
import wailareborn.api.Tooltip;
import wailareborn.client.element.FluidElement;
import wailareborn.client.element.FurnaceElement;

public class VanillaBlockProvider implements IBlockProvider {

    private static final int BREWING_TIME = 400;
    private static final int COOKING_TIME = 200;
    private static final int ON = 0x5BE06B, OFF = 0xFF5F5F;
    private static final String[] NOTES = { "F#", "G", "G#", "A", "A#", "B", "C", "C#", "D", "D#", "E", "F" };

    @Override
    public void append(BlockContext c, Tooltip tooltip) {
        state(c, tooltip);
        server(c, tooltip);
    }

    private static void state(BlockContext c, Tooltip tooltip) {
        Block block = c.block;
        int meta = c.meta;
        if (block instanceof BlockCrops || block instanceof BlockStem) {
            growth(tooltip, meta / 7f);
        } else if (block instanceof BlockNetherWart) {
            growth(tooltip, meta / 3f);
        } else if (block instanceof BlockCocoa) {
            growth(tooltip, (meta >> 2 & 3) / 2f);
        } else if (block instanceof BlockRedstoneWire) {
            tooltip.property(tr("power"), Integer.toString(meta), meta > 0 ? 0xFF5F5F : 0);
        } else if (block instanceof BlockLever) {
            boolean on = (meta & 8) != 0;
            tooltip.property(tr("state"), tr(on ? "on" : "off"), on ? ON : OFF);
        } else if (block instanceof BlockRedstoneRepeater) {
            tooltip.property(tr("delay"), I18n.format("wailareborn.ticks", (meta >> 2 & 3) + 1));
        } else if (block instanceof BlockRedstoneComparator) {
            tooltip.property(tr("mode"), tr((meta & 4) != 0 ? "subtract" : "compare"));
        } else if (block instanceof BlockCauldron) {
            tooltip.bar("cauldron", meta / 3f, 0x3F76E4, meta + " / 3");
        }
        if (c.tile instanceof TileEntityMobSpawner) {
            String mob = ((TileEntityMobSpawner) c.tile).func_145881_a()
                .getEntityNameToSpawn();
            String key = "entity." + mob + ".name";
            String name = I18n.format(key);
            tooltip.property(tr("spawns"), name.equals(key) ? mob : name);
        }
    }

    private static void growth(Tooltip tooltip, float growth) {
        growth = Math.min(1, growth);
        tooltip.bar(
            "growth",
            growth,
            growth >= 1 ? 0x5BC236 : 0xC9A227,
            growth >= 1 ? tr("mature") : tr("growth") + ": " + (int) (growth * 100) + "%");
    }

    private static void server(BlockContext c, Tooltip tooltip) {
        NBTTagCompound data = c.serverData;
        if (data.hasKey("furnace")) {
            furnace(data.getCompoundTag("furnace"), tooltip);
        } else if (data.hasKey("items") && !GregTechProvider.showsRecipe(data)) {
            NBTTagList items = data.getTagList("items", Constants.NBT.TAG_COMPOUND);
            List<ItemStack> stacks = new ArrayList<>();
            for (int i = 0; i < items.tagCount(); i++) {
                ItemStack stack = stack(items.getCompoundTagAt(i));
                if (stack != null) stacks.add(stack);
            }
            tooltip.items(stacks);
            int used = data.getInteger("used"), size = data.getInteger("size");
            if (used == 0) {
                // Below an energy bar it would be unclear what is empty.
                if (size > 1 && !data.hasKey("gregtech")) tooltip.text(tr("empty"));
            } else if (size > 9) {
                tooltip.property(tr("slots"), used + " / " + size);
            }
        }

        int brewing = data.getInteger("brewing");
        if (brewing > 0) {
            tooltip.bar("brewing", 1 - (float) brewing / BREWING_TIME, 0xB65CFF, seconds(brewing));
        }
        if (data.hasKey("note")) {
            int note = data.getInteger("note");
            tooltip.property(tr("note"), NOTES[Math.abs(note) % 12] + " (" + note + ")", 0xFFC857);
        }
        if (data.hasKey("record")) {
            ItemStack record = stack(data.getCompoundTag("record"));
            if (record != null) {
                tooltip.property(
                    tr("record"),
                    record.getItem() instanceof ItemRecord ? ((ItemRecord) record.getItem()).getRecordNameLocal()
                        : record.getDisplayName(),
                    0x5CE6FF);
            }
        }

        NBTTagList tanks = data.getTagList("tanks", Constants.NBT.TAG_COMPOUND);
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

    private static void furnace(NBTTagCompound furnace, Tooltip tooltip) {
        ItemStack[] slots = new ItemStack[3];
        for (int i = 0; i < 3; i++) {
            if (furnace.hasKey("slot" + i)) slots[i] = stack(furnace.getCompoundTag("slot" + i));
        }
        int cook = furnace.getInteger("cook"), burn = furnace.getInteger("burn"), fuel = furnace.getInteger("fuel");
        if (slots[0] != null || slots[1] != null || slots[2] != null) {
            tooltip.add(new FurnaceElement(slots, (float) cook / COOKING_TIME));
        }
        if (burn > 0) {
            tooltip.bar("fuel", (float) burn / Math.max(1, fuel), 0xFF7A2F, tr("fuel") + ": " + seconds(burn));
        } else if (slots[0] == null && slots[1] == null && slots[2] == null) {
            tooltip.text(tr("empty"));
        }
    }

    /** @return null if the item is unknown */
    private static ItemStack stack(NBTTagCompound tag) {
        ItemStack stack = ItemStack.loadItemStackFromNBT(tag);
        if (stack != null && tag.hasKey("total")) stack.stackSize = tag.getInteger("total");
        return stack;
    }

    static String seconds(int ticks) {
        int seconds = (ticks + 19) / 20;
        return seconds < 60 ? I18n.format("wailareborn.seconds", seconds)
            : String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    static String tr(String key) {
        return I18n.format("wailareborn." + key);
    }
}
