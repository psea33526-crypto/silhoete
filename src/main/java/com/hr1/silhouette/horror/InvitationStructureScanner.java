package com.hr1.silhouette.horror;

import com.hr1.silhouette.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class InvitationStructureScanner {
    private InvitationStructureScanner() {
    }

    public static boolean hasNearbyInvitationBed(ServerLevel level, BlockPos origin, int radius) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (isInvitationBed(level, cursor)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private static boolean isInvitationBed(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return (state.is(ModBlocks.INVITATION_BED) || state.is(BlockTags.BEDS)) && level.getBlockState(pos.below()).is(Blocks.BEDROCK);
    }
}
