package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.BodyPush;
import io.github.mcchicken811.superhappyghast.armor.GhastArmor;
import io.github.mcchicken811.superhappyghast.armor.GhastInventoryOpener;
import io.github.mcchicken811.superhappyghast.deck.DeckBeds;
import io.github.mcchicken811.superhappyghast.flight.FlightAttitude;
import io.github.mcchicken811.superhappyghast.flight.FlyingGhast;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.form.FavouriteRiderTemptGoal;
import io.github.mcchicken811.superhappyghast.form.GhastFeeding;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckCarrier;
import io.github.mcchicken811.superhappyghast.deck.DeckCollision;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import io.github.mcchicken811.superhappyghast.inertia.GhastInertia;
import io.github.mcchicken811.superhappyghast.inertia.SlowGhast;
import io.github.mcchicken811.superhappyghast.rocket.GhastRockets;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import io.github.mcchicken811.superhappyghast.shield.GhastShields;
import io.github.mcchicken811.superhappyghast.shield.ShieldBlock;
import io.github.mcchicken811.superhappyghast.sleep.GhastSleep;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Adds favourite-rider following, the per-tick form update, armour, mounted shields, chosen seats, deck blocks,
 * fly mode, rocket boosts and the equipment screen to Happy Ghasts.
 *
 * <p>Implementing {@link HasCustomInventoryScreen} makes vanilla's inventory key open the ghast's screen for its
 * riders, as it does for horses.
 */
