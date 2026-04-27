package com.hr1.silhouette;

import com.hr1.silhouette.command.HorrorCommands;
import com.hr1.silhouette.config.SilhouetteConfig;
import com.hr1.silhouette.horror.HorrorStateManager;
import com.hr1.silhouette.registry.ModBlocks;
import com.hr1.silhouette.registry.ModEntityTypes;
import com.hr1.silhouette.registry.ModItems;
import com.hr1.silhouette.network.HorrorStateSyncPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.resources.ResourceLocation;

public final class SilhouetteMod implements ModInitializer {
    public static final String MOD_ID = "silhouette";

    @Override
    public void onInitialize() {
        SilhouetteConfig.load();
        PayloadTypeRegistry.playS2C().register(HorrorStateSyncPayload.TYPE, HorrorStateSyncPayload.CODEC);
        ModBlocks.register();
        ModItems.register();
        ModEntityTypes.register();
        ModEntityTypes.registerAttributes();
        HorrorCommands.register();
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            var player = handler.getPlayer();
            HorrorStateManager.sync(player);
            server.execute(() -> HorrorStateManager.seedInvitationBed(player));
        });
        ServerTickEvents.END_SERVER_TICK.register(HorrorStateManager::tickServer);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
