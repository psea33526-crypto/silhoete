package com.hr1.silhouette.horror;

import com.hr1.silhouette.network.HorrorStateSyncPayload;
import com.hr1.silhouette.text.SilhouetteText;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.concurrent.ThreadLocalRandom;

public final class HorrorProfile {
    private HorrorPhase phase = HorrorPhase.IDLE;
    private int fear;
    private int phaseTicks;
    private long phaseStartDay;
    private long observedDay;
    private boolean sleepingLastTick;
    private boolean dirty = true;
    private boolean trapped;
    private int visualSeed = ThreadLocalRandom.current().nextInt();
    private int silhouetteRespawnAtPhaseTick;
    private int nextWorldActionAtPhaseTick;
    private long lastSeenTick;
    private long lastSyncTick = -20L;
    private String pendingMessage;

    public void tick(ServerPlayer player, long tick) {
        lastSeenTick = tick;
        noteCurrentDay(currentDay(player));

        boolean sleepingNow = player.isSleeping();
        if (sleepingNow && !sleepingLastTick) {
            onSleepStart(player);
        }
        sleepingLastTick = sleepingNow;

        if (phase.isActive() && tick % 40L == 0L) {
            addFear(phase.fearDrip());
        }

        long daysInPhase = Math.max(0L, observedDay - phaseStartDay);
        switch (phase) {
            case INVITED -> {
                if (daysInPhase >= 1L) {
                    transitionTo(HorrorPhase.PASSIVE_OBSERVATION, SilhouetteText.phaseSomethingKeepsWatching());
                }
            }
            case PASSIVE_OBSERVATION -> {
                if (daysInPhase >= 1L || fear >= 28) {
                    transitionTo(HorrorPhase.CONSTRUCTION, SilhouetteText.phaseItStartsBuilding());
                }
                if (phaseTicks > 160L) {
                    nextWorldActionAtPhaseTick = Math.min(nextWorldActionAtPhaseTick, 72);
                }
            }
            case CONSTRUCTION -> {
                if (daysInPhase >= 1L || fear >= 52) {
                    transitionTo(HorrorPhase.INTERACTION, SilhouetteText.phaseShapeStartsSpeaking());
                }
                if (phaseTicks > 120L) {
                    nextWorldActionAtPhaseTick = Math.min(nextWorldActionAtPhaseTick, 36);
                }
            }
            case INTERACTION -> {
                if (daysInPhase >= 1L || fear >= 80) {
                    transitionTo(HorrorPhase.FULL_AGGRESSION, SilhouetteText.phaseTheHouseWentSilent());
                }
                if (phaseTicks > 80L) {
                    nextWorldActionAtPhaseTick = Math.min(nextWorldActionAtPhaseTick, 20);
                }
            }
            case FULL_AGGRESSION -> {
                if (daysInPhase >= 1L || fear >= 120) {
                    transitionTo(HorrorPhase.ROLE_SWAPPED, SilhouetteText.phaseRoleSwapComplete());
                }
                if (phaseTicks > 80L) {
                    nextWorldActionAtPhaseTick = Math.min(nextWorldActionAtPhaseTick, 14);
                }
            }
            default -> {
            }
        }

        phaseTicks++;
    }

    private void onSleepStart(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (phase == HorrorPhase.IDLE) {
            if (InvitationStructureScanner.hasNearbyInvitationBed(serverLevel, player.blockPosition(), 8)) {
                HorrorStateManager.invite(player);
            }
            return;
        }

        if (phase == HorrorPhase.INVITED) {
            addFear(6);
            HorrorStateManager.spawnSilhouette(player);
            return;
        }

        if (phase == HorrorPhase.PASSIVE_OBSERVATION || phase == HorrorPhase.CONSTRUCTION) {
            addFear(4);
            HorrorStateManager.spawnSilhouette(player);
            return;
        }

        if (phase == HorrorPhase.INTERACTION) {
            transitionTo(HorrorPhase.FULL_AGGRESSION, SilhouetteText.sleepHouseStopsAnswering());
            return;
        }

        if (phase == HorrorPhase.FULL_AGGRESSION) {
            transitionTo(HorrorPhase.ROLE_SWAPPED, SilhouetteText.phaseRoleSwapComplete());
        }
    }

