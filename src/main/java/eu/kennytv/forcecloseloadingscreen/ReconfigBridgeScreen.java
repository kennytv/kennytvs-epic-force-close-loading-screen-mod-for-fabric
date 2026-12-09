package eu.kennytv.forcecloseloadingscreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;

public final class ReconfigBridgeScreen extends Screen {
    private final Connection connection;

    public ReconfigBridgeScreen(final Connection connection) {
        super(Component.literal("weee"));
        this.connection = connection;
    }

    @Override
    public void extractRenderState(final GuiGraphicsExtractor graphics) {
        // Make sure it's not slightly offset or zoomed in (surely there's a better way?)
        final int textureWidth = CapturedFrame.width();
        final int textureHeight = CapturedFrame.height();
        final Minecraft minecraft = Minecraft.getInstance();
        final int guiScale = minecraft.getWindow().getGuiScale();
        final int framebufferWidth = minecraft.getWindow().getWidth();
        final int framebufferHeight = minecraft.getWindow().getHeight();
        if (framebufferWidth <= 0 || framebufferHeight <= 0) {
            return;
        }

        final int sourceWidth = Math.round((float) textureWidth * this.width * guiScale / framebufferWidth);
        final int sourceHeight = Math.round((float) textureHeight * this.height * guiScale / framebufferHeight);
        graphics.fill(0, 0, this.width, this.height, CapturedFrame.backgroundColor());
        graphics.blit(GuiPipeline.OPAQUE_TEXTURED_BACKGROUND, CapturedFrame.CAPTURED_FRAME_ID, 0, 0, 0.0F, textureHeight, this.width, this.height, sourceWidth, -sourceHeight, textureWidth, textureHeight);
    }

    @Override
    public void extractBackground(final GuiGraphicsExtractor graphics) {
    }

    @Override
    public void tick() {
        // For some reason connection ticking is done in the screen
        // This may trap you on the server if it never completes the reconfiguration phase, the original screen contains a disconnect button
        if (this.connection.isConnected()) {
            this.connection.tick();
        } else {
            this.connection.handleDisconnection();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    protected boolean shouldNarrateNavigation() {
        return false;
    }
}
