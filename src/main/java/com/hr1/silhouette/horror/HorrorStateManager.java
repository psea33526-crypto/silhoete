package com.hr1.silhouette.horror;

import com.hr1.silhouette.entity.SilhouetteEntity;
import com.hr1.silhouette.registry.ModEntityTypes;
import com.hr1.silhouette.registry.ModBlocks;
import com.hr1.silhouette.text.SilhouetteText;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class HorrorStateManager {
    private static final Map<UUID, HorrorProfile> PROFILES = new HashMap<>();
    private static final Map<UUID, PlainRealmState> PLAIN_REALMS = new HashMap<>();
    private static long serverTick;

    private HorrorStateManager() {
    }

    public static void tickServer(MinecraftServer server) {
        serverTick++;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            HorrorProfile profile = profile(player);
            profile.tick(player, serverTick);

            PlainRealmState plainRealm = PLAIN_REALMS.get(player.getUUID());
            if (plainRealm != null) {
                refreshPlainRealm(player, profile, plainRealm);
            }

            enforceMobGaze(player, profile);

            if (profile.canSpawnSilhouette() && !hasNearbySilhouette(player)) {
                spawnSilhouette(player);
            }

            String message = profile.consumePendingMessage();
            if (message != null && !message.isBlank()) {
                player.sendSystemMessage(Component.literal(message));
            }

            if (profile.shouldSync(serverTick)) {
                sync(player);
            }
        }

        if (serverTick % 2400L == 0L) {
            cleanup();
        }
    }

    public static HorrorProfile profile(ServerPlayer player) {
        return PROFILES.computeIfAbsent(player.getUUID(), ignored -> new HorrorProfile());
    }

    public static void invite(ServerPlayer player) {
        HorrorProfile profile = profile(player);
        profile.noteCurrentDay(currentDay(player));
        profile.transitionTo(HorrorPhase.INVITED, SilhouetteText.phaseInvitationAccepted());
        profile.addFear(5);
        spawnSilhouette(player);
        sync(player);
    }

    public static void seedInvitationBed(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (InvitationStructureScanner.hasNearbyInvitationBed(serverLevel, player.blockPosition(), 8)) {
            return;
        }

        BlockPos bedPos = player.blockPosition().relative(player.getDirection(), 2);
        BlockPos supportPos = bedPos.below();

        serverLevel.setBlockAndUpdate(supportPos, Blocks.BEDROCK.defaultBlockState());
        serverLevel.setBlockAndUpdate(bedPos, ModBlocks.INVITATION_BED.defaultBlockState());
    }

    public static void reset(ServerPlayer player) {
        HorrorProfile profile = profile(player);
        profile.reset();
        PLAIN_REALMS.remove(player.getUUID());
        sync(player);
    }

    public static void setFear(ServerPlayer player, int value) {
        HorrorProfile profile = profile(player);
        profile.setFear(value);
        sync(player);
    }

    public static void forcePhase(ServerPlayer player, HorrorPhase phase) {
        HorrorProfile profile = profile(player);
        profile.noteCurrentDay(currentDay(player));
        profile.forcePhase(phase);
        sync(player);
    }

    public static void openFinalDoor(ServerPlayer player) {
        HorrorProfile profile = profile(player);
        profile.noteCurrentDay(currentDay(player));
        profile.transitionTo(HorrorPhase.INTERACTION, SilhouetteText.worldASecretDoorOpens());
        spawnSilhouette(player);
        sync(player);
    }

    public static void spawnSilhouette(ServerPlayer player) {
        spawnSilhouette(player, false);
    }

    public static void spawnSilhouette(ServerPlayer player, boolean force) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        HorrorProfile profile = profile(player);
        if (!force && !profile.phase().isActive()) {
            return;
        }

        if (!serverLevel.getEntitiesOfClass(SilhouetteEntity.class, player.getBoundingBox().inflate(48.0D)).isEmpty()) {
            return;
        }

        SilhouetteEntity entity = ModEntityTypes.SILHOUETTE.create(serverLevel, EntitySpawnReason.TRIGGERED);
        if (entity == null) {
            return;
        }

        Vec3 look = player.getLookAngle();
        if (look.lengthSqr() < 1.0E-6D) {
            look = new Vec3(0.0D, 0.0D, 1.0D);
        }

        look = look.normalize();
        Vec3 side = new Vec3(-look.z, 0.0D, look.x);
        if (side.lengthSqr() < 1.0E-6D) {
            side = new Vec3(1.0D, 0.0D, 0.0D);
        }

        side = side.normalize();
        double distance = Math.max(20.0D, 26.0D + (profile.fear() / 30.0D));
        double sideOffset = ((profile.visualSeed() & 1) == 0 ? 1.0D : -1.0D) * (5.5D + (profile.fear() / 80.0D));
        Vec3 offset = look.scale(-distance).add(side.scale(sideOffset));

        entity.moveTo(player.getX() + offset.x, player.getY(), player.getZ() + offset.z, player.getYRot() + 180.0F, 0.0F);
        serverLevel.addFreshEntity(entity);
        profile.markSilhouetteSpawned();
    }

    public static void openPlainRealm(ServerLevel level, ServerPlayer player, HorrorProfile profile, boolean withHouse) {
        profile.noteCurrentDay(currentDay(player));
        PlainRealmState state = new PlainRealmState(
            createPlainCenter(player, profile),
            300,
            withHouse,
            player.level().dimension(),
            player.getX(),
            player.getY(),
            player.getZ(),
            player.getYRot(),
            player.getXRot(),
            serverTick
        );
        PLAIN_REALMS.put(player.getUUID(), state);

        carvePlainArea(level, state, state.center(), 6);
        buildPlainTree(level, state);

        if (state.withHouse() && !state.houseBuilt()) {
            buildPlainHouse(level, state);
        }

        profile.addFear(18);
        profile.transitionTo(HorrorPhase.INTERACTION, state.withHouse()
            ? SilhouetteText.worldFalseHorizonHouse()
            : SilhouetteText.worldFalseHorizonTree());
        profile.queueMessage(state.withHouse()
            ? SilhouetteText.worldDoNotSleepHouse()
            : SilhouetteText.worldDoNotSleepTree());

        BlockPos destination = state.withHouse()
            ? state.houseCenter().offset(0, 0, -5)
            : state.treeCenter();
        teleportIntoPlainRealm(player, state, destination);
        spawnSilhouetteAt(level, player, state.withHouse() ? state.houseCenter().above(1) : state.treeCenter().above(1));
    }

    public static void openPlainRealm(ServerLevel level, ServerPlayer player, HorrorProfile profile) {
        boolean withHouse = java.util.concurrent.ThreadLocalRandom.current().nextInt(100) < 70;
        openPlainRealm(level, player, profile, withHouse);
    }

    public static void vanishSilhouette(ServerPlayer player, SilhouetteEntity entity) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        HorrorProfile profile = profile(player);
        profile.markSilhouetteVanished();
        if (!entity.isRemoved()) {
            entity.discard();
        }

        player.playSound(net.minecraft.sounds.SoundEvents.AMBIENT_CAVE.value(), 0.18F, 0.40F);
    }

    public static long serverTick() {
        return serverTick;
    }

    public static void sync(ServerPlayer player) {
        HorrorProfile profile = profile(player);
        ServerPlayNetworking.send(player, profile.snapshot());
        profile.markSynced(serverTick);
    }

    private static void cleanup() {
        Iterator<Map.Entry<UUID, HorrorProfile>> iterator = PROFILES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, HorrorProfile> entry = iterator.next();
            if (serverTick - entry.getValue().lastSeenTick() > 6000L) {
                PLAIN_REALMS.remove(entry.getKey());
                iterator.remove();
            }
        }
    }

    private static void refreshPlainRealm(ServerPlayer player, HorrorProfile profile, PlainRealmState state) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        int dx = Math.abs(player.blockPosition().getX() - state.center().getX());
        int dz = Math.abs(player.blockPosition().getZ() - state.center().getZ());
        if (dx > state.radius() - 32 || dz > state.radius() - 32) {
            BlockPos destination = state.withHouse()
                ? state.houseCenter().offset(0, 0, -5)
                : state.treeCenter();
            teleportIntoPlainRealm(player, state, destination);
            profile.queueMessage(SilhouetteText.worldPlainFoldsYouBack());
            sync(player);
            return;
        }

        long elapsed = serverTick - state.enteredAtTick();
        if (elapsed >= 6000L) {
            returnFromPlainRealm(player, profile, state, serverLevel);
            return;
        }

        if (serverTick - state.lastRefreshedTick() < 20L) {
            return;
        }

        state.setLastRefreshedTick(serverTick);
        carvePlainArea(serverLevel, state, player.blockPosition(), 3);

        if (elapsed >= 5400L && !state.integrityWarningSent()) {
            state.setIntegrityWarningSent(true);
            profile.queueMessage(SilhouetteText.systemIntegrityWarning());
            player.displayClientMessage(Component.literal(SilhouetteText.systemIntegrityWarning()), true);
        }

        if (elapsed >= 5700L && !state.returnCountdownSent()) {
            state.setReturnCountdownSent(true);
            profile.queueMessage(SilhouetteText.systemResynchronizing());
            player.displayClientMessage(Component.literal(SilhouetteText.systemResynchronizing()), true);
        }

        if (elapsed >= 5900L && !state.returnSequenceSent()) {
            state.setReturnSequenceSent(true);
            profile.queueMessage(SilhouetteText.systemReturnSequence());
            player.displayClientMessage(Component.literal(SilhouetteText.systemReturnSequence()), true);
        }

        if (elapsed >= 4800L && (serverTick + profile.visualSeed()) % 12L == 0L) {
            buildLongStructure(serverLevel, state, player, profile);
            distortPlainRealm(serverLevel, state, player, profile);
        } else if ((serverTick + profile.visualSeed()) % 120L == 0L) {
            buildLongStructure(serverLevel, state, player, profile);
        }

        if (state.withHouse() && !state.dialogueDelivered() && player.distanceToSqr(Vec3.atCenterOf(state.houseCenter())) < 400.0D) {
            state.setDialogueDelivered(true);
            profile.queueMessage(SilhouetteText.worldHouseWhisper());
            sync(player);
        } else if (!state.withHouse() && !state.dialogueDelivered() && player.distanceToSqr(Vec3.atCenterOf(state.treeCenter())) < 400.0D) {
            state.setDialogueDelivered(true);
            profile.queueMessage(SilhouetteText.worldTreeSays());
            sync(player);
        }
    }

    private static void enforceMobGaze(ServerPlayer player, HorrorProfile profile) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        double radius = profile.phase().isActive() ? 64.0D : 40.0D;
        AABB area = player.getBoundingBox().inflate(radius);
        for (Mob mob : serverLevel.getEntitiesOfClass(Mob.class, area, mob -> mob.isAlive() && !(mob instanceof SilhouetteEntity))) {
            mob.getLookControl().setLookAt(player, 90.0F, 90.0F);
        }
    }

    private static void teleportIntoPlainRealm(ServerPlayer player, PlainRealmState state, BlockPos destination) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        double x = destination.getX() + 0.5D;
        double y = state.groundY() + 1.0D;
        double z = destination.getZ() + 0.5D;
        player.teleportTo(serverLevel, x, y, z, Set.of(Relative.X, Relative.Y, Relative.Z), player.getYRot(), 0.0F, false);
    }

    private static void returnFromPlainRealm(ServerPlayer player, HorrorProfile profile, PlainRealmState state, ServerLevel currentLevel) {
        if (state.returnTriggered()) {
            return;
        }

        state.setReturnTriggered(true);

        ServerLevel returnLevel = currentLevel.getServer().getLevel(state.returnDimension());
        if (returnLevel == null) {
            returnLevel = currentLevel;
        }

        player.displayClientMessage(Component.literal(SilhouetteText.systemTeleportComplete()), true);
        profile.queueMessage(SilhouetteText.systemTeleportComplete());
        profile.addFear(10);
        teleportBack(player, returnLevel, state);
        PLAIN_REALMS.remove(player.getUUID());
        sync(player);
    }

    private static void teleportBack(ServerPlayer player, ServerLevel returnLevel, PlainRealmState state) {
        player.teleportTo(
            returnLevel,
            state.returnX() + 0.5D,
            state.returnY(),
            state.returnZ() + 0.5D,
            Set.of(Relative.X, Relative.Y, Relative.Z),
            state.returnYaw(),
            state.returnPitch(),
            false
        );
    }

    private static void spawnSilhouetteAt(ServerLevel level, ServerPlayer target, BlockPos position) {
        SilhouetteEntity entity = ModEntityTypes.SILHOUETTE.create(level, EntitySpawnReason.TRIGGERED);
        if (entity == null) {
            return;
        }

        entity.moveTo(position.getX() + 0.5D, position.getY(), position.getZ() + 0.5D, target.getYRot() + 180.0F, 0.0F);
        level.addFreshEntity(entity);
    }

    private static BlockPos createPlainCenter(ServerPlayer player, HorrorProfile profile) {
        int seed = profile.visualSeed();
        int offsetX = 8192 + Math.floorMod(seed, 2048);
        int offsetZ = 8192 + Math.floorMod(seed >>> 11, 2048);
        return new BlockPos(player.blockPosition().getX() + offsetX, 300, player.blockPosition().getZ() - offsetZ);
    }

    private static void carvePlainArea(ServerLevel level, PlainRealmState state, BlockPos anchor, int chunkRadius) {
        int minX = anchor.getX() - chunkRadius * 16;
        int maxX = anchor.getX() + chunkRadius * 16;
        int minZ = anchor.getZ() - chunkRadius * 16;
        int maxZ = anchor.getZ() + chunkRadius * 16;

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                carvePlainColumn(level, state, x, z);
            }
        }
    }

    private static void carvePlainColumn(ServerLevel level, PlainRealmState state, int x, int z) {
        int groundY = state.groundY();
        BlockPos top = new BlockPos(x, groundY, z);
        BlockPos below = top.below();

        if (x == state.center().getX() && z == state.center().getZ()) {
            setAirColumn(level, x, z, groundY + 8);
            level.setBlockAndUpdate(top, Blocks.GRASS_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(below, Blocks.DIRT.defaultBlockState());
            return;
        }

        if (Math.abs(x - state.center().getX()) <= 3 && Math.abs(z - state.center().getZ()) <= 3) {
            setAirColumn(level, x, z, groundY + 8);
            level.setBlockAndUpdate(top, Blocks.GRASS_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(below, Blocks.DIRT.defaultBlockState());
            return;
        }

        setAirColumn(level, x, z, groundY + 4);
        level.setBlockAndUpdate(top, Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(below, Blocks.DIRT.defaultBlockState());
    }

    private static void setAirColumn(ServerLevel level, int x, int z, int fromY) {
        int maxY = 319;
        for (int y = fromY; y <= maxY; y++) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (!state.isAir()) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static void buildPlainTree(ServerLevel level, PlainRealmState state) {
        if (state.treeBuilt()) {
            return;
        }

        BlockPos base = state.treeCenter();
        int trunkHeight = 6;

        for (int i = 0; i < trunkHeight; i++) {
            level.setBlockAndUpdate(base.above(i), Blocks.DARK_OAK_LOG.defaultBlockState());
        }

        BlockPos crown = base.above(trunkHeight);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > 4) {
                        continue;
                    }

                    BlockPos leafPos = crown.offset(dx, dy, dz);
                    if (level.getBlockState(leafPos).isAir()) {
                        level.setBlockAndUpdate(leafPos, Blocks.DARK_OAK_LEAVES.defaultBlockState());
                    }
                }
            }
        }

        state.setTreeBuilt(true);
    }

    private static void buildPlainHouse(ServerLevel level, PlainRealmState state) {
        if (state.houseBuilt()) {
            return;
        }

        BlockPos origin = state.houseCenter().below();

        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                BlockPos floorPos = origin.offset(x, 0, z);
                boolean border = Math.abs(x) == 4 || Math.abs(z) == 4;
                level.setBlockAndUpdate(floorPos, border
                    ? Blocks.COBBLESTONE.defaultBlockState()
                    : Blocks.OAK_PLANKS.defaultBlockState());
            }
        }

        for (int y = 1; y <= 4; y++) {
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    boolean wall = Math.abs(x) == 4 || Math.abs(z) == 4;
                    if (!wall) {
                        continue;
                    }

                    if (z == -4 && x == 0 && y <= 2) {
                        level.setBlockAndUpdate(origin.offset(x, y, z), Blocks.AIR.defaultBlockState());
                        continue;
                    }

                    boolean corner = Math.abs(x) == 4 && Math.abs(z) == 4;
                    boolean window = y == 2 && ((Math.abs(x) == 4 && (z == -1 || z == 1)) || (Math.abs(z) == 4 && (x == -1 || x == 1)));

                    level.setBlockAndUpdate(origin.offset(x, y, z), window
                        ? Blocks.GLASS_PANE.defaultBlockState()
                        : corner
                        ? Blocks.SPRUCE_LOG.defaultBlockState()
                        : Blocks.OAK_PLANKS.defaultBlockState());
                }
            }
        }

        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                boolean roofBorder = Math.abs(x) == 4 || Math.abs(z) == 4;
                if (roofBorder) {
                    level.setBlockAndUpdate(origin.offset(x, 5, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                }

                if (Math.abs(x) <= 3 && Math.abs(z) <= 3) {
                    level.setBlockAndUpdate(origin.offset(x, 6, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                }

                if (Math.abs(x) <= 2 && Math.abs(z) <= 2) {
                    level.setBlockAndUpdate(origin.offset(x, 7, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                }
            }
        }

        for (int z = -6; z <= -4; z++) {
            level.setBlockAndUpdate(origin.offset(0, 0, z), Blocks.COBBLESTONE.defaultBlockState());
        }

        level.setBlockAndUpdate(origin.offset(0, 1, 0), Blocks.OAK_FENCE.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(0, 2, 0), Blocks.LANTERN.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(1, 1, 1), Blocks.CRAFTING_TABLE.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(-1, 1, 1), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(1, 1, -1), Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(-1, 1, -1), Blocks.OAK_STAIRS.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(0, 1, 2), Blocks.WHITE_CARPET.defaultBlockState());

        state.setHouseBuilt(true);
    }

    private static void buildLongStructure(ServerLevel level, PlainRealmState state, ServerPlayer player, HorrorProfile profile) {
        BlockPos start = state.withHouse() ? state.houseCenter().offset(0, 1, 10) : state.center().offset(0, 1, 10);
        Vec3 look = player.getLookAngle();
        if (look.lengthSqr() < 1.0E-6D) {
            look = new Vec3(1.0D, 0.0D, 0.0D);
        }

        look = look.normalize();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        if (flat.lengthSqr() < 1.0E-6D) {
            flat = new Vec3(1.0D, 0.0D, 0.0D);
        }

        flat = flat.normalize();
        int length = 42 + (profile.fear() / 6) + (int) (serverTick % 18L);

        for (int i = 0; i < length; i++) {
            int x = start.getX() + (int) Math.round(flat.x * i);
            int z = start.getZ() + (int) Math.round(flat.z * i);
            int y = start.getY() + ((i % 7 == 0) ? 1 : 0);
            BlockPos pos = new BlockPos(x, y, z);
            BlockState stateAt = switch (i % 9) {
                case 0 -> Blocks.DARK_OAK_LOG.defaultBlockState();
                case 1 -> Blocks.BONE_BLOCK.defaultBlockState();
                case 2 -> Blocks.BLACKSTONE.defaultBlockState();
                case 3 -> Blocks.MOSS_BLOCK.defaultBlockState();
                case 4 -> Blocks.TUFF.defaultBlockState();
                case 5 -> Blocks.CHAIN.defaultBlockState();
                case 6 -> Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                case 7 -> Blocks.TINTED_GLASS.defaultBlockState();
                default -> Blocks.COBWEB.defaultBlockState();
            };

            level.setBlockAndUpdate(pos, stateAt);
            if (i % 5 == 0) {
                level.setBlockAndUpdate(pos.above(), Blocks.SOUL_LANTERN.defaultBlockState());
            }
            if (i % 8 == 0) {
                level.setBlockAndUpdate(pos.above(2), Blocks.DARK_OAK_FENCE.defaultBlockState());
            }
        }
    }

    private static void distortPlainRealm(ServerLevel level, PlainRealmState state, ServerPlayer player, HorrorProfile profile) {
        BlockPos anchor = player.blockPosition().offset(
            (profile.visualSeed() & 7) - 3,
            0,
            ((profile.visualSeed() >>> 3) & 7) - 3
        );
        BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, anchor);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > 3) {
                    continue;
                }

                BlockPos pos = surface.offset(dx, 0, dz);
                if (level.getBlockState(pos).isAir()) {
                    BlockState distorted = switch (Math.floorMod(dx * 7 + dz * 11 + (int) serverTick, 6)) {
                        case 0 -> Blocks.REDSTONE_LAMP.defaultBlockState();
                        case 1 -> Blocks.CHAIN.defaultBlockState();
                        case 2 -> Blocks.CRYING_OBSIDIAN.defaultBlockState();
                        case 3 -> Blocks.WHITE_CONCRETE.defaultBlockState();
                        case 4 -> Blocks.TINTED_GLASS.defaultBlockState();
                        default -> Blocks.SOUL_LANTERN.defaultBlockState();
                    };
                    level.setBlockAndUpdate(pos, distorted);
                }
            }
        }

        if ((serverTick + profile.visualSeed()) % 3L == 0L) {
            level.setBlockAndUpdate(surface.above(), Blocks.SMOOTH_STONE.defaultBlockState());
        }
    }

    private static long currentDay(ServerPlayer player) {
        return player.level().getDayTime() / 24000L;
    }

    private static final class PlainRealmState {
        private final BlockPos center;
        private final int groundY;
        private final boolean withHouse;
        private final int radius;
        private final BlockPos treeCenter;
        private final BlockPos houseCenter;
        private final ResourceKey<Level> returnDimension;
        private final double returnX;
        private final double returnY;
        private final double returnZ;
        private final float returnYaw;
        private final float returnPitch;
        private final long enteredAtTick;
        private boolean treeBuilt;
        private boolean houseBuilt;
        private boolean dialogueDelivered;
        private boolean returnTriggered;
        private boolean integrityWarningSent;
        private boolean returnCountdownSent;
        private boolean returnSequenceSent;
        private long lastRefreshedTick;

        private PlainRealmState(BlockPos center, int groundY, boolean withHouse, ResourceKey<Level> returnDimension, double returnX, double returnY, double returnZ, float returnYaw, float returnPitch, long enteredAtTick) {
            this.center = center;
            this.groundY = groundY;
            this.withHouse = withHouse;
            this.radius = 5000;
            this.treeCenter = center;
            this.houseCenter = withHouse ? center.offset(12, 1, 8) : null;
            this.returnDimension = returnDimension;
            this.returnX = returnX;
            this.returnY = returnY;
            this.returnZ = returnZ;
            this.returnYaw = returnYaw;
            this.returnPitch = returnPitch;
            this.enteredAtTick = enteredAtTick;
        }

        private BlockPos center() {
            return center;
        }

        private int groundY() {
            return groundY;
        }

        private boolean withHouse() {
            return withHouse;
        }

        private int radius() {
            return radius;
        }

        private BlockPos treeCenter() {
            return treeCenter;
        }

        private BlockPos houseCenter() {
            return houseCenter != null ? houseCenter : center.offset(12, 1, 8);
        }

        private ResourceKey<Level> returnDimension() {
            return returnDimension;
        }

        private double returnX() {
            return returnX;
        }

        private double returnY() {
            return returnY;
        }

        private double returnZ() {
            return returnZ;
        }

        private float returnYaw() {
            return returnYaw;
        }

        private float returnPitch() {
            return returnPitch;
        }

        private long enteredAtTick() {
            return enteredAtTick;
        }

        private boolean treeBuilt() {
            return treeBuilt;
        }

        private void setTreeBuilt(boolean treeBuilt) {
            this.treeBuilt = treeBuilt;
        }

        private boolean houseBuilt() {
            return houseBuilt;
        }

        private void setHouseBuilt(boolean houseBuilt) {
            this.houseBuilt = houseBuilt;
        }

        private boolean dialogueDelivered() {
            return dialogueDelivered;
        }

        private void setDialogueDelivered(boolean dialogueDelivered) {
            this.dialogueDelivered = dialogueDelivered;
        }

        private boolean returnTriggered() {
            return returnTriggered;
        }

        private void setReturnTriggered(boolean returnTriggered) {
            this.returnTriggered = returnTriggered;
        }

        private boolean integrityWarningSent() {
            return integrityWarningSent;
        }

        private void setIntegrityWarningSent(boolean integrityWarningSent) {
            this.integrityWarningSent = integrityWarningSent;
        }

        private boolean returnCountdownSent() {
            return returnCountdownSent;
        }

        private void setReturnCountdownSent(boolean returnCountdownSent) {
            this.returnCountdownSent = returnCountdownSent;
        }

        private boolean returnSequenceSent() {
            return returnSequenceSent;
        }

        private void setReturnSequenceSent(boolean returnSequenceSent) {
            this.returnSequenceSent = returnSequenceSent;
        }

        private long lastRefreshedTick() {
            return lastRefreshedTick;
        }

        private void setLastRefreshedTick(long lastRefreshedTick) {
            this.lastRefreshedTick = lastRefreshedTick;
        }
    }

    private static boolean hasNearbySilhouette(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return false;
        }

        return !serverLevel.getEntitiesOfClass(SilhouetteEntity.class, player.getBoundingBox().inflate(96.0D)).isEmpty();
    }
}
