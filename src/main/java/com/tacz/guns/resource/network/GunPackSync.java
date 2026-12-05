package com.tacz.guns.resource.network;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Bounded gzip framing used by the NeoForge gun-pack snapshot channel. */
public final class GunPackSync {
    public static final int CHUNK_SIZE = 256 * 1024;
    public static final int MAX_SYNC_SIZE = 64 * 1024 * 1024;

    private GunPackSync() {}

    public static List<Part> compressAndSplit(byte[] uncompressed) throws IOException {
        checkSize(uncompressed.length);
        var output = new ByteArrayOutputStream();
        try (var gzip = new GZIPOutputStream(new BoundedOutputStream(output, MAX_SYNC_SIZE))) {
            gzip.write(uncompressed);
        }
        byte[] compressed = output.toByteArray();
        checkSize(compressed.length);
        UUID transferId = UUID.randomUUID();
        List<Part> parts = new ArrayList<>();
        for (int offset = 0; offset < compressed.length; offset += CHUNK_SIZE) {
            parts.add(new Part(transferId, offset / CHUNK_SIZE, compressed.length, uncompressed.length,
                    Arrays.copyOfRange(compressed, offset, Math.min(offset + CHUNK_SIZE, compressed.length))));
        }
        return List.copyOf(parts);
    }

    private static byte[] decompress(byte[] compressed, int uncompressedSize) throws IOException {
        try (var gzip = new GZIPInputStream(new ByteArrayInputStream(compressed))) {
            // Reading one extra byte enforces the declared bound and checks the gzip trailer.
            byte[] bytes = gzip.readNBytes(uncompressedSize + 1);
            if (bytes.length != uncompressedSize) throw new IOException("Gun-pack snapshot size does not match its header");
            return bytes;
        }
    }

    private static void checkSize(int size) {
        if (size <= 0 || size > MAX_SYNC_SIZE) throw new IllegalArgumentException("Invalid gun-pack snapshot size: " + size);
    }

    public record Part(UUID transferId, int index, int compressedSize, int uncompressedSize, byte[] data) {
        public Part {
            Objects.requireNonNull(transferId);
            Objects.requireNonNull(data);
            checkSize(compressedSize);
            checkSize(uncompressedSize);
            int partCount = (compressedSize + CHUNK_SIZE - 1) / CHUNK_SIZE;
            if (index < 0 || index >= partCount) throw new IllegalArgumentException("Invalid gun-pack part index: " + index);
            int expected = Math.min(CHUNK_SIZE, compressedSize - index * CHUNK_SIZE);
            if (data.length != expected) throw new IllegalArgumentException("Invalid gun-pack part length: " + data.length);
        }
    }

    /** One in-progress transfer; use only on the client game thread and clear on connection changes. */
    public static final class Receiver {
        private UUID transferId;
        private byte[] compressed;
        private int uncompressedSize;
        private int nextIndex;

        /** TCP parts arrive in order; a new index 0 deliberately replaces an unfinished snapshot. */
        public byte[] accept(Part part) throws IOException {
            if (part.index() == 0) {
                clear();
                transferId = part.transferId();
                compressed = new byte[part.compressedSize()];
                uncompressedSize = part.uncompressedSize();
            }
            if (!part.transferId().equals(transferId) || part.index() != nextIndex
                    || compressed.length != part.compressedSize() || uncompressedSize != part.uncompressedSize()) {
                clear();
                throw new IllegalArgumentException("Inconsistent or out-of-order gun-pack sync part");
            }
            int offset = part.index() * CHUNK_SIZE;
            System.arraycopy(part.data(), 0, compressed, offset, part.data().length);
            nextIndex++;
            if (offset + part.data().length < compressed.length) return null;
            byte[] complete = compressed;
            int size = uncompressedSize;
            clear();
            return decompress(complete, size);
        }

        public void clear() {
            transferId = null;
            compressed = null;
            uncompressedSize = 0;
            nextIndex = 0;
        }
    }

    /** Counts bytes before writing, so untrusted or incompressible input cannot grow past the cap. */
    static final class BoundedOutputStream extends FilterOutputStream {
        private final int limit;
        private int count;
        BoundedOutputStream(OutputStream output, int limit) { super(output); this.limit = limit; }
        int remaining() { return limit - count; }
        @Override public void write(int b) throws IOException { reserve(1); out.write(b); }
        @Override public void write(byte[] b, int off, int len) throws IOException { reserve(len); out.write(b, off, len); }
        private void reserve(int length) throws IOException {
            if (length < 0 || length > limit - count) throw new IOException("Gun-pack snapshot exceeds " + limit + " bytes");
            count += length;
        }
    }
}
