package wailareborn.compat;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;

import thaumcraft.api.IGoggles;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.nodes.INode;
import thaumcraft.api.nodes.IRevealer;
import thaumcraft.api.nodes.NodeModifier;
import thaumcraft.api.nodes.NodeType;
import wailareborn.Config;
import wailareborn.api.ITileDataProvider;

/** The player must be able to see the contents in Thaumcraft itself. Never send undiscovered aspect ids. */
public final class ThaumcraftData implements ITileDataProvider {

    private static final int MAX_ASPECTS = 16;

    public static boolean handles(TileEntity tile) {
        return tile instanceof IAspectContainer;
    }

    @Override
    public void write(TileEntity tile, EntityPlayerMP player, NBTTagCompound data) {
        if (!Config.sendThaumcraft || !(tile instanceof IAspectContainer)) return;
        INode node = tile instanceof INode ? (INode) tile : null;
        ItemStack helmet = player.getCurrentArmor(3);
        if (helmet == null) return;
        if (node != null) {
            if (!(helmet.getItem() instanceof IRevealer) || !((IRevealer) helmet.getItem()).showNodes(helmet, player))
                return;
        } else if (!(helmet.getItem() instanceof IGoggles)
            || !((IGoggles) helmet.getItem()).showIngamePopups(helmet, player)) return;

        NBTTagCompound tag = new NBTTagCompound();
        AspectList current = ((IAspectContainer) tile).getAspects();
        Set<Aspect> aspects = new LinkedHashSet<>();
        if (node != null) {
            NodeType type = node.getNodeType();
            NodeModifier modifier = node.getNodeModifier();
            if (type != null) tag.setString("type", type.name());
            if (modifier != null) tag.setString("modifier", modifier.name());
            // Include depleted vis even when it no longer has an entry in the current list.
            AspectList base = node.getAspectsBase();
            if (base != null) Collections.addAll(aspects, base.getAspects());
        }
        if (current != null) Collections.addAll(aspects, current.getAspects());

        NBTTagList entries = new NBTTagList();
        int more = 0;
        for (Aspect aspect : aspects) {
            if (aspect == null) continue;
            int amount = current == null ? 0 : Math.max(0, current.getAmount(aspect));
            int capacity = node == null ? 0 : node.getNodeVisBase(aspect);
            if (amount <= 0 && capacity <= 0) continue;
            if (!ThaumcraftApiHelper.hasDiscoveredAspect(player.getCommandSenderName(), aspect)) {
                tag.setBoolean("unknown", true);
                continue;
            }
            if (entries.tagCount() >= MAX_ASPECTS) {
                more++;
                continue;
            }
            NBTTagCompound entry = new NBTTagCompound();
            entry.setString("name", aspect.getName());
            entry.setInteger("rgb", aspect.getColor());
            entry.setInteger("amount", amount);
            if (capacity > 0) entry.setInteger("capacity", capacity);
            entries.appendTag(entry);
        }
        if (more > 0) tag.setInteger("more", more);
        if (entries.tagCount() > 0) tag.setTag("aspects", entries);
        if (!tag.hasNoTags()) data.setTag("thaumcraft", tag);
    }
}
