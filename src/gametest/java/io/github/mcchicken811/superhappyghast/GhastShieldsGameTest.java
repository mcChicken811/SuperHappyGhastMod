package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.armor.HappyGhastInventoryMenu;
import io.github.mcchicken811.superhappyghast.shield.GhastShields;
import io.github.mcchicken811.superhappyghast.shield.ShieldBlock;
import io.github.mcchicken811.superhappyghast.shield.ShieldGuard;
import io.github.mcchicken811.superhappyghast.shield.ShieldMounts;
import io.github.mcchicken811.superhappyghast.shield.ShieldSide;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
        Player pilot = MockPlayers.survival(test);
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
        Player passenger = MockPlayers.survival(test);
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

    /** A mob without goals, at a place seen from the ghast, whose left is +x and face +z. */
    private static Zombie zombieAt(GameTestHelper test, HappyGhast ghast, double left, double up, double forward) {
        Zombie zombie = test.spawnWithNoFreeWill(EntityTypes.ZOMBIE, 3, 1, 6);
        zombie.snapTo(ghast.getX() + left, ghast.getY() + up, ghast.getZ() + forward, 180.0F, 0.0F);
        return zombie;
    }

    private static boolean hits(GameTestHelper test, Zombie zombie, HappyGhast ghast) {
        float health = ghast.getHealth();
        boolean hurt = zombie.doHurtTarget(test.getLevel(), ghast);
        test.assertTrue(hurt == ghast.getHealth() < health, "The attack and the ghast's health should agree");
        return hurt;
    }

    @GameTest
    public void raisedShieldBlocksMeleeAndWears(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = pilot(test, ghast);
        GhastShields.setShield(ghast, FRONT_LEFT, new ItemStack(Items.SHIELD));
        raiseNow(test, ghast, pilot);
        test.runAfterDelay(ShieldGuard.RAISE_TICKS + 1, () -> {
            test.assertFalse(hits(test, zombieAt(test, ghast, LEFT_THIRD, 0.0, 2.5), ghast), "The shield should block");
            // A zombie deals 3, so the shield wears by 1 + 3, as a player's does.
            int wear = GhastShields.mounts(ghast).get(FRONT_LEFT).getDamageValue();
            test.assertTrue(wear == 4, "Shield should wear by 4, wore " + wear);
            test.assertTrue(GhastShields.guard(ghast).blockedSlot() == FRONT_LEFT, "Recoil should be recorded");
            test.assertTrue(GhastShields.health(ghast).at(test.getLevel().getGameTime()) == 1.0,
                    "A plain hit should take no shield health");
            test.assertTrue(ghast.getUseItem().isEmpty() && !ghast.isBlocking() && ghast.getYHeadRot() == ghast.yHeadRot,
                    "The ghast should only count as blocking during an attack");
            test.runAfterDelay(ShieldGuard.COOLDOWN_TICKS, () -> {
                test.assertTrue(hits(test, zombieAt(test, ghast, 0.0, 0.0, -2.5), ghast), "Nothing covers the back");
                test.succeed();
            });
        });
    }

    @GameTest
    public void shieldsCoverEverySideOfATurnedGhast(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = pilot(test, ghast);
        for (int index = 0; index < ShieldSide.MOUNTABLE; index++) {
            GhastShields.setShield(ghast, ShieldSide.mountableSlot(index), new ItemStack(Items.SHIELD));
        }
        raiseNow(test, ghast, pilot);
        test.runAfterDelay(ShieldGuard.RAISE_TICKS + 1, () -> {
            for (float yaw : new float[] {0.0F, 45.0F, 110.0F}) {
                ghast.setYRot(yaw);
                ghast.yBodyRot = yaw;
                for (int degrees = 0; degrees < 360; degrees += 15) {
                    // Just outside the upright hit box.
                    double x = Math.cos(Math.toRadians(degrees));
                    double z = Math.sin(Math.toRadians(degrees));
                    double out = 2.3 / Math.max(Math.abs(x), Math.abs(z));
                    Zombie zombie = zombieAt(test, ghast, x * out, 0.0, z * out);
                    DamageSource source = test.getLevel().damageSources().mobAttack(zombie);
                    ShieldBlock block = GhastShields.facing(ghast, source);
                    Vec3 from = GhastFrame.toLocal(ghast, zombie.position());
                    boolean mouth = from.z > Math.abs(from.x) && Math.abs(from.x) < 0.67;
                    test.assertTrue(block != null || mouth, "No shield at " + degrees + " degrees of a ghast at " + yaw);
                    if (block != null) {
                        // Vanilla's own check of the angle agrees.
                        ghast.setAttached(GhastShields.GUARD, new ShieldGuard(true, 0L, 0L, -1));
                        test.assertTrue(ghast.applyItemBlocking(test.getLevel(), source, 3.0F).isPresent(),
                                "Vanilla refused the block at " + degrees + " degrees of a ghast at " + yaw);
                        ghast.setAttached(GhastShields.GUARD, new ShieldGuard(true, 0L, 0L, -1));
                    }
                    zombie.discard();
                }
            }
            test.succeed();
        });
    }

    @GameTest
    public void vanillaDecidesWhatAShieldBlocks(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = pilot(test, ghast);
        GhastShields.setShield(ghast, FRONT_LEFT, new ItemStack(Items.SHIELD));
        raiseNow(test, ghast, pilot);
        test.runAfterDelay(ShieldGuard.RAISE_TICKS + 1, () -> {
            DamageSources sources = test.getLevel().damageSources();
            Zombie front = zombieAt(test, ghast, LEFT_THIRD, 0.0, 4.0);
            test.assertFalse(ghast.hurtServer(test.getLevel(), sources.explosion(front, front), 8.0F),
                    "An explosion in front should be blocked");
            int worn = GhastShields.mounts(ghast).get(FRONT_LEFT).getDamageValue();
            test.assertTrue(worn == 9, "An explosion of 8 should wear the shield by 9, not " + worn);
            test.runAfterDelay(ShieldGuard.COOLDOWN_TICKS, () -> {
                test.assertTrue(ghast.hurtServer(test.getLevel(), sources.indirectMagic(front, front), 1.0F),
                        "Magic goes through shields");
                test.assertTrue(GhastShields.mounts(ghast).get(FRONT_LEFT).getDamageValue() == worn,
                        "What goes through shouldn't wear the shield");
                test.succeed();
            });
        });
    }

    @GameTest(maxTicks = 60)
    public void attackersPastTheShieldsHit(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = pilot(test, ghast);
        for (int index = 0; index < ShieldSide.MOUNTABLE; index++) {
            GhastShields.setShield(ghast, ShieldSide.mountableSlot(index), new ItemStack(Items.SHIELD));
        }
        raiseNow(test, ghast, pilot);
        test.runAfterDelay(ShieldGuard.RAISE_TICKS + 1, () -> {
            test.assertTrue(hits(test, zombieAt(test, ghast, LEFT_THIRD, 0.0, 1.5), ghast), "It is inside the ghast");
            test.runAfterDelay(20, () -> {
                test.assertTrue(hits(test, zombieAt(test, ghast, -LEFT_THIRD, 4.0, 1.0), ghast), "It is on top");
                test.assertTrue(GhastShields.facing(ghast, test.getLevel().damageSources().mobAttack(
                        zombieAt(test, ghast, 0.0, 0.0, 2.5))) == null, "Nothing covers the mouth");
                test.succeed();
            });
        });
    }

    @GameTest(maxTicks = 300)
    public void axesBreakTheShieldsUntilTheyRecover(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = pilot(test, ghast);
        GhastShields.setShield(ghast, FRONT_LEFT, new ItemStack(Items.SHIELD));
        raiseNow(test, ghast, pilot);
        Zombie zombie = zombieAt(test, ghast, LEFT_THIRD, 0.0, 2.5);
        zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
        for (int strike = 1; strike <= 5; strike++) {
            int now = strike;
            test.runAfterDelay(strike * 10L, () -> {
                long time = test.getLevel().getGameTime();
                test.assertFalse(hits(test, zombie, ghast), "Strike " + now + " should be blocked");
                double left = GhastShields.health(ghast).at(time);
                test.assertTrue(Math.abs(left - (1.0 - now / 5.0)) < 1.0E-6, "After strike " + now + ": " + left);
                test.assertTrue(GhastShields.guard(ghast).raised() == now < 5, "Only the fifth should break the shields");
            });
        }
        test.runAfterDelay(60L, () -> {
            test.assertTrue(hits(test, zombie, ghast), "Broken shields shouldn't block");
            GhastShields.request(pilot, false);
            GhastShields.request(pilot, true);
            test.assertFalse(GhastShields.guard(ghast).raised(), "Broken shields shouldn't go up");
        });
        // Vanilla's 5 seconds after the fifth strike. The pilot still holds the key.
        test.runAfterDelay(145L, () ->
                test.assertFalse(GhastShields.guard(ghast).raised(), "The shields are back too soon"));
        test.runAfterDelay(160L, () -> {
            test.assertTrue(GhastShields.guard(ghast).raised(), "The shields should go up again by themselves");
            test.assertTrue(GhastShields.health(ghast).at(test.getLevel().getGameTime()) == 1.0, "They should be whole");
            test.assertFalse(hits(test, zombie, ghast), "They should block again");
            test.succeed();
        });
    }

    @GameTest
    public void aPlayersAxeTakesShieldHealth(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = pilot(test, ghast);
        GhastShields.setShield(ghast, FRONT_LEFT, new ItemStack(Items.SHIELD));
        raiseNow(test, ghast, pilot);
        Player attacker = MockPlayers.survival(test);
        attacker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_AXE));
        attacker.snapTo(ghast.getX() + LEFT_THIRD, ghast.getY(), ghast.getZ() + 2.5, 180.0F, 0.0F);
        test.runAfterDelay(ShieldGuard.RAISE_TICKS + 1, () -> {
            float health = ghast.getHealth();
            attacker.attack(ghast);
            test.assertTrue(ghast.getHealth() == health, "The shield should block the axe");
            double left = GhastShields.health(ghast).at(test.getLevel().getGameTime());
            test.assertTrue(Math.abs(left - 0.8) < 1.0E-6, "An axe should take a fifth, leaving " + left);
            test.succeed();
        });
    }

    @GameTest(maxTicks = 60)
    public void mobsAreKeptOutOfTheBody(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        pilot(test, ghast);
        Zombie inside = zombieAt(test, ghast, 0.4, 0.0, 1.2);
        // Walks at the ghast's left side all the time.
        Zombie walking = zombieAt(test, ghast, 2.6, 0.0, 0.0);
        Zombie onTop = zombieAt(test, ghast, 0.5, 3.8, -0.5);
        test.onEachTick(() -> {
            walking.setDeltaMovement(walking.getDeltaMovement().add(-0.1, 0.0, 0.0));
            test.assertTrue(walking.getX() - ghast.getX() > 1.9, "The zombie walked in");
        });
        Vec3 before = onTop.position();
        test.runAfterDelay(1, () -> test.assertTrue(Math.abs(onTop.getX() - before.x) < 0.1
                && Math.abs(onTop.getZ() - before.z) < 0.1, "Someone on top shouldn't be thrown off"));
        test.runAfterDelay(30, () -> {
            Vec3 at = inside.position().subtract(ghast.position());
            test.assertTrue(Math.max(Math.abs(at.x), Math.abs(at.z)) > 2.0, "The zombie is still inside, at " + at);
            test.assertTrue(at.length() < 6.0, "The zombie was thrown away, to " + at);
            test.succeed();
        });
    }
}
