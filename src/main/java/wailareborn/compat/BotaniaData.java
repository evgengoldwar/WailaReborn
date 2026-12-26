package wailareborn.compat;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import vazkii.botania.api.subtile.ISubTileContainer;
import vazkii.botania.api.subtile.SubTileEntity;
import vazkii.botania.api.subtile.SubTileFunctional;
import vazkii.botania.api.subtile.SubTileGenerating;
import vazkii.botania.common.block.tile.mana.TilePool;
import vazkii.botania.common.block.tile.mana.TileSpreader;
import wailareborn.Config;
import wailareborn.api.ITileDataProvider;

/** Mana and transfer mode or binding. Only loaded together with Botania. */
public class BotaniaData implements ITileDataProvider {

    public static final String TAG = "botania";

    public static boolean handles(TileEntity tile) {
        return tile instanceof TilePool || tile instanceof TileSpreader || tile instanceof ISubTileContainer;
    }

    @Override
    public void write(TileEntity tile, EntityPlayerMP player, NBTTagCompound data) {
        if (!Config.sendBotania) return;
        if (tile instanceof TilePool) {
            TilePool pool = (TilePool) tile;
            // Until the first tick the pool does not know its capacity.
            if (pool.manaCap <= 0) return;
            NBTTagCompound tag = mana(pool.getCurrentMana(), pool.manaCap);
            tag.setBoolean("output", pool.isOutputtingPower());
            data.setTag(TAG, tag);
        } else if (tile instanceof TileSpreader) {
            TileSpreader spreader = (TileSpreader) tile;
            NBTTagCompound tag = mana(spreader.getCurrentMana(), spreader.getMaxMana());
            // A redstone spreader can fire without a receiver.
            if (!spreader.isRedstone()) tag.setBoolean("linked", spreader.getBinding() != null);
            data.setTag(TAG, tag);
        } else if (tile instanceof ISubTileContainer) {
            flower(tile, ((ISubTileContainer) tile).getSubTile(), data);
        }
    }

    private static void flower(TileEntity tile, SubTileEntity flower, NBTTagCompound data) {
        NBTTagCompound tag;
        if (flower instanceof SubTileGenerating) {
            SubTileGenerating generator = (SubTileGenerating) flower;
            // Generators keep mana protected. knownMana is only updated when the player uses a wand.
            NBTTagCompound packet = new NBTTagCompound();
            generator.writeToPacketNBT(packet);
            if (!packet.hasKey("mana")) return;
            tag = mana(packet.getInteger("mana"), generator.getMaxMana());
        } else if (flower instanceof SubTileFunctional) {
            SubTileFunctional consumer = (SubTileFunctional) flower;
            tag = mana(consumer.mana, consumer.getMaxMana());
        } else return;
        if (tag.getInteger("max") <= 0) return;
        // isValidBinding looks up the other tile. Never load a chunk to answer a tooltip request.
        ChunkCoordinates target = flower.getBinding();
        World world = tile.getWorldObj();
        if (target == null) {
            tag.setBoolean("linked", false);
        } else if (world != null && world.blockExists(target.posX, target.posY, target.posZ)) {
            boolean linked = flower instanceof SubTileGenerating ? ((SubTileGenerating) flower).isValidBinding()
                : ((SubTileFunctional) flower).isValidBinding();
            tag.setBoolean("linked", linked);
        }
        data.setTag(TAG, tag);
    }

    private static NBTTagCompound mana(int stored, int max) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("stored", stored);
        tag.setInteger("max", max);
        return tag;
    }
}
