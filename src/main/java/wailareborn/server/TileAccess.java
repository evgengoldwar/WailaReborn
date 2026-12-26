package wailareborn.server;

import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.common.Loader;
import wailareborn.api.WailaRebornApi;
import wailareborn.compat.AppliedEnergisticsData;
import wailareborn.compat.GregTechData;

/** Evaluated for each request before any NBT provider or cached response can run. */
enum TileAccess {

    DENY,
    CHANNELS_ONLY,
    ALLOW;

    private static final boolean AE2 = Loader.isModLoaded("appliedenergistics2");
    private static final boolean GREGTECH = Loader.isModLoaded("gregtech");

    static TileAccess check(TileEntity tile, EntityPlayerMP player) {
        if (!canInspect(tile, player)) return DENY;
        // The cable layer always rejects inventory access. Only expose the central cable's channel count.
        if (AE2 && AppliedEnergisticsData.isCable(tile)) return CHANNELS_ONLY;
        if (!canOpen(tile, player)) return DENY;
        Block block = tile.getBlockType();
        if (!(block instanceof BlockChest)) return ALLOW;
        World world = tile.getWorldObj();
        // The large chest checks both inventories, but a land claim may cover only one half.
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            if (side.offsetY != 0) continue;
            int x = tile.xCoord + side.offsetX, y = tile.yCoord, z = tile.zCoord + side.offsetZ;
            if (!world.blockExists(x, y, z)) return DENY;
            if (world.getBlock(x, y, z) != block) continue;
            TileEntity other = world.getTileEntity(x, y, z);
            if (!(other instanceof IInventory) || !canInspect(other, player) || !canOpen(other, player)) return DENY;
        }
        return inventory(tile, player) == null ? DENY : ALLOW;
    }

    private static boolean canInspect(TileEntity tile, EntityPlayerMP player) {
        if (tile.isInvalid() || tile.getWorldObj() != player.worldObj
            || !WailaRebornApi.passesTileAccessChecks(tile, player)) return false;
        return !AE2 || AppliedEnergisticsData.canInspect(tile, player);
    }

    private static boolean canOpen(TileEntity tile, EntityPlayerMP player) {
        if (!(tile instanceof IInventory)) return true;
        if (GREGTECH) return GregTechData.canUseInventory(tile, player);
        return ((IInventory) tile).isUseableByPlayer(player);
    }

    /** A null return from the chest resolver means that the lid is obstructed. Never fall back to one half. */
    static IInventory inventory(TileEntity tile, EntityPlayerMP player) {
        if (AE2 && AppliedEnergisticsData.isDrive(tile)) return null;
        World world = tile.getWorldObj();
        if (world.getTileEntity(tile.xCoord, tile.yCoord, tile.zCoord) != tile) return null;
        Block block = tile.getBlockType();
        if (block instanceof BlockChest) {
            IInventory chest = ((BlockChest) block).func_149951_m(world, tile.xCoord, tile.yCoord, tile.zCoord);
            return chest != null && chest.isUseableByPlayer(player) ? chest : null;
        }
        return (IInventory) tile;
    }
}
