package wailareborn;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import wailareborn.api.WailaRebornApi;
import wailareborn.compat.AppliedEnergisticsData;
import wailareborn.compat.BloodMagicData;
import wailareborn.compat.BotaniaData;
import wailareborn.compat.GregTechData;
import wailareborn.compat.ThaumcraftData;
import wailareborn.compat.WailaData;
import wailareborn.network.Network;
import wailareborn.server.ServerHandler;
import wailareborn.server.VanillaData;

public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {
        Config.synchronizeConfiguration(event.getSuggestedConfigurationFile());
        Network.register();
        ServerHandler.register();
    }

    public void init(FMLInitializationEvent event) {
        if (Loader.isModLoaded("gregtech")) {
            ServerHandler.registerBuiltinTileProvider(new GregTechData());
        }
        if (Loader.isModLoaded("appliedenergistics2")) {
            ServerHandler.registerBuiltinTileProvider(new AppliedEnergisticsData());
        }
        // Also gate generic tanks and third-party Waila data which could otherwise repeat a disabled reading.
        if (Loader.isModLoaded("Thaumcraft")) {
            ServerHandler.registerBuiltinTileProvider(new ThaumcraftData());
            WailaRebornApi
                .registerTileAccessCheck((tile, player) -> Config.sendThaumcraft || !ThaumcraftData.handles(tile));
        }
        if (Loader.isModLoaded("Botania")) {
            ServerHandler.registerBuiltinTileProvider(new BotaniaData());
            WailaRebornApi.registerTileAccessCheck((tile, player) -> Config.sendBotania || !BotaniaData.handles(tile));
        }
        if (Loader.isModLoaded("AWWayofTime")) {
            ServerHandler.registerBuiltinTileProvider(new BloodMagicData());
            WailaRebornApi
                .registerTileAccessCheck((tile, player) -> Config.sendBloodMagic || !BloodMagicData.handles(tile));
        }
        if (Loader.isModLoaded("Waila")) {
            WailaRebornApi.registerTileDataProvider(WailaData::writeTile);
            WailaRebornApi.registerEntityDataProvider(WailaData::writeEntity);
        }
        ServerHandler.registerBuiltinTileProvider(VanillaData::writeTile);
        ServerHandler.registerBuiltinEntityProvider(VanillaData::writeEntity);
    }
}
