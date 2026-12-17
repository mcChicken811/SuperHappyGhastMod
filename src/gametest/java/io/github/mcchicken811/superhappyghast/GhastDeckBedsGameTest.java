package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckGrid;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.flight.FlightAttitude;
import io.github.mcchicken811.superhappyghast.flight.FlyPayload;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Sleeping in a bed on a Happy Ghast, with the server's own clicks and rules. */
public final class GhastDeckBedsGameTest {
    private static final String NIGHT = "superhappyghast-test:night";
    // The head lies toward the ghast's back, clear of the pilot's seat.
    private static final BlockPos HEAD = new BlockPos(0, 0, -1);
    private static final BlockPos FOOT = new BlockPos(0, 0, 0);
    // Vanilla's bed is 9 pixels high, and sleepers lie 2 above.
    private static final double LYING = 0.6875;

    private static HappyGhast ghastWithBed(GameTestHelper test) {
        HappyGhast ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 3, 1, 2);
        ghast.setYRot(0.0F);
        ghast.yBodyRot = 0.0F;
        ghast.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
        BlockState bed = Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
        DeckRegion region = new DeckRegion(ghast);
        test.getLevel().setBlock(region.anchor(FOOT), bed, 2 | 16);
        test.getLevel().setBlock(region.anchor(HEAD), bed.setValue(BedBlock.PART, BedPart.HEAD), 2 | 16);
        return ghast;
    }

    private static ServerPlayer playerAt(GameTestHelper test, HappyGhast ghast, Vec3 local) {
        ServerPlayer player = MockPlayers.survivalInLevel(test);
        Vec3 at = GhastFrame.toWorld(ghast, local);
        player.snapTo(at.x, at.y, at.z, 180.0F, 0.0F);
        return player;
    }

    private static void clickBed(ServerPlayer player, HappyGhast ghast) {
        BlockPos anchor = new DeckRegion(ghast).anchor(FOOT);
        player.gameMode.useItemOn(player, player.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false));
    }

    private static Vec3 inBed(HappyGhast ghast) {
        return GhastFrame.toWorld(ghast, new Vec3(HEAD.getX() + 0.5, DeckGrid.TOP + LYING, HEAD.getZ() + 0.5));
    }

    private static void expectInBed(GameTestHelper test, ServerPlayer player, HappyGhast ghast, String when) {
        test.assertTrue(player.isSleeping(), "The player should sleep " + when);
        test.assertTrue(player.position().distanceTo(inBed(ghast)) < 0.01, "The player should lie in the bed " + when
                + " at " + inBed(ghast) + ", not at " + player.position());
    }

    private static boolean isOccupied(HappyGhast ghast) {
        return DeckBlocks.of(ghast).stateAt(HEAD).getValue(BedBlock.OCCUPIED);
    }

    // Asleep, carried as the ghast moves and turns, and up again beside the bed. The spawn point never changes.
    @GameTest(maxTicks = 40, environment = NIGHT)
    public void playersSleepWithoutASpawnPoint(GameTestHelper test) {
        HappyGhast ghast = ghastWithBed(test);
        ServerPlayer player = playerAt(test, ghast, new Vec3(1.5, DeckGrid.TOP, 0.5));
        ServerPlayer.RespawnConfig spawn = player.getRespawnConfig();
        test.runAfterDelay(5, () -> {
            clickBed(player, ghast);
            expectInBed(test, player, ghast, "after the click");
            test.assertTrue(isOccupied(ghast), "The bed should be taken");
            test.assertTrue(player.getRespawnConfig() == spawn, "The spawn point should stay");
            ghast.absSnapTo(ghast.getX() + 1.5, ghast.getY() + 2.0, ghast.getZ(), 60.0F, 0.0F);
            ghast.yBodyRot = 60.0F;
        });
        test.runAfterDelay(12, () -> {
            expectInBed(test, player, ghast, "after the ghast moved");
            player.stopSleepInBed(false, true);
            Vec3 up = GhastFrame.toLocal(ghast, player.position());
            test.assertTrue(!player.isSleeping() && !isOccupied(ghast), "The player should be up and the bed free");
            test.assertTrue(Math.abs(up.y - DeckGrid.TOP) < 0.2 && Math.abs(up.x) < 3.0 && Math.abs(up.z) < 3.0
                    && (Math.abs(up.x - 0.5) > 0.9 || up.z > 1.0 || up.z < -1.0),
                    "They should stand beside the bed on the ghast, not at " + up);
            test.assertTrue(player.getRespawnConfig() == spawn, "The spawn point should stay after waking");
            MockPlayers.leave(player);
            test.succeed();
        });
    }

    // Walls around the bed leave only the top of it to get up on.
    @GameTest(environment = NIGHT)
    public void sleepersDontGetUpIntoWalls(GameTestHelper test) {
        HappyGhast ghast = ghastWithBed(test);
        ServerPlayer player = playerAt(test, ghast, new Vec3(1.5, DeckGrid.TOP, 0.5));
        test.runAfterDelay(5, () -> {
            clickBed(player, ghast);
            expectInBed(test, player, ghast, "after the click");
            DeckRegion region = new DeckRegion(ghast);
            BlockPos.betweenClosed(-1, 0, -2, 1, 1, 1).forEach(cell -> {
                if (cell.getX() != 0 || cell.getZ() != 0 && cell.getZ() != -1) {
                    test.getLevel().setBlockAndUpdate(region.anchor(cell), Blocks.STONE.defaultBlockState());
                }
            });
            player.stopSleepInBed(false, true);
            Vec3 up = GhastFrame.toLocal(ghast, player.position());
            test.assertTrue(up.x > 0.0 && up.x < 1.0 && up.z > -1.0 && up.z < 1.0 && up.y > DeckGrid.TOP + 0.5,
                    "They should stand on the bed, not at " + up);
            MockPlayers.leave(player);
            test.succeed();
        });
    }

    // A pilot can fly on and roll over with someone asleep. Waking in flight puts them in a seat.
    @GameTest(maxTicks = 60, environment = NIGHT)
    public void sleepersFlyAlong(GameTestHelper test) {
        HappyGhast ghast = ghastWithBed(test);
        // Vanilla's young ghasts wait much longer for people on them.
        ghast.tickCount = 100;
        ServerPlayer sleeper = playerAt(test, ghast, new Vec3(1.5, DeckGrid.TOP, 0.5));
        ServerPlayer pilot = playerAt(test, ghast, new Vec3(0.0, DeckGrid.TOP, 1.5));
        test.assertTrue(pilot.startRiding(ghast, true, false), "The pilot could not mount");
        test.runAfterDelay(5, () -> {
            test.assertTrue(ghast.getControllingPassenger() == null, "The ghast should wait for someone awake on it");
            clickBed(sleeper, ghast);
        });
        test.runAfterDelay(25, () -> {
            test.assertTrue(ghast.getControllingPassenger() == pilot, "The pilot should steer with someone asleep");
            GhastFlight.request(pilot, new FlyPayload(true, new Quaternionf(FlightAttitude.upright(0.0)
                    .rotateZ(Math.PI / 2.0)), false));
        });
        test.runAfterDelay(30, () -> {
            test.assertTrue(GhastFlight.inFlyMode(ghast), "The ghast should fly");
            expectInBed(test, sleeper, ghast, "on a rolled ghast");
            test.assertTrue(sleeper.position().x < ghast.getX() - 1.0, "The bed should be on the ghast's side now");
            sleeper.stopSleepInBed(false, false);
            test.assertTrue(sleeper.getVehicle() == ghast && ghast.getPassengers().size() == 2,
                    "Waking in flight should seat them");
            MockPlayers.leave(sleeper);
            MockPlayers.leave(pilot);
            test.succeed();
        });
    }

    @GameTest(environment = "superhappyghast-test:noon")
    public void nobodySleepsByDay(GameTestHelper test) {
        HappyGhast ghast = ghastWithBed(test);
        ServerPlayer player = playerAt(test, ghast, new Vec3(1.5, DeckGrid.TOP, 0.5));
        ServerPlayer.RespawnConfig spawn = player.getRespawnConfig();
        test.runAfterDelay(5, () -> {
            clickBed(player, ghast);
            test.assertTrue(!player.isSleeping() && player.getRespawnConfig() == spawn,
                    "By day the click should do nothing, not even set the spawn point");
            MockPlayers.leave(player);
            test.succeed();
        });
    }

    @GameTest(environment = NIGHT)
    public void bedsAreOutOfReachFromTheGround(GameTestHelper test) {
        HappyGhast ghast = ghastWithBed(test);
        ServerPlayer player = playerAt(test, ghast, new Vec3(0.5, 0.0, 2.8));
        test.runAfterDelay(5, () -> {
            clickBed(player, ghast);
            test.assertFalse(player.isSleeping(), "The bed is 4 blocks up");
            MockPlayers.leave(player);
            test.succeed();
        });
    }

    @GameTest(dimension = "minecraft:the_nether", maxTicks = 40, environment = "superhappyghast-test:blasting")
    public void bedsExplodeAtTheGhastInTheNether(GameTestHelper test) {
        HappyGhast ghast = ghastWithBed(test);
        test.getLevel().setBlockAndUpdate(new DeckRegion(ghast).anchor(new BlockPos(1, 0, -1)),
                Blocks.GLASS.defaultBlockState());
        float health = ghast.getHealth();
        ServerPlayer player = playerAt(test, ghast, new Vec3(1.5, DeckGrid.TOP, 0.5));
        player.setGameMode(GameType.CREATIVE);
        test.runAfterDelay(5, () -> {
            clickBed(player, ghast);
            test.assertTrue(DeckBlocks.of(ghast).count() == 0, "The bed and the glass should be gone");
            test.assertTrue(ghast.getHealth() < health, "The blast should hurt the ghast");
            test.getEntities(EntityTypes.ITEM).forEach(Entity::discard);
            MockPlayers.leave(player);
            test.succeed();
        });
    }
}
