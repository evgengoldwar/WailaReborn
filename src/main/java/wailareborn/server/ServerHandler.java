package wailareborn.server;

import java.io.IOException;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import wailareborn.Errors;
import wailareborn.api.IEntityDataProvider;
import wailareborn.api.ITileDataProvider;
import wailareborn.api.WailaRebornApi;
import wailareborn.network.DataMessage;
import wailareborn.network.HelloMessage;
import wailareborn.network.Network;
import wailareborn.network.RequestMessage;

/** Answers requests on the server thread, at most one per player per tick. */
public final class ServerHandler {

    /** Requests from further away are ignored, so that the mod cannot be used to scan the world. */
    private static final double MAX_DISTANCE_SQ = 10 * 10;

    private static final Map<EntityPlayerMP, RequestMessage> PENDING = new ConcurrentHashMap<>();

    private ServerHandler() {}

    public static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new ServerHandler());
    }

    /** Called on the network thread. */
    public static void enqueue(EntityPlayerMP player, RequestMessage request) {
        PENDING.put(player, request);
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            Network.CHANNEL.sendTo(new HelloMessage(), (EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Iterator<Map.Entry<EntityPlayerMP, RequestMessage>> it = PENDING.entrySet()
            .iterator();
        while (it.hasNext()) {
            Map.Entry<EntityPlayerMP, RequestMessage> entry = it.next();
            it.remove();
            answer(entry.getKey(), entry.getValue());
        }
    }

    private static void answer(EntityPlayerMP player, RequestMessage request) {
        NBTTagCompound data = new NBTTagCompound();
        if (request.isEntity) {
            Entity entity = player.worldObj.getEntityByID(request.x);
            if (entity == null || player.getDistanceSqToEntity(entity) > MAX_DISTANCE_SQ) return;
            for (IEntityDataProvider provider : WailaRebornApi.ENTITY_DATA_PROVIDERS) {
                try {
                    provider.write(entity, player, data);
                } catch (Exception | LinkageError e) {
                    Errors.report("data of " + entity.getClass(), e);
                }
            }
        } else {
            int x = request.x, y = request.y, z = request.z;
            if (player.getDistanceSq(x + 0.5, y + 0.5, z + 0.5) > MAX_DISTANCE_SQ
                || !player.worldObj.blockExists(x, y, z)) return;
            TileEntity tile = player.worldObj.getTileEntity(x, y, z);
            if (tile == null) return;
            for (ITileDataProvider provider : WailaRebornApi.TILE_DATA_PROVIDERS) {
                try {
                    provider.write(tile, player, data);
                } catch (Exception | LinkageError e) {
                    Errors.report("data of " + tile.getClass(), e);
                }
            }
        }
        try {
            Network.CHANNEL.sendTo(new DataMessage(request, data), player);
        } catch (IOException e) {
            Errors.report("sending data", e);
        }
    }
}
