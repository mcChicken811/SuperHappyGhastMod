package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.client.FlightControls;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.flight.FlightAttitude;
import io.github.mcchicken811.superhappyghast.flight.FlightCursor;
import io.github.mcchicken811.superhappyghast.flight.FlightModel;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.inertia.GhastInertia;
import io.github.mcchicken811.superhappyghast.inertia.Handling;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

import java.util.function.ToDoubleFunction;

import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.board;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.check;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.leave;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.player;

/** Flies a bare ghast and a loaded one with the same keys, and compares how they answer. */
public class GhastInertiaClientGameTest implements FabricClientGameTest {
    // Ticks in which a ghast gets within a percent of its top speed: a bare one, and one almost five times as heavy.
    private static final int[] SETTLED = {80, 300};

    /**
     * How a ghast moved.
     *
     * @param early how much of its top speed it had soon after the key was pressed
     * @param top its top speed
     * @param late how much of it was left soon after the key was let go
     */
    private record Answer(double early, double top, double late) {}

    @Override
    public void runTest(ClientGameTestContext context) {
        ClientOptions.delete();
        try (var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("gamemode creative @p");
            turnsAboutItsCentreOfMass(context, server);
            Answer[][] answers = new Answer[2][];
            for (int loaded = 0; loaded < 2; loaded++) {
                board(context, server);
                // 48 blocks of stone: 120 tonnes on a ghast of 32.
                if (loaded == 1) {
                    load(server, Blocks.STONE);
                    context.waitFor(client -> GhastInertia.handling(ghast(client)).body().mass() > 150_000.0);
                    context.takeScreenshot(TestScreenshotOptions.of("inertia_loaded"));
                }
                Handling handling = context.computeOnClient(client -> GhastInertia.handling(ghast(client)));
                SuperHappyGhast.LOGGER.info("Inertia test: {} kg, slower {} times moving, {} yawing, {} tilting",
                        handling.body().mass(), handling.slowdown(), handling.yawSlowdown(), handling.tiltSlowdown());
                answers[loaded] = fly(context, SETTLED[loaded]);
                leave(context, server);
                // The flight went far. The next ghast needs the area around the start loaded again.
                server.runCommand("kill @e[type=minecraft:happy_ghast]");
                server.runCommand("tp @p 0 110 0");
                context.waitTicks(100);
            }
            String[] names = {"hovering ahead", "hovering up", "flying ahead", "flying turn"};
            for (int i = 0; i < names.length; i++) {
                Answer bare = answers[0][i];
                Answer loaded = answers[1][i];
                SuperHappyGhast.LOGGER.info("Inertia test: {}: bare {}, loaded {}", names[i], bare, loaded);
                check(Math.abs(loaded.top / bare.top - 1.0) < 0.05, names[i] + ": the top speed should stay, but went from "
                        + bare + " to " + loaded);
                check(loaded.early < 0.75 * bare.early, names[i] + ": a load should slow the start: " + bare + loaded);
                check(loaded.late > 1.3 * bare.late && loaded.late > 0.1, names[i] + ": a load should carry on for longer: "
                        + bare + loaded);
            }
            buildsWhileFlying(context, server);
            evenGoldMoves(context, server);
        }
    }

    private static Answer[] fly(ClientGameTestContext context, int settled) {
        var input = context.getInput();
        input.lookAt(0.0F, 0.0F);
        context.waitTicks(20);
        ToDoubleFunction<Minecraft> ahead = client -> moved(client).z;
        ToDoubleFunction<Minecraft> up = client -> moved(client).y;
        Answer hover = answer(context, () -> input.holdKey(options -> options.keyUp),
                () -> input.releaseKey(options -> options.keyUp), ahead, 0.0, 10, settled);
        Answer rise = answer(context, () -> input.holdKey(options -> options.keyJump),
                () -> input.releaseKey(options -> options.keyJump), up, 0.0, 10, settled);
        input.pressKey(InputConstants.KEY_X);
        context.waitTicks(settled);
        check(context.computeOnClient(client -> FlightControls.inFlyMode()), "X should start fly mode");
        Answer thrust = answer(context, () -> input.holdKey(options -> options.keyUp),
                () -> input.releaseKey(options -> options.keyUp), ahead, FlightModel.CRUISE_SPEED, 8, settled);
        // Vanilla drops the first movement after grabbing the mouse.
        input.moveCursor(1, 0);
        context.waitTicks(2);
        float[] last = {context.computeOnClient(GhastInertiaClientGameTest::heading)};
        ToDoubleFunction<Minecraft> turned = client -> {
            float now = heading(client);
            float turn = Mth.wrapDegrees(now - last[0]);
            last[0] = now;
            return turn;
        };
        Answer turn = answer(context, () -> cursor(context, 1.0), () -> cursor(context, 0.0), turned, 0.0, 4, settled);
        input.pressKey(InputConstants.KEY_X);
        context.waitTicks(60);
        check(!context.computeOnClient(client -> GhastFlight.attitude(ghast(client)).active()), "It should be level again");
        return new Answer[] {hover, rise, thrust, turn};
    }

