package wailareborn.network;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import net.minecraft.nbt.NBTTagCompound;

/** A short-lived client cache. Network callbacks and the client tick share the same lock. */
public final class RemoteData {

    private static final int LIMIT = 12;
    private static final long MAX_AGE = TimeUnit.SECONDS.toNanos(2);
    private static final Map<RequestMessage, Reply> REPLIES = new LinkedHashMap<>(LIMIT, 0.75f, true);

    public static volatile boolean serverHasMod;
    static volatile boolean dimensions;

    private RemoteData() {}

    private static final class Reply {

        final NBTTagCompound data;
        final long received = System.nanoTime();
        final int interval;

        Reply(NBTTagCompound data, Reply previous) {
            this.data = data;
            // Keep active progress bars responsive. Unchanged inventories back off to one request per second.
            interval = previous != null && data.equals(previous.data) ? Math.min(20, previous.interval * 2) : 5;
        }
    }

    static synchronized void connected(boolean supportsDimensions) {
        clear();
        dimensions = supportsDimensions;
        serverHasMod = true;
    }

    static synchronized void receive(DataMessage message) {
        if (!serverHasMod) return;
        RequestMessage key = message.request;
        REPLIES.put(key, new Reply(message.data, find(key)));
        if (REPLIES.size() > LIMIT) REPLIES.remove(
            REPLIES.keySet()
                .iterator()
                .next());
    }

    public static synchronized void clear() {
        REPLIES.clear();
    }

    public static synchronized void reset() {
        serverHasMod = false;
        dimensions = false;
        clear();
    }

    private static Reply find(RequestMessage key) {
        Reply reply = REPLIES.get(key);
        if (reply != null && System.nanoTime() - reply.received >= MAX_AGE) {
            REPLIES.remove(key);
            return null;
        }
        return reply;
    }

    public static synchronized int interval(RequestMessage request) {
        Reply reply = find(request);
        return reply == null ? 5 : reply.interval;
    }

    public static synchronized boolean has(RequestMessage request) {
        return find(request) != null;
    }

    public static synchronized NBTTagCompound get(RequestMessage request) {
        Reply reply = find(request);
        return reply == null ? new NBTTagCompound() : reply.data;
    }
}
