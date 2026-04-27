package com.hr1.silhouette.network;

import com.hr1.silhouette.SilhouetteMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record HorrorStateSyncPayload(int fear, String phase, boolean trapped, int visualSeed, int phaseTicks) implements CustomPacketPayload {
    public static final ResourceLocation ID = SilhouetteMod.id("horror_state_sync");
    public static final CustomPacketPayload.Type<HorrorStateSyncPayload> TYPE = new CustomPacketPayload.Type<>(ID);
    public static final StreamCodec<RegistryFriendlyByteBuf, HorrorStateSyncPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.INT, HorrorStateSyncPayload::fear,
        ByteBufCodecs.STRING_UTF8, HorrorStateSyncPayload::phase,
        ByteBufCodecs.BOOL, HorrorStateSyncPayload::trapped,
        ByteBufCodecs.INT, HorrorStateSyncPayload::visualSeed,
        ByteBufCodecs.INT, HorrorStateSyncPayload::phaseTicks,
        HorrorStateSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
