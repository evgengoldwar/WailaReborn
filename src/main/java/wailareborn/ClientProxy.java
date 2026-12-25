package wailareborn;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import wailareborn.api.WailaRebornApi;
import wailareborn.client.ClientHandler;
import wailareborn.client.provider.GregTechProvider;
import wailareborn.client.provider.VanillaBlockProvider;
import wailareborn.client.provider.VanillaEntityProvider;
import wailareborn.compat.GregTechWailaProvider;

public class ClientProxy extends CommonProxy {

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        // First, so that energy and progress are above the items.
        WailaRebornApi.registerBlockProvider(new GregTechProvider());
        if (Loader.isModLoaded("gregtech") && Loader.isModLoaded("Waila")) {
            WailaRebornApi.registerBlockProvider(new GregTechWailaProvider());
        }
        WailaRebornApi.registerBlockProvider(new VanillaBlockProvider());
        WailaRebornApi.registerEntityProvider(new VanillaEntityProvider());
        ClientHandler.register();
    }
}
