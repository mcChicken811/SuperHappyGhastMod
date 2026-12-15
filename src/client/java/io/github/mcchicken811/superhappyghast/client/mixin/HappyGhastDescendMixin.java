package io.github.mcchicken811.superhappyghast.client.mixin;

import io.github.mcchicken811.superhappyghast.client.RiderControls;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lowers a Happy Ghast while its pilot holds the descend key, the mirror of jumping to ascend.
 *
 * <p>The pilot's client moves the ghast and the server accepts that movement, as for every ridden mount. Only the
 * pilot's own client applies this.
 */
@Mixin(HappyGhast.class)
abstract class HappyGhastDescendMixin {
    @Inject(method = "getRiddenInput", at = @At("RETURN"), cancellable = true)
    private void superhappyghast$descend(Player controller, Vec3 selfInput, CallbackInfoReturnable<Vec3> cir) {
        if (RiderControls.isDescending(controller)) {
            double descent = RiderControls.descentInput((HappyGhast) (Object) this);
            cir.setReturnValue(cir.getReturnValue().subtract(0.0, descent, 0.0));
        }
    }
}
