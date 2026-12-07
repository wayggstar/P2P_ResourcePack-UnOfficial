package dev.p2p.resourcepack;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.zip.ZipFile;

final class PackIcon {
    private static final int MAX_BYTES = 512 * 1024;
    private static final int MAX_DIMENSION = 512;

    private PackIcon() {}

    static byte[] read(Path source) {
        try {
            if (Files.isDirectory(source, LinkOption.NOFOLLOW_LINKS)) {
                Path image = source.resolve("pack.png");
                if (!Files.isRegularFile(image, LinkOption.NOFOLLOW_LINKS)) return null;
                try (var stream = Files.newInputStream(image, LinkOption.NOFOLLOW_LINKS)) {
                    return readPng(stream);
                }
            }
            if (!Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) return null;
            try (var archive = new ZipFile(source.toFile())) {
                var entry = archive.getEntry("pack.png");
                if (entry == null || entry.isDirectory() || entry.getSize() > MAX_BYTES) return null;
                try (var stream = archive.getInputStream(entry)) {
                    return readPng(stream);
                }
            }
        } catch (IOException ignored) {
            return null;
        }
    }

    private static byte[] readPng(InputStream input) throws IOException {
        byte[] bytes = input.readNBytes(MAX_BYTES + 1);
        if (bytes.length < 33 || bytes.length > MAX_BYTES) return null;
        var header = ByteBuffer.wrap(bytes);
        if (header.getLong() != 0x89504e470d0a1a0aL || header.getInt() != 13 || header.getInt() != 0x49484452) return null;
        int width = header.getInt(), height = header.getInt();
        return width > 0 && width <= MAX_DIMENSION && height > 0 && height <= MAX_DIMENSION ? bytes : null;
    }
}
