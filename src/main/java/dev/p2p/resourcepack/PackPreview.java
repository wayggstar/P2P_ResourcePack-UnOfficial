package dev.p2p.resourcepack;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.UUID;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

final class PackPreview {
    private static final int MAX_TEXTURES = 16;
    private final LinkedHashMap<byte[], Identifier> textures = new LinkedHashMap<>(16, 0.75f, true);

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
