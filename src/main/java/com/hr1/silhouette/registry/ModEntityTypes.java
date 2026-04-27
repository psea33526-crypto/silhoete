package com.hr1.silhouette.registry;

import com.hr1.silhouette.SilhouetteMod;
import com.hr1.silhouette.entity.SilhouetteEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntityTypes {
    public static final EntityType<SilhouetteEntity> SILHOUETTE = register(
        "silhouette",
        EntityType.Builder.<SilhouetteEntity>of(SilhouetteEntity::new, MobCategory.MISC)
            .sized(0.72F, 2.55F)
    );

    private ModEntityTypes() {
    }

    public static void register() {
        // Intentionally empty - class loading performs registration.
    }

    public static void registerAttributes() {
        FabricDefaultAttributeRegistry.register(SILHOUETTE, SilhouetteEntity.createAttributes());
    }

    private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, SilhouetteMod.id(name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
    }
}
