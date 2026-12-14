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

    /** A blue soul fire fireball fired by a bone ghast, the size of a charged fireball. */
    public static final EntityType<SoulFireball> SOUL_FIREBALL = register("soul_fireball",
            EntityType.Builder.<SoulFireball>of(SoulFireball::new, MobCategory.MISC)
                    .noLootTable()
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(4)
                    .updateInterval(10));

    /** A dragon fireball fired by a dragon ghast, sized like the Ender Dragon's. */
    public static final EntityType<ChargedDragonFireball> CHARGED_DRAGON_FIREBALL = register(
            "charged_dragon_fireball",
            EntityType.Builder.<ChargedDragonFireball>of(ChargedDragonFireball::new, MobCategory.MISC)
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
