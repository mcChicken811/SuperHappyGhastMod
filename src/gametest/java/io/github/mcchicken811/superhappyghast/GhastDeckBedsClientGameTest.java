package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.deck.DeckBeds;
import io.github.mcchicken811.superhappyghast.deck.DeckGrid;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;

/** A night in a bed on a Happy Ghast, from the click to the morning. */
public class GhastDeckBedsClientGameTest implements FabricClientGameTest {
    private static final BlockPos FOOT = new BlockPos(0, 0, 0);
    private static final BlockPos HEAD = new BlockPos(0, 0, -1);

    @Override
    public void runTest(ClientGameTestContext context) {
        try (var ownView = ClientOptions.ownView(); var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~3 ~-6 "
                    + "{NoAI:1b,Rotation:[30f,0f],equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            server.runCommand("gamerule minecraft:advance_time true");
            server.runCommand("time set midnight");
            context.waitTicks(20);
            server.runOnServer(mc -> {
                HappyGhast ghast = ghast(mc);
                ghast.yBodyRot = ghast.getYRot();
                DeckRegion region = new DeckRegion(ghast);
                BlockState bed = Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
                mc.overworld().setBlock(region.anchor(FOOT), bed, 2 | 16);
                mc.overworld().setBlock(region.anchor(HEAD), bed.setValue(BedBlock.PART, BedPart.HEAD), 2 | 16);
                mc.overworld().setBlock(region.anchor(new BlockPos(-2, 0, -2)), Blocks.LANTERN.defaultBlockState(), 2);
                Vec3 beside = GhastFrame.toWorld(ghast, new Vec3(1.6, DeckGrid.TOP, 0.5));
                mc.overworld().players().getFirst().teleportTo(beside.x, beside.y, beside.z);
            });
            context.waitTicks(30);
            float[] rotation = server.computeOnServer(mc -> {
                Vec3 to = GhastFrame.toWorld(ghast(mc), new Vec3(0.5, DeckGrid.TOP + 0.5, 0.5))
                        .subtract(mc.overworld().players().getFirst().getEyePosition());
                return new float[] {(float) Math.toDegrees(Mth.atan2(to.z, to.x)) - 90.0F,
                        (float) -Math.toDegrees(Mth.atan2(to.y, to.horizontalDistance()))};
            });
            context.getInput().lookAt(rotation[0], rotation[1]);
            context.waitTicks(3);
            context.takeScreenshot(TestScreenshotOptions.of("bed_before"));
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(10);
            expectInBed(context, "after the click");
            context.takeScreenshot(TestScreenshotOptions.of("bed_own_view"));
            perspective(context, CameraType.THIRD_PERSON_BACK);
            context.takeScreenshot(TestScreenshotOptions.of("bed_third_person"));
            // The ghast drifts off and turns. The sleeper stays in bed on both sides.
            for (int tick = 0; tick < 30; tick++) {
                server.runOnServer(mc -> {
                    HappyGhast ghast = ghast(mc);
                    ghast.snapTo(ghast.getX() + 0.3, ghast.getY() + 0.1, ghast.getZ(), ghast.getYRot() + 2.0F, 0.0F);
                    ghast.yBodyRot = ghast.getYRot();
                });
                context.waitTick();
                expectInBed(context, "while the ghast moves");
            }
            context.waitTicks(10);
            context.takeScreenshot(TestScreenshotOptions.of("bed_after_moving"));
            perspective(context, CameraType.FIRST_PERSON);
            context.takeScreenshot(TestScreenshotOptions.of("bed_own_view_after_moving"));
            // Alone in the world, the night passes.
            context.waitFor(client -> client.player != null && !client.player.isSleeping(), 400);
            context.waitTicks(10);
            context.takeScreenshot(TestScreenshotOptions.of("bed_morning"));
            String problem = server.computeOnServer(mc -> {
                var player = mc.overworld().players().getFirst();
                Vec3 at = GhastFrame.toLocal(ghast(mc), player.position());
                return Math.abs(at.y - DeckGrid.TOP) > 0.7 || Math.abs(at.x) > 3.0 || Math.abs(at.z) > 3.0
                        ? "The player should stand on the ghast, not at " + at
                        : mc.overworld().isDarkOutside() ? "It should be morning"
                        : player.getRespawnConfig() != null ? "The spawn point should stay" : "";
            });
            check(problem.isEmpty(), problem);
        }
    }

    private static void perspective(ClientGameTestContext context, CameraType type) {
        context.runOnClient(client -> client.options.setCameraType(type));
        context.waitTicks(3);
    }

    private static void expectInBed(ClientGameTestContext context, String when) {
        String problem = context.computeOnClient(client -> {
            if (client.player == null || !client.player.isSleeping()) {
                return "The player should sleep ";
            }
            Vec3 bed = DeckBeds.lying(client.player, 1.0F);
            return bed == null || bed.distanceTo(client.player.position()) > 1.0
                    ? "The player should be in bed at " + bed + ", not at " + client.player.position() + " " : "";
        });
        check(problem.isEmpty(), problem + when);
    }

    private static HappyGhast ghast(MinecraftServer server) {
        for (HappyGhast ghast : server.overworld().getEntities(EntityTypes.HAPPY_GHAST, ghast -> true)) {
            return ghast;
        }
        throw new AssertionError("No ghast");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
