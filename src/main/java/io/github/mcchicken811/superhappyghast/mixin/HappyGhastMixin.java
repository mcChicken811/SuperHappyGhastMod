package io.github.mcchicken811.superhappyghast.mixin;

import io.github.mcchicken811.superhappyghast.form.FavouriteRiderTemptGoal;
import io.github.mcchicken811.superhappyghast.form.GhastFeeding;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds favourite-rider following and the per-tick form update to Happy Ghasts. */
@Mixin(HappyGhast.class)
abstract class HappyGhastMixin extends Animal {
    private HappyGhastMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    // Vanilla calls this again whenever a ghastling grows up, after clearing its goals.
    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void superhappyghast$followFavouriteRider(CallbackInfo ci) {
        goalSelector.addGoal(4, new FavouriteRiderTemptGoal((HappyGhast) (Object) this));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void superhappyghast$tickForm(CallbackInfo ci) {
        GhastFeeding.tick((HappyGhast) (Object) this);
    }
}
