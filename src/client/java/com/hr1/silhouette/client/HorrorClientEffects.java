package com.hr1.silhouette.client;

import com.hr1.silhouette.horror.HorrorPhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.Util;

public final class HorrorClientEffects {
    private static HorrorPhase lastPhase = HorrorPhase.IDLE;
    private static long nextWhisperAt;
    private static long nextVhsBurstAt;
    private static long vhsBurstUntil;
    private static long nextTimecodeJoltAt;
    private static long timecodeSkewMillis;

    private HorrorClientEffects() {
    }

    public static void tick(Minecraft client) {
        HorrorPhase phase = ClientHorrorState.phase();
        long now = Util.getMillis();

        if (client.screen instanceof PauseScreen && ClientHorrorState.blocksEscape()) {
            client.setScreen(null);
        }

        if (client.player == null) {
            lastPhase = phase;
            return;
        }

        if (phase != lastPhase) {
            if (phase == HorrorPhase.PASSIVE_OBSERVATION) {
                client.player.playSound(SoundEvents.AMBIENT_CAVE.value(), 0.18F, 0.84F);
            } else if (phase == HorrorPhase.CONSTRUCTION) {
                client.player.playSound(SoundEvents.AMBIENT_CAVE.value(), 0.22F, 0.68F);
            } else if (phase == HorrorPhase.INTERACTION) {
                client.player.playSound(SoundEvents.GLASS_BREAK, 0.72F, 0.55F);
                client.player.playSound(SoundEvents.AMBIENT_CAVE.value(), 0.26F, 0.58F);
            } else if (phase == HorrorPhase.FULL_AGGRESSION) {
                client.player.playSound(SoundEvents.GLASS_BREAK, 0.92F, 0.42F);
                client.player.playSound(SoundEvents.AMBIENT_CAVE.value(), 0.32F, 0.42F);
            } else if (phase == HorrorPhase.ROLE_SWAPPED) {
                client.player.playSound(SoundEvents.AMBIENT_CAVE.value(), 0.50F, 0.33F);
            }

            nextWhisperAt = now + 2200L;
            seedVhsSchedule(now, phase);
            lastPhase = phase;
        }

        if (!phase.isActive() || phase == HorrorPhase.ROLE_SWAPPED) {
            decayTimecodeSkew();
            return;
        }

        maybeTriggerVhsBurst(now);
        maybeTriggerTimecodeJolt(now);
        decayTimecodeSkew();

        if (now >= nextWhisperAt) {
            float intensity = ClientHorrorState.intensity();
            float volume = 0.08F + intensity * 0.10F;
            float pitch = 0.48F + intensity * 0.24F;
            client.player.playSound(SoundEvents.AMBIENT_CAVE.value(), volume, pitch);

            long interval = 7200L - Math.min(5200L, ClientHorrorState.fear() * 22L) - Math.min(2600L, ClientHorrorState.phaseTicks() * 2L);
            nextWhisperAt = now + Math.max(1200L, interval);
        }
    }

    public static float vhsBurstStrength() {
        long now = Util.getMillis();
        if (now >= vhsBurstUntil) {
            return 0.0F;
        }

        long total = Math.max(1L, vhsBurstUntil - Math.max(now - 180L, 0L));
        long remaining = vhsBurstUntil - now;
        return Math.max(0.0F, Math.min(1.0F, remaining / (float) total));
    }

    public static long vhsTimeMillis() {
        return Util.getMillis() + timecodeSkewMillis;
    }

    public static int vhsJitterX() {
        float burst = vhsBurstStrength();
        if (burst <= 0.0F) {
            return 0;
        }

        long seed = vhsTimeMillis() / 17L;
        return (int) (Math.floorMod(seed ^ ClientHorrorState.visualSeed(), 5L) - 2L + Math.round((burst - 0.5F) * 4.0F));
    }

    public static int vhsJitterY() {
        float burst = vhsBurstStrength();
        if (burst <= 0.0F) {
            return 0;
        }

        long seed = vhsTimeMillis() / 29L;
        return (int) (Math.floorMod(seed + ClientHorrorState.phaseTicks(), 3L) - 1L);
    }

    private static void seedVhsSchedule(long now, HorrorPhase phase) {
        long phaseBias = switch (phase) {
            case INVITED -> 1L;
            case PASSIVE_OBSERVATION -> 2L;
            case CONSTRUCTION -> 3L;
            case INTERACTION -> 4L;
            case FULL_AGGRESSION -> 5L;
            case ROLE_SWAPPED, IDLE -> 0L;
        };

        long seed = ClientHorrorState.visualSeed() ^ now ^ (phaseBias * 7919L);
        nextVhsBurstAt = now + 2600L + Math.floorMod(seed, 5200L);
        nextTimecodeJoltAt = now + 5800L + Math.floorMod(seed >>> 3, 8600L);
        vhsBurstUntil = 0L;
        timecodeSkewMillis = 0L;
    }

    private static void maybeTriggerVhsBurst(long now) {
        if (now < nextVhsBurstAt) {
            return;
        }

        long seed = ClientHorrorState.visualSeed() ^ now ^ (ClientHorrorState.phaseTicks() * 37L);
        long interval = 3200L + Math.floorMod(seed, 7200L);
        if ((seed & 3L) == 0L) {
            vhsBurstUntil = now + 140L + Math.floorMod(seed >>> 5, 420L);
            timecodeSkewMillis -= 80L + Math.floorMod(seed >>> 7, 320L);
        }

        nextVhsBurstAt = now + interval;
    }

    private static void maybeTriggerTimecodeJolt(long now) {
        if (now < nextTimecodeJoltAt) {
            return;
        }

        long seed = ClientHorrorState.visualSeed() ^ (ClientHorrorState.fear() * 97L) ^ now;
        long jolt = 420L + Math.floorMod(seed, 1600L);
        timecodeSkewMillis -= jolt;
        nextTimecodeJoltAt = now + 7600L + Math.floorMod(seed >>> 4, 11000L);
    }

    private static void decayTimecodeSkew() {
        if (timecodeSkewMillis == 0L) {
            return;
        }

        if (timecodeSkewMillis > 0L) {
            timecodeSkewMillis = Math.max(0L, timecodeSkewMillis - 2L);
        } else {
            timecodeSkewMillis = Math.min(0L, timecodeSkewMillis + 2L);
        }
    }
}
