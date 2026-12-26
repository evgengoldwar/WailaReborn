package wailareborn.compat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fluids.FluidStack;

import mcp.mobius.waila.api.IWailaBlock;
import mcp.mobius.waila.api.IWailaCommonAccessor;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaEntityProvider;
import mcp.mobius.waila.api.impl.ConfigHandler;
import mcp.mobius.waila.api.impl.ModuleRegistrar;
import mcp.mobius.waila.api.impl.TipList;
import wailareborn.Config;
import wailareborn.Errors;
import wailareborn.api.BlockContext;
import wailareborn.api.IBlockProvider;
import wailareborn.api.IEntityProvider;
import wailareborn.api.Tooltip;
import wailareborn.client.Rows;

/** Shows what all other mods add to the tooltip of Waila. Only loaded together with Waila. */
public class WailaProvider implements IBlockProvider, IEntityProvider {

    /** Parts of Waila that do the same as our own rows. */
    private static final String[] REPLACED = { "mcp.mobius.waila.handlers.HUDHandlerBlocks",
        "mcp.mobius.waila.handlers.HUDHandlerEntities", "mcp.mobius.waila.addons.vanillamc." };
    /** Lines of GregTech that say the same as our bar with the energy and our slots. */
    private static final Set<String> GREGTECH_ENERGY = new HashSet<>(
        Arrays.asList("lang:GT5U.waila.energy.stored", "lang:GT5U.waila.machine.eu_bar"));
    private static final Set<String> GREGTECH_ITEMS = new HashSet<>(
        Arrays.asList("lang:GT5U.waila.machine.input", "lang:GT5U.waila.machine.more_items"));
    /** Tells about tools, which we do with an icon. Hidden until the player turns it on. */
    private static final String HARVEST = "WailaHarvestability";
    private static final String GREGTECH_PROBLEMS = "GT5U.waila.multiblock.status.has_problem";
    /** Lines of Applied Energistics that say the same as our rows. */
    private static final Set<String> AE_CHANNELS = new HashSet<>(
        Arrays.asList("lang:waila.appliedenergistics2.Channels", "lang:waila.appliedenergistics2.ChannelsUnbound"));
    private static final String AE_CRAFTING = "lang:waila.appliedenergistics2.Crafting";
    private static final String WAWLA_AGE = "tooltip.wawla.age";
    /** Such as "3.2s / 10s (32%)". */
    private static final Pattern RECIPE = Pattern.compile("[\\d.,\\s]+[st] ?/[\\d.,\\s]+[st].*");

    /** Something that adds lines to a list and returns the list, or a new one. */
    private interface Source {

        List<String> write(List<String> lines);
    }

    /** Collects the lines of all sources. Some of them look at what others have written before. */
    private static final class Collector {

        final List<WailaLine> lines = new ArrayList<>();
        final boolean quiet;
        private final IWailaCommonAccessor accessor;
        private final TipList<String, String> all = new TipList<>();
        /** Text that is taken out of every line, or null. */
        private String removed;

        /** @param quiet for tries with blocks that are not in a world, where errors are normal */
        Collector(IWailaCommonAccessor accessor, boolean quiet) {
            this.accessor = accessor;
            this.quiet = quiet;
        }

        void add(Class<?> owner, Rows.Mode standard, Source source) {
            int before = all.size();
            try {
                List<String> result = source.write(all);
                List<String> from = result == null ? all : result;
                List<String> added = new ArrayList<>(from.subList(Math.min(before, from.size()), from.size()));
                if (from != all) all.addAll(added);
                String mod = Rows.modOf(owner);
                if (mod.equals(HARVEST)) standard = Rows.Mode.HIDE;
                for (String raw : added) {
                    if (raw == null) continue;
                    if (removed != null) raw = raw.replace(removed, "");
                    WailaLine line = new WailaLine(raw, "waila" + lines.size(), mod, standard, accessor);
                    if (line.id != null) lines.add(line);
                }
            } catch (Exception | LinkageError | StackOverflowError e) {
                if (!quiet) Errors.report("Waila lines from " + owner, e);
            }
        }
    }

    @Override
    public void append(BlockContext context, Tooltip tooltip) {
        // Without data from the server the lines would be there, but wrong.
        if (!Config.showModInfo
            || WailaData.isNeeded(context.block, context.tile) && !context.serverData.hasKey(WailaData.TAG)) return;
        List<WailaLine> lines = lines(context, context.serverData.getCompoundTag(WailaData.TAG), false);
        String name = context.stack == null ? "" : context.stack.getDisplayName();
        add(lines, name, context.serverData, tooltip);
    }

    @Override
    public void append(Entity entity, NBTTagCompound serverData, Tooltip tooltip) {
        if (!Config.showModInfo || WailaData.isNeeded(entity) && !serverData.hasKey(WailaData.TAG)) return;
        List<WailaLine> lines = lines(entity, serverData.getCompoundTag(WailaData.TAG), false);
        // Our bar shows the age as well, together with the time that is left.
        String age = StatCollector.translateToLocal(WAWLA_AGE);
        if (entity instanceof EntityAgeable) lines.removeIf(line -> line.plain.startsWith(age));
        add(lines, entity.getCommandSenderName(), serverData, tooltip);
    }

