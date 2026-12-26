package wailareborn.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.Random;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.After;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class NetworkTest {

    @After
    public void disconnect() {
        RemoteData.reset();
    }

    @Test
    public void legacyGreetingKeepsOriginalRequestAndResponseLayout() throws IOException {
        HelloMessage hello = new HelloMessage();
        hello.fromBytes(Unpooled.EMPTY_BUFFER);
        new HelloMessage.Handler().onMessage(hello, null);
        assertTrue(RemoteData.serverHasMod);

        RequestMessage request = RequestMessage.tile(-2, 45, 600)
            .inDimension(-1);
        ByteBuf buffer = Unpooled.buffer();
        request.toBytes(buffer);
        assertEquals(13, buffer.readableBytes());
        assertFalse(buffer.readBoolean());
        assertEquals(-2, buffer.readInt());
        assertEquals(45, buffer.readInt());
        assertEquals(600, buffer.readInt());
        assertEquals(request, roundTrip(request, energy(100)).request);
    }

    @Test
    public void lateRepliesDoNotReplaceNewTargetOrCrossDimensions() throws IOException {
        ByteBuf buffer = Unpooled.buffer();
        HelloMessage hello = new HelloMessage();
        hello.toBytes(buffer);
        hello.fromBytes(buffer);
        new HelloMessage.Handler().onMessage(hello, null);
        RequestMessage same = RequestMessage.entity(42)
            .inDimension(0);
        RequestMessage other = RequestMessage.entity(42)
            .inDimension(-1);
        RequestMessage block = RequestMessage.tile(42, 0, 0)
            .inDimension(0);
        assertNotEquals(same, other);
        assertNotEquals(same, block);
        assertFalse(other.matchesDimension(0));
        RemoteData.receive(roundTrip(other, energy(12)));
        RemoteData.receive(roundTrip(same, energy(55)));
        assertEquals(energy(12), RemoteData.get(other));
        assertEquals(energy(55), RemoteData.get(same));
        assertFalse(RemoteData.has(block));
        RemoteData.clear();
        assertFalse(RemoteData.has(same));
        assertTrue(RemoteData.serverHasMod);
    }

    @Test
    public void stableTargetsBackOffAndEmptyReplyRevokesCachedData() throws IOException {
        RemoteData.connected(true);
        RequestMessage request = RequestMessage.tile(1, 2, 3)
            .inDimension(7);
        for (int ticks : new int[] { 5, 10, 20, 20 }) {
            RemoteData.receive(roundTrip(request, energy(123)));
            assertEquals(ticks, RemoteData.interval(request));
        }
        RemoteData.receive(roundTrip(request, energy(124)));
        assertEquals(5, RemoteData.interval(request));
        RemoteData.receive(roundTrip(request, new NBTTagCompound()));
        assertTrue(
            RemoteData.get(request)
                .hasNoTags());
        RemoteData.reset();
        assertFalse(RemoteData.has(request));
        assertFalse(RemoteData.serverHasMod);
    }

    @Test
    public void cacheHasAnUpperBound() throws IOException {
        RemoteData.connected(true);
        for (int i = 0; i < 13; i++) {
            RemoteData.receive(
                roundTrip(
                    RequestMessage.entity(i)
                        .inDimension(0),
                    energy(i)));
        }
        assertFalse(
            RemoteData.has(
                RequestMessage.entity(0)
                    .inDimension(0)));
        assertTrue(
            RemoteData.has(
                RequestMessage.entity(12)
                    .inDimension(0)));
    }

    @Test
    public void oversizedPayloadRetainsNativeReadings() throws IOException {
        byte[] noisy = new byte[40000];
        new Random(7).nextBytes(noisy);
        for (String key : new String[] { "waila", "addon", "items" }) {
            NBTTagCompound tag = energy(876);
            tag.setInteger("used", 4);
            tag.setInteger("size", 9);
            NBTTagCompound mana = new NBTTagCompound();
            mana.setInteger("stored", 150);
            mana.setInteger("max", 500);
            tag.setTag("botania", mana);
            NBTTagCompound energy = new NBTTagCompound();
            energy.setDouble("stored", 400.25);
            NBTTagCompound network = new NBTTagCompound();
            network.setTag("energy", energy);
            tag.setTag("ae2", network);
            tag.setByteArray(key, noisy);
            NBTTagCompound received = roundTrip(RequestMessage.tile(1, 2, 3), tag).data;
            assertTrue(received.getBoolean("wailaRebornPartial"));
            assertFalse(received.hasKey(key));
            assertEquals(4, received.getInteger("used"));
            assertEquals(9, received.getInteger("size"));
            assertEquals(mana, received.getCompoundTag("botania"));
            assertEquals(network, received.getCompoundTag("ae2"));
            assertEquals(
                876L,
                received.getCompoundTag("gregtech")
                    .getLong("eu"));
            assertTrue(tag.hasKey(key));
        }
    }

    private static NBTTagCompound energy(long eu) {
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagCompound machine = new NBTTagCompound();
        machine.setLong("eu", eu);
        tag.setTag("gregtech", machine);
        return tag;
    }

    private static DataMessage roundTrip(RequestMessage request, NBTTagCompound data) throws IOException {
        ByteBuf buffer = Unpooled.buffer();
        new DataMessage(request, data).toBytes(buffer);
        assertTrue(buffer.readableBytes() <= 32000 + 19);
        DataMessage copy = new DataMessage();
        copy.fromBytes(buffer);
        assertFalse(buffer.isReadable());
        assertEquals(request, copy.request);
        return copy;
    }
}
