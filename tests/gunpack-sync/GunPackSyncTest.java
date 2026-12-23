package com.tacz.guns.resource.network;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Standalone regression for the chunked gun-pack sync protocol (pure JDK: gzip + chunking +
 * Receiver). No Minecraft/FML runtime. Mirrors the sister line's GunPackSync semantics:
 * bounded compression, ordered reassembly, size/ordering guards.
 */
public final class GunPackSyncTest {
    public static void main(String[] args) throws IOException {
        // Round-trip: small payload (single chunk).
        byte[] small = "tacz gun pack sync payload".getBytes(StandardCharsets.UTF_8);
        byte[] smallBack = roundTrip(small);
        check(smallBack.length == small.length, "small round-trip length");
        check(Arrays.equals(smallBack, small), "small round-trip content");

        // Multi-chunk: incompressible payload larger than CHUNK_SIZE forces multiple parts.
        Random random = new Random(42L);
        byte[] large = new byte[GunPackSync.CHUNK_SIZE * 2 + 12345];
        random.nextBytes(large);
        byte[] largeBack = roundTrip(large);
        check(largeBack.length == large.length, "large round-trip length");
        check(Arrays.equals(largeBack, large), "large round-trip content");

        // Splitting produces multiple parts with a shared transferId + consistent sizes.
        List<GunPackSync.Part> parts = GunPackSync.compressAndSplit(large);
        check(parts.size() > 1, "large input splits into multiple parts, got " + parts.size());
        UUID shared = parts.getFirst().transferId();
        check(parts.stream().allMatch(p -> p.transferId().equals(shared)), "same transferId across parts");
        check(parts.stream().allMatch(p -> p.compressedSize() == parts.getFirst().compressedSize()
                && p.uncompressedSize() == large.length), "consistent sizes across parts");

        // Part validation.
        checkThrowsIae(() -> new GunPackSync.Part(UUID.randomUUID(), 0, 0, 10, new byte[0]), "zero compressedSize");
        checkThrowsIae(() -> new GunPackSync.Part(UUID.randomUUID(), 0, GunPackSync.MAX_SYNC_SIZE + 1, 10, new byte[0]), "oversize compressedSize");
        checkThrowsIae(() -> new GunPackSync.Part(UUID.randomUUID(), 5, 100, 100, new byte[0]), "index out of range");
        checkThrowsIae(() -> new GunPackSync.Part(UUID.randomUUID(), 0, 100, 100, new byte[5]), "part data size mismatch");

        // compressAndSplit bounds.
        checkThrowsIae(() -> GunPackSync.compressAndSplit(new byte[0]), "empty payload rejected");

        // Receiver: out-of-order first part (index != 0, no active transfer) rejected.
        GunPackSync.Receiver receiver = new GunPackSync.Receiver();
        checkThrowsIae(() -> receiver.accept(parts.get(1)), "out-of-order part rejected");

        // Receiver: inconsistent transferId mid-transfer rejected.
        GunPackSync.Receiver receiver2 = new GunPackSync.Receiver();
        receiver2.accept(parts.getFirst()); // starts the original transfer (index 0), not yet complete
        GunPackSync.Part foreign = new GunPackSync.Part(UUID.randomUUID(), 1,
                parts.get(1).compressedSize(), parts.get(1).uncompressedSize(), parts.get(1).data());
        checkThrowsIae(() -> receiver2.accept(foreign), "inconsistent transferId rejected");

        // Receiver reuse: after completion, a new index-0 part starts a fresh transfer.
        GunPackSync.Receiver reuse = new GunPackSync.Receiver();
        byte[] r1 = feedAll(reuse, GunPackSync.compressAndSplit(small));
        check(r1 != null && Arrays.equals(r1, small), "first transfer via reused receiver");
        byte[] r2 = feedAll(reuse, GunPackSync.compressAndSplit(small));
        check(r2 != null && Arrays.equals(r2, small), "second transfer via reused receiver (index 0 resets state)");

        System.out.println("PASS: chunked gun-pack sync protocol (round-trip, multi-chunk, bounds, ordering, reuse)");
    }

    private static byte[] roundTrip(byte[] data) throws IOException {
        byte[] result = feedAll(new GunPackSync.Receiver(), GunPackSync.compressAndSplit(data));
        check(result != null, "round-trip produced no completed payload");
        return result;
    }

    private static byte[] feedAll(GunPackSync.Receiver receiver, List<GunPackSync.Part> parts) throws IOException {
        byte[] result = null;
        for (GunPackSync.Part part : parts) {
            byte[] received = receiver.accept(part);
            if (received != null) {
                result = received;
            }
        }
        return result;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            System.err.println("FAIL: " + message);
            System.exit(1);
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static void checkThrowsIae(ThrowingRunnable r, String message) {
        try {
            r.run();
        } catch (IllegalArgumentException e) {
            return;
        } catch (Exception e) {
            System.err.println("FAIL: " + message + " threw wrong type: " + e);
            System.exit(1);
        }
        System.err.println("FAIL: " + message + " did not throw");
        System.exit(1);
    }
}