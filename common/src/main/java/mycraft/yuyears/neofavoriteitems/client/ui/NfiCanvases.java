package mycraft.yuyears.neofavoriteitems.client.ui;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Shared canvas drawings. Each shape has one immutable cached instance. */
public final class NfiCanvases {
    private static final int PLAY_SIZE = 9;
    private static final Identifier DROPDOWN_TEXTURE = Identifier.fromNamespaceAndPath(
        "neo_favorite_items", "textures/dropdown.png");
    public static final NfiCanvas PLAY = NfiCanvas.cached("play", NfiCanvases::drawPlay);
    public static final NfiCanvas DROPDOWN = NfiCanvas.cached("dropdown", NfiCanvases::drawDropdown);

    private NfiCanvases() {}

    private static void drawPlay(net.minecraft.client.gui.GuiGraphicsExtractor graphics,
                                 int x, int y, int width, int height, int color) {
        int size = playSize(width, height);
        int left = x + (width - size) / 2;
        int top = y + (height - size) / 2;
        for (int row = 0; row < size; row++) {
            int rowWidth = size - 2 * Math.abs(row - size / 2);
            graphics.fill(left, top + row, left + rowWidth, top + row + 1, color);
        }
    }

    private static void drawDropdown(net.minecraft.client.gui.GuiGraphicsExtractor graphics,
                                     int x, int y, int width, int height, int color) {
        int size = Math.max(1, Math.min(width, height) - 8);
        graphics.blit(RenderPipelines.GUI_TEXTURED, DROPDOWN_TEXTURE, x + (width - size) / 2, y + (height - size) / 2,
            0, 0, size, size, size, size);
    }

    static int playSize(int width, int height) {
        int size = Math.max(3, Math.min(PLAY_SIZE, Math.min(width, height) - 4));
        return (size & 1) == 0 ? size - 1 : size;
    }
}
