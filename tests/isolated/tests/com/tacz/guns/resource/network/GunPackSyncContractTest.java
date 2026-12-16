package com.tacz.guns.resource.network;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.util.Arrays;
import java.util.Random;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

/** Pure compression/reassembly only; this does not exercise Minecraft payload codecs. */
class GunPackSyncContractTest {
    @Test void deterministicSizesRoundTripAcrossChunkBoundaries() throws Exception {
        var random = new Random(0x263120L);
        for (int size : new int[]{1, 64, 65535, GunPackSync.CHUNK_SIZE - 1,
                GunPackSync.CHUNK_SIZE, GunPackSync.CHUNK_SIZE + 1, GunPackSync.CHUNK_SIZE * 2}) {
            var input = new byte[size];
            random.nextBytes(input);
            var parts = GunPackSync.compressAndSplit(input);
            var receiver = new GunPackSync.Receiver();
            for (int i = 0; i < parts.size() - 1; i++) assertNull(receiver.accept(parts.get(i)));
            assertArrayEquals(input, receiver.accept(parts.getLast()), "size=" + size);
        }
    }

    @Test void connectionClearAndDuplicateCannotCompleteOldTransfer() throws Exception {
        var input = new byte[GunPackSync.CHUNK_SIZE * 2];
        new Random(120).nextBytes(input);
        var parts = GunPackSync.compressAndSplit(input);
        assertTrue(parts.size() >= 2);
        var receiver = new GunPackSync.Receiver();
        assertNull(receiver.accept(parts.getFirst()));
        receiver.clear();
        assertThrows(IllegalArgumentException.class, () -> receiver.accept(parts.get(1)));
        for (int i = 0; i < parts.size() - 1; i++) assertNull(receiver.accept(parts.get(i)));
        assertArrayEquals(input, receiver.accept(parts.getLast()));
        assertThrows(IllegalArgumentException.class, () -> receiver.accept(parts.getLast()));
    }

    @Test void mismatchedTransferAndSizeResetTheReceiver() throws Exception {
        var input = new byte[GunPackSync.CHUNK_SIZE * 2];
        new Random(77).nextBytes(input);
        var parts = GunPackSync.compressAndSplit(input);
        var first = parts.getFirst();
        var next = parts.get(1);
        var receiver = new GunPackSync.Receiver();
        assertNull(receiver.accept(first));
        var wrongId = new GunPackSync.Part(UUID.randomUUID(), next.index(), next.compressedSize(), next.uncompressedSize(), next.data());
        assertThrows(IllegalArgumentException.class, () -> receiver.accept(wrongId));
        assertThrows(IllegalArgumentException.class, () -> receiver.accept(next));
        assertNull(receiver.accept(first));
        var wrongLength = new GunPackSync.Part(next.transferId(), next.index(), next.compressedSize(), next.uncompressedSize() + 1, next.data());
        assertThrows(IllegalArgumentException.class, () -> receiver.accept(wrongLength));
        for (int i = 0; i < parts.size() - 1; i++) assertNull(receiver.accept(parts.get(i)));
        assertArrayEquals(input, receiver.accept(parts.getLast()));
    }

    @Test void corruptGzipAndIncorrectUncompressedLengthFailThenReset() throws Exception {
        var correct = GunPackSync.compressAndSplit(new byte[]{1, 2, 3}).getFirst();
        var badData = Arrays.copyOf(correct.data(), correct.data().length);
        badData[0] ^= 0x7f;
        var receiver = new GunPackSync.Receiver();
        assertThrows(IOException.class, () -> receiver.accept(new GunPackSync.Part(correct.transferId(), 0,
                correct.compressedSize(), correct.uncompressedSize(), badData)));
        assertArrayEquals(new byte[]{1, 2, 3}, receiver.accept(correct));
        for (int declared : new int[]{2, 4}) {
            assertThrows(IOException.class, () -> receiver.accept(new GunPackSync.Part(correct.transferId(), 0,
                    correct.compressedSize(), declared, correct.data())));
            assertArrayEquals(new byte[]{1, 2, 3}, receiver.accept(correct));
        }
    }

    @Test void malformedPartMetadataAndEmptySourceAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> GunPackSync.compressAndSplit(new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> new GunPackSync.Part(UUID.randomUUID(), 0, 1,
                GunPackSync.MAX_SYNC_SIZE + 1, new byte[1]));
        assertThrows(IllegalArgumentException.class, () -> new GunPackSync.Part(UUID.randomUUID(), -1, 1, 1, new byte[1]));
        assertThrows(IllegalArgumentException.class, () -> new GunPackSync.Part(UUID.randomUUID(), 1, 1, 1, new byte[1]));
        assertThrows(IllegalArgumentException.class, () -> new GunPackSync.Part(UUID.randomUUID(), 0, 2, 1, new byte[1]));
        assertThrows(NullPointerException.class, () -> new GunPackSync.Part(null, 0, 1, 1, new byte[1]));
    }
}
