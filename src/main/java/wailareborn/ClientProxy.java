package wailareborn;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import wailareborn.api.WailaRebornApi;
import wailareborn.client.ClientHandler;
import wailareborn.client.provider.FluidProvider;
import wailareborn.client.provider.GregTechProvider;
import wailareborn.client.provider.VanillaBlockProvider;
import wailareborn.client.provider.VanillaEntityProvider;
import wailareborn.compat.GregTechWailaProvider;

public class ClientProxy extends CommonProxy {

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        // In the order of the rows: fluids, energy and progress, then the items.
        WailaRebornApi.registerBlockProvider(new FluidProvider());
        WailaRebornApi.registerBlockProvider(new GregTechProvider());
        if (Loader.isModLoaded("gregtech") && Loader.isModLoaded("Waila")) {
            WailaRebornApi.registerBlockProvider(new GregTechWailaProvider());
        }
        WailaRebornApi.registerBlockProvider(new VanillaBlockProvider());
        WailaRebornApi.registerEntityProvider(new VanillaEntityProvider());
        ClientHandler.register();
    }
}
