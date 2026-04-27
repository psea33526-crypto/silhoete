package com.hr1.silhouette.client;

import com.hr1.silhouette.horror.HorrorPhase;
import com.hr1.silhouette.network.HorrorStateSyncPayload;
import net.minecraft.util.Mth;
import net.minecraft.Util;

public final class ClientHorrorState {
    private static HorrorPhase phase = HorrorPhase.IDLE;
    private static int fear;
    private static boolean trapped;
    private static int visualSeed;
    private static int phaseTicks;
    private static long lastUpdateMillis;

    private ClientHorrorState() {
    }

    public static void apply(HorrorStateSyncPayload payload) {
        phase = HorrorPhase.fromWireName(payload.phase());
        fear = payload.fear();
        trapped = payload.trapped();
        visualSeed = payload.visualSeed();
        phaseTicks = payload.phaseTicks();
        lastUpdateMillis = Util.getMillis();
    }

    public static HorrorPhase phase() {
        return phase;
    }

    public static int fear() {
        return fear;
    }

    public static boolean trapped() {
        return trapped;
    }

    public static int visualSeed() {
        return visualSeed;
    }

    public static int phaseTicks() {
        return phaseTicks;
    }

    public static long lastUpdateMillis() {
        return lastUpdateMillis;
    }

    public static boolean blocksEscape() {
        return phase.blocksEscape();
    }

    public static boolean isActive() {
        return phase.isActive();
    }

    public static float intensity() {
        float fearFactor = Math.min(1.0F, fear / 160.0F);

        return switch (phase) {
            case IDLE -> 0.0F;
            case INVITED -> 0.16F + fearFactor * 0.14F;
            case PASSIVE_OBSERVATION -> 0.30F + fearFactor * 0.18F;
            case CONSTRUCTION -> 0.50F + fearFactor * 0.18F;
            case INTERACTION -> 0.72F + fearFactor * 0.14F;
            case FULL_AGGRESSION -> 0.94F + fearFactor * 0.06F;
            case ROLE_SWAPPED -> 1.0F;
        };
    }

    public static float pulse(float periodMillis) {
        float period = Math.max(1.0F, periodMillis);
        float cycles = (Util.getMillis() + visualSeed * 37L) / period;
        return 0.5F + 0.5F * Mth.sin(cycles * 6.2831855F);
    }
}
