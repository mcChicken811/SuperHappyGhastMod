package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.mcchicken811.superhappyghast.deck.DeckBeds;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Measures a player's reach to a deck block where it is on the ghast. Menus close by the same check. Also
 * keeps players in their beds there. */
@Mixin(Player.class)
abstract class PlayerMixin {
    @ModifyReturnValue(method = "isWithinBlockInteractionRange", at = @At("RETURN"))
    private boolean superhappyghast$reachDeck(boolean original, BlockPos pos, double buffer) {
        Player player = (Player) (Object) this;
        DeckRegion region = DeckRegion.at(player.level(), pos);
        if (region == null) {
            return original;
        }
        double range = player.blockInteractionRange() + buffer;
        return region.ghast().isAlive()
                && region.toWorld(new AABB(pos)).distanceToSqr(player.getEyePosition()) < range * range;
    }

    // The server moves sleepers with the ghast instead.
    @Inject(method = "tick", at = @At("RETURN"))
    private void superhappyghast$stayInBed(CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (self.level().isClientSide()) {
            DeckBeds.follow(self);
        }
    }
}
