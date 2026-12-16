package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.client.FlightAim;
import io.github.mcchicken811.superhappyghast.client.FlightControls;
import io.github.mcchicken811.superhappyghast.flight.CameraZoom;
import io.github.mcchicken811.superhappyghast.flight.FlightCursor;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.flight.PilotFraming;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

import java.util.function.ToDoubleFunction;

import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.board;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.check;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.leave;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.player;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.shot;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.view;

/** The pilot's camera in motion: how it trails the ghast, how aiming stays exact meanwhile, and zooming. */
public class GhastCameraMotionClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        ClientOptions.delete();
        try (var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("gamemode creative @p");
            view(context, CameraType.FIRST_PERSON);

            trailsInFlight(context, server);
            aimsWhileTurning(context, server);
            aimsWhileHoveringAlong(context, server);
            zooms(context, server);
            optionsOff(context, server);
        } finally {
            ClientOptions.delete();
        }
    }

    private static void trailsInFlight(ClientGameTestContext context, TestServerContext server) {
        startFlying(context, server);
        var input = context.getInput();
        Seen rest = seen(context);
        check(Math.abs(rest.x) < 0.02 && Math.abs(rest.y) < 0.02, "The ghast should rest in the middle, not at " + rest);
        context.takeScreenshot(TestScreenshotOptions.of("motion_0_rest"));

        // A hard turn to the right. The ghast faces and moves into it, and stays on screen.
        drag(context, 1.0, 0.0);
        Seen turning = watch(context, "turn", 16, rest);
        check(turning.x - rest.x > 0.12 && turning.x < 0.5, "The ghast should move into the turn, not to " + turning);
        check(turning.faceRight > 10.0, "It should face into the turn, not " + turning);
        drag(context, 0.0, 0.0);
        settles(context, "turn", rest);

        // Nose up and down.
        drag(context, 0.0, -1.0);
        Seen climbing = watch(context, "climb", 12, rest);
        check(climbing.y - rest.y > 0.03 && climbing.faceUp > 7.0, "The ghast should rise on screen, not " + climbing);
        drag(context, 0.0, 1.0);
        context.waitTicks(10);
        Seen diving = watch(context, "dive", 10, rest);
        check(diving.y - rest.y < -0.03 && diving.faceUp < -7.0, "The ghast should sink on screen, not " + diving);
        drag(context, 0.0, 0.0);
        settles(context, "dive", rest);

        input.holdKey(options -> options.keyRight);
        Seen rolling = watch(context, "roll", 14, rest);
        input.releaseKey(options -> options.keyRight);
        check(rolling.rolled > 15.0, "The ghast should roll ahead of the view, not " + rolling);
        check(Math.hypot(rolling.x, rolling.y) < 0.03, "The ghast should roll on the spot, not to " + rolling);
        settles(context, "roll", rest);

        input.holdKey(options -> options.keyUp);
        input.holdKey(InputConstants.KEY_LSHIFT);
        Seen boosting = watch(context, "boost", 30, rest);
        check(boosting.back - rest.back > 2.5 && boosting.back - rest.back < 8.0,
                "A boost should leave the camera behind, not " + boosting);
        // Both at once.
        drag(context, -0.9, -0.4);
        Seen banking = watch(context, "boosted_turn", 16, rest);
        check(banking.x < rest.x - 0.05 && banking.x > -0.6, "A boosted turn should show, not " + banking);
        drag(context, 0.0, 0.0);
        input.releaseKey(InputConstants.KEY_LSHIFT);
        input.releaseKey(options -> options.keyUp);
        settles(context, "boost", rest);

        // Back to hovering in the middle of a turn, without a jump.
        drag(context, 1.0, 0.0);
        context.waitTicks(12);
        input.pressKey(InputConstants.KEY_X);
        expectSmooth(context, "leaving fly mode", 30);
        leave(context, server);
    }

    /** What the last frame showed of the ghast, measured through the game's own camera. */
    private record Seen(double x, double y, double faceRight, double faceUp, double rolled, double back) {}

    private static Seen seen(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            HappyGhast ghast = ghast(client);
            Vector3d place = place(client);
            float partialTick = 1.0F;
            Camera camera = client.gameRenderer.mainCamera();
            Vec3 middle = ghast.getPosition(partialTick).add(0.0, ghast.getBbHeight() / 2.0, 0.0);
            Vector3d at = onScreen(client, middle);
            Quaterniond attitude = GhastFrame.rotation(ghast, partialTick);
            Quaterniond toView = new Quaterniond(camera.rotation()).conjugate().mul(attitude);
            Vector3d face = toView.transform(new Vector3d(0.0, 0.0, 1.0));
            Vector3d right = toView.transform(new Vector3d(-1.0, 0.0, 0.0));
            return new Seen(at.x, at.y, Math.toDegrees(Math.atan2(face.x, -face.z)), Math.toDegrees(Math.asin(face.y)),
                    Math.toDegrees(Math.atan2(-right.y, right.x)), place.z);
        });
    }

    /**
     * Where the camera is from the pilot's eyes, as right, up and back in its own view. Places the camera for the end of
     * the tick first, because the last frame can be from any moment of it.
     */
    private static Vector3d place(Minecraft client) {
        client.gameRenderer.update(DeltaTracker.ONE);
        Camera camera = client.gameRenderer.mainCamera();
        Vec3 offset = camera.position().subtract(player(client).getEyePosition(1.0F));
        return new Quaterniond(camera.rotation()).transformInverse(new Vector3d(offset.x, offset.y, offset.z));
    }

    // From the centre, in halves of the screen's height.
    private static Vector3d onScreen(Minecraft client, Vec3 point) {
        Camera camera = client.gameRenderer.mainCamera();
        Vec3 offset = point.subtract(camera.position());
        Vector4f clip = camera.getViewRotationProjectionMatrix(new Matrix4f()).transform(new Vector4f((float) offset.x,
                (float) offset.y, (float) offset.z, 1.0F));
        double aspect = (double) client.getWindow().getWidth() / client.getWindow().getHeight();
        return new Vector3d(clip.x / clip.w * aspect, clip.y / clip.w, 0.0);
    }

    // Takes pictures on the way, and checks that the ghast moves steadily on screen.
    private static Seen watch(ClientGameTestContext context, String name, int ticks, Seen rest) {
        Seen last = seen(context);
        for (int tick = 1; tick <= ticks; tick++) {
            context.waitTick();
            Seen now = seen(context);
            check(Math.abs(now.x - last.x) < 0.12 && Math.abs(now.y - last.y) < 0.12 && Math.abs(now.back - last.back)
                    < 1.6, name + " jumped from " + last + " to " + now);
            last = now;
            if (tick == ticks / 3 || tick == ticks) {
                context.takeScreenshot(TestScreenshotOptions.of("motion_" + name + "_" + tick));
            }
        }
        SuperHappyGhast.LOGGER.info("Motion test: {}: from {} to {}", name, rest, last);
        return last;
    }

    private static void settles(ClientGameTestContext context, String name, Seen rest) {
        context.waitTicks(8);
        context.takeScreenshot(TestScreenshotOptions.of("motion_" + name + "_settling"));
        context.waitTicks(60);
        Seen now = seen(context);
        check(Math.abs(now.x - rest.x) < 0.02 && Math.abs(now.y - rest.y) < 0.02 && Math.abs(now.faceRight) < 1.0
                && Math.abs(now.faceUp) < 1.0 && Math.abs(now.rolled) < 1.0 && Math.abs(now.back - rest.back) < 0.3,
                "After the " + name + " the ghast should be back at " + rest + ", not " + now);
    }

    private static void expectSmooth(ClientGameTestContext context, String name, int ticks) {
        Vector3d lastPlace = context.computeOnClient(client -> place(client));
        Quaterniond lastView = context.computeOnClient(client -> new Quaterniond(client.gameRenderer.mainCamera()
                .rotation()));
        double fastest = 0.0;
        double turned = 0.0;
        for (int tick = 0; tick < ticks; tick++) {
            context.waitTick();
            Vector3d now = context.computeOnClient(client -> place(client));
            Quaterniond view = context.computeOnClient(client -> new Quaterniond(client.gameRenderer.mainCamera()
                    .rotation()));
            fastest = Math.max(fastest, now.distance(lastPlace));
            turned = Math.max(turned, Math.toDegrees(2.0 * Math.acos(Math.min(1.0, Math.abs(view.dot(lastView))))));
            lastPlace = now;
            lastView = view;
        }
        SuperHappyGhast.LOGGER.info("Motion test: {} moves the camera at most {} blocks and {} degrees a tick", name,
                fastest, turned);
        check(fastest < 1.2 && turned < 12.0, name + " moved the camera " + fastest + " blocks and " + turned
                + " degrees in a tick");
    }

    private static void aimsWhileTurning(ClientGameTestContext context, TestServerContext server) {
        startFlying(context, server);
        // A wide wall ahead. The ghast turns along it, and the shots must land where the cross was.
        wall(server, "light_blue_concrete");
        context.waitTicks(20);
        double worst = 0.0;
        double worstTrailing = 0.0;
        // Where the cursor goes, and the ticks until the shot: soon after a turn is reversed, and well into it.
        for (double[] cursor : new double[][] {{0.8, 0.0, 5.0}, {-1.0, 0.2, 14.0}, {1.0, -0.2, 14.0},
                {-0.7, 0.0, 10.0}}) {
            drag(context, cursor[0], cursor[1]);
            for (int tick = 0; tick < cursor[2]; tick++) {
                context.waitTick();
                expectAimUnderCross(context);
            }
            context.getInput().holdKey(InputConstants.KEY_V);
            context.waitTick();
            context.getInput().releaseKey(InputConstants.KEY_V);
            // What the last frame showed, whenever in the tick that was.
            Vec3 covered = context.computeOnClient(GhastCameraMotionClientGameTest::underCross);
            if (covered == null) {
                throw new AssertionError("The wall should be under the cross");
            }
            Vec3[] shot = shot(context, server);
            // Measured after the shot, because measuring places the camera.
            double trailing = Math.abs(seen(context).faceRight);
            double miss = covered.subtract(shot[0]).cross(shot[1]).length();
            SuperHappyGhast.LOGGER.info("Motion test: turning with the view {} degrees behind, a shot passes {} blocks "
                    + "from under the cross", trailing, miss);
            worst = Math.max(worst, miss);
            worstTrailing = Math.max(worstTrailing, trailing);
            server.runCommand("kill @e[type=superhappyghast:charged_fireball]");
            // For the cooldown, with the aim checked all the way.
            for (int tick = 0; tick < 11; tick++) {
                context.waitTick();
                expectAimUnderCross(context);
            }
        }
        check(worstTrailing > 10.0, "The view should trail during the shots");
        check(worst < 1.0, "A shot passed " + worst + " blocks from what was under the cross");
        wall(server, "air");
        leave(context, server);
    }

    // Ahead of where the tests put their ghasts.
    private static void wall(TestServerContext server, String block) {
        for (int x = -75; x < 75; x += 30) {
            server.runCommand("fill " + x + " 70 30 " + (x + 29) + " 145 30 minecraft:" + block);
        }
    }

    // What the server will look for: from the eyes along the direction sent with a shot.
    private static void expectAimUnderCross(ClientGameTestContext context) {
        String problem = context.computeOnClient(client -> {
            Vec3 covered = underCross(client);
            Vec3 direction = FlightAim.direction(client);
            if (covered == null || direction == null) {
                return "";
            }
            Vec3 eye = player(client).getEyePosition();
            double off = covered.subtract(eye).cross(direction).length();
            Vec3 look = player(client).getLookAngle();
            double lookOff = covered.subtract(eye).cross(look).length();
            return off < 0.1 && lookOff < 2.5 ? "" : "The shot's aim is " + off + " blocks off the cross and the pilot's "
                    + "look " + lookOff;
        });
        check(problem.isEmpty(), problem);
    }

    /** What the drawn cross covers, worked out from the picture: back through the game's own projection. */
    private static @Nullable Vec3 underCross(Minecraft client) {
        FlightCursor cursor = FlightControls.cursor();
        Camera camera = client.gameRenderer.mainCamera();
        double aspect = (double) client.getWindow().getWidth() / client.getWindow().getHeight();
        double x = cursor == null ? 0.0 : cursor.x() * 2.0 * FlightCursor.SCREEN_REACH / aspect;
        double y = cursor == null ? 0.0 : -cursor.y() * 2.0 * FlightCursor.SCREEN_REACH;
        Vector4f through = camera.getViewRotationProjectionMatrix(new Matrix4f()).invert()
                .transform(new Vector4f((float) x, (float) y, 0.5F, 1.0F));
        Vec3 ray = new Vec3(through.x / through.w, through.y / through.w, through.z / through.w).normalize();
        Vec3 from = camera.position();
        HitResult hit = player(client).level().clip(new ClipContext(from, from.add(ray.scale(140.0)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player(client)));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : null;
    }

    // The camera trails a hovering ghast's movement too. Shots still go under the crosshair.
    private static void aimsWhileHoveringAlong(ClientGameTestContext context, TestServerContext server) {
        board(context, server);
        context.getInput().lookAt(0.0F, 0.0F);
        wall(server, "light_blue_concrete");
        context.waitTicks(20);
        Vector3d still = context.computeOnClient(client -> place(client));
        context.getInput().holdKey(options -> options.keyUp);
        context.getInput().holdKey(options -> options.keyJump);
        context.waitTicks(25);
        Vector3d moving = context.computeOnClient(client -> place(client));
        context.takeScreenshot(TestScreenshotOptions.of("motion_hover_forward"));
        context.getInput().holdKey(InputConstants.KEY_V);
        context.waitTick();
        context.getInput().releaseKey(InputConstants.KEY_V);
        Vec3 covered = context.computeOnClient(GhastCameraMotionClientGameTest::underCross);
        Vec3[] shot = shot(context, server);
        check(covered != null, "The wall should be under the crosshair");
        double miss = covered == null ? 100.0 : covered.subtract(shot[0]).cross(shot[1]).length();
        context.getInput().releaseKey(options -> options.keyJump);
        context.getInput().releaseKey(options -> options.keyUp);
        SuperHappyGhast.LOGGER.info("Motion test: hovering along takes the camera from {} to {}, and a shot passes {} "
                + "blocks from under the crosshair", still, moving, miss);
        check(moving.z > still.z + 0.3 && moving.z < still.z + 3.0, "The camera should trail a little");
        check(miss < 0.5, "The shot passes " + miss + " blocks from under the crosshair");
        context.waitTicks(60);
        check(context.computeOnClient(client -> place(client)).distance(still) < 0.1, "The camera should catch up");
        wall(server, "air");
        server.runCommand("kill @e[type=superhappyghast:charged_fireball]");
        leave(context, server);
    }

    private static void zooms(ClientGameTestContext context, TestServerContext server) {
        board(context, server);
        var input = context.getInput();
        input.lookAt(0.0F, 0.0F);
        context.waitTicks(20);
        double usual = back(context);
        int slot = slot(context);

        // One notch moves a little, over several ticks, and switches no item.
        input.scroll(1.0);
        context.waitTick();
        double first = back(context);
        context.waitTicks(30);
        double notch = back(context);
        check(notch < usual - 1.0 && notch > usual * 0.8 && first > notch + 0.5, "One notch took the camera from " + usual
                + " to " + first + " and then " + notch);
        check(slot(context) == slot, "Zooming switched the item");
        // A trackpad's small steps add up.
        for (int i = 0; i < 20; i++) {
            input.scroll(-0.05);
        }
        context.waitTicks(30);
        check(Math.abs(back(context) - usual) < 0.1, "Small steps should add up to a notch");

        for (String mode : new String[] {"hover", "fly"}) {
            if (mode.equals("fly")) {
                input.pressKey(InputConstants.KEY_X);
                context.waitTicks(40);
            }
            input.scroll(40.0);
            context.waitTicks(50);
            expectZoom(context, mode + " near", usual * CameraZoom.NEAREST);
            context.takeScreenshot(TestScreenshotOptions.of("zoom_" + mode + "_near"));
            input.scroll(-100.0);
            context.waitTicks(50);
            expectZoom(context, mode + " far", usual * CameraZoom.FARTHEST);
            context.takeScreenshot(TestScreenshotOptions.of("zoom_" + mode + "_far"));
            input.scroll(40.0);
            context.waitTicks(50);
        }

        // Near the ghast, a boosted turn still shows it.
        input.holdKey(options -> options.keyUp);
        input.holdKey(InputConstants.KEY_LSHIFT);
        drag(context, 0.8, 0.3);
        context.waitTicks(16);
        context.takeScreenshot(TestScreenshotOptions.of("zoom_fly_near_boosted_turn"));
        drag(context, 0.0, 0.0);
        input.releaseKey(InputConstants.KEY_LSHIFT);
        input.releaseKey(options -> options.keyUp);
        context.waitTicks(60);

        // With the key held, scrolling resizes the circle in fly mode and switches items while hovering.
        double near = back(context);
        double radius = radius(context);
        input.holdKey(InputConstants.KEY_LALT);
        input.scroll(3.0);
        context.waitTicks(20);
        check(radius(context) > radius * 1.3 && Math.abs(back(context) - near) < 0.1, "The key should leave the camera "
                + "alone and resize the circle from " + radius + ", now " + radius(context));
        input.scroll(-3.0);
        context.waitTick();
        check(Math.abs(radius(context) - radius) < 1.0E-6, "Scrolling back should restore the circle");
        input.pressKey(InputConstants.KEY_X);
        context.waitTicks(40);
        near = back(context);
        slot = slot(context);
        input.scroll(-1.0);
        context.waitTicks(20);
        check(slot(context) == (slot + 1) % 9 && Math.abs(back(context) - near) < 0.1, "The key should switch items");
        input.releaseKey(InputConstants.KEY_LALT);

        // In first person the wheel switches items, and with F5 the front view too.
        for (CameraType type : new CameraType[] {CameraType.FIRST_PERSON, CameraType.THIRD_PERSON_FRONT}) {
            view(context, type);
            context.waitTicks(2);
            slot = slot(context);
            input.scroll(-1.0);
            context.waitTicks(2);
            check(slot(context) == (slot + 1) % 9, "Scrolling should switch items in " + type);
        }
        view(context, CameraType.THIRD_PERSON_BACK);
        context.waitTicks(30);
        expectZoom(context, "after other views", usual * CameraZoom.NEAREST);

        // The next ride keeps it. On foot the wheel is vanilla's.
        leave(context, server);
        slot = slot(context);
        input.scroll(-1.0);
        context.waitTicks(2);
        check(slot(context) == (slot + 1) % 9, "Scrolling should switch items on foot");
        board(context, server);
        input.lookAt(0.0F, 0.0F);
        context.waitTicks(40);
        expectZoom(context, "on the next ride", usual * CameraZoom.NEAREST);
        leave(context, server);
    }

    private static void optionsOff(ClientGameTestContext context, TestServerContext server) {
        // Still zoomed in. Without its motion the camera is fixed to the ghast, at any zoom.
        ClientOptions.write("{\"cameraMotion\": false}");
        startFlying(context, server);
        Seen rest = seen(context);
        check(rest.back < 10.0, "Zooming should work without the motion");
        drag(context, 1.0, 0.0);
        context.getInput().holdKey(InputConstants.KEY_LSHIFT);
        context.waitTicks(20);
        Seen turning = seen(context);
        context.takeScreenshot(TestScreenshotOptions.of("motion_option_off"));
        context.getInput().releaseKey(InputConstants.KEY_LSHIFT);
        check(Math.abs(turning.x - rest.x) < 0.02 && Math.abs(turning.faceRight) < 0.2
                && Math.abs(turning.back - rest.back) < 0.1, "With the motion off the ghast moved from " + rest + " to "
                + turning);
        leave(context, server);

        // Without the pilot's camera, everything is vanilla's, and scrolling is as before.
        ClientOptions.write("{\"pilotCamera\": false}");
        startFlying(context, server);
        check(Math.abs(back(context) - 8.0) < 0.1, "Vanilla's camera should be back, not at " + back(context));
        double radius = radius(context);
        context.getInput().scroll(2.0);
        context.waitTicks(20);
        check(radius(context) > radius && Math.abs(back(context) - 8.0) < 0.1, "Scrolling should resize the circle");
        context.getInput().scroll(-2.0);
        leave(context, server);
        ClientOptions.delete();

        // Put the zoom back for other tests.
        board(context, server);
        context.waitTicks(5);
        context.getInput().scroll(-Math.log(1.0 / CameraZoom.NEAREST) / 0.12);
        context.waitTicks(40);
        check(back(context) > 15.0 && back(context) < PilotFraming.FARTHEST, "The zoom should be back to normal");
        leave(context, server);
    }

    private static void expectZoom(ClientGameTestContext context, String when, double back) {
        Vector3d place = context.computeOnClient(client -> place(client));
        SuperHappyGhast.LOGGER.info("Motion test: zoomed {}, the camera is at {}", when, place);
        // Cruising in fly mode leaves the camera a little behind.
        check(place.z > back - 0.2 && place.z < back + 0.8, when + ", the camera should be " + back + " back, not at "
                + place);
        if (context.computeOnClient(client -> FlightControls.inFlyMode())) {
            Seen ghast = seen(context);
            check(Math.abs(ghast.x) < 0.03 && Math.abs(ghast.y) < 0.03, when + " the ghast should be in the middle of the "
                    + "screen, not at " + ghast);
            return;
        }
        // The crosshair stays clear of the pilot's head and the ghast below it.
        double half = Math.tan(Math.toRadians(context.computeOnClient(client -> client.options.fov().get())) / 2.0);
        check(place.y / place.z / half > 0.1, when + " the pilot is in the crosshair's way: " + place);
    }

    private static void startFlying(ClientGameTestContext context, TestServerContext server) {
        board(context, server);
        view(context, CameraType.THIRD_PERSON_BACK);
        context.getInput().lookAt(0.0F, 0.0F);
        context.waitTicks(10);
        context.getInput().pressKey(InputConstants.KEY_X);
        context.waitTicks(40);
        check(context.computeOnClient(client -> FlightControls.inFlyMode()), "X should start fly mode");
        // Vanilla drops the first movement after grabbing the mouse.
        context.getInput().moveCursor(1, 0);
        context.waitTick();
    }

    // Moves the mouse until the cursor's target is there, as shares of its reach.
    private static void drag(ClientGameTestContext context, double x, double y) {
        ToDoubleFunction<Minecraft> scale = client -> {
            // As vanilla's MouseHandler.turnPlayer, and the mod's degrees for the whole reach.
            double sensitivity = client.options.sensitivity().get() * 0.6 + 0.2;
            return sensitivity * sensitivity * sensitivity * 8.0 * 0.15 / FlightCursor.REACH_DEGREES;
        };
        double perPixel = context.computeOnClient(scale::applyAsDouble);
        Vector3d now = context.computeOnClient(client -> {
            FlightCursor cursor = FlightControls.cursor();
            return cursor == null ? new Vector3d() : new Vector3d(cursor.x(), cursor.y(), 0.0);
        });
        context.getInput().moveCursor((x - now.x) / perPixel, (y - now.y) / perPixel);
    }

    private static double back(ClientGameTestContext context) {
        return context.computeOnClient(client -> place(client).z);
    }

    private static double radius(ClientGameTestContext context) {
        return context.computeOnClient(client -> FlightControls.circle().radius());
    }

    private static int slot(ClientGameTestContext context) {
        return context.computeOnClient(client -> player(client).getInventory().getSelectedSlot());
    }

    private static HappyGhast ghast(Minecraft client) {
        HappyGhast ghast = GhastFlight.pilotedMount(player(client));
        if (ghast == null) {
            throw new AssertionError("Nobody pilots the ghast");
        }
        return ghast;
    }
}
