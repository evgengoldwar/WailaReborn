package wailareborn.network;

import java.util.Objects;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import wailareborn.server.ServerHandler;

/** Asks for the data of a tile entity or an entity. */
public class RequestMessage implements IMessage {

    /** Missing on the wire when either side uses the original 13-byte request. */
    private Integer dimension;
    public boolean isEntity;
    /** Entity id, or the x coordinate. */
    public int x;
    public int y, z;

    public RequestMessage() {}

    private RequestMessage(boolean isEntity, int x, int y, int z) {
        this.isEntity = isEntity;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static RequestMessage tile(int x, int y, int z) {
        return new RequestMessage(false, x, y, z);
    }

    public static RequestMessage entity(int id) {
        return new RequestMessage(true, id, 0, 0);
    }

    public RequestMessage inDimension(int id) {
        if (RemoteData.dimensions) dimension = id;
        return this;
    }

    public boolean matchesDimension(int id) {
        return dimension == null || dimension == id;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int flags = buf.readUnsignedByte();
        isEntity = (flags & 1) != 0;
        dimension = (flags & 2) != 0 ? buf.readInt() : null;
        x = buf.readInt();
        y = buf.readInt();
        z = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte((isEntity ? 1 : 0) | (dimension == null ? 0 : 2));
        if (dimension != null) buf.writeInt(dimension);
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof RequestMessage)) return false;
        RequestMessage r = (RequestMessage) o;
        return isEntity == r.isEntity && x == r.x && y == r.y && z == r.z && Objects.equals(dimension, r.dimension);
    }

    @Override
    public int hashCode() {
        int hash = 31 * (31 * x + y) + z;
        return 31 * (31 * hash + Objects.hashCode(dimension)) + (isEntity ? 1 : 0);
    }

    public static class Handler implements IMessageHandler<RequestMessage, IMessage> {

        @Override
        public IMessage onMessage(RequestMessage message, MessageContext ctx) {
            ServerHandler.enqueue(ctx.getServerHandler().playerEntity, message);
            return null;
        }
    }
}
