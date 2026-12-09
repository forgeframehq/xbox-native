package dev.forgeframe.xboxnative;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

/**
 * Finds default.xex on an Xbox 360 disc image, copies it out and identifies
 * it. Plain Java so the same code is tested on a desktop JVM.
 */
public final class DiscScanner {
    public static final class Result {
        public final File xex; public final long xexSize; public final String sha256;
        public final XexInfo info; public final GameCatalog.Version known; public final int discFiles;
        Result(File xex, long xexSize, String sha256, XexInfo info, GameCatalog.Version known, int discFiles) {
            this.xex = xex; this.xexSize = xexSize; this.sha256 = sha256; this.info = info;
            this.known = known; this.discFiles = discFiles;
        }
    }

    public static Result scan(FileChannel disc, File outXex) throws IOException {
        XisoReader reader = new XisoReader(disc);
        List<XisoReader.Entry> entries = reader.list();
        XisoReader.Entry xex = null;
        int files = 0;
        for (XisoReader.Entry e : entries) {
            if (!e.directory) files++;
            if (!e.directory && e.path.equalsIgnoreCase("default.xex")) xex = e;
        }
        if (xex == null) throw new IOException("This disc has no default.xex in its top folder");
        if (xex.size > (512L << 20)) throw new IOException("default.xex is unexpectedly large");
        reader.extract(xex, outXex, new byte[1 << 20], null);

        byte[] header = new byte[64 * 1024];
        int headerLength;
        MessageDigest sha;
        try { sha = MessageDigest.getInstance("SHA-256"); } catch (NoSuchAlgorithmException e) { throw new IOException(e); }
        try (InputStream in = Files.newInputStream(outXex.toPath())) {
            headerLength = 0;
            byte[] buffer = new byte[1 << 20];
            int n;
            while ((n = in.read(buffer)) > 0) {
                if (headerLength < header.length) {
                    int take = Math.min(n, header.length - headerLength);
                    System.arraycopy(buffer, 0, header, headerLength, take);
                    headerLength += take;
                }
                sha.update(buffer, 0, n);
            }
        }
        StringBuilder hex = new StringBuilder();
        for (byte b : sha.digest()) hex.append(String.format("%02x", b));
        String sha256 = hex.toString();
        return new Result(outXex, xex.size, sha256, XexInfo.parse(header, headerLength), GameCatalog.find(sha256), files);
    }

    /** Desktop check: java ... DiscScanner image.iso out.xex */
    public static void main(String[] args) throws Exception {
        try (FileChannel c = FileChannel.open(new File(args[0]).toPath())) {
            Result r = scan(c, new File(args[1]));
            System.out.println("title " + r.info.titleId + " media " + r.info.mediaId + " version " + r.info.version
                + " disc " + r.info.discNumber + "/" + r.info.discCount);
            System.out.println("sha256 " + r.sha256 + " size " + r.xexSize + " files " + r.discFiles);
            System.out.println(r.known == null ? "unknown game" : r.known.game + " (" + r.known.region + ") " + r.known.status);
        }
    }
}
