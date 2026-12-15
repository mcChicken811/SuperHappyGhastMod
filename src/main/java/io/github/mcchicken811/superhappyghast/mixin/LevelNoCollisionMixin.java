package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.mcchicken811.superhappyghast.deck.DeckCollision;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Counts blocks on ghasts when Lithium checks for free space. Vanilla's check in {@code CollisionGetter} asks for entity
 * collisions, which include them. Lithium adds its own to {@code Level}, so this finds nothing to change without it.
 * The priority applies this after Lithium.
 */
@Mixin(value = Level.class, priority = 1500)
abstract class LevelNoCollisionMixin {
    @ModifyReturnValue(method = "noCollision(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z",
            at = @At("RETURN"), require = 0, expect = 0)
    private boolean superhappyghast$blocksOnGhasts(boolean free, @Nullable Entity source, AABB box) {
        return free && DeckCollision.colliders((Level) (Object) this, source, box).isEmpty();
    }
}
