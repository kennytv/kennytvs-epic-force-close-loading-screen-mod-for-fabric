package eu.kennytv.forcecloseloadingscreen;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import org.joml.Vector4f;

import java.nio.file.Path;

public final class CapturedFrame {

    public static final Identifier CAPTURED_FRAME_ID = Identifier.fromNamespaceAndPath("forcecloseloadingscreen", "captured_frame");
    public static boolean initialJoin = true;
    private static volatile int backgroundColor = -16777216;
    private static CapturedFrameTexture texture;

    public static int width() {
        return texture != null ? texture.getTexture().getWidth(0) : 0;
    }

    public static int height() {
        return texture != null ? texture.getTexture().getHeight(0) : 0;
    }

    public static int backgroundColor() {
        return backgroundColor;
    }

    public static void clearCapturedTexture() {
        texture = null;
        Minecraft.getInstance().getTextureManager().release(CAPTURED_FRAME_ID);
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

        if (texture == null || texture.needsResize(sourceTexture)) {
            texture = new CapturedFrameTexture(sourceTexture);
            client.getTextureManager().registerProvider(CAPTURED_FRAME_ID, texture);
        }

        RenderSystem.getDevice()
                .createCommandEncoder()
                .copyTextureToTexture(sourceTexture, texture.getTexture(), 0, 0, 0, 0, 0, target.width, target.height);
    }

    private static final class CapturedFrameTexture implements TextureProvider<ExternalTextureProvider.ExternalTexture, TextureResources> {

        private final GpuTexture texture;
        private final TextureResources textureResources;

        private CapturedFrameTexture(final GpuTexture sourceTexture) {
            this.texture = RenderSystem.getDevice().createTexture(
                    () -> "force close loading screen captured frame",
                    GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                    sourceTexture.getFormat(),
                    sourceTexture.getWidth(0),
                    sourceTexture.getHeight(0),
                    1,
                    1
            );
            GpuTextureView textureView = RenderSystem.getDevice().createTextureView(this.texture);
            this.textureResources = new TextureResources(texture, textureView, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST));
        }

        private boolean needsResize(final GpuTexture sourceTexture) {
            return this.texture == null
                    || this.texture.isClosed()
                    || this.texture.getWidth(0) != sourceTexture.getWidth(0)
                    || this.texture.getHeight(0) != sourceTexture.getHeight(0)
                    || this.texture.getFormat() != sourceTexture.getFormat();
        }

        public GpuTexture getTexture() {
            return texture;
        }

        @Override
        public ExternalTextureProvider.ExternalTexture prepareState(ResourceManager resourceManager, Identifier identifier) {
            return missingState();
        }

        @Override
        public ExternalTextureProvider.ExternalTexture missingState() {
            return new ExternalTextureProvider.ExternalTexture(textureResources);
        }

        @Override
        public TextureResources createTexture(ExternalTextureProvider.ExternalTexture state, Identifier identifier) {
            return textureResources;
        }

        @Override
        public void dumpContents(Identifier identifier, Path outputDirectory, TextureResources texture) {
            texture.dumpContents(identifier, outputDirectory);
        }

        @Override
        public void releaseTexture(TextureResources texture) {
            texture.close();
        }
    }
}
