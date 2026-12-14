package io.github.mcchicken811.superhappyghast;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Entity types added by the mod. Clients and servers must both have the mod to share them. */
public final class SuperHappyGhastEntities {
    /** A fireball with adjustable size and harm. Its base size matches vanilla's large fireball. */
    public static final EntityType<ChargedFireball> CHARGED_FIREBALL = register("charged_fireball",
            EntityType.Builder.<ChargedFireball>of(ChargedFireball::new, MobCategory.MISC)
                    .noLootTable()
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(4)
                    .updateInterval(10));

    private SuperHappyGhastEntities() {}

    /** Loads this class so its entity types register during mod initialization. */
    static void register() {}

    private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE,
                Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
    }
}
