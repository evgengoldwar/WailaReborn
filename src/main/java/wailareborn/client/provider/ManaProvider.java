package wailareborn.client.provider;

import static wailareborn.client.provider.VanillaBlockProvider.tr;

import net.minecraft.nbt.NBTTagCompound;

import wailareborn.api.BlockContext;
import wailareborn.api.IBlockProvider;
import wailareborn.api.Tooltip;
import wailareborn.client.Numbers;
import wailareborn.client.element.BarElement;

/** Uses only the server's data, so either magic mod can be absent. */
public class ManaProvider implements IBlockProvider {

    @Override
    public void append(BlockContext context, Tooltip tooltip) {
        if (context.serverData.hasKey("botania")) {
            NBTTagCompound tag = context.serverData.getCompoundTag("botania");
            mana(tag.getInteger("stored"), tag.getInteger("max"), tooltip);
            if (tag.hasKey("output")) manaMode(tag.getBoolean("output"), tooltip);
            if (tag.hasKey("linked")) manaLink(tag.getBoolean("linked"), tooltip);
        }
        if (context.serverData.hasKey("bloodMagic")) {
            NBTTagCompound tag = context.serverData.getCompoundTag("bloodMagic");
            lifeEssence(tag.getInteger("stored"), tag.getInteger("max"), tooltip);
            altarTier(tag.getInteger("tier"), tooltip);
            altarProgress(tag.getLong("progress"), tag.getLong("maxProgress"), tooltip);
        }
    }

    public static void mana(int stored, int max, Tooltip tooltip) {
        if (max <= 0) return;
        String label = tr("mana") + ": " + Numbers.of("mana", stored, max);
        tooltip.row("mana")
            .add(new BarElement("mana", (float) stored / max, 0x37BFFF, label).withoutTrail());
    }

    public static void manaMode(boolean output, Tooltip tooltip) {
        tooltip.row("manaState")
            .property(tr("mode"), tr(output ? "manaOut" : "manaIn"));
    }

    public static void manaLink(boolean linked, Tooltip tooltip) {
        tooltip.row("manaState")
            .property(tr("state"), tr(linked ? "manaLinked" : "manaUnlinked"), linked ? 0x5BE06B : 0xFF5F5F);
    }

    public static void lifeEssence(int stored, int max, Tooltip tooltip) {
        if (max <= 0) return;
        String label = tr("lifeEssence") + ": " + Numbers.of("lifeEssence", stored, max) + " LP";
        tooltip.row("lifeEssence")
            .add(new BarElement("lifeEssence", (float) stored / max, 0xDC3254, label).withoutTrail());
    }

    public static void altarTier(int tier, Tooltip tooltip) {
        if (tier > 0) tooltip.row("altarTier")
            .property(tr("altarTier"), Integer.toString(tier));
    }

    public static void altarProgress(long progress, long max, Tooltip tooltip) {
        if (max <= 0 || progress <= 0) return;
        progress = Math.min(progress, max);
        String label = tr("recipe") + ": " + Numbers.of("lifeEssence", progress, max) + " LP";
        tooltip.row("altarProgress")
            .add(new BarElement("recipe", (float) progress / max, 0x3FA9F5, label).withoutTrail());
    }
}
