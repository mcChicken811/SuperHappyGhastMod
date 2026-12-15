package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.mcchicken811.superhappyghast.client.PilotPick;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Points the pilot's look at the crosshair while the client works out what it hits. */
@Mixin(Entity.class)
abstract class EntityViewMixin {
    @ModifyReturnValue(method = "getViewVector", at = @At("RETURN"))
    private Vec3 superhappyghast$lookThroughCrosshair(Vec3 original) {
        return PilotPick.look((Entity) (Object) this, original);
    }
}
