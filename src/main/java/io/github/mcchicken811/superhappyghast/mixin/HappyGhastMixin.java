package io.github.mcchicken811.superhappyghast.mixin;

import io.github.mcchicken811.superhappyghast.armor.GhastArmor;
import io.github.mcchicken811.superhappyghast.armor.GhastInventoryOpener;
import io.github.mcchicken811.superhappyghast.form.FavouriteRiderTemptGoal;
import io.github.mcchicken811.superhappyghast.form.GhastFeeding;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds favourite-rider following, the per-tick form update, armour and the equipment screen to Happy Ghasts.
 *
 * <p>Implementing {@link HasCustomInventoryScreen} makes vanilla's inventory key open the ghast's screen for its
 * riders, as it does for horses.
 */
@Mixin(HappyGhast.class)
abstract class HappyGhastMixin extends Animal implements HasCustomInventoryScreen {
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

    @Override
    public void openCustomInventoryScreen(Player player) {
        if (!level().isClientSide() && !isBaby() && hasPassenger(player) && player instanceof GhastInventoryOpener opener) {
            opener.superhappyghast$openHappyGhastInventory((HappyGhast) (Object) this);
        }
    }

    // Horses and wolves wear down their body armour this way. The ghast's armour sits in the chest slot.
    @Override
    public void hurtArmor(DamageSource source, float damage) {
        doHurtEquipment(source, damage, GhastArmor.SLOT);
    }

    @Override
    public void onEquipItem(EquipmentSlot slot, ItemStack oldStack, ItemStack stack) {
        super.onEquipItem(slot, oldStack, stack);
        if (slot == GhastArmor.SLOT && !stack.isEmpty()) {
            // Player-given armour always drops when the ghast dies, as a horse's armour does.
            setGuaranteedDrop(slot);
        }
    }
}
