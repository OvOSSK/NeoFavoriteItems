package mycraft.yuyears.neofavoriteitems.render;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/** Owns the GPU resources behind a texture registered outside the resource packs. */
record GeneratedOverlayTexture(TextureManager manager, Identifier id, TextureResources resources) implements AutoCloseable {
    static GeneratedOverlayTexture register(Identifier id, NativeImage image) {
        TextureManager manager = Minecraft.getInstance().getTextureManager();
        TextureResources resources = TextureResources.from2dImage(id::toString, image);
        try {
            manager.registerProvider(id, new ExternalTextureProvider(resources));
        } catch (RuntimeException | Error failure) {
            resources.close();
            throw failure;
        }
        return new GeneratedOverlayTexture(manager, id, resources);
    }

    @Override
    public void close() {
        try {
            manager.release(id);
        } finally {
            resources.close();
        }
    }
}
