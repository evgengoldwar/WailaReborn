package wailareborn.client.provider;

import static wailareborn.client.provider.VanillaBlockProvider.tr;

import net.minecraft.client.resources.I18n;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import wailareborn.api.BlockContext;
import wailareborn.api.IBlockProvider;
import wailareborn.api.Tooltip;
import wailareborn.client.Numbers;
import wailareborn.client.element.BarElement;

/** Client presentation depends only on the filtered data sent by the server. */
public final class ThaumcraftProvider implements IBlockProvider {

    @Override
    public void append(BlockContext context, Tooltip tooltip) {
        NBTTagCompound tag = context.serverData.getCompoundTag("thaumcraft");
        if (tag.hasNoTags()) return;
        if (tag.hasKey("type")) node(tag.getString("type"), tag.getString("modifier"), tooltip);
        NBTTagList entries = tag.getTagList("aspects", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < entries.tagCount(); i++) {
            NBTTagCompound entry = entries.getCompoundTagAt(i);
            aspect(
                entry.getString("name"),
                entry.getInteger("rgb"),
                entry.getInteger("amount"),
                entry.getInteger("capacity"),
                tooltip);
        }
        if (tag.getBoolean("unknown")) tooltip.row("aspects")
            .text(tr("unknownAspect"));
        if (tag.hasKey("more")) tooltip.row("aspects")
            .text(I18n.format("wailareborn.items.more", tag.getInteger("more")));
    }

    public static void node(String type, String modifier, Tooltip tooltip) {
        String text = tr("node." + type);
        if (!modifier.isEmpty()) text += " · " + tr("node." + modifier);
        tooltip.row("node")
            .property(tr("node"), text);
    }

    public static void aspect(String name, int rgb, int amount, int capacity, Tooltip tooltip) {
        if (capacity > 0) {
            String label = name + " " + Numbers.of("vis", amount, capacity);
            tooltip.row("vis")
                .add(new BarElement("tc.vis." + name, (float) amount / capacity, rgb, label).withoutTrail());
        } else {
            tooltip.row("aspects")
                .property(name, Integer.toString(amount), rgb);
        }
    }
}
