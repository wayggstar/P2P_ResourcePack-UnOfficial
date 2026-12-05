package dev.p2p.resourcepack;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.FormattedText;

final class PackScreenText {
    private PackScreenText() {}

    static void wrap(GuiGraphicsExtractor graphics, Font font, FormattedText text, int x, int y, int width, int color) {
        for (var line : font.split(text, width)) {
            graphics.text(font, line, x, y, color, false);
            y += font.lineHeight;
        }
    }
}