    /** Presses, waits until the speed settles, lets go, and measures on the way. Speeds count from the one at rest. */
    private static Answer answer(ClientGameTestContext context, Runnable press, Runnable release,
            ToDoubleFunction<Minecraft> speed, double atRest, int soon, int settled) {
        context.computeOnClient(speed::applyAsDouble);
        press.run();
        double early = 0.0;
        double top = 0.0;
        for (int tick = 1; tick <= settled; tick++) {
            context.waitTick();
            top = context.computeOnClient(speed::applyAsDouble) - atRest;
            if (tick == soon) {
                early = top;
            }
        }
        release.run();
        double late = 0.0;
        for (int tick = 1; tick <= settled; tick++) {
            context.waitTick();
            double now = context.computeOnClient(speed::applyAsDouble) - atRest;
            if (tick == soon) {
                late = now;
            }
            check(now > -0.01 * top, "It should come to rest without swinging back, but moves at " + now);
        }
        return new Answer(early / top, top, late / top);
    }

    // With a plank to one side, the centre of mass goes where the ghast's movement says, and the body swings round it.
    private static void turnsAboutItsCentreOfMass(ClientGameTestContext context, TestServerContext server) {
        board(context, server);
        server.runOnServer(mc -> {
            HappyGhast ghast = mc.overworld().getEntities(EntityTypes.HAPPY_GHAST, any -> true).getFirst();
            for (int i = 0; i < 12; i++) {
                mc.overworld().setBlock(new DeckRegion(ghast).anchor(new BlockPos(1 + i, 0, -1)),
                        Blocks.OAK_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        });
        context.waitFor(client -> GhastInertia.handling(ghast(client)).body().mass() > 37_000.0);
        var input = context.getInput();
        input.lookAt(0.0F, 0.0F);
        context.waitTicks(10);
        // Hovering, the ghast turns to where the pilot looks while they move it.
        input.lookAt(120.0F, 0.0F);
        input.holdKey(options -> options.keyUp);
        expectSteadyCentre(context, "turning in hover mode", 60, 0.02, 0.02);
        // There the movement is after drag, which takes 0.014 at this speed. In fly mode it is exact.
        input.releaseKey(options -> options.keyUp);
        input.pressKey(InputConstants.KEY_X);
        context.waitTicks(10);
        input.moveCursor(1, 0);
        context.waitTicks(2);
        cursor(context, 1.0);
        input.holdKey(options -> options.keyRight);
        expectSteadyCentre(context, "turning and rolling in fly mode", 80, 0.05, 0.001);
        // After a fixed number of ticks the ghast can be nearly upright again. Keep rolling until levelling
        // out must move the body vertically relative to its centre of mass, whatever the yaw.
        context.waitFor(client -> {
            HappyGhast ghast = ghast(client);
            Vector3d offset = GhastInertia.handling(ghast).body().centre();
            double levelY = offset.y;
            return Math.abs(GhastFlight.attitude(ghast).rotation().transform(offset).y - levelY) > 0.7;
        });
        context.takeScreenshot(TestScreenshotOptions.of("inertia_lopsided_turn"));
        input.releaseKey(options -> options.keyRight);
        input.pressKey(InputConstants.KEY_X);
        expectSteadyCentre(context, "levelling out", 60, 0.01, 0.02);
        leave(context, server);
        server.runCommand("kill @e[type=minecraft:happy_ghast]");
        server.runCommand("tp @p 0 110 0");
        context.waitTicks(100);
    }

    private static void expectSteadyCentre(ClientGameTestContext context, String when, int ticks, double atLeast,
            double atMost) {
        double tilt = context.computeOnClient(client -> Math.toDegrees(Math.acos(Math.min(1.0, GhastFlight.attitude(
                ghast(client)).rotation().transform(new Vector3d(0.0, 1.0, 0.0)).y))));
        double worst = 0.0;
        double swung = 0.0;
        for (int tick = 0; tick < ticks; tick++) {
            Vec3 before = context.computeOnClient(GhastInertiaClientGameTest::centreOfMass);
            Vec3 middle = context.computeOnClient(client -> ghast(client).position());
            context.waitTick();
            Vec3 went = context.computeOnClient(GhastInertiaClientGameTest::centreOfMass).subtract(before);
            Vec3 speedAfter = context.computeOnClient(client -> ghast(client).getDeltaMovement());
            worst = Math.max(worst, went.distanceTo(speedAfter));
            swung = Math.max(swung, context.computeOnClient(client -> ghast(client).position()).subtract(middle)
                    .distanceTo(went));
        }
        SuperHappyGhast.LOGGER.info("Inertia test: {} from a tilt of {}, the centre of mass is at most {} off its course in a tick, while the "
                + "body swings by up to {}", when, tilt, worst, swung);
        check(worst < atMost, when + " moves the centre of mass by " + worst);
        check(swung > atLeast, when + " should swing the body, but only by " + swung);
    }

    private static Vec3 centreOfMass(Minecraft client) {
        HappyGhast ghast = ghast(client);
        Vector3d centre = GhastInertia.handling(ghast).body().centre();
        return GhastFrame.toWorld(ghast, new Vec3(centre.x, centre.y + GhastFrame.centreHeight(ghast), centre.z));
    }

    // A block placed in flight changes the handling at once, without a jolt.
    private static void buildsWhileFlying(ClientGameTestContext context, TestServerContext server) {
        board(context, server);
        context.getInput().lookAt(0.0F, 0.0F);
        context.waitTicks(10);
        context.getInput().pressKey(InputConstants.KEY_X);
        context.getInput().holdKey(options -> options.keyUp);
        context.waitTicks(80);
        Vec3 before = context.computeOnClient(GhastInertiaClientGameTest::moved);
        load(server, Blocks.STONE);
        context.waitFor(client -> GhastInertia.handling(ghast(client)).slowdown() > 2.0);
        for (int tick = 0; tick < 20; tick++) {
            context.waitTick();
            Vec3 now = context.computeOnClient(GhastInertiaClientGameTest::moved);
            check(now.distanceTo(before) < 0.02, "The load changed the speed from " + before + " to " + now);
        }
        context.getInput().releaseKey(options -> options.keyUp);
        leave(context, server);
    }

    // In a tick it gains less speed than vanilla takes for standing still.
    private static void evenGoldMoves(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("kill @e[type=minecraft:happy_ghast]");
        server.runCommand("tp @p 0 110 0");
        context.waitTicks(100);
        board(context, server);
        load(server, Blocks.GOLD_BLOCK);
        context.waitFor(client -> GhastInertia.handling(ghast(client)).slowdown() > 25.0);
        context.getInput().lookAt(0.0F, 0.0F);
        for (String mode : new String[] {"hovering", "flying"}) {
            if (mode.equals("flying")) {
                context.getInput().pressKey(InputConstants.KEY_X);
            }
            context.getInput().holdKey(options -> options.keyUp);
            context.getInput().holdKey(options -> options.keyJump);
            context.waitTicks(60);
            Vec3 moved = context.computeOnClient(GhastInertiaClientGameTest::moved);
            context.getInput().releaseKey(options -> options.keyJump);
            context.getInput().releaseKey(options -> options.keyUp);
            SuperHappyGhast.LOGGER.info("Inertia test: {} with gold, it moves by {} after 60 ticks", mode, moved);
            check(moved.y > 0.01 && moved.z > 0.02, "With gold, " + mode + " should still get going, not at " + moved);
        }
        leave(context, server);
    }

    private static void load(TestServerContext server, Block block) {
        server.runOnServer(mc -> {
            HappyGhast ghast = mc.overworld().getEntities(EntityTypes.HAPPY_GHAST, any -> true).getFirst();
            int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
            // Four layers of twelve, with the pilot's side free.
            for (int i = 0; i < 48; i++) {
                BlockPos cell = new BlockPos(i % 4 - 2, i / 12, i / 4 % 3 - 2);
                mc.overworld().setBlock(new DeckRegion(ghast).anchor(cell), block.defaultBlockState(), flags);
            }
        });
    }

    // Puts the cursor at its edge or back in the middle, as shares of its reach.
    private static void cursor(ClientGameTestContext context, double x) {
        context.runOnClient(client -> {
            FlightCursor cursor = FlightControls.cursor();
            if (cursor == null) {
                throw new AssertionError("Not in fly mode");
            }
            cursor.centre();
            cursor.drag(x * FlightCursor.REACH_DEGREES, 0.0);
            cursor.follow(10.0);
        });
    }

    private static Vec3 moved(Minecraft client) {
        HappyGhast ghast = ghast(client);
        return ghast.position().subtract(ghast.xo, ghast.yo, ghast.zo);
    }

    private static float heading(Minecraft client) {
        return (float) FlightAttitude.heading(GhastFlight.attitude(ghast(client)).rotation());
    }

    private static HappyGhast ghast(Minecraft client) {
        if (!(player(client).getVehicle() instanceof HappyGhast ghast)) {
            throw new AssertionError("The player isn't on a ghast");
        }
        return ghast;
    }
}
