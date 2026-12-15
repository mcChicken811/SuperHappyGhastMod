package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckCollision;
import io.github.mcchicken811.superhappyghast.deck.DeckGrid;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/** How solid the blocks on a Happy Ghast are: to entities, to projectiles, and to the world the ghast flies through. */
public final class GhastDeckCollisionGameTest {
    private static final double TOP = DeckGrid.TOP;
    private static final double CLOSE = 1.0E-6;

    private static HappyGhast ghast(GameTestHelper test, float yaw) {
        HappyGhast ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 3, 1, 3);
        ghast.setYRot(yaw);
        ghast.yBodyRot = yaw;
        ghast.yHeadRot = yaw;
        ghast.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
        return ghast;
    }

    private static void put(GameTestHelper test, HappyGhast ghast, int x, int y, int z, BlockState state) {
        test.assertTrue(test.getLevel().setBlockAndUpdate(new DeckRegion(ghast).anchor(new BlockPos(x, y, z)), state),
                "Could not put " + state);
    }

    private static void put(GameTestHelper test, HappyGhast ghast, int x, int y, int z, Block block) {
        put(test, ghast, x, y, z, block.defaultBlockState());
    }

    /** A pig, 0.9 blocks wide, with its feet at a point in the ghast's frame. */
    private static Pig pig(GameTestHelper test, HappyGhast ghast, double x, double y, double z) {
        Pig pig = test.spawnWithNoFreeWill(EntityTypes.PIG, 3, 1, 3);
        Vec3 at = GhastFrame.toWorld(ghast, new Vec3(x, y, z));
        pig.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return pig;
    }

    /** Walks in the ghast's frame with gravity. */
    private static Vec3 walk(HappyGhast ghast, Entity entity, double x, double z, int steps) {
        Vec3 from = GhastFrame.toWorld(ghast, Vec3.ZERO);
        Vec3 step = GhastFrame.toWorld(ghast, new Vec3(x, 0.0, z)).subtract(from);
        for (int i = 0; i < steps; i++) {
            entity.move(MoverType.SELF, new Vec3(step.x, -0.08, step.z));
        }
        return GhastFrame.toLocal(ghast, entity.position());
    }

    private static void near(GameTestHelper test, double actual, double expected, double tolerance, String what) {
        test.assertTrue(Math.abs(actual - expected) <= tolerance, what + ": expected " + expected + ", got " + actual);
    }

    @GameTest
    public void entitiesStandOnBlocks(GameTestHelper test) {
        HappyGhast ghast = ghast(test, 90.0F);
        put(test, ghast, 0, 0, 0, Blocks.SLIME_BLOCK);
        put(test, ghast, 3, -2, 0, Blocks.STONE_SLAB);
        Pig pig = pig(test, ghast, 0.5, TOP + 2.0, 0.5);
        pig.move(MoverType.SELF, new Vec3(0.0, -5.0, 0.0));
        near(test, GhastFrame.toLocal(ghast, pig.position()).y, TOP + 1.0, CLOSE, "Height on a block");
        test.assertTrue(pig.onGround(), "The pig should stand on the block");
        test.assertTrue(test.getLevel().getBlockState(pig.getOnPos()).is(Blocks.SLIME_BLOCK)
                && test.getLevel().getBlockState(pig.getOnPosLegacy()).is(Blocks.SLIME_BLOCK)
                && test.getLevel().getBlockState(pig.getBlockPosBelowThatAffectsMyMovement()).is(Blocks.SLIME_BLOCK),
                "The pig should know that it stands on slime, not " + pig.getOnPos());
        // A slab past the edge, beside the body.
        Pig beside = pig(test, ghast, 3.5, 4.0, 0.5);
        beside.move(MoverType.SELF, new Vec3(0.0, -4.0, 0.0));
        near(test, GhastFrame.toLocal(ghast, beside.position()).y, TOP - 1.5, CLOSE, "Height on a hanging slab");
        // Free space is known, too.
        AABB inBlock = AABB.ofSize(new DeckRegion(ghast).centre(new DeckRegion(ghast).anchor(BlockPos.ZERO)), 0.5, 0.5, 0.5);
        test.assertFalse(test.getLevel().noCollision(pig, inBlock), "The block's space shouldn't be free");
        test.assertFalse(test.getLevel().noCollision(inBlock), "The block's space shouldn't be free for anything");
        test.assertTrue(test.getLevel().noCollision(pig, inBlock.move(0.0, 2.0, 0.0)), "The air above should be free");
        test.succeed();
    }

    @GameTest
    public void wallsStopAndStairsLift(GameTestHelper test) {
        HappyGhast ghast = ghast(test, 180.0F);
        // A floor with a slab, stairs and a wall in a row toward the ghast's face.
        for (int z = -2; z <= 1; z++) {
            put(test, ghast, 0, 0, z, Blocks.STONE);
        }
        put(test, ghast, 0, 1, -1, Blocks.STONE_SLAB);
        put(test, ghast, 0, 1, 0, Blocks.STONE);
        put(test, ghast, 0, 2, 1, Blocks.STONE);
        put(test, ghast, 0, 3, 1, Blocks.STONE);
        Pig pig = pig(test, ghast, 0.5, TOP + 1.0, -1.5);
        Vec3 slab = walk(ghast, pig, 0.0, 0.1, 6);
        near(test, slab.y, TOP + 1.5, CLOSE, "Height on the slab");
        Vec3 wall = walk(ghast, pig, 0.0, 0.1, 30);
        near(test, wall.y, TOP + 2.0, CLOSE, "Height on the stone");
        near(test, wall.z, 1.0 - 0.45, CLOSE, "Place before the wall");
        test.assertTrue(pig.horizontalCollision, "The wall should stop the pig");

        // The ghast's back itself is only solid while it holds still, so there is a floor here too.
        put(test, ghast, -2, 0, 1, Blocks.STONE);
        put(test, ghast, -2, 0, 0, Blocks.STONE);
        put(test, ghast, -2, 1, 0, Blocks.OAK_STAIRS.defaultBlockState());
        Vec3 stairs = walk(ghast, pig(test, ghast, -1.5, TOP + 1.0, 1.5), 0.0, -0.1, 14);
        near(test, stairs.y, TOP + 2.0, CLOSE, "Height on the stairs");
        test.succeed();
    }

    @GameTest
    public void turnedWallsFollowTheGhast(GameTestHelper test) {
        for (float yaw : new float[] {37.0F, 45.0F, -100.0F}) {
            HappyGhast ghast = ghast(test, yaw);
            for (int x = -2; x <= 1; x++) {
                for (int z = -2; z <= 1; z++) {
                    put(test, ghast, x, 0, z, Blocks.STONE);
                }
                put(test, ghast, x, 1, 1, Blocks.STONE);
                put(test, ghast, x, 2, 1, Blocks.STONE);
            }
            Vec3 reached = walk(ghast, pig(test, ghast, 0.0, TOP + 1.0, -1.0), 0.0, 0.1, 40);
            near(test, reached.y, TOP + 1.0, CLOSE, "Height at yaw " + yaw);
            // A turned pig would touch at 0.55, and an upright one's corner at 0.36.
            test.assertTrue(reached.z > 0.25 && reached.z < 0.65, "Before the wall at yaw " + yaw + ": " + reached.z);
            // Someone inside a wall can leave it either way.
            for (double way : new double[] {0.1, -0.1}) {
                double left = walk(ghast, pig(test, ghast, 0.0, TOP + 1.0, 1.5), 0.0, way, 20).z;
                test.assertTrue(Math.abs(left - 1.5) > 0.9, "Stuck in a wall at yaw " + yaw + ": " + left);
            }
            ghast.discard();
        }
        test.succeed();
    }

    @GameTest(maxTicks = 80)
    public void mobsLandAndBlocksActOnThem(GameTestHelper test) {
        HappyGhast ghast = ghast(test, 0.0F);
        put(test, ghast, -2, 0, -2, Blocks.STONE);
        put(test, ghast, -2, 1, -2, Blocks.STONE_PRESSURE_PLATE);
        put(test, ghast, 1, 0, 1, Blocks.MAGMA_BLOCK);
        put(test, ghast, 1, 0, -2, Blocks.SAND);
        put(test, ghast, 1, 1, -2, Blocks.CACTUS);
        Pig plate = fallingPig(test, ghast, -1.5, TOP + 2.0, -1.5);
        Pig magma = fallingPig(test, ghast, 1.5, TOP + 2.0, 1.5);
        Pig cactus = fallingPig(test, ghast, 1.5, TOP + 3.0, -1.5);
        test.succeedWhen(() -> {
            test.assertTrue(plate.onGround() && Math.abs(plate.getY() - ghast.getY() - TOP - 1.0) < CLOSE,
                    "The pig should land on the stone, not at " + (plate.getY() - ghast.getY()));
            test.assertTrue(DeckBlocks.of(ghast).stateAt(new BlockPos(-2, 1, -2))
                    .getValue(BlockStateProperties.POWERED), "The plate should notice the pig");
            test.assertTrue(magma.getHealth() < magma.getMaxHealth(), "Magma should hurt");
            test.assertTrue(cactus.getHealth() < cactus.getMaxHealth(), "Cactus should hurt");
        });
    }

    private static Pig fallingPig(GameTestHelper test, HappyGhast ghast, double x, double y, double z) {
        Pig pig = test.spawn(EntityTypes.PIG, 3, 1, 3);
        Objects.requireNonNull(pig.getAttribute(Attributes.MOVEMENT_SPEED)).setBaseValue(0.0);
        Vec3 at = GhastFrame.toWorld(ghast, new Vec3(x, y, z));
        pig.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return pig;
    }

    @GameTest(maxTicks = 60)
    public void slimeBounces(GameTestHelper test) {
        HappyGhast ghast = ghast(test, 0.0F);
        put(test, ghast, 0, 0, 0, Blocks.SLIME_BLOCK);
        Pig pig = fallingPig(test, ghast, 0.5, TOP + 2.8, 0.5);
        test.succeedWhen(() -> test.assertTrue(pig.getDeltaMovement().y > 0.2, "The pig should bounce"));
    }

    @GameTest
    public void laddersCanBeClimbed(GameTestHelper test) {
        HappyGhast ghast = ghast(test, 90.0F);
        put(test, ghast, 0, 0, 0, Blocks.STONE);
        put(test, ghast, 0, 0, 1, Blocks.LADDER);
        LivingEntity pig = pig(test, ghast, 0.5, TOP, 1.5);
        test.assertTrue(pig.onClimbable(), "The pig should hold on to the ladder");
        test.assertFalse(pig(test, ghast, -1.5, TOP, 1.5).onClimbable(), "There is no ladder here");
        test.succeed();
    }

    @GameTest
    public void aPlayerOnTheBuildKeepsTheGhastStill(GameTestHelper test) {
        HappyGhast ghast = ghast(test, 0.0F);
        for (int x = 1; x <= 5; x++) {
            put(test, ghast, x, 0, 0, Blocks.STONE);
        }
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        try {
            Vec3 under = GhastFrame.toWorld(ghast, new Vec3(5.5, 1.0, 0.5));
            player.snapTo(under.x, under.y, under.z, 0.0F, 0.0F);
            ghast.tick();
            test.assertFalse(ghast.isOnStillTimeout(), "Walking under the build shouldn't stop the ghast");
            Vec3 end = GhastFrame.toWorld(ghast, new Vec3(5.5, TOP + 1.0, 0.5));
            player.snapTo(end.x, end.y, end.z, 0.0F, 0.0F);
            ghast.tick();
            test.assertTrue(ghast.isOnStillTimeout(), "The ghast should hold still for a player on its build");
            test.assertFalse(test.getLevel().getEntityCollisions(player, player.getBoundingBox()
                    .expandTowards(0.0, -0.5, 0.0)).isEmpty(), "The server should hold the player too");
            test.assertFalse(DeckCollision.colliders(test.getLevel(), player, player.getBoundingBox().move(0.0, -0.5,
                    0.0)).isEmpty(), "The build should be solid");
        } finally {
            test.getLevel().getServer().getPlayerList().remove(player);
        }
        test.succeed();
    }

    @GameTest
    public void ridersPassAndGetOffOnTop(GameTestHelper test) {
        HappyGhast ghast = ghast(test, 0.0F);
        for (int x = -1; x <= 0; x++) {
            for (int z = -1; z <= 0; z++) {
                put(test, ghast, x, 0, z, Blocks.STONE);
                put(test, ghast, x, 1, z, Blocks.STONE_SLAB);
            }
        }
        Pig rider = pig(test, ghast, 0.5, TOP, 0.5);
        AABB block = rider.getBoundingBox();
        test.assertFalse(DeckCollision.colliders(test.getLevel(), pig(test, ghast, 0.5, TOP + 3.0, 0.5), block)
                .isEmpty(), "Others should meet the blocks");
        test.assertTrue(rider.startRiding(ghast), "The pig should board");
        test.assertTrue(DeckCollision.colliders(test.getLevel(), rider, block).isEmpty(), "Riders shouldn't");
        test.assertTrue(DeckCollision.colliders(test.getLevel(), ghast, block).isEmpty(), "Nor the ghast itself");
        rider.stopRiding();
        near(test, rider.getY() - ghast.getY(), TOP + 1.5, CLOSE, "Height after getting off");
        test.succeed();
    }

    /** A ghast with a tower of two blocks on its back. */
    private static HappyGhast tower(GameTestHelper test, float yaw) {
        HappyGhast ghast = ghast(test, yaw);
        put(test, ghast, 0, 0, 0, Blocks.STONE);
        put(test, ghast, 0, 1, 0, Blocks.STONE);
        return ghast;
    }

    private static void fill(GameTestHelper test, int x1, int y1, int z1, int x2, int y2, int z2) {
        for (BlockPos pos : BlockPos.betweenClosed(x1, y1, z1, x2, y2, z2)) {
            test.setBlock(pos, Blocks.STONE);
        }
    }

    @GameTest
    public void theBuildStopsAtTerrain(GameTestHelper test) {
        HappyGhast ghast = tower(test, 0.0F);
        Vec3 start = ghast.position();
        // The tower's top is at 7.0 in the test. The arena ends at 8.
        ghast.snapTo(start.x, start.y - 0.5, start.z, 0.0F, 0.0F);
        start = ghast.position();
        double top = start.y + TOP + 2.0;
        fill(test, 0, 7, 0, 7, 7, 7);
        double roof = test.absoluteVec(new Vec3(0.0, 7.0, 0.0)).y;
        ghast.move(MoverType.SELF, new Vec3(0.0, 5.0, 0.0));
        near(test, ghast.getY() - start.y, roof - top, CLOSE, "Rise under a roof");
        // It slides along the roof, and can go down again.
        ghast.move(MoverType.SELF, new Vec3(0.5, 0.5, 0.0));
        near(test, ghast.getX() - start.x, 0.5, CLOSE, "Slide along the roof");
        ghast.snapTo(start.x, start.y, start.z, 0.0F, 0.0F);

        // A beam at the height of the tower's top block, clear of the body.
        double beam = test.absoluteVec(new Vec3(0.0, 0.0, 6.0)).z;
        fill(test, 0, 6, 6, 7, 6, 6);
        double front = start.z + 1.0;
        ghast.move(MoverType.SELF, new Vec3(0.3, 0.0, 4.0));
        near(test, ghast.getZ() - start.z, beam - front, CLOSE, "Way to the beam");
        near(test, ghast.getX() - start.x, 0.3, CLOSE, "Slide along the beam");
        test.assertTrue(ghast.horizontalCollision, "The ghast should notice the beam");
        ghast.move(MoverType.SELF, new Vec3(0.0, 0.0, -0.5));
        near(test, ghast.getZ() - start.z, beam - front - 0.5, CLOSE, "Back from the beam");
        test.succeed();
    }

    @GameTest
    public void aStuckBuildLetsGo(GameTestHelper test) {
        for (float yaw : new float[] {0.0F, 30.0F}) {
            HappyGhast ghast = tower(test, yaw);
            // The tower is inside a solid lump, clear of the body.
            fill(test, 1, 5, 1, 5, 7, 5);
            Vec3 start = ghast.position();
            for (Vec3 way : new Vec3[] {new Vec3(0.2, 0.0, 0.0), new Vec3(-0.2, 0.0, 0.0), new Vec3(0.0, 0.0, 0.2),
                    new Vec3(0.0, 0.0, -0.2), new Vec3(0.0, -0.2, 0.0)}) {
                ghast.snapTo(start.x, start.y, start.z, yaw, 0.0F);
                ghast.yBodyRot = yaw;
                ghast.move(MoverType.SELF, way);
                test.assertTrue(ghast.position().distanceTo(start) > 0.15, "Stuck going " + way + " at yaw " + yaw);
            }
            ghast.discard();
        }
        test.succeed();
    }

    @GameTest
    public void aGhastInFlyModeIsntStoodOnButStopsAtTerrain(GameTestHelper test) {
        HappyGhast ghast = tower(test, 0.0F);
        // Room for the tower on one side.
        ghast.snapTo(ghast.getX() - 1.5, ghast.getY(), ghast.getZ(), 0.0F, 0.0F);
        Pig pig = pig(test, ghast, 0.5, TOP + 2.0, 0.5);
        AABB below = pig.getBoundingBox().move(0.0, -0.1, 0.0);
        test.assertFalse(DeckCollision.colliders(test.getLevel(), pig, below).isEmpty(), "Solid while hovering");
        // Rolled onto its side: the tower points along x.
        ghast.setAttached(GhastFlight.ATTITUDE, new Quaternionf().rotationZ((float) Math.toRadians(-90.0)));
        GhastFlight.tick(ghast);
        test.assertTrue(DeckCollision.colliders(test.getLevel(), pig, below).isEmpty(), "Not solid in fly mode");
        Vec3 tip = GhastFrame.toWorld(ghast, new Vec3(0.5, TOP + 2.0, 0.5));
        near(test, tip.x - ghast.getX(), 4.0, 0.01, "The tower should point along x");
        double wall = Math.ceil(tip.x);
        BlockPos foot = BlockPos.containing(wall, tip.y, tip.z);
        for (BlockPos pos : BlockPos.betweenClosed(foot.offset(0, -1, -1), foot.offset(0, 1, 1))) {
            test.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        double before = ghast.getX();
        ghast.move(MoverType.SELF, new Vec3(3.0, 0.0, 0.0));
        near(test, ghast.getX() - before, wall - tip.x, 0.01, "Way to the wall");
        for (BlockPos pos : BlockPos.betweenClosed(foot.offset(0, -1, -1), foot.offset(0, 1, 1))) {
            test.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        test.succeed();
    }

    @GameTest(maxTicks = 60)
    public void arrowsHitBlocksUnlessARiderShotThem(GameTestHelper test) {
        HappyGhast ghast = ghast(test, 90.0F);
        put(test, ghast, 0, 0, 0, Blocks.STONE);
        put(test, ghast, 0, 1, 0, Blocks.STONE);
        Arrow stranger = arrow(test, ghast, null);
        Pig rider = pig(test, ghast, 0.5, TOP, 0.5);
        test.assertTrue(rider.startRiding(ghast), "The pig should board");
        Arrow own = arrow(test, ghast, rider);
        stranger.tick();
        own.tick();
        Vec3 hit = GhastFrame.toLocal(ghast, stranger.position());
        near(test, hit.z, 1.0, 0.1, "Where the arrow sticks");
        test.assertTrue(GhastFrame.toLocal(ghast, own.position()).z < 0.0, "A rider's arrow should pass");
        own.discard();
        // Any rider steers, and the block would turn away from the arrow.
        rider.discard();
        test.runAfterDelay(20, () -> {
            test.assertTrue(stranger.isAlive() && stranger.position().distanceTo(GhastFrame.toWorld(ghast, hit)) < 0.1,
                    "The arrow should stay in the block at " + hit + ", not move to " + GhastFrame.toLocal(ghast,
                            stranger.position()) + ", alive: " + stranger.isAlive());
            put(test, ghast, 0, 1, 0, Blocks.AIR);
            test.runAfterDelay(10, () -> {
                test.assertTrue(stranger.getY() < ghast.getY() + TOP + 1.2, "The arrow should fall with its block gone");
                test.succeed();
            });
        });
    }

    private static Arrow arrow(GameTestHelper test, HappyGhast ghast, @Nullable LivingEntity owner) {
        Vec3 from = GhastFrame.toWorld(ghast, new Vec3(0.5, TOP + 1.5, 2.0));
        Vec3 way = GhastFrame.toWorld(ghast, new Vec3(0.5, TOP + 1.5, -1.0)).subtract(from);
        Arrow arrow = new Arrow(test.getLevel(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
        arrow.setOwner(owner);
        arrow.setDeltaMovement(way);
        test.getLevel().addFreshEntity(arrow);
        return arrow;
    }
}