@Mixin(HappyGhast.class)
abstract class HappyGhastMixin extends Animal implements HasCustomInventoryScreen, FlyingGhast,
        DeckCarrier, SlowGhast {
    // Created on first use, because vanilla's constructor can ask before field initializers run.
    @Unique
    private @Nullable FlightAttitude superhappyghast$flightAttitude;

    @Unique
    private @Nullable DeckBlocks superhappyghast$deckBlocks;

    // The raised shield facing the attack that vanilla is working out, server thread only.
    @Unique
    private @Nullable ShieldBlock superhappyghast$shieldBlock;

    @Unique
    private Vec3 superhappyghast$movementBefore = Vec3.ZERO;

    // Whether that shield stopped all of it.
    @Unique
    private boolean superhappyghast$fullyBlocked;

    @Shadow
    public abstract boolean isOnStillTimeout();

    @Shadow
    private void setServerStillTimeout(int serverStillTimeout) {
        throw new AssertionError();
    }

    @Shadow
    private boolean scanPlayerAboveGhast() {
        throw new AssertionError();
    }

    private HappyGhastMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Override
    public FlightAttitude superhappyghast$flightAttitude() {
        FlightAttitude attitude = superhappyghast$flightAttitude;
        if (attitude == null) {
            attitude = new FlightAttitude();
            superhappyghast$flightAttitude = attitude;
        }
        return attitude;
    }

    @Override
    public DeckBlocks superhappyghast$deckBlocks() {
        DeckBlocks blocks = superhappyghast$deckBlocks;
        if (blocks == null) {
            blocks = new DeckBlocks((HappyGhast) (Object) this);
            superhappyghast$deckBlocks = blocks;
        }
        return blocks;
    }

    // Nobody can stand on a ghast in fly mode.
    @Inject(method = "canBeCollidedWith", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$passThroughWhileFlying(@Nullable Entity other, CallbackInfoReturnable<Boolean> cir) {
        if (GhastFlight.inFlyMode((HappyGhast) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    // Vanilla holds a ghast still, without a pilot, while a player is above it. A ghast in fly mode doesn't wait.
    @Inject(method = {"isOnStillTimeout", "scanPlayerAboveGhast"}, at = @At("HEAD"), cancellable = true)
    private void superhappyghast$neverStillWhileFlying(CallbackInfoReturnable<Boolean> cir) {
        if (GhastFlight.inFlyMode((HappyGhast) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    // Sleepers stay in their beds by themselves, so a pilot can fly on with them.
    @ModifyExpressionValue(method = "scanPlayerAboveGhast", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;isSpectator()Z"))
    private boolean superhappyghast$carrySleepers(boolean spectator, @Local Player player) {
        return spectator || DeckBeds.isCarried((HappyGhast) (Object) this, player);
    }

    // A player on the ghast's blocks keeps it still like one on its back.
    @ModifyReturnValue(method = "scanPlayerAboveGhast", at = @At("RETURN"))
    private boolean superhappyghast$stillUnderBuild(boolean onBack) {
        HappyGhast self = (HappyGhast) (Object) this;
        return onBack || !GhastFlight.inFlyMode(self) && DeckCollision.isStoodOn(self);
    }

    // A sleeping ghast holds still as vanilla holds one still for a player above it, with the same timeout and sync.
    @ModifyReturnValue(method = "scanPlayerAboveGhast", at = @At("RETURN"))
    private boolean superhappyghast$stillWhileAsleep(boolean playerAbove) {
        return playerAbove || GhastSleep.isAsleep((HappyGhast) (Object) this);
    }

    // Riders get off onto the blocks, not into them.
    @ModifyReturnValue(method = "getDismountLocationForPassenger", at = @At("RETURN"))
    private Vec3 superhappyghast$getOffOntoBlocks(Vec3 back, LivingEntity passenger) {
        return DeckCollision.dismount((HappyGhast) (Object) this, passenger, back);
    }

    // Vanilla calls this again whenever a ghastling grows up, after clearing its goals.
    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void superhappyghast$followFavouriteRider(CallbackInfo ci) {
        goalSelector.addGoal(4, new FavouriteRiderTemptGoal((HappyGhast) (Object) this));
    }

    // At every return, because vanilla's tick returns early on the client, which also tracks the flight attitude.
    @Inject(method = "tick", at = @At("RETURN"))
    private void superhappyghast$tickForm(CallbackInfo ci) {
        GhastFeeding.tick((HappyGhast) (Object) this);
        GhastSleep.tick((HappyGhast) (Object) this);
        GhastShields.tick((HappyGhast) (Object) this);
        GhastFlight.tick((HappyGhast) (Object) this);
        GhastRockets.tick((HappyGhast) (Object) this);
        GhastDeck.tick((HappyGhast) (Object) this);
        GhastInertia.tick((HappyGhast) (Object) this);
        // Vanilla squares the yaw of a ghast that holds still, and its body follows later. Blocks turn with the body,
        // and only square ones are exactly solid.
        if (isOnStillTimeout() && !GhastFlight.attitude((HappyGhast) (Object) this).active()
                && DeckBlocks.of((HappyGhast) (Object) this).bounds() != null) {
            yBodyRot = getYRot();
        }
    }

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void superhappyghast$rememberMovement(CallbackInfo ci) {
        superhappyghast$movementBefore = getDeltaMovement();
    }

    @Override
    public Vec3 superhappyghast$movementBefore() {
        return superhappyghast$movementBefore;
    }

    // Blocks on a hovering ghast give it inertia. Fly mode has its own movement.
    @WrapOperation(method = "travel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/animal/happyghast/HappyGhast;travelFlying(Lnet/minecraft/world/phys/Vec3;FF)V"))
    private void superhappyghast$hoverWithInertia(HappyGhast ghast, Vec3 input, float fluidSpeed, float airSpeed,
            Operation<Void> original) {
        GhastInertia.hover(ghast, input, eased -> original.call(ghast, eased, fluidSpeed, airSpeed));
    }

    // Raised shields bounce projectiles back, as a breeze does.
    @Override
    public ProjectileDeflection deflection(Projectile projectile) {
        return GhastShields.deflection((HappyGhast) (Object) this, projectile);
    }

    // Raised shields block everything else that a player's shield does, in vanilla's own code. For the time of one attack,
    // the shield facing it counts as the item in use.
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        ShieldBlock before = superhappyghast$shieldBlock;
        superhappyghast$shieldBlock = GhastShields.facing((HappyGhast) (Object) this, source);
        superhappyghast$fullyBlocked = false;
        try {
            return super.hurtServer(level, source, damage);
        } finally {
            superhappyghast$shieldBlock = before;
            superhappyghast$fullyBlocked = false;
        }
    }

    // Also called without hurtServer, by a ramming goat.
    @Override
    public Optional<Float> applyItemBlocking(ServerLevel level, DamageSource source, float damage) {
        ShieldBlock before = superhappyghast$shieldBlock;
        ShieldBlock block = before != null ? before : GhastShields.facing((HappyGhast) (Object) this, source);
        superhappyghast$shieldBlock = block;
        try {
            Optional<Float> blocked = super.applyItemBlocking(level, source, damage);
            if (block != null && blocked.isPresent()) {
                superhappyghast$fullyBlocked = blocked.get() >= damage;
                GhastShields.onBlocked(level, (HappyGhast) (Object) this, block, blocked.get());
            }
            return blocked;
        } finally {
            superhappyghast$shieldBlock = before;
        }
    }

    @Override
    public @Nullable ItemStack getItemBlockingWith() {
        ShieldBlock block = superhappyghast$shieldBlock;
        return block != null ? block.shield() : super.getItemBlockingWith();
    }

    // Vanilla plays the blocking sound of the item in use.
    @Override
    public ItemStack getUseItem() {
        ShieldBlock block = superhappyghast$shieldBlock;
        return block != null ? block.shield() : super.getUseItem();
    }

    // Vanilla measures the angle of an attack from the defender's look.
    @Override
    public float getYHeadRot() {
        ShieldBlock block = superhappyghast$shieldBlock;
        return block != null ? block.yaw() : super.getYHeadRot();
    }

    // As for players, whose shield the attacker would disable here.
    @Override
    protected void blockUsingItem(ServerLevel level, LivingEntity attacker, DamageSource source, float damage,
            boolean fullyBlocked) {
        super.blockUsingItem(level, attacker, source, damage, fullyBlocked);
        ShieldBlock block = superhappyghast$shieldBlock;
        float seconds = attacker.getSecondsToDisableBlocking();
        if (block != null && seconds > 0.0F) {
            GhastShields.strike(level, (HappyGhast) (Object) this, block.shield(), seconds);
        }
    }

    // Vanilla plays it even after a full block, over the shield's own sound.
    @Override
    protected void playHurtSound(DamageSource source) {
        if (!superhappyghast$fullyBlocked) {
            super.playHurtSound(source);
        }
    }

    // Nobody should get past the shields by walking into the ghast.
    @Override
    protected void doPush(Entity entity) {
        super.doPush(entity);
        BodyPush.push((HappyGhast) (Object) this, entity);
    }

    // Mounted shields and deck blocks always drop, like the armour.
    @Override
    protected void dropEquipment(ServerLevel level) {
        super.dropEquipment(level);
        GhastShields.dropAll((HappyGhast) (Object) this, level);
        GhastDeck.dropAll((HappyGhast) (Object) this, level);
    }

    // Boarding needs an empty hand, because a held block builds and other items have their own use.
    @ModifyExpressionValue(method = "mobInteract", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/animal/happyghast/HappyGhast;isWearingBodyArmor()Z"))
    private boolean superhappyghast$boardWithEmptyHand(boolean harnessed, @Local(argsOnly = true) Player player) {
        return harnessed && player.getMainHandItem().isEmpty();
    }

    // Blocks changed since the ghast last ticked are saved too.
    @Override
    public void saveWithoutId(ValueOutput output) {
        GhastDeck.deck((HappyGhast) (Object) this);
        super.saveWithoutId(output);
    }

    // A clicking player sits in the seat on the side they clicked, or stays off if it is taken.
    @Inject(method = "doPlayerRide", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$boardClickedSeat(Player player, CallbackInfo ci) {
        if (!level().isClientSide()) {
            GhastSeats.board((HappyGhast) (Object) this, player);
        }
        ci.cancel();
    }

    // Nobody boards when every seat is taken or has a deck block on it. Forced riding, such as /ride, skips this.
    @Inject(method = "canAddPassenger", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$needsOpenSeat(Entity passenger, CallbackInfoReturnable<Boolean> cir) {
        if (!level().isClientSide() && GhastSeats.firstOpen((HappyGhast) (Object) this) < 0) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "addPassenger", at = @At("TAIL"))
    private void superhappyghast$takeSeat(Entity passenger, CallbackInfo ci) {
        GhastSeats.onBoarded((HappyGhast) (Object) this, passenger);
        // A new pilot wakes the ghast. Vanilla held it still above because it slept, so ask again, as vanilla does,
        // and the pilot can steer at once.
        if (GhastSleep.wakeIfPiloted((HappyGhast) (Object) this) && !scanPlayerAboveGhast()) {
            setServerStillTimeout(0);
        }
    }

    @Inject(method = "removePassenger", at = @At("TAIL"))
    private void superhappyghast$freeSeat(Entity passenger, CallbackInfo ci) {
        GhastSeats.onLeft((HappyGhast) (Object) this, passenger);
    }

    // The front seat's rider steers, not whoever boarded first.
    @WrapOperation(method = "getControllingPassenger", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/animal/happyghast/HappyGhast;getFirstPassenger()"
                    + "Lnet/minecraft/world/entity/Entity;"))
    private @Nullable Entity superhappyghast$frontSeatSteers(HappyGhast ghast, Operation<Entity> original) {
        return GhastSeats.riderIn(ghast, SeatChoice.FRONT);
    }

    // Riders sit in their own seat rather than by boarding order.
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        Vec3 seat = GhastSeats.seatPosition((HappyGhast) (Object) this, passenger, dimensions);
        return seat != null ? seat : super.getPassengerAttachmentPoint(passenger, dimensions, scale);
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
