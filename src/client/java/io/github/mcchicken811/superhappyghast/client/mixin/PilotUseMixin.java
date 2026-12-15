package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.mcchicken811.superhappyghast.client.PilotPick;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;

/** Throws and shoots a pilot's items at the crosshair in their third-person view. */
@Mixin(MultiPlayerGameMode.class)
abstract class PilotUseMixin {
    @WrapMethod(method = "useItem")
    private InteractionResult superhappyghast$useAtCrosshair(Player player, InteractionHand hand,
            Operation<InteractionResult> original) {
        // Rockets boost the ghast along the pilot's own look.
        return player.getItemInHand(hand).is(Items.FIREWORK_ROCKET) ? original.call(player, hand)
                : PilotPick.turned(player, false, () -> original.call(player, hand));
    }

    @WrapMethod(method = "releaseUsingItem")
    private void superhappyghast$releaseAtCrosshair(Player player, Operation<Void> original) {
        PilotPick.turned(player, true, () -> {
            original.call(player);
            return true;
        });
    }
}
