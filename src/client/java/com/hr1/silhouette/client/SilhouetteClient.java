package com.hr1.silhouette.client;

import com.hr1.silhouette.config.SilhouetteConfig;
import com.hr1.silhouette.registry.ModEntityTypes;
import com.hr1.silhouette.network.HorrorStateSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;

public final class SilhouetteClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SilhouetteConfig.load();
        ModEntityModelLayers.registerModelLayers();
        EntityRendererRegistry.register(ModEntityTypes.SILHOUETTE, SilhouetteEntityRenderer::new);

        ClientPlayNetworking.registerGlobalReceiver(HorrorStateSyncPayload.TYPE, (payload, context) ->
            context.client().execute(() -> ClientHorrorState.apply(payload))
        );

        HudRenderCallback.EVENT.register(HorrorHudOverlay::render);
        ClientTickEvents.END_CLIENT_TICK.register(HorrorClientEffects::tick);
        ClientTickEvents.END_CLIENT_TICK.register(SilhouetteClient::showIntroScreenIfNeeded);
    }

    private static void showIntroScreenIfNeeded(Minecraft client) {
        if (SilhouetteConfig.introAcknowledged()) {
            return;
        }

        if (client.screen instanceof TitleScreen && !(client.screen instanceof SilhouetteIntroScreen)) {
            client.setScreen(new SilhouetteIntroScreen(client.screen));
        }
    }
}
