package wailareborn.network;

import net.minecraft.nbt.NBTTagCompound;

/** Client copy of the last answer from the server. Written on the network thread, read on the client thread. */
public final class RemoteData {

    public static volatile boolean serverHasMod;
    private static volatile DataMessage latest;

    private RemoteData() {}

    static void receive(DataMessage message) {
        latest = message;
    }

    public static void reset() {
        serverHasMod = false;
        latest = null;
    }

    public static boolean has(RequestMessage request) {
        DataMessage message = latest;
        return message != null && message.request.equals(request);
    }

    /** Data for the given request, or an empty tag if the last answer was about something else. */
    public static NBTTagCompound get(RequestMessage request) {
        DataMessage message = latest;
        return message != null && message.request.equals(request) ? message.data : new NBTTagCompound();
    }
}
