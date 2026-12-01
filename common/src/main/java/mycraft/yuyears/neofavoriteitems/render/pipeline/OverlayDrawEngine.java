package mycraft.yuyears.neofavoriteitems.render.pipeline;


import net.minecraft.client.renderer.RenderPipelines;
import mycraft.yuyears.neofavoriteitems.render.OverlayProfile;
import mycraft.yuyears.neofavoriteitems.render.OverlayColorMode;
import mycraft.yuyears.neofavoriteitems.render.SlotRenderTarget;
import mycraft.yuyears.neofavoriteitems.render.OverlayRenderPhase;
import mycraft.yuyears.neofavoriteitems.render.TextureRegistry;
import mycraft.yuyears.neofavoriteitems.render.TintedTextureRegistry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class OverlayDrawEngine {
    private final TextureRegistry textureRegistry;
    private final OverlayFrameCollector collector;
    private final TintedTextureRegistry tintedTextureRegistry = new TintedTextureRegistry();

    public OverlayDrawEngine() {
        this(new TextureRegistry());
    }

    public OverlayDrawEngine(TextureRegistry textureRegistry) {
        this.textureRegistry = textureRegistry;
        this.collector = new OverlayFrameCollector();
    }

    public void beginFrame() {
        collector.clear();
    }

    public void submit(SlotRenderTarget target, OverlayProfile profile) {
        collector.submit(target, profile);
    }

    public void submit(SlotRenderTarget target, OverlayProfile profile, OverlayRenderPhase phase) {
        collector.submit(target, profile, phase);
    }

    public void renderOne(GuiGraphicsExtractor graphics, SlotRenderTarget target, OverlayProfile profile) {
        beginFrame();
        submit(target, profile);
        render(graphics);
    }

    public void renderOne(GuiGraphicsExtractor graphics, SlotRenderTarget target, OverlayProfile profile, OverlayRenderPhase phase) {
        beginFrame();
        submit(target, profile, phase);
        render(graphics);
    }

    public void render(GuiGraphicsExtractor graphics) {
        for (OverlayDrawCommand command : collector.sortedCommands()) {
            renderCommand(graphics, command);
        }
        collector.clear();
    }

    public int pendingCommandCount() {
        return collector.size();
    }

    public void clearTextureCache() {
        textureRegistry.clear();
        tintedTextureRegistry.clear();
    }

    private void renderCommand(GuiGraphicsExtractor graphics, OverlayDrawCommand command) {
        graphics.pose().pushMatrix();
        if (command.clipToSlot()) {
            graphics.enableScissor(command.clipX(), command.clipY(),
                command.clipX() + command.clipWidth(), command.clipY() + command.clipHeight());
        }
        if (command.rotationDegrees() != 0.0f) {
            float centerX = command.x() + command.width() / 2.0f;
            float centerY = command.y() + command.height() / 2.0f;
            graphics.pose().translate(centerX, centerY);
            graphics.pose().rotate((float) Math.toRadians(command.rotationDegrees()));
            graphics.pose().translate(-centerX, -centerY);
        }
        try {
            switch (command.type()) {
                case FILL -> graphics.fill(
                    command.x(),
                    command.y(),
                    command.x() + command.width(),
                    command.y() + command.height(),
                    applyOpacity(command.color(), command.opacity())
                );
                case BORDER -> renderBorder(graphics, command);
                case TEXTURE -> renderTexture(graphics, command);
            }
        } finally {
            if (command.clipToSlot()) {
                graphics.disableScissor();
            }
            graphics.pose().popMatrix();
        }
    }

    private void renderBorder(GuiGraphicsExtractor graphics, OverlayDrawCommand command) {
        int color = applyOpacity(command.color(), command.opacity());
        graphics.fill(command.x(), command.y(), command.x() + command.width(), command.y() + 1, color);
        graphics.fill(command.x(), command.y() + command.height() - 1, command.x() + command.width(), command.y() + command.height(), color);
        graphics.fill(command.x(), command.y() + 1, command.x() + 1, command.y() + command.height() - 1, color);
        graphics.fill(command.x() + command.width() - 1, command.y() + 1, command.x() + command.width(), command.y() + command.height() - 1, color);
    }


    private void renderTexture(GuiGraphicsExtractor graphics, OverlayDrawCommand command) {
        Identifier sourceTexture = command.texture();
        if (sourceTexture == null) {
            return;
        }
        TextureRegistry.TextureMetadata size = textureRegistry.get(sourceTexture);
        boolean generatedMode = command.colorMode() == OverlayColorMode.TINT
            || command.colorMode() == OverlayColorMode.GRAYSCALE
            || command.colorMode() == OverlayColorMode.REPLACE;
        Identifier texture = generatedMode
            ? tintedTextureRegistry.resolve(sourceTexture, command.color(), command.colorMode())
            : sourceTexture;
        int color = applyOpacity(command.color(), command.opacity());
        graphics.blit(
            RenderPipelines.GUI_TEXTURED, texture,
            command.x(), command.y(), 0.0f, 0.0f,
            command.width(), command.height(),
            size.width(), size.height(), size.width(), size.height(),
            (color & 0xFF000000) | 0xFFFFFF
        );
    }

    private static int applyOpacity(int color, float opacity) {
        int alpha = Math.round(((color >>> 24) & 0xFF) * Math.max(0.0f, Math.min(1.0f, opacity)));
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

}