    static List<WailaLine> lines(BlockContext context, NBTTagCompound data, boolean quiet) {
        ModuleRegistrar registrar = ModuleRegistrar.instance();
        IWailaConfigHandler config = ConfigHandler.instance();
        WailaAccessor accessor = new WailaAccessor(context, data);
        ItemStack stack = context.stack;
        Collector collector = new Collector(accessor, quiet);
        // The tools say it better. The efficiency is on the same line and stays.
        Rows.Row problems = Rows.get(Rows.Kind.BLOCK, "problems");
        if (problems.mode != Rows.Mode.HIDE && context.serverData.getCompoundTag("gregtech")
            .hasKey("problems")) collector.removed = StatCollector.translateToLocal(GREGTECH_PROBLEMS);

        if (context.block instanceof IWailaBlock) {
            IWailaBlock block = (IWailaBlock) context.block;
            collector
                .add(block.getClass(), Rows.Mode.SHOW, lines -> block.getWailaBody(stack, lines, accessor, config));
        }
        Set<IWailaDataProvider> body = new LinkedHashSet<>();
        addAll(registrar.getBodyProviders(context.block), body);
        if (context.tile != null) addAll(registrar.getBodyProviders(context.tile), body);
        for (IWailaDataProvider provider : body) {
            Class<?> owner = provider.getClass();
            collector.add(owner, Rows.Mode.SHOW, lines -> provider.getWailaBody(stack, lines, accessor, config));
            // Waila shows these while its own key is held, so here they are behind shift.
            collector.add(
                owner,
                Rows.Mode.SHIFT,
                lines -> provider.hasWailaAdvancedBody(stack, accessor, config)
                    ? provider.getWailaAdvancedBody(stack, lines, accessor, config)
                    : lines);
        }
        Set<IWailaDataProvider> tail = new LinkedHashSet<>();
        addAll(registrar.getTailProviders(context.block), tail);
        if (context.tile != null) addAll(registrar.getTailProviders(context.tile), tail);
        for (IWailaDataProvider provider : tail) {
            collector.add(
                provider.getClass(),
                Rows.Mode.SHOW,
                lines -> provider.getWailaTail(stack, lines, accessor, config));
        }
        return collector.lines;
    }

    static List<WailaLine> lines(Entity entity, NBTTagCompound data, boolean quiet) {
        ModuleRegistrar registrar = ModuleRegistrar.instance();
        IWailaConfigHandler config = ConfigHandler.instance();
        WailaEntityAccessor accessor = new WailaEntityAccessor(entity, Minecraft.getMinecraft().thePlayer, data);
        Collector collector = new Collector(accessor, quiet);
        Set<IWailaEntityProvider> body = new LinkedHashSet<>(), tail = new LinkedHashSet<>();
        addAll(registrar.getBodyEntityProviders(entity), body);
        addAll(registrar.getTailEntityProviders(entity), tail);
        for (IWailaEntityProvider provider : body) {
            collector.add(
                provider.getClass(),
                Rows.Mode.SHOW,
                lines -> provider.getWailaBody(entity, lines, accessor, config));
        }
        for (IWailaEntityProvider provider : tail) {
            collector.add(
                provider.getClass(),
                Rows.Mode.SHOW,
                lines -> provider.getWailaTail(entity, lines, accessor, config));
        }
        return collector.lines;
    }

    private static <T> void addAll(Map<Integer, List<T>> providers, Collection<T> result) {
        for (List<T> list : providers.values()) {
            for (T provider : list) if (!isReplaced(provider.getClass())) result.add(provider);
        }
    }

    private static boolean isReplaced(Class<?> provider) {
        String name = provider.getName();
        for (String replaced : REPLACED) if (name.startsWith(replaced)) return true;
        // Our bars show the fluids of every block already.
        return name.startsWith("mcp.mobius.waila.addons.") && name.endsWith("FluidHandler");
    }

    private static void add(List<WailaLine> lines, String name, NBTTagCompound serverData, Tooltip tooltip) {
        Set<String> seen = new HashSet<>();
        for (WailaLine line : lines) {
            // Items may repeat, and lines that are just a picture have no text to compare.
            boolean repeated = !line.plain.isEmpty() && line.kind == null && !seen.add(line.plain);
            if (repeated || line.plain.equals(name) || isShownAlready(line, serverData)) continue;
            line.add(tooltip);
        }
    }

    /** Whether one of our own rows says the same. */
    private static boolean isShownAlready(WailaLine line, NBTTagCompound serverData) {
        NBTTagList tanks = serverData.getTagList("tanks", Constants.NBT.TAG_COMPOUND);
        if (tanks.tagCount() > 0 && "fluid".equals(line.kind)) return true;
        String digits = null;
        for (int i = 0; i < tanks.tagCount(); i++) {
            FluidStack fluid = FluidStack.loadFluidStackFromNBT(tanks.getCompoundTagAt(i));
            if (fluid == null || fluid.amount <= 0 || !line.plain.contains(fluid.getLocalizedName())) continue;
            if (digits == null) digits = line.plain.replaceAll("\\D", "");
            if (digits.contains(Integer.toString(fluid.amount))) return true;
        }

        NBTTagCompound altar = serverData.getCompoundTag("bloodMagic");
        if (altar.hasKey("tier") && "lang:tooltip.waila.tier".equals(line.id)) return true;
        if (altar.hasKey("maxProgress") && "lang:tooltip.waila.altarProgress".equals(line.id)) return true;
        NBTTagCompound network = serverData.getCompoundTag("ae2");
        if (network.hasKey("channels") && AE_CHANNELS.contains(line.id)) return true;
        if (network.getCompoundTag("cpu")
            .getBoolean("busy") && AE_CRAFTING.equals(line.id)) return true;

        if (!serverData.hasKey("gregtech")) return false;
        NBTTagCompound machine = serverData.getCompoundTag("gregtech");
        if (machine.hasKey("maxEu") && GREGTECH_ENERGY.contains(line.id)) return true;
        if (machine.hasKey("inputs") && (line.isItem() || GREGTECH_ITEMS.contains(line.id))) return true;
        return "bar".equals(line.kind) && RECIPE.matcher(line.plain)
            .matches();
    }
}
