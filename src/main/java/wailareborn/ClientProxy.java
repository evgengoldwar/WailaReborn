package wailareborn;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import wailareborn.api.WailaRebornApi;
import wailareborn.client.ClientHandler;
import wailareborn.client.provider.AnimalProvider;
import wailareborn.client.provider.FluidBlockProvider;
import wailareborn.client.provider.FluidProvider;
import wailareborn.client.provider.GregTechProvider;
import wailareborn.client.provider.ManaProvider;
import wailareborn.client.provider.NetworkProvider;
import wailareborn.client.provider.PlantProvider;
import wailareborn.client.provider.ThaumcraftProvider;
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
        WailaRebornApi.registerBlockProvider(new NetworkProvider());
        if (Loader.isModLoaded("Thaumcraft")) WailaRebornApi.registerBlockProvider(new ThaumcraftProvider());
        if (Loader.isModLoaded("Botania") || Loader.isModLoaded("AWWayofTime")) {
            WailaRebornApi.registerBlockProvider(new ManaProvider());
        }
        WailaRebornApi.registerBlockProvider(new PlantProvider());
        WailaRebornApi.registerBlockProvider(new VanillaBlockProvider());
        WailaRebornApi.registerEntityProvider(new VanillaEntityProvider());
        WailaRebornApi.registerEntityProvider(new AnimalProvider());
        if (Loader.isModLoaded("Waila")) {
            WailaProvider waila = new WailaProvider();
            WailaRebornApi.registerBlockProvider(waila);
            WailaRebornApi.registerEntityProvider(waila);
        }
        ClientHandler.register();
    }
}
