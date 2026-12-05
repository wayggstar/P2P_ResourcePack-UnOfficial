package dev.p2p.resourcepack;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.UUID;
import java.util.zip.ZipFile;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

final class PackPreview {
    private static final int MAX_BYTES = 512 * 1024;
    private static final int MAX_DIMENSION = 512;
    private static final int MAX_TEXTURES = 16;
    private final LinkedHashMap<byte[], Identifier> textures = new LinkedHashMap<>(16, 0.75f, true);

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

    void draw(Minecraft client, GuiGraphicsExtractor graphics, byte[] png, int x, int y, int size) {
        if (png == null) return;
        if (!textures.containsKey(png)) {
            if (textures.size() >= MAX_TEXTURES) {
                var evicted = textures.pollFirstEntry();
                if (evicted.getValue() != null) client.getTextureManager().release(evicted.getValue());
            }
            textures.put(png, register(client, png));
        }
        Identifier texture = textures.get(png);
        if (texture != null) graphics.blit(texture, x, y, x + size, y + size, 0, 1, 0, 1);
    }

    private static Identifier register(Minecraft client, byte[] png) {
        Identifier id = Identifier.fromNamespaceAndPath("p2p_resourcepack", "preview/" + UUID.randomUUID());
        try {
            var image = NativeImage.read(png);
            DynamicTexture texture;
            try {
                texture = new DynamicTexture(() -> "P2P ResourcePack preview", image);
            } catch (RuntimeException error) {
                image.close();
                return null;
            }
            try {
                client.getTextureManager().register(id, texture);
                return id;
            } catch (RuntimeException error) {
                texture.close();
                return null;
            }
        } catch (IOException | RuntimeException ignored) {
            return null;
        }
    }

    void clear(Minecraft client) {
        for (Identifier texture : textures.values()) {
            if (texture != null) client.getTextureManager().release(texture);
        }
        textures.clear();
    }
}
