package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckCell;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Measures a player's reach to a deck block where it is on the ghast. Menus close by the same check. */
@Mixin(Player.class)
abstract class PlayerMixin {
    @ModifyReturnValue(method = "isWithinBlockInteractionRange", at = @At("RETURN"))
    private boolean superhappyghast$reachDeck(boolean original, BlockPos pos, double buffer) {
        Player player = (Player) (Object) this;
        DeckCell cell = DeckCell.at(player.level(), pos);
        if (cell == null) {
            return original;
        }
        DeckBlock block = cell.block();
        double range = player.blockInteractionRange() + buffer;
        return block != null && cell.ghast().isAlive()
                && cell.toWorld(new AABB(pos)).distanceToSqr(player.getEyePosition()) < range * range;
    }
}