    void transitionTo(HorrorPhase next, String message) {
        if (phase == next) {
            return;
        }

        phase = next;
        phaseTicks = 0;
        trapped = next.blocksEscape();
        dirty = true;
        phaseStartDay = observedDay;
        silhouetteRespawnAtPhaseTick = next.isActive() ? 0 : Integer.MAX_VALUE;
        nextWorldActionAtPhaseTick = switch (next) {
            case INVITED, PASSIVE_OBSERVATION -> Integer.MAX_VALUE;
            case CONSTRUCTION -> 320;
            case INTERACTION -> 220;
            case FULL_AGGRESSION -> 150;
            case ROLE_SWAPPED, IDLE -> Integer.MAX_VALUE;
        };

        queueMessage(message);
    }

    public void forcePhase(HorrorPhase next) {
        transitionTo(next, null);
    }

    public void reset() {
        phase = HorrorPhase.IDLE;
        fear = 0;
        phaseTicks = 0;
        phaseStartDay = 0L;
        observedDay = 0L;
        sleepingLastTick = false;
        dirty = true;
        trapped = false;
        visualSeed = ThreadLocalRandom.current().nextInt();
        silhouetteRespawnAtPhaseTick = Integer.MAX_VALUE;
        nextWorldActionAtPhaseTick = Integer.MAX_VALUE;
        lastSeenTick = 0L;
        lastSyncTick = -20L;
        pendingMessage = null;
    }

    public void setFear(int value) {
        fear = clampFear(value);
        dirty = true;
    }

    void addFear(int amount) {
        if (amount == 0) {
            return;
        }

        fear = clampFear(fear + amount);
        dirty = true;
    }

    public boolean shouldSync(long tick) {
        return dirty || tick - lastSyncTick >= 20L;
    }

    public void markSynced(long tick) {
        dirty = false;
        lastSyncTick = tick;
    }

    public HorrorStateSyncPayload snapshot() {
        return new HorrorStateSyncPayload(fear, phase.wireName(), trapped, visualSeed, phaseTicks);
    }

    void noteCurrentDay(long day) {
        observedDay = Math.max(0L, day);
    }

    public String consumePendingMessage() {
        String message = pendingMessage;
        pendingMessage = null;
        return message;
    }

    public void queueMessage(String message) {
        if (message == null || message.isBlank()) {
            return;
        }

        if (pendingMessage == null || pendingMessage.isBlank()) {
            pendingMessage = message;
            return;
        }

        pendingMessage = pendingMessage + " " + message;
    }

    public HorrorPhase phase() {
        return phase;
    }

    public int fear() {
        return fear;
    }

    public int phaseTicks() {
        return phaseTicks;
    }

    public boolean trapped() {
        return trapped;
    }

    public int visualSeed() {
        return visualSeed;
    }

    public long lastSeenTick() {
        return lastSeenTick;
    }

    public boolean canSpawnSilhouette() {
        return phase.isActive() && phaseTicks >= silhouetteRespawnAtPhaseTick;
    }

    public void markSilhouetteSpawned() {
        silhouetteRespawnAtPhaseTick = phaseTicks + 35 + (visualSeed & 15);
        dirty = true;
    }

    public void markSilhouetteVanished() {
        silhouetteRespawnAtPhaseTick = phaseTicks + 90 + (visualSeed & 47);
        dirty = true;
    }

    public boolean shouldPerformWorldAction() {
        return switch (phase) {
            case CONSTRUCTION, INTERACTION, FULL_AGGRESSION -> phaseTicks >= nextWorldActionAtPhaseTick;
            default -> false;
        };
    }

    public void markWorldActionCooldown(int cooldownTicks) {
        nextWorldActionAtPhaseTick = phaseTicks + Math.max(140, cooldownTicks);
        dirty = true;
    }

    private static int clampFear(int value) {
        return Math.max(0, Math.min(999, value));
    }

    private static long currentDay(ServerPlayer player) {
        return player.level().getDayTime() / 24000L;
    }
}
