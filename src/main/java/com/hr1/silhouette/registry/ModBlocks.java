package com.hr1.silhouette.registry;

import com.hr1.silhouette.SilhouetteMod;
import com.hr1.silhouette.block.FinalDoorBlock;
import com.hr1.silhouette.block.InvitationBedBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.core.Registry;

public final class ModBlocks {
    public static final Block INVITATION_BED = register("invitation_bed", new InvitationBedBlock(properties("invitation_bed").strength(-1.0F, 3600000.0F).noOcclusion()));
    public static final Block FINAL_DOOR = register("final_door", new FinalDoorBlock(properties("final_door").strength(1.5F).noOcclusion()));

    private ModBlocks() {
    }

    public static void register() {
        // Intentionally empty - class loading performs registration.
    }

    private static <T extends Block> T register(String name, T block) {
        return Registry.register(BuiltInRegistries.BLOCK, SilhouetteMod.id(name), block);
    }

    private static BlockBehaviour.Properties properties(String name) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, SilhouetteMod.id(name));
        return BlockBehaviour.Properties.of().setId(key);
    }
}
