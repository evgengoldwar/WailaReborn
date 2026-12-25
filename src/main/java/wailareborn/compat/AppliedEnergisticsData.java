package wailareborn.compat;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import appeng.api.AEApi;
import appeng.api.implementations.tiles.IChestOrDrive;
import appeng.api.networking.GridFlags;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridHost;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.networking.crafting.ICraftingGrid;
import appeng.api.networking.energy.IAEPowerStorage;
import appeng.api.networking.energy.IEnergyGrid;
import appeng.api.networking.pathing.ControllerState;
import appeng.api.networking.pathing.IPathingGrid;
import appeng.api.parts.IPart;
import appeng.api.parts.IPartHost;
import appeng.api.storage.ICellInventory;
import appeng.api.storage.ICellInventoryHandler;
import appeng.api.storage.ICellRegistry;
import appeng.api.storage.StorageChannel;
import appeng.api.storage.data.AEStackTypeRegistry;
import appeng.api.storage.data.IAEFluidStack;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IAEStack;
import appeng.api.storage.data.IAEStackType;
import appeng.parts.networking.IUsedChannelProvider;
import appeng.tile.crafting.TileCraftingTile;
import appeng.tile.networking.TileController;
import wailareborn.Config;
import wailareborn.api.ITileDataProvider;

/**
 * Server side: channels, cells, energy and crafting of ME networks. Only loaded together with Applied Energistics.
 * Every part has its own tag, so that a part which an older version does not know leaves the others alone.
 */
public class AppliedEnergisticsData implements ITileDataProvider {

    public static final String TAG = "ae2";
    /** Opening a cell reads everything that is in it, so the result is kept for a second. */
    private static final int MAX_AGE = 20;
    private static final int MAX_JOBS = 6;

    private static final class Known {

        long time;
        NBTTagCompound tag;
    }

    /** Only used by the server thread. */
    private final Map<TileEntity, Known> known = new WeakHashMap<>();

    @Override
    public void write(TileEntity tile, EntityPlayerMP player, NBTTagCompound data) {
        if (!Config.sendNetworks || !(tile instanceof IGridHost)) return;
        long now = tile.getWorldObj()
            .getTotalWorldTime();
        Known last = known.computeIfAbsent(tile, key -> new Known());
        if (last.tag == null || now < last.time || now - last.time >= MAX_AGE) {
            last.time = now;
            last.tag = new NBTTagCompound();
            write(tile, last.tag);
        }
        if (!last.tag.hasNoTags()) data.setTag(TAG, last.tag);
    }

    private static void write(TileEntity tile, NBTTagCompound tag) {
        if (tile instanceof IPartHost) {
            channels((IPartHost) tile, tag);
        } else if (tile instanceof IChestOrDrive) {
            if (Config.sendInventories && tile instanceof IInventory) cells((IInventory) tile, tag);
        } else if (tile instanceof TileCraftingTile) {
            Object cluster = ((TileCraftingTile) tile).getCluster();
            if (cluster instanceof ICraftingCPU) {
                NBTTagCompound cpu = new NBTTagCompound();
                tag.setTag("cpu", cpu);
                cpu((ICraftingCPU) cluster, cpu);
            }
        } else if (tile instanceof TileController
            || tile instanceof IAEPowerStorage && ((IAEPowerStorage) tile).isAEPublicPowerStorage()) {
                IGridNode node = ((IGridHost) tile).getGridNode(ForgeDirection.UNKNOWN);
                IGrid grid = node == null ? null : node.getGrid();
                if (grid == null) return;
                energy(grid, tag);
                if (tile instanceof TileController) {
                    devices(grid, tag);
                    jobs(grid, tag);
                }
            }
    }

    /** Channels of the cable in the middle of the block. Only smart and dense cables count them. */
    private static void channels(IPartHost host, NBTTagCompound tag) {
        IPart cable = host.getPart(ForgeDirection.UNKNOWN);
        if (!(cable instanceof IUsedChannelProvider)) return;
        tag.setInteger("channels", ((IUsedChannelProvider) cable).getUsedChannelsInfo());
        tag.setInteger("maxChannels", ((IUsedChannelProvider) cable).getMaxChannelsInfo());
    }

