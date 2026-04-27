package com.hr1.silhouette.registry;

import com.hr1.silhouette.SilhouetteMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

public final class ModItems {
    public static final Item INVITATION_BED = registerBlockItem("invitation_bed", ModBlocks.INVITATION_BED);
    public static final Item FINAL_DOOR = registerBlockItem("final_door", ModBlocks.FINAL_DOOR);

    private ModItems() {
    }

    public static void register() {
        // Intentionally empty - class loading performs registration.
    }

    private static Item registerBlockItem(String name, net.minecraft.world.level.block.Block block) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, SilhouetteMod.id(name));
        return Registry.register(BuiltInRegistries.ITEM, SilhouetteMod.id(name), new BlockItem(block, new Item.Properties().setId(key)));
    }
}
