package wailareborn;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import wailareborn.api.WailaRebornApi;
import wailareborn.client.ClientHandler;
import wailareborn.client.provider.VanillaBlockProvider;
import wailareborn.client.provider.VanillaEntityProvider;

public class ClientProxy extends CommonProxy {

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        WailaRebornApi.registerBlockProvider(new VanillaBlockProvider());
        WailaRebornApi.registerEntityProvider(new VanillaEntityProvider());
        ClientHandler.register();
    }
}
