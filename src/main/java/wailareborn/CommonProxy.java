package wailareborn;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import wailareborn.api.WailaRebornApi;
import wailareborn.compat.GregTechData;
import wailareborn.compat.GregTechWailaData;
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
            WailaRebornApi.registerTileDataProvider(new GregTechData());
            if (Loader.isModLoaded("Waila")) {
                WailaRebornApi.registerTileDataProvider(new GregTechWailaData());
            }
        }
        WailaRebornApi.registerTileDataProvider(VanillaData::writeTile);
        WailaRebornApi.registerEntityDataProvider(VanillaData::writeEntity);
    }
}
