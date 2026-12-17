package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.form.GhastAttachments;
import io.github.mcchicken811.superhappyghast.form.GhastFeeding;
import io.github.mcchicken811.superhappyghast.form.GhastForm;
import io.github.mcchicken811.superhappyghast.form.GhastFormState;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import io.github.mcchicken811.superhappyghast.sleep.GhastSleep;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** Sleeping Happy Ghasts: their food, holding still, waking and saving. */
public class GhastSleepGameTest {
    private static HappyGhast ghast(GameTestHelper test) {
        HappyGhast ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 3, 2, 2);
        ghast.setYRot(0.0F);
        ghast.yBodyRot = 0.0F;
        ghast.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
        return ghast;
    }

    private static Player holding(GameTestHelper test, ItemStack stack) {
        Player player = MockPlayers.survival(test);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    private static boolean eats(HappyGhast ghast, Player player) {
        return GhastFeeding.tryFeed(player, ghast, InteractionHand.MAIN_HAND) != InteractionResult.PASS;
    }

    private static void become(HappyGhast ghast, GhastForm form) {
        ghast.setAttached(GhastAttachments.FORM,
                new GhastFormState(form, form, 0, form, GhastFormState.NOT_TRANSFORMING));
    }

    // A player 4 blocks out from one side of the ghast, looking at it, so boarding takes that side's seat.
    private static Player beside(GameTestHelper test, HappyGhast ghast, int seat) {
        Vec3 out = seat == SeatChoice.FRONT ? new Vec3(0, 0, 4) : new Vec3(0, 0, -4);
        Player player = MockPlayers.survival(test);
        Vec3 feet = ghast.getBoundingBox().getCenter().add(out).subtract(0, player.getEyeHeight(), 0);
        player.snapTo(feet.x, feet.y, feet.z, seat == SeatChoice.FRONT ? 180.0F : 0.0F, 0.0F);
        return player;
    }

    @GameTest(maxTicks = 200)
    public void eachSnowballAddsAMinuteAndTheGhastHoldsStill(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player player = holding(test, new ItemStack(Items.SNOWBALL, 4));
        test.assertTrue(eats(ghast, player) && eats(ghast, player), "The ghast should eat two snowballs");
        test.assertTrue(GhastSleep.ticksLeft(ghast) == 2 * GhastSleep.TICKS_PER_FEED,
                "Two snowballs should be two minutes, not " + GhastSleep.ticksLeft(ghast));
        test.assertTrue(GhastSleep.isAsleep(ghast) && player.getMainHandItem().getCount() == 2,
                "The ghast should sleep, and two snowballs be used");
        test.runAfterDelay(2, () -> {
            test.assertTrue(ghast.isOnStillTimeout(), "A sleeping ghast should hold still, as vanilla does");
            test.assertTrue(GhastSleep.ticksLeft(ghast) < 2 * GhastSleep.TICKS_PER_FEED, "Sleep should count down");
            // Let the rest of the sleep pass.
            while (GhastSleep.ticksLeft(ghast) > 0) {
                GhastSleep.tick(ghast);
            }
            test.assertFalse(GhastSleep.isAsleep(ghast), "The ghast should wake when its time is up");
        });
        // Vanilla waits out its own short timeout, and a minute after loading, before the ghast moves again.
        test.runAfterDelay(90, () -> {
            test.assertFalse(ghast.isOnStillTimeout(), "An awake ghast should be free to float off");
            test.succeed();
        });
    }

    @GameTest
    public void eachFormSleepsOnItsOwnFood(GameTestHelper test) {
        Item[] sleepFood = {Items.SNOWBALL, Items.BONE, Items.END_STONE};
        GhastForm[] forms = {GhastForm.NORMAL, GhastForm.BONE, GhastForm.DRAGON};
        for (int i = 0; i < forms.length; i++) {
            HappyGhast ghast = ghast(test);
            become(ghast, forms[i]);
            for (int j = 0; j < sleepFood.length; j++) {
                if (j == i) {
                    continue;
                }
                Player other = holding(test, new ItemStack(sleepFood[j], 3));
                test.assertFalse(eats(ghast, other), forms[i] + " should refuse " + sleepFood[j]);
                test.assertTrue(other.getMainHandItem().getCount() == 3, "Refused food must not be used up");
            }
            test.assertFalse(GhastSleep.isAsleep(ghast), forms[i] + " should still be awake");
            test.assertTrue(eats(ghast, holding(test, new ItemStack(sleepFood[i]))),
                    forms[i] + " should eat " + sleepFood[i]);
            test.assertTrue(GhastSleep.ticksLeft(ghast) == GhastSleep.TICKS_PER_FEED,
                    sleepFood[i] + " should make " + forms[i] + " sleep a minute");
        }
        test.succeed();
    }

    @GameTest
    public void aPilotWakesTheGhastButPassengersDoNot(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        eats(ghast, holding(test, new ItemStack(Items.SNOWBALL)));
        Player passenger = beside(test, ghast, SeatChoice.BACK);
        test.assertTrue(GhastSeats.board(ghast, passenger), "The passenger could not board");
        test.assertTrue(GhastSleep.isAsleep(ghast), "A passenger at the back should not wake the ghast");

        Player pilot = beside(test, ghast, SeatChoice.FRONT);
        test.assertTrue(GhastSeats.board(ghast, pilot) && GhastSeats.seatOf(ghast, pilot) == SeatChoice.FRONT,
                "The pilot could not take the front seat");
        test.assertTrue(GhastSleep.ticksLeft(ghast) == 0, "The pilot should wake the ghast and reset its sleep");
        test.assertFalse(ghast.isOnStillTimeout(), "The pilot should be able to steer at once");

        // With a pilot aboard, a snowball only heals.
        ghast.setHealth(ghast.getMaxHealth() - 5.0F);
        float health = ghast.getHealth();
        test.assertTrue(eats(ghast, holding(test, new ItemStack(Items.SNOWBALL))), "The ghast should still eat");
        test.assertTrue(ghast.getHealth() > health && GhastSleep.ticksLeft(ghast) == 0,
                "A ghast with a pilot should heal and stay awake");

        pilot.stopRiding();
        test.assertTrue(eats(ghast, holding(test, new ItemStack(Items.SNOWBALL))), "The ghast should eat");
        test.assertTrue(GhastSleep.isAsleep(ghast), "Without its pilot, the ghast should sleep again");
        test.succeed();
    }

    @GameTest
    public void sleepIsSavedWithTheGhast(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player player = holding(test, new ItemStack(Items.SNOWBALL, 3));
        eats(ghast, player);
        eats(ghast, player);
        eats(ghast, player);
        int left = GhastSleep.ticksLeft(ghast);
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
                test.getLevel().registryAccess());
        ghast.saveWithoutId(output);
        HappyGhast loaded = ghast(test);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, test.getLevel().registryAccess(),
                output.buildResult()));
        test.assertTrue(GhastSleep.ticksLeft(loaded) == left, "The loaded ghast should sleep " + left
                + " more ticks, not " + GhastSleep.ticksLeft(loaded));
        test.succeed();
    }
}
