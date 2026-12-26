package wailareborn.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Tells the client on login that the server has the mod and answers requests. */
public class HelloMessage implements IMessage {

    private boolean dimensions;

    @Override
    public void fromBytes(ByteBuf buf) {
        // Servers before dimension-aware requests sent an empty greeting.
        dimensions = buf.isReadable() && (buf.readUnsignedByte() & 1) != 0;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(1);
    }

    public static class Handler implements IMessageHandler<HelloMessage, IMessage> {

        @Override
        public IMessage onMessage(HelloMessage message, MessageContext ctx) {
            RemoteData.connected(message.dimensions);
            return null;
        }
    }
}
