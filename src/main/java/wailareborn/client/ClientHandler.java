package wailareborn.client;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.input.Keyboard;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import wailareborn.Config;
import wailareborn.client.gui.ConfigScreen;
import wailareborn.client.render.ModelRenderer;
import wailareborn.network.Network;
import wailareborn.network.RemoteData;
import wailareborn.network.RequestMessage;

public final class ClientHandler {

    /** Waila already uses numpad 0 and 1, and only one binding per key works. */
    private static final boolean WAILA = Loader.isModLoaded("Waila");

    /** For the settings, which can show what the player looked at before opening them. */
    static final Map<Rows.Kind, Target> LAST_SEEN = new EnumMap<>(Rows.Kind.class);
    static Rows.Kind lastKind = Rows.Kind.BLOCK;

    private final KeyBinding openConfig = new KeyBinding(
        "key.wailareborn.config",
        WAILA ? Keyboard.KEY_NUMPAD8 : Keyboard.KEY_NUMPAD0,
        "key.categories.wailareborn");
    private final KeyBinding toggle = new KeyBinding(
        "key.wailareborn.toggle",
        WAILA ? Keyboard.KEY_NUMPAD9 : Keyboard.KEY_NUMPAD1,
        "key.categories.wailareborn");

    private Overlay overlay = new Overlay(false);
    private World world;
    private RequestMessage lastRequest;
    private int sinceRequest;

    private ClientHandler() {
        ClientRegistry.registerKeyBinding(openConfig);
        ClientRegistry.registerKeyBinding(toggle);
        DetailsKey.register();
    }

    public static void register() {
        ClientHandler handler = new ClientHandler();
        MinecraftForge.EVENT_BUS.register(handler);
        FMLCommonHandler.instance()
            .bus()
            .register(handler);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        Rows.tick();
        if (world != mc.theWorld) {
            world = mc.theWorld;
            overlay = new Overlay(false);
            Animation.clear();
            LAST_SEEN.clear();
            RemoteData.clear();
            lastRequest = null;
        }
        if (!Config.enabled || !canDisplay(mc) || mc.theWorld == null || mc.thePlayer == null) {
            lastRequest = null;
            overlay.setTarget(null);
            return;
        }
        Target target = Target.of(RayTrace.trace());
        overlay.setTarget(target);
        if (target != null && mc.currentScreen == null) {
            lastKind = target.tooltip.getKind();
            LAST_SEEN.put(lastKind, target);
        }
        request(target == null ? null : target.request);
    }

    private void request(RequestMessage request) {
        sinceRequest++;
        if (request != null && RemoteData.serverHasMod
            && (!request.equals(lastRequest) || sinceRequest >= RemoteData.interval(request))) {
            Network.CHANNEL.sendToServer(request);
            sinceRequest = 0;
        }
        lastRequest = request;
    }

    private static boolean canDisplay(Minecraft mc) {
        return !mc.gameSettings.hideGUI && !mc.gameSettings.showDebugInfo
            && mc.playerController != null
            && (mc.currentScreen == null || mc.currentScreen instanceof GuiChat);
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!canDisplay(mc)) return;
        overlay.draw(event.resolution, event.partialTicks);
    }

    /** Hides the name tag above models in the tooltip, where the name is already the title. */
    @SubscribeEvent
    public void onNameTag(RenderLivingEvent.Specials.Pre event) {
        if (ModelRenderer.renderingEntity) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (toggle.isPressed()) {
            Config.set(Config.CLIENT, "enabled", Boolean.toString(!Config.enabled));
            Config.save();
        }
        if (openConfig.isPressed()) {
            Minecraft.getMinecraft()
                .displayGuiScreen(new ConfigScreen(null));
        }
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        RemoteData.reset();
        LAST_SEEN.clear();
        Rows.save();
    }
}
