package wailareborn.api;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;

/**
 * Entry point for other mods. Register client providers from the client proxy and data providers from common code,
 * during init or postInit. A provider that throws is skipped and reported in the log once.
 */
public final class WailaRebornApi {

    public static final List<IBlockProvider> BLOCK_PROVIDERS = new CopyOnWriteArrayList<>();
    public static final List<IEntityProvider> ENTITY_PROVIDERS = new CopyOnWriteArrayList<>();
    public static final List<ITileDataProvider> TILE_DATA_PROVIDERS = new CopyOnWriteArrayList<>();
    public static final List<IEntityDataProvider> ENTITY_DATA_PROVIDERS = new CopyOnWriteArrayList<>();
    private static final List<BiPredicate<TileEntity, EntityPlayerMP>> TILE_ACCESS_CHECKS = new CopyOnWriteArrayList<>();

    private WailaRebornApi() {}

    public static void registerBlockProvider(IBlockProvider provider) {
        BLOCK_PROVIDERS.add(provider);
    }

    public static void registerEntityProvider(IEntityProvider provider) {
        ENTITY_PROVIDERS.add(provider);
    }

    public static void registerTileDataProvider(ITileDataProvider provider) {
        TILE_DATA_PROVIDERS.add(provider);
    }

    public static void registerEntityDataProvider(IEntityDataProvider provider) {
        ENTITY_DATA_PROVIDERS.add(provider);
    }

    /**
     * Register a server-side veto, for example a claim or container protection check. Every check must allow the
     * request. Returning false or throwing prevents all server providers from inspecting the tile. Called on the
     * server thread for both halves of a double chest. Checks should be read-only and must not open the inventory.
     */
    public static void registerTileAccessCheck(BiPredicate<TileEntity, EntityPlayerMP> check) {
        TILE_ACCESS_CHECKS.add(Objects.requireNonNull(check));
    }

    /** Checks registered vetoes only. The server independently checks inventory and network permissions. */
    public static boolean passesTileAccessChecks(TileEntity tile, EntityPlayerMP player) {
        for (BiPredicate<TileEntity, EntityPlayerMP> check : TILE_ACCESS_CHECKS) {
            if (!check.test(tile, player)) return false;
        }
        return true;
    }
}
