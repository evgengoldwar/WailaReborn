package wailareborn.server;

import java.io.IOException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import wailareborn.Config;
import wailareborn.Errors;
import wailareborn.api.IEntityDataProvider;
import wailareborn.api.ITileDataProvider;
import wailareborn.api.WailaRebornApi;
import wailareborn.compat.AppliedEnergisticsData;
import wailareborn.network.DataMessage;
import wailareborn.network.HelloMessage;
import wailareborn.network.Network;
import wailareborn.network.RequestMessage;

/** Answers requests on the server thread, at most one per player per tick. */
public final class ServerHandler {

    /** Requests from further away are ignored, so that the mod cannot be used to scan the world. */
    private static final double MAX_DISTANCE_SQ = 10 * 10;

    private static final Map<EntityPlayerMP, RequestMessage> PENDING = new ConcurrentHashMap<>();
    /** Only our own providers can separate allowed indicators from server-disabled data in their NBT. */
    private static final Set<Object> BUILTINS = Collections.newSetFromMap(new IdentityHashMap<>());

    private ServerHandler() {}

    public static void registerBuiltinTileProvider(ITileDataProvider provider) {
        BUILTINS.add(provider);
        WailaRebornApi.registerTileDataProvider(provider);
    }

    public static void registerBuiltinEntityProvider(IEntityDataProvider provider) {
        BUILTINS.add(provider);
        WailaRebornApi.registerEntityDataProvider(provider);
    }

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
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING.remove(event.player);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Iterator<Map.Entry<EntityPlayerMP, RequestMessage>> it = PENDING.entrySet()
            .iterator();
        while (it.hasNext()) {
            Map.Entry<EntityPlayerMP, RequestMessage> entry = it.next();
            if (PENDING.remove(entry.getKey(), entry.getValue())) answer(entry.getKey(), entry.getValue());
        }
    }

    private static void answer(EntityPlayerMP player, RequestMessage request) {
        if (player.isDead || !request.matchesDimension(player.dimension)) return;
        NBTTagCompound data = new NBTTagCompound();
        if (request.isEntity) {
            Entity entity = player.worldObj.getEntityByID(request.x);
            if (entity == null || player.getDistanceSqToEntity(entity) > MAX_DISTANCE_SQ) return;
            writeEntity(entity, player, data);
        } else {
            int x = request.x, y = request.y, z = request.z;
            if (player.getDistanceSq(x + 0.5, y + 0.5, z + 0.5) > MAX_DISTANCE_SQ
                || !player.worldObj.blockExists(x, y, z)) return;
            TileEntity tile = player.worldObj.getTileEntity(x, y, z);
            if (tile != null) writeTile(tile, player, data);
        }
        // An empty reply invalidates any previous data for this target, including when access was revoked.
        try {
            Network.CHANNEL.sendTo(new DataMessage(request, data), player);
        } catch (IOException e) {
            Errors.report("sending data", e);
        }
    }

    private static void writeTile(TileEntity tile, EntityPlayerMP player, NBTTagCompound data) {
        try {
            TileAccess access = TileAccess.check(tile, player);
            if (access == TileAccess.DENY) return;
            if (access == TileAccess.CHANNELS_ONLY) {
                AppliedEnergisticsData.writeChannels(tile, data);
                return;
            }
        } catch (Exception | LinkageError e) {
            Errors.report("access to " + tile.getClass(), e);
            return;
        }
        // Waila and third-party providers can encode inventories under arbitrary keys. Do not call them if hidden.
        for (ITileDataProvider provider : WailaRebornApi.TILE_DATA_PROVIDERS) {
            if (!Config.sendInventories && !BUILTINS.contains(provider)) continue;
            try {
                provider.write(tile, player, data);
            } catch (Exception | LinkageError e) {
                Errors.report("data of " + tile.getClass(), e);
            }
        }
    }

    private static void writeEntity(Entity entity, EntityPlayerMP player, NBTTagCompound data) {
        if (entity instanceof IInventory) {
            try {
                if (!((IInventory) entity).isUseableByPlayer(player)) return;
            } catch (Exception | LinkageError e) {
                Errors.report("access to " + entity.getClass(), e);
                return;
            }
        }
        // Some mobs keep an inventory without implementing IInventory themselves.
        boolean restricted = !Config.sendInventories || entity instanceof EntityPlayer
            || (!Config.sendEffects && entity instanceof EntityLivingBase)
            || (!Config.sendAnimals && entity instanceof EntityAnimal);
        for (IEntityDataProvider provider : WailaRebornApi.ENTITY_DATA_PROVIDERS) {
            if (restricted && !BUILTINS.contains(provider)) continue;
            try {
                provider.write(entity, player, data);
            } catch (Exception | LinkageError e) {
                Errors.report("data of " + entity.getClass(), e);
            }
        }
    }
}
