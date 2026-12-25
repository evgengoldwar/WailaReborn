package wailareborn.network;

import java.io.IOException;

import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import wailareborn.Errors;

/** Answer to a {@link RequestMessage}. */
public class DataMessage implements IMessage {

    /** Answers above this size are dropped: contents with that much data are not worth the traffic. */
    private static final int MAX_BYTES = 32000;

    public RequestMessage request = new RequestMessage();
    public NBTTagCompound data = new NBTTagCompound();
    private byte[] bytes;

    public DataMessage() {}

    public DataMessage(RequestMessage request, NBTTagCompound data) throws IOException {
        this.request = request;
        this.bytes = CompressedStreamTools.compress(data);
        if (bytes.length > MAX_BYTES) {
            bytes = CompressedStreamTools.compress(new NBTTagCompound());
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
