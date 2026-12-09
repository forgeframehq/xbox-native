package dev.forgeframe.xboxnative;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Reads the identity of an Xbox 360 executable (XEX2): title ID, media ID,
 * version and disc number. Plain Java so it runs on a desktop JVM in tests.
 */
public final class XexInfo {
    private static final int KEY_EXECUTION_INFO = 0x00040006;

    public final String titleId, mediaId, version, baseVersion;
    public final int discNumber, discCount;

    private XexInfo(String titleId, String mediaId, String version, String baseVersion, int discNumber, int discCount) {
        this.titleId = titleId; this.mediaId = mediaId; this.version = version; this.baseVersion = baseVersion;
        this.discNumber = discNumber; this.discCount = discCount;
    }

    /** header holds at least the start of the file (the first 64 KiB is plenty). */
    public static XexInfo parse(byte[] header, int length) throws IOException {
        ByteBuffer b = ByteBuffer.wrap(header, 0, length).order(ByteOrder.BIG_ENDIAN);
        if (length < 0x18 || b.getInt(0) != 0x58455832 /* "XEX2" */)
            throw new IOException("Not an Xbox 360 executable (XEX2 header missing)");
        long count = b.getInt(0x14) & 0xFFFFFFFFL;
        if (count > 512 || 0x18 + count * 8 > length) throw new IOException("Corrupt XEX header");
        for (int i = 0; i < count; ++i) {
            int key = b.getInt(0x18 + i * 8);
            long value = b.getInt(0x1C + i * 8) & 0xFFFFFFFFL;
            if (key != KEY_EXECUTION_INFO) continue;
            if (value + 24 > length) throw new IOException("XEX execution info out of range");
            int o = (int) value;
            return new XexInfo(hex(b.getInt(o + 12)), hex(b.getInt(o)), version(b.getInt(o + 4)),
                version(b.getInt(o + 8)), b.get(o + 18) & 0xFF, b.get(o + 19) & 0xFF);
        }
        throw new IOException("XEX has no execution info");
    }

    private static String hex(int v) { return String.format("%08X", v); }

    // Xbox version packing: major 4 bits, minor 4, build 16, qfe 8.
    private static String version(int v) {
        return ((v >>> 28) & 0xF) + "." + ((v >>> 24) & 0xF) + "." + ((v >>> 8) & 0xFFFF) + "." + (v & 0xFF);
    }
}
