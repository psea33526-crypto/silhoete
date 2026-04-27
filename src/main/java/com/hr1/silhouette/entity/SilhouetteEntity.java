package com.hr1.silhouette.entity;

import com.hr1.silhouette.horror.HorrorPhase;
import com.hr1.silhouette.horror.HorrorProfile;
import com.hr1.silhouette.horror.HorrorStateManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class SilhouetteEntity extends PathfinderMob {
    public SilhouetteEntity(EntityType<? extends SilhouetteEntity> entityType, Level level) {
        super(entityType, level);
        this.setNoAi(true);
        this.setNoGravity(true);
        this.setSilent(true);
        this.setInvulnerable(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 40.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.20D)
            .add(Attributes.FOLLOW_RANGE, 64.0D)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void registerGoals() {
        // No AI. This entity is driven by the horror state machine.
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide()) {
            return;
        }

        ServerLevel serverLevel = (ServerLevel) this.level();
        ServerPlayer target = null;
        double closestDistance = Double.MAX_VALUE;

        for (ServerPlayer candidate : serverLevel.players()) {
            if (!HorrorStateManager.profile(candidate).phase().isActive()) {
                continue;
            }

            double distance = candidate.distanceToSqr(this);
            if (distance < closestDistance) {
                closestDistance = distance;
                target = candidate;
            }
        }

        if (target == null) {
            this.discard();
            return;
        }

        HorrorPhase phase = HorrorStateManager.profile(target).phase();
        if (phase == HorrorPhase.IDLE || phase == HorrorPhase.ROLE_SWAPPED) {
            this.discard();
            return;
        }

        if (this.tickCount % 40 != 0) {
            return;
        }

        if (isObservedBy(target)) {
            HorrorStateManager.vanishSilhouette(target, this);
            return;
        }

        float fear = HorrorStateManager.profile(target).fear();
        double baseDistance = switch (phase) {
            case INVITED -> 36.0D;
            case PASSIVE_OBSERVATION -> 48.0D;
            case CONSTRUCTION -> 34.0D;
            case INTERACTION -> 26.0D;
            case FULL_AGGRESSION -> 18.0D;
            default -> 28.0D;
        } - fear / 22.0D;
        baseDistance = Math.max(16.0D, baseDistance);
        Vec3 look = target.getLookAngle();
        if (look.lengthSqr() < 1.0E-6D) {
            look = new Vec3(0.0D, 0.0D, 1.0D);
        }

        look = look.normalize();
        Vec3 side = new Vec3(-look.z, 0.0D, look.x);
        if (side.lengthSqr() < 1.0E-6D) {
            side = new Vec3(1.0D, 0.0D, 0.0D);
        }

        side = side.normalize();
        double sideOffset = (this.random.nextBoolean() ? 1.0D : -1.0D) * (5.0D + this.random.nextDouble() * 4.0D);
        Vec3 offset = look.scale(-baseDistance).add(side.scale(sideOffset));
        double x = target.getX() + offset.x;
        double y = target.getY();
        double z = target.getZ() + offset.z;

        this.moveTo(x, y, z, target.getYRot() + 180.0F, 0.0F);

        HorrorProfile profile = HorrorStateManager.profile(target);
        if (profile.shouldPerformWorldAction() && this.distanceToSqr(target) > 576.0D) {
            performWorldIntervention(serverLevel, target, profile);
        }
    }

    private boolean isObservedBy(ServerPlayer target) {
        Vec3 eye = new Vec3(target.getX(), target.getY() + 1.62D, target.getZ());
        Vec3 toEntity = this.position().subtract(eye);
        double distanceSqr = toEntity.lengthSqr();
        if (distanceSqr < 1.0E-6D) {
            return true;
        }

        if (!target.hasLineOfSight(this)) {
            return false;
        }

        Vec3 look = target.getLookAngle();
        if (look.lengthSqr() < 1.0E-6D) {
            return true;
        }

        double dot = look.normalize().dot(toEntity.normalize());
        return dot > 0.20D;
    }

    private void performWorldIntervention(ServerLevel level, ServerPlayer target, HorrorProfile profile) {
        int actionRoll = this.random.nextInt(100);
        HorrorPhase phase = profile.phase();
        int cooldown = switch (phase) {
            case CONSTRUCTION -> 300;
            case INTERACTION -> 200;
            case FULL_AGGRESSION -> 140;
            default -> 999;
        };

        switch (phase) {
            case CONSTRUCTION -> {
                if (actionRoll < 72) {
                    buildLongStructure(level, target, 2);
                } else if (actionRoll < 88) {
                    decorateWorld(level, target, 2);
                } else if (actionRoll < 95) {
                    HorrorStateManager.openPlainRealm(level, target, profile);
                } else {
                    destroyWorld(level, target, 1);
                }
            }
            case INTERACTION -> {
                if (actionRoll < 58) {
                    buildLongStructure(level, target, 3);
                } else if (actionRoll < 83) {
                    decorateWorld(level, target, 2);
                } else if (actionRoll < 94) {
                    destroyWorld(level, target, 2);
                } else {
                    HorrorStateManager.openPlainRealm(level, target, profile);
                }
            }
            case FULL_AGGRESSION -> {
                if (actionRoll < 68) {
                    destroyWorld(level, target, 3);
                } else {
                    buildLongStructure(level, target, 4);
                }
            }
            default -> {
                return;
            }
        }

        profile.markWorldActionCooldown(cooldown + this.random.nextInt(120));
    }

    private void decorateWorld(ServerLevel level, ServerPlayer target, int severity) {
        BlockPos surface = distantSurface(level, target, 28.0D + severity * 3.0D, 58.0D + severity * 6.0D);

        level.setBlockAndUpdate(surface.above(), Blocks.COBWEB.defaultBlockState());
        if (severity > 0 && this.random.nextBoolean()) {
            level.setBlockAndUpdate(surface.above(2), Blocks.COBWEB.defaultBlockState());
        }

        if (severity > 1 && this.random.nextInt(3) == 0) {
            level.setBlockAndUpdate(surface.above(2), Blocks.MOSS_CARPET.defaultBlockState());
        }

        if (severity > 0 && this.random.nextInt(5) == 0) {
            level.setBlockAndUpdate(surface.above(3), Blocks.SOUL_LANTERN.defaultBlockState());
        }
    }

    private void destroyWorld(ServerLevel level, ServerPlayer target, int severity) {
        BlockPos surface = distantSurface(level, target, 24.0D + severity * 2.0D, 54.0D + severity * 4.0D);

        if (!level.getBlockState(surface).isAir() && !level.getBlockState(surface).is(Blocks.BEDROCK)) {
            level.setBlockAndUpdate(surface, Blocks.AIR.defaultBlockState());
        }

        if (severity > 0 && this.random.nextBoolean()) {
            BlockPos above = surface.above();
            if (!level.getBlockState(above).isAir() && !level.getBlockState(above).is(Blocks.BEDROCK)) {
                level.setBlockAndUpdate(above, Blocks.AIR.defaultBlockState());
            }
        }

        if (severity > 1 && this.random.nextInt(4) == 0) {
            BlockPos side = surface.relative(target.getDirection().getOpposite());
            if (!level.getBlockState(side).isAir() && !level.getBlockState(side).is(Blocks.BEDROCK)) {
                level.setBlockAndUpdate(side, Blocks.AIR.defaultBlockState());
            }
        }
    }

    private void buildLongStructure(ServerLevel level, ServerPlayer target, int severity) {
        BlockPos base = distantSurface(level, target, 32.0D + severity * 4.0D, 68.0D + severity * 8.0D);
        int height = 14 + severity * 8 + this.random.nextInt(10);
        int swayX = 0;
        int swayZ = 0;

        for (int i = 0; i < height; i++) {
            if (i > 0 && i % 3 == 0) {
                swayX = Math.max(-2, Math.min(2, swayX + this.random.nextInt(3) - 1));
                swayZ = Math.max(-2, Math.min(2, swayZ + this.random.nextInt(3) - 1));
            }

            BlockPos pos = new BlockPos(base.getX() + swayX, base.getY() + i, base.getZ() + swayZ);
            BlockState stateAt = switch ((i + severity) % 6) {
                case 0 -> Blocks.DARK_OAK_LOG.defaultBlockState();
                case 1 -> Blocks.BONE_BLOCK.defaultBlockState();
                case 2 -> Blocks.BLACKSTONE.defaultBlockState();
                case 3 -> Blocks.MOSS_BLOCK.defaultBlockState();
                case 4 -> Blocks.TUFF.defaultBlockState();
                default -> Blocks.DEEPSLATE_BRICKS.defaultBlockState();
            };

            level.setBlockAndUpdate(pos, stateAt);

            if (i % 4 == 0) {
                level.setBlockAndUpdate(pos.above(), Blocks.CHAIN.defaultBlockState());
            }

            if (i % 6 == 0) {
                level.setBlockAndUpdate(pos.above(2), Blocks.COBWEB.defaultBlockState());
            }

            if (i % 8 == 0) {
                level.setBlockAndUpdate(pos.above(3), Blocks.SOUL_LANTERN.defaultBlockState());
            }
        }

        BlockPos top = new BlockPos(base.getX() + swayX, base.getY() + height, base.getZ() + swayZ);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (Math.abs(dx) + Math.abs(dz) != 1) {
                    continue;
                }

                BlockPos arm = top.offset(dx, 1, dz);
                level.setBlockAndUpdate(arm, severity > 2 ? Blocks.BONE_BLOCK.defaultBlockState() : Blocks.DARK_OAK_LOG.defaultBlockState());
                level.setBlockAndUpdate(arm.above(), Blocks.CHAIN.defaultBlockState());
            }
        }

        level.setBlockAndUpdate(top.above(2), Blocks.SOUL_LANTERN.defaultBlockState());
    }

    private BlockPos distantSurface(ServerLevel level, ServerPlayer target, double minDistance, double maxDistance) {
        double angle = this.random.nextDouble() * Math.PI * 2.0D;
        double distance = minDistance + this.random.nextDouble() * Math.max(1.0D, maxDistance - minDistance);
        int offsetX = (int) Math.round(Math.cos(angle) * distance);
        int offsetZ = (int) Math.round(Math.sin(angle) * distance);
        BlockPos anchor = target.blockPosition().offset(offsetX, 0, offsetZ);
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, anchor);
    }
}
