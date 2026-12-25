package wailareborn.network;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import wailareborn.WailaReborn;

public final class Network {

    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(WailaReborn.MODID);

    private Network() {}

    public static void register() {
        CHANNEL.registerMessage(HelloMessage.Handler.class, HelloMessage.class, 0, Side.CLIENT);
        CHANNEL.registerMessage(RequestMessage.Handler.class, RequestMessage.class, 1, Side.SERVER);
        CHANNEL.registerMessage(DataMessage.Handler.class, DataMessage.class, 2, Side.CLIENT);
    }
}
