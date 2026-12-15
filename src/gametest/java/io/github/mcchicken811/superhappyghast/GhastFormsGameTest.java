package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.form.GhastAttachments;
import io.github.mcchicken811.superhappyghast.form.GhastFeeding;
import io.github.mcchicken811.superhappyghast.form.GhastForm;
import io.github.mcchicken811.superhappyghast.form.GhastFormState;
import io.github.mcchicken811.superhappyghast.form.RideHistory;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class GhastFormsGameTest {
    private static HappyGhast ghast(GameTestHelper test) {
        HappyGhast ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 3, 2, 2);
        ghast.setYRot(0);
        ghast.yBodyRot = 0;
        return ghast;
    }

    private static Player holding(GameTestHelper test, ItemStack stack) {
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    private static void feed(GameTestHelper test, Player player, HappyGhast ghast, int times) {
        for (int i = 0; i < times; i++) {
            test.assertTrue(GhastFeeding.tryFeed(player, ghast, InteractionHand.MAIN_HAND) != InteractionResult.PASS,
                    "The ghast refused feed " + (i + 1));
        }
    }

    @GameTest(maxTicks = 200)
    public void sixtyFourBoneBlocksMakeABoneGhast(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player player = holding(test, new ItemStack(Items.BONE_BLOCK, 64));
        feed(test, player, ghast, GhastFormState.FEEDS_TO_TRANSFORM - 1);
        GhastFormState almost = GhastAttachments.form(ghast);
        test.assertTrue(almost.streak() == 63 && !almost.transforming(), "Expected 63 in a row, got " + almost);
        feed(test, player, ghast, 1);
        test.assertTrue(player.getMainHandItem().isEmpty(), "All 64 bone blocks should be eaten");
        test.assertTrue(GhastAttachments.form(ghast).transforming(), "The 64th bone block should start the change");
        test.assertTrue(GhastFeeding.tryFeed(holding(test, new ItemStack(Items.DRAGON_BREATH)), ghast,
                InteractionHand.MAIN_HAND) == InteractionResult.PASS, "No feeding while transforming");
        test.succeedWhen(() -> {
            GhastFormState state = GhastAttachments.form(ghast);
            test.assertTrue(state.form() == GhastForm.BONE && !state.transforming(), "Still changing: " + state);
        });
    }

    @GameTest
    public void otherFoodRestartsTheStreak(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        feed(test, holding(test, new ItemStack(Items.BONE_BLOCK, 64)), ghast, 10);
        Player breath = holding(test, new ItemStack(Items.DRAGON_BREATH, 2));
        feed(test, breath, ghast, 1);
        GhastFormState state = GhastAttachments.form(ghast);
        test.assertTrue(state.streakForm() == GhastForm.DRAGON && state.streak() == 1, "Expected a new streak: " + state);
        test.assertTrue(breath.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "Dragon's breath should leave a bottle");

        ghast.setHealth(ghast.getMaxHealth() - 5.0F);
        float health = ghast.getHealth();
        feed(test, holding(test, new ItemStack(Items.SNOWBALL)), ghast, 1);
        test.assertTrue(GhastAttachments.form(ghast).streak() == 0, "A snowball should break the streak");
        test.assertTrue(ghast.getHealth() > health, "A snowball should heal");
        test.succeed();
    }

    @GameTest
    public void refusesFoodForItsOwnFormAndNonFood(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player snow = holding(test, new ItemStack(Items.SNOW_BLOCK, 3));
        test.assertTrue(GhastFeeding.tryFeed(snow, ghast, InteractionHand.MAIN_HAND) == InteractionResult.PASS,
                "A normal ghast should refuse snow blocks");
        test.assertTrue(snow.getMainHandItem().getCount() == 3, "Refused food must not be used up");
        test.assertTrue(GhastFeeding.tryFeed(holding(test, new ItemStack(Items.STONE)), ghast,
                InteractionHand.MAIN_HAND) == InteractionResult.PASS, "Stone is not food");
        test.succeed();
    }

    @GameTest
    public void feedingFromOutsideNeedsAClickOnTheMouth(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Vec3 mouth = HappyGhastMouth.worldPosition(ghast);
        test.assertTrue(GhastFeeding.isAtMouth(ghast, mouth.add(0.5, 0.3, 0)), "A click near the mouth should count");
        test.assertFalse(GhastFeeding.isAtMouth(ghast, mouth.add(0, 2.0, 0)), "A click on the forehead should not");
        test.succeed();
    }

    @GameTest
    public void transformationTurnCarriesTheMouth(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        long now = test.getLevel().getGameTime();
        // Halfway through the change the body has turned 180 degrees, so the mouth faces backward.
        ghast.setAttached(GhastAttachments.FORM, new GhastFormState(GhastForm.NORMAL, GhastForm.NORMAL, 0,
                GhastForm.BONE, now - GhastFormState.TRANSFORM_TICKS / 2));
        Vec3 expected = ghast.position().add(0, 0.879, -2.0);
        test.assertTrue(HappyGhastMouth.worldPosition(ghast).distanceTo(expected) < 1.0E-3,
                "Mouth should follow the turn, got " + HappyGhastMouth.worldPosition(ghast));
        test.succeed();
    }

    @GameTest
    public void boneGhastFiresSoulFireballs(GameTestHelper test) {
        Player pilot = test.makeMockPlayer(GameType.SURVIVAL);
        HappyGhast ghast = ghast(test);
        ghast.setAttached(GhastAttachments.FORM, new GhastFormState(GhastForm.BONE, GhastForm.BONE, 0,
                GhastForm.BONE, GhastFormState.NOT_TRANSFORMING));
        test.assertTrue(pilot.startRiding(ghast, true, false), "Pilot could not mount");
        GhastFireballs.fire(pilot, 1.0F, 0.0);
        var shots = test.getEntities(SuperHappyGhastEntities.SOUL_FIREBALL);
        test.assertTrue(shots.size() == 1 && shots.getFirst().size() == GhastFireballs.STRONGEST.size(),
                "Expected one full-size soul fireball");
        float damage = shots.getFirst().strength().impactDamage();
        test.assertTrue(damage == GhastFireballs.STRONGEST.impactDamage() * SoulFireball.DAMAGE_MULTIPLIER,
                "Soul fireballs should hit harder, got " + damage);
        test.succeed();
    }

    @GameTest(maxTicks = 100)
    public void soulFireballLeavesSoulFireOnSoulSand(GameTestHelper test) {
        Player pilot = test.makeMockPlayer(GameType.SURVIVAL);
        HappyGhast ghast = ghast(test);
        ghast.setAttached(GhastAttachments.FORM, new GhastFormState(GhastForm.BONE, GhastForm.BONE, 0,
                GhastForm.BONE, GhastFormState.NOT_TRANSFORMING));
        test.assertTrue(pilot.startRiding(ghast, true, false), "Pilot could not mount");
        pilot.setXRot(60); // Down at the floor in front of the ghast.
        GhastFireballs.fire(pilot, 1.0F, 0.0);
        test.succeedWhen(() -> {
            test.assertTrue(test.getEntities(SuperHappyGhastEntities.SOUL_FIREBALL).isEmpty(), "Not hit yet");
            int soulFires = 0;
            BlockPos centre = ghast.blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-8, -4, -2), centre.offset(8, 4, 12))) {
                BlockState state = test.getLevel().getBlockState(pos);
                test.assertFalse(state.is(Blocks.FIRE), "Found regular fire at " + pos);
                if (state.is(Blocks.SOUL_FIRE)) {
                    soulFires++;
                    test.assertTrue(test.getLevel().getBlockState(pos.below()).is(Blocks.SOUL_SAND)
                            || test.getLevel().getBlockState(pos.below()).is(Blocks.SOUL_SOIL),
                            "Soul fire at " + pos + " should stand on soul sand");
                }
            }
            test.assertTrue(soulFires > 0, "The impact should leave soul fire");
        });
    }

    @GameTest(maxTicks = 100)
    public void dragonGhastLeavesDragonsBreath(GameTestHelper test) {
        Player pilot = test.makeMockPlayer(GameType.SURVIVAL);
        HappyGhast ghast = ghast(test);
        ghast.setAttached(GhastAttachments.FORM, new GhastFormState(GhastForm.DRAGON, GhastForm.DRAGON, 0,
                GhastForm.DRAGON, GhastFormState.NOT_TRANSFORMING));
        test.assertTrue(pilot.startRiding(ghast, true, false), "Pilot could not mount");
        pilot.setXRot(60); // Down at the floor in front of the ghast.
        GhastFireballs.fire(pilot, 1.0F, 0.0);
        test.assertTrue(test.getEntities(SuperHappyGhastEntities.CHARGED_DRAGON_FIREBALL).size() == 1,
                "Expected one dragon fireball");
        test.succeedWhen(() -> {
            var clouds = test.getEntities(EntityTypes.AREA_EFFECT_CLOUD);
            test.assertTrue(clouds.size() == 1, "Expected a lingering cloud");
            AreaEffectCloud cloud = clouds.getFirst();
            test.assertTrue(cloud.getParticle().getType() == ParticleTypes.DRAGON_BREATH,
                    "The cloud should be dragon's breath");
            test.assertTrue(cloud.getRadius() >= 3.0F * GhastFireballs.STRONGEST.size() - 0.1F,
                    "A full charge should spread a wide cloud, radius " + cloud.getRadius());
        });
    }

    @GameTest
    public void followsTheLongestRecentRiderHoldingFood(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player regular = holding(test, new ItemStack(Items.SNOWBALL));
        Player stranger = holding(test, new ItemStack(Items.SNOWBALL));
        Player emptyHanded = test.makeMockPlayer(GameType.SURVIVAL);
        regular.snapTo(ghast.getX() + 8, ghast.getY(), ghast.getZ());
        stranger.snapTo(ghast.getX() + 3, ghast.getY(), ghast.getZ());
        emptyHanded.snapTo(ghast.getX() + 1, ghast.getY(), ghast.getZ());
        long now = test.getLevel().getGameTime();
        RideHistory history = ghast.getAttachedOrCreate(GhastAttachments.RIDE_HISTORY);
        // The stranger rode long ago, outside the window. The regular rode a little, recently.
        for (int i = 0; i < 500; i++) {
            history.record(stranger.getUUID(), now - 30L * RideHistory.TICKS_PER_MINUTE);
        }
        for (int i = 0; i < 20; i++) {
            history.record(regular.getUUID(), now);
        }
        var players = java.util.List.of(regular, stranger, emptyHanded);
        test.assertTrue(GhastFeeding.favouriteFoodHolder(ghast, 16.0, players) == regular,
                "Expected the recent rider over the nearer stranger");
        regular.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        test.assertTrue(GhastFeeding.favouriteFoodHolder(ghast, 16.0, players) == stranger,
                "Without the regular's food, follow the nearest food holder");
        test.succeed();
    }

    @GameTest(maxTicks = 100)
    public void ridingCountsTowardRideHistory(GameTestHelper test) {
        Player pilot = test.makeMockPlayer(GameType.SURVIVAL);
        HappyGhast ghast = ghast(test);
        test.assertTrue(pilot.startRiding(ghast, true, false), "Pilot could not mount");
        test.succeedWhen(() -> {
            RideHistory history = ghast.getAttached(GhastAttachments.RIDE_HISTORY);
            test.assertTrue(history != null
                    && history.recentTicks(pilot.getUUID(), test.getLevel().getGameTime()) >= 20,
                    "Riding time has not been recorded yet");
        });
    }
}
