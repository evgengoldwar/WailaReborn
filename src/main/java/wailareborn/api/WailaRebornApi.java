package wailareborn.api;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Entry point for other mods. Register client providers from the client proxy and data providers from common code,
 * during init or postInit. A provider that throws is skipped and reported in the log once.
 */
public final class WailaRebornApi {

    public static final List<IBlockProvider> BLOCK_PROVIDERS = new CopyOnWriteArrayList<>();
    public static final List<IEntityProvider> ENTITY_PROVIDERS = new CopyOnWriteArrayList<>();
    public static final List<ITileDataProvider> TILE_DATA_PROVIDERS = new CopyOnWriteArrayList<>();
    public static final List<IEntityDataProvider> ENTITY_DATA_PROVIDERS = new CopyOnWriteArrayList<>();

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
}
