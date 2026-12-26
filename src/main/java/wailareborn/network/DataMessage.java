package wailareborn.network;

import java.io.IOException;

import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.Constants;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import wailareborn.Errors;

/** Answer to a {@link RequestMessage}. */
public class DataMessage implements IMessage {

    /** Keep some space in the Forge packet for its header. */
    private static final int MAX_BYTES = 32000;
    private static final String[] NATIVE_KEYS = { "gregtech", "ae2", "thaumcraft", "botania", "bloodMagic", "items",
        "used", "size", "more", "furnace", "tanks", "brewing", "note", "record", "love", "egg", "effects" };

    public RequestMessage request = new RequestMessage();
    public NBTTagCompound data = new NBTTagCompound();
    private byte[] bytes;

    public DataMessage() {}

    public DataMessage(RequestMessage request, NBTTagCompound data) throws IOException {
        this.request = request;
        this.bytes = CompressedStreamTools.compress(data);
        if (bytes.length <= MAX_BYTES) return;

        // A large third-party payload should not hide native bars or inventory summaries.
        NBTTagCompound reduced = new NBTTagCompound();
        for (String key : NATIVE_KEYS) {
            if (data.hasKey(key)) reduced.setTag(key, data.getTag(key));
        }
        reduced.setBoolean("wailaRebornPartial", true);
        bytes = CompressedStreamTools.compress(reduced);
        if (bytes.length <= MAX_BYTES) return;

        // Fall back to a small, fixed selection of numeric fields. Never split an NBT value.
        NBTTagCompound summary = new NBTTagCompound();
        summary.setBoolean("wailaRebornPartial", true);
        numbers(data, summary, "used", "size", "brewing", "note");
        summary(data, summary, "gregtech", "eu", "maxEu", "problems", "progress", "maxProgress");
        summary(data, summary, "botania", "stored", "max", "linked", "output");
        summary(data, summary, "bloodMagic", "stored", "max", "tier", "progress", "maxProgress");
        if (data.hasKey("furnace")) {
            NBTTagCompound furnace = new NBTTagCompound();
            numbers(data.getCompoundTag("furnace"), furnace, "cook", "burn", "fuel");
            furnace.setBoolean("itemsHidden", true);
            summary.setTag("furnace", furnace);
        }
        NBTTagCompound network = data.getCompoundTag("ae2");
        NBTTagCompound ae = new NBTTagCompound();
        numbers(network, ae, "channels", "maxChannels", "devices", "missing", "cpus", "busy", "conflict", "booting");
        summary(network, ae, "energy", "stored", "max", "usage", "income");
        if (!ae.hasNoTags()) summary.setTag("ae2", ae);
        bytes = CompressedStreamTools.compress(summary);
    }

    private static void summary(NBTTagCompound source, NBTTagCompound target, String name, String... fields) {
        NBTTagCompound tag = new NBTTagCompound();
        numbers(source.getCompoundTag(name), tag, fields);
        if (!tag.hasNoTags()) target.setTag(name, tag);
    }

    private static void numbers(NBTTagCompound source, NBTTagCompound target, String... fields) {
        for (String key : fields) {
            if (source.hasKey(key, Constants.NBT.TAG_ANY_NUMERIC)) target.setTag(key, source.getTag(key));
        }
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        request.fromBytes(buf);
        bytes = new byte[Math.min(buf.readUnsignedShort(), buf.readableBytes())];
        buf.readBytes(bytes);
        try {
            data = CompressedStreamTools.func_152457_a(bytes, new NBTSizeTracker(2097152L));
        } catch (IOException e) {
            Errors.report("server data", e);
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        request.toBytes(buf);
        buf.writeShort(bytes.length);
        buf.writeBytes(bytes);
    }

    public static class Handler implements IMessageHandler<DataMessage, IMessage> {

        @Override
        public IMessage onMessage(DataMessage message, MessageContext ctx) {
            RemoteData.receive(message);
            return null;
        }
    }
}
