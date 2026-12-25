package wailareborn;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

@Mod(
    modid = WailaReborn.MODID,
    version = Tags.VERSION,
    name = "WailaReborn",
    acceptedMinecraftVersions = "[1.7.10]",
    // Works on servers without the mod, and the server accepts clients without it.
    acceptableRemoteVersions = "*",
    guiFactory = "wailareborn.client.gui.GuiFactory")
public class WailaReborn {

    public static final String MODID = "wailareborn";
    public static final Logger LOG = LogManager.getLogger(MODID);

    @SidedProxy(clientSide = "wailareborn.ClientProxy", serverSide = "wailareborn.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }
}
