package io.github.mcchicken811.superhappyghast.mixin;

import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Tells who a ray through the world's blocks is for, so that projectiles also hit blocks on ghasts. */
@Mixin(ClipContext.class)
public interface ClipContextAccessor {
    /**
     * Returns who the ray is for.
     *
     * @return the context, with the entity if there is one
     */
    @Accessor("collisionContext")
    CollisionContext superhappyghast$collisionContext();
}