    private static void cells(IInventory inventory, NBTTagCompound tag) {
        ICellRegistry registry = AEApi.instance()
            .registries()
            .cell();
        NBTTagList cells = new NBTTagList();
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack == null || !registry.isCellHandled(stack)) continue;
            NBTTagCompound cell = new NBTTagCompound();
            // Without its data, which is everything that is stored in it.
            new ItemStack(stack.getItem(), 1, stack.getItemDamage()).writeToNBT(cell);
            ICellInventory<?> content = open(registry, stack);
            // Creative cells and the like have no limit.
            if (content != null && content.getTotalBytes() > 0) {
                cell.setLong("used", content.getUsedBytes());
                cell.setLong("total", content.getTotalBytes());
                cell.setLong("types", content.getStoredItemTypes());
                cell.setLong("maxTypes", content.getTotalItemTypes());
            }
            cells.appendTag(cell);
        }
        tag.setTag("cells", cells);
    }

    /** @return null if nobody knows how full the cell is */
    private static ICellInventory<?> open(ICellRegistry registry, ItemStack stack) {
        for (StorageChannel channel : StorageChannel.values()) {
            ICellInventory<?> content = content(registry.getCellInventory(stack, null, channel));
            if (content != null) return content;
        }
        try {
            return openOther(registry, stack);
        } catch (LinkageError e) {
            // Older versions only have items and fluids.
            return null;
        }
    }

    /** Cells of addons, for essentia and so on. */
    private static ICellInventory<?> openOther(ICellRegistry registry, ItemStack stack) {
        for (IAEStackType<?> type : AEStackTypeRegistry.getAllTypes()) {
            ICellInventory<?> content = content(registry.getCellInventory(stack, null, type));
            if (content != null) return content;
        }
        return null;
    }

    private static ICellInventory<?> content(Object handler) {
        return handler instanceof ICellInventoryHandler ? ((ICellInventoryHandler<?>) handler).getCellInv() : null;
    }

    private static void energy(IGrid grid, NBTTagCompound tag) {
        IEnergyGrid energy = grid.getCache(IEnergyGrid.class);
        NBTTagCompound network = new NBTTagCompound();
        network.setDouble("stored", energy.getStoredPower());
        network.setDouble("max", energy.getMaxStoredPower());
        network.setDouble("usage", energy.getAvgPowerUsage());
        network.setDouble("income", energy.getAvgPowerInjection());
        tag.setTag("energy", network);
    }

    private static void devices(IGrid grid, NBTTagCompound tag) {
        IPathingGrid pathing = grid.getCache(IPathingGrid.class);
        if (pathing.getControllerState() == ControllerState.CONTROLLER_CONFLICT) tag.setBoolean("conflict", true);
        if (pathing.isNetworkBooting()) tag.setBoolean("booting", true);
        int devices = 0, missing = 0;
        for (IGridNode node : grid.getNodes()) {
            // All blocks of a crafting CPU share one channel.
            if (!node.hasFlag(GridFlags.REQUIRE_CHANNEL) || node.hasFlag(GridFlags.MULTIBLOCK)) continue;
            devices++;
            if (!node.meetsChannelRequirements()) missing++;
        }
        tag.setInteger("devices", devices);
        tag.setInteger("missing", missing);
    }

    /** What all crafting CPUs of the network are doing. */
    private static void jobs(IGrid grid, NBTTagCompound tag) {
        ICraftingGrid crafting = grid.getCache(ICraftingGrid.class);
        NBTTagList jobs = new NBTTagList();
        int cpus = 0, busy = 0;
        for (ICraftingCPU cpu : crafting.getCpus()) {
            cpus++;
            if (!cpu.isBusy()) continue;
            busy++;
            if (jobs.tagCount() >= MAX_JOBS) continue;
            NBTTagCompound job = new NBTTagCompound();
            output(cpu, job);
            if (!job.hasNoTags()) jobs.appendTag(job);
        }
        tag.setInteger("cpus", cpus);
        tag.setInteger("busy", busy);
        tag.setTag("jobs", jobs);
    }

    private static void cpu(ICraftingCPU cpu, NBTTagCompound tag) {
        tag.setInteger("processors", cpu.getCoProcessors());
        tag.setLong("storage", cpu.getAvailableStorage());
        tag.setBoolean("busy", cpu.isBusy());
        if (!cpu.isBusy()) return;
        output(cpu, tag);
        tag.setLong("start", cpu.getStartItemCount());
        tag.setLong("remaining", cpu.getRemainingItemCount());
        // The CPU counts in nanoseconds.
        tag.setLong("elapsed", cpu.getElapsedTime() / 1000000);
        tag.setLong("usedStorage", cpu.getUsedStorage());
        tag.setBoolean("suspended", cpu.isSuspended());
    }

    private static void output(ICraftingCPU cpu, NBTTagCompound tag) {
        IAEStack<?> output;
        try {
            output = cpu.getFinalMultiOutput();
        } catch (LinkageError e) {
            output = cpu.getFinalOutput();
        }
        if (output == null) return;
        if (output instanceof IAEItemStack) {
            ItemStack stack = ((IAEItemStack) output).getItemStack()
                .copy();
            // The real amount may be too big for a stack.
            stack.stackSize = 1;
            tag.setTag("item", stack.writeToNBT(new NBTTagCompound()));
        } else if (output instanceof IAEFluidStack) {
            tag.setTag(
                "fluid",
                ((IAEFluidStack) output).getFluidStack()
                    .writeToNBT(new NBTTagCompound()));
        } else {
            tag.setString("name", output.getDisplayName());
        }
        tag.setLong("amount", output.getStackSize());
    }
}
