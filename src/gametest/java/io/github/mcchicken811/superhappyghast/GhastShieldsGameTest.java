package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.armor.HappyGhastInventoryMenu;
import io.github.mcchicken811.superhappyghast.shield.GhastShields;
import io.github.mcchicken811.superhappyghast.shield.ShieldGuard;
import io.github.mcchicken811.superhappyghast.shield.ShieldMounts;
import io.github.mcchicken811.superhappyghast.shield.ShieldSide;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public class GhastShieldsGameTest {
    // The front's left third. The middle, in front of the mouth, takes no shield.
    private static final int FRONT_LEFT = ShieldSide.FRONT.slot(0);
    private static final double LEFT_THIRD = 1.5;
    // An arrow at this speed would deal ceil(1.5 x 2) = 3 damage, so a shield wears by 1 + 3, as a player's does.
    private static final double ARROW_SPEED = 1.5;
    private static final int ARROW_WEAR = 4;

    private static HappyGhast ghast(GameTestHelper test) {
        HappyGhast ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 3, 1, 2);
        ghast.setYRot(0.0F);
        ghast.yBodyRot = 0.0F;
        ghast.yBodyRotO = 0.0F;
        return ghast;
    }

    private static Player pilot(GameTestHelper test, HappyGhast ghast) {
        Player pilot = test.makeMockPlayer(GameType.SURVIVAL);
        test.assertTrue(pilot.startRiding(ghast, true, false), "Pilot could not mount");
        return pilot;
    }

    /**
     * An arrow 1.75 blocks out from the ghast's face at mid height, flying at it. The odd distance keeps the arrow
     * from stopping exactly on the face after a tick, where vanilla's hit test would miss it.
     */
    private static Arrow arrowAtFront(GameTestHelper test, HappyGhast ghast, double left) {
        Vec3 start = ghast.position().add(left, 2.0, 3.75);
        Arrow arrow = new Arrow(test.getLevel(), start.x, start.y, start.z, new ItemStack(Items.ARROW), null);
        arrow.setDeltaMovement(0.0, 0.0, -ARROW_SPEED);
        return arrow;
    }

    private static void raiseNow(GameTestHelper test, HappyGhast ghast, Player pilot) {
        GhastShields.request(pilot, true);
        test.assertTrue(GhastShields.guard(ghast).raised(), "Shields should be raised");
    }

    @GameTest
    public void raisedShieldBouncesAnArrowAndWears(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = pilot(test, ghast);
        GhastShields.setShield(ghast, FRONT_LEFT, new ItemStack(Items.SHIELD));
        raiseNow(test, ghast, pilot);
        float health = ghast.getHealth();
        test.runAfterDelay(ShieldGuard.RAISE_TICKS + 1, () -> {
            Arrow arrow = arrowAtFront(test, ghast, LEFT_THIRD);
            test.getLevel().addFreshEntity(arrow);
            test.runAfterDelay(4, () -> {
                test.assertTrue(arrow.getDeltaMovement().z > 0.0, "Arrow should fly back out, moving "
                        + arrow.getDeltaMovement());
                test.assertTrue(ghast.getHealth() == health, "Ghast should not be hurt");
                int wear = GhastShields.mounts(ghast).get(FRONT_LEFT).getDamageValue();
                test.assertTrue(wear == ARROW_WEAR, "Shield should wear by " + ARROW_WEAR + ", wore " + wear);
                test.assertTrue(GhastShields.guard(ghast).blockedSlot() == FRONT_LEFT, "Recoil should be recorded");
                test.succeed();
            });
        });
    }

    @GameTest
    public void unshieldedPartsAndLoweredShieldsLetArrowsHit(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = pilot(test, ghast);
        GhastShields.setShield(ghast, FRONT_LEFT, new ItemStack(Items.SHIELD));
        test.assertTrue(GhastShields.deflection(ghast, arrowAtFront(test, ghast, LEFT_THIRD))
                == ProjectileDeflection.NONE, "Lowered shields should not deflect");
        raiseNow(test, ghast, pilot);
        test.runAfterDelay(ShieldGuard.RAISE_TICKS + 1, () -> {
            // The front's middle third, in front of the mouth, never holds a shield.
            test.assertTrue(GhastShields.deflection(ghast, arrowAtFront(test, ghast, 0.0))
                    == ProjectileDeflection.NONE, "The mouth should be uncovered");
            Arrow fromLeft = new Arrow(test.getLevel(), ghast.getX() + 3.5, ghast.getY() + 2.0, ghast.getZ(),
                    new ItemStack(Items.ARROW), null);
            fromLeft.setDeltaMovement(-ARROW_SPEED, 0.0, 0.0);
            test.assertTrue(GhastShields.deflection(ghast, fromLeft) == ProjectileDeflection.NONE,
                    "The front shield should not cover the left side");
            test.succeed();
        });
    }

    @GameTest
    public void shieldsShareACooldown(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = pilot(test, ghast);
        GhastShields.setShield(ghast, FRONT_LEFT, new ItemStack(Items.SHIELD));
        GhastShields.setShield(ghast, ShieldSide.FRONT.slot(2), new ItemStack(Items.SHIELD));
        raiseNow(test, ghast, pilot);
        test.runAfterDelay(ShieldGuard.RAISE_TICKS + 1, () -> {
            test.assertTrue(GhastShields.deflection(ghast, arrowAtFront(test, ghast, LEFT_THIRD))
                    == ProjectileDeflection.REVERSE, "First arrow should be deflected");
            test.assertTrue(GhastShields.deflection(ghast, arrowAtFront(test, ghast, -LEFT_THIRD))
                    == ProjectileDeflection.NONE, "Another shield should share the cooldown");
            test.runAfterDelay(ShieldGuard.COOLDOWN_TICKS, () -> {
                test.assertTrue(GhastShields.deflection(ghast, arrowAtFront(test, ghast, -LEFT_THIRD))
                        == ProjectileDeflection.REVERSE, "Cooldown should be over");
                test.succeed();
            });
        });
    }

    @GameTest
    public void onlyThePilotWithShieldsRaisesThem(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = pilot(test, ghast);
        Player passenger = test.makeMockPlayer(GameType.SURVIVAL);
        test.assertTrue(passenger.startRiding(ghast, true, false), "Passenger could not mount");
        GhastShields.request(pilot, true);
        test.assertFalse(GhastShields.guard(ghast).raised(), "No shields to raise");
        GhastShields.setShield(ghast, FRONT_LEFT, new ItemStack(Items.SHIELD));
        GhastShields.request(passenger, true);
        test.assertFalse(GhastShields.guard(ghast).raised(), "A back-seat rider can't raise the shields");
        raiseNow(test, ghast, pilot);

        // A ghast with its shields up can't shoot.
        GhastFireballs.fire(pilot, 1.0F, 0.0);
        test.assertTrue(test.getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL).isEmpty(), "Fired while shielded");

        // The pilot leaves. The passenger keeps their seat, so nobody can hold the shields up.
        pilot.stopRiding();
        test.runAfterDelay(1, () -> {
            test.assertFalse(GhastShields.guard(ghast).raised(), "Shields should drop with their pilot");
            GhastShields.request(passenger, true);
            test.assertFalse(GhastShields.guard(ghast).raised(), "A rider behind an empty front seat raised them");
            // Taking the front seat makes the passenger the pilot, starting with the shields down.
            passenger.stopRiding();
            test.assertTrue(passenger.startRiding(ghast, true, false), "Passenger could not take the front seat");
            GhastShields.request(passenger, true);
            test.assertTrue(GhastShields.guard(ghast).raised(), "The new pilot should raise them");
            GhastShields.request(passenger, false);
            test.assertFalse(GhastShields.guard(ghast).raised(), "Releasing the key should lower them");
            test.succeed();
        });
    }

    @GameTest
    public void menuTakesOnlyShieldsAndShiftClicksFillTheFront(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player player = pilot(test, ghast);
        HappyGhastInventoryMenu menu = new HappyGhastInventoryMenu(1, player.getInventory(), ghast);
        // Harness, armour, eleven shields (none in front of the mouth), then the player's 36 slots.
        test.assertTrue(menu.slots.size() == 2 + ShieldSide.MOUNTABLE + 36,
                "Unexpected slot count " + menu.slots.size());
        test.assertFalse(menu.getSlot(2).mayPlace(new ItemStack(Items.DIAMOND)), "Shield slot took a diamond");
        test.assertTrue(menu.getSlot(2).mayPlace(new ItemStack(Items.SHIELD)), "Shield slot refused a shield");

        // Two shift-clicks fill the front's left and right, skipping the mouth.
        player.getInventory().setItem(0, new ItemStack(Items.SHIELD, 1));
        player.getInventory().setItem(1, new ItemStack(Items.SHIELD, 1));
        int hotbar0 = menu.slots.size() - 9;
        menu.quickMoveStack(player, hotbar0);
        menu.quickMoveStack(player, hotbar0 + 1);
        var mounts = GhastShields.mounts(ghast);
        test.assertTrue(mounts.get(ShieldSide.FRONT.slot(0)).is(Items.SHIELD)
                && mounts.get(ShieldSide.FRONT.slot(2)).is(Items.SHIELD)
                && mounts.get(ShieldSide.MOUTH_SLOT).isEmpty(), "Shift-clicks should fill the front's two slots");
        test.assertTrue(player.getInventory().getItem(0).isEmpty(), "Shield should have left the hotbar");
        boolean refused = false;
        try {
            GhastShields.setShield(ghast, ShieldSide.MOUTH_SLOT, new ItemStack(Items.SHIELD));
        } catch (IllegalArgumentException expected) {
            refused = true;
        }
        test.assertTrue(refused, "A shield should never go in front of the mouth");

        menu.quickMoveStack(player, 2);
        menu.quickMoveStack(player, 3);
        test.assertFalse(GhastShields.mounts(ghast).any(), "Shift-clicks should take the shields back");
        test.succeed();
    }

    @GameTest
    public void shieldSavedInFrontOfTheMouthDrops(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        // An earlier version allowed this slot, so a saved ghast can still have a shield there.
        ghast.setAttached(GhastShields.MOUNTS,
                ShieldMounts.EMPTY.with(ShieldSide.MOUTH_SLOT, new ItemStack(Items.SHIELD)));
        test.runAfterDelay(2, () -> {
            test.assertTrue(GhastShields.mounts(ghast).get(ShieldSide.MOUTH_SLOT).isEmpty(),
                    "The mouth's shield should be removed");
            long dropped = test.getEntities(EntityTypes.ITEM).stream()
                    .filter(item -> item.getItem().is(Items.SHIELD)).count();
            test.assertTrue(dropped == 1, "The mouth's shield should drop, found " + dropped);
            test.succeed();
        });
    }

    @GameTest
    public void mountedShieldsDropOnDeath(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        for (int slot = 0; slot < ShieldSide.SLOTS; slot += 4) {
            GhastShields.setShield(ghast, slot, new ItemStack(Items.SHIELD));
        }
        ghast.kill(test.getLevel());
        test.runAfterDelay(1, () -> {
            int dropped = test.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem)
                    .filter(stack -> stack.is(Items.SHIELD)).mapToInt(ItemStack::getCount).sum();
            test.assertTrue(dropped == 3, "Expected 3 dropped shields, found " + dropped);
            test.succeed();
        });
    }
}
