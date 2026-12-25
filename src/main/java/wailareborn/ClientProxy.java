package wailareborn;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import wailareborn.api.WailaRebornApi;
import wailareborn.client.ClientHandler;
import wailareborn.client.provider.FluidBlockProvider;
import wailareborn.client.provider.FluidProvider;
import wailareborn.client.provider.GregTechProvider;
import wailareborn.client.provider.VanillaBlockProvider;
import wailareborn.client.provider.VanillaEntityProvider;
import wailareborn.compat.WailaProvider;

public class ClientProxy extends CommonProxy {

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        // In the order of the rows: fluids, energy and progress, the items, then other mods.
        WailaRebornApi.registerBlockProvider(new FluidProvider());
        WailaRebornApi.registerBlockProvider(new FluidBlockProvider());
        WailaRebornApi.registerBlockProvider(new GregTechProvider());
        WailaRebornApi.registerBlockProvider(new VanillaBlockProvider());
        WailaRebornApi.registerEntityProvider(new VanillaEntityProvider());
        if (Loader.isModLoaded("Waila")) {
            WailaProvider waila = new WailaProvider();
            WailaRebornApi.registerBlockProvider(waila);
            WailaRebornApi.registerEntityProvider(waila);
        }
        ClientHandler.register();
    }
}
