package dev.p2p.resourcepack;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class PackPreviewTest {
    private static final byte[] ICON = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAIAAACQkWg2AAAAFklEQVR4nGNQmvmfJMQwqmFUw/DVAAAdrLoQejY1KwAAAABJRU5ErkJggg==");

    @TempDir Path directory;

    @Test
    void readsTheRootIconFromFoldersAndZips() throws IOException {
        Files.write(directory.resolve("pack.png"), ICON);
        assertArrayEquals(ICON, PackPreview.read(directory));
        assertArrayEquals(ICON, PackPreview.read(writeZip("pack.png", ICON)));
        assertNull(PackPreview.read(writeZip("nested/pack.png", ICON)));
    }

    @Test
    void ignoresMissingAndOversizedIcons() throws IOException {
        assertNull(PackPreview.read(directory));
        byte[] oversized = ICON.clone();
        ByteBuffer.wrap(oversized).putInt(16, 513);
        assertNull(PackPreview.read(writeZip("pack.png", oversized)));
    }

    private Path writeZip(String entry, byte[] icon) throws IOException {
        Path file = Files.createTempFile(directory, "preview-", ".zip");
        try (var out = new ZipOutputStream(Files.newOutputStream(file))) {
            out.putNextEntry(new ZipEntry(entry));
            out.write(icon);
        }
        return file;
    }
}
