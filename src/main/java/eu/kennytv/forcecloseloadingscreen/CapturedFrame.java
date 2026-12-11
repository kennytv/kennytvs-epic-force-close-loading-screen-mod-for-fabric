package eu.kennytv.forcecloseloadingscreen;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Vector4f;

public final class CapturedFrame {

    public static final Identifier CAPTURED_FRAME_ID = Identifier.fromNamespaceAndPath("forcecloseloadingscreen", "captured_frame");
    public static boolean initialJoin = true;
    private static volatile int backgroundColor = -16777216;
    private static TextureResources texture;

    public static int width() {
        return texture != null ? texture.texture().getWidth(0) : 0;
    }

    public static int height() {
        return texture != null ? texture.texture().getHeight(0) : 0;
    }

    public static int backgroundColor() {
        return backgroundColor;
    }

    public static void clearCapturedTexture() {
        Minecraft.getInstance().getTextureManager().release(CAPTURED_FRAME_ID);
        if (texture != null) {
            texture.close();
            texture = null;
        }
    }

    public static void captureLastFrame() {
        final Minecraft client = Minecraft.getInstance();
        final RenderTarget target = client.gameRenderer.mainRenderTarget();
        final GpuTexture sourceTexture = target.getColorTexture();
        if (sourceTexture == null) {
            return;
        }

        final Vector4f fogColor = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.fogData.color;
        backgroundColor = ARGB.colorFromFloat(1.0F, fogColor.x, fogColor.y, fogColor.z);

        if (texture == null || needsResize(texture.texture(), sourceTexture)) {
            if (texture != null) {
                texture.close();
            }
            texture = createTexture(sourceTexture);
            // Register externally so it's not closed by the resource manager
            client.getTextureManager().registerProvider(CAPTURED_FRAME_ID, new ExternalTextureProvider(texture));
        }

        RenderSystem.getDevice()
                .createCommandEncoder()
                .copyTextureToTexture(sourceTexture, texture.texture(), 0, 0, 0, 0, 0, target.width, target.height);
    }

    private static TextureResources createTexture(final GpuTexture sourceTexture) {
        final GpuTexture texture = RenderSystem.getDevice().createTexture(
                () -> "force close loading screen captured frame",
                GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                sourceTexture.getFormat(),
                sourceTexture.getWidth(0),
                sourceTexture.getHeight(0),
                1,
                1
        );
        final GpuTextureView textureView = RenderSystem.getDevice().createTextureView(texture);
        return new TextureResources(texture, textureView, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST));
    }

    private static boolean needsResize(final GpuTexture texture, final GpuTexture sourceTexture) {
        return texture.isClosed()
                || texture.getWidth(0) != sourceTexture.getWidth(0)
                || texture.getHeight(0) != sourceTexture.getHeight(0)
                || texture.getFormat() != sourceTexture.getFormat();
    }
}
