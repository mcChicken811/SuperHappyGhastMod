package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.client.FlightAim;
import io.github.mcchicken811.superhappyghast.client.FlightControls;
import io.github.mcchicken811.superhappyghast.flight.FlightCursor;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

public class GhastFlightAimClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            var input = context.getInput();
            server.runCommand("time set noon");
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~60 ~ "
                    + "{equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            server.runCommand("execute at @p run ride @p mount @e[type=minecraft:happy_ghast,limit=1,sort=nearest]");
            context.waitFor(client -> connection.getClientPlayer().getVehicle() instanceof HappyGhast);
            input.lookAt(0, 0);
            context.waitTicks(40);

            // Put the cursor up and to the right. Chat stops the ghast turning, so the view holds still to measure.
            input.pressKey(InputConstants.KEY_X);
            context.waitTicks(10);
            input.moveCursor(1, 0);
            input.moveCursor(150, -80);
            context.waitTicks(1);
            input.pressKey(options -> options.keyChat);
            context.waitFor(client -> client.gui.screen() != null);
            context.waitTicks(30);
            server.runCommand("execute at @p run fill ~-40 ~-30 ~28 ~40 ~35 ~28 minecraft:stone");
            context.waitTicks(5);

            // Project what the shot aims at through the game's own camera. It must land under the circle.
            for (CameraType view : new CameraType[] {CameraType.FIRST_PERSON, CameraType.THIRD_PERSON_BACK}) {
                context.runOnClient(client -> client.options.setCameraType(view));
                context.waitTicks(3);
                context.takeScreenshot(TestScreenshotOptions.of("fly_aim_" + view.name().toLowerCase()));
                double off = context.computeOnClient(client -> screenDistance(client, aimedBlock(client)));
                SuperHappyGhast.LOGGER.info("Aim test: {} aims {} of half the screen's height off the circle", view,
                        off);
                check(off < 0.03, view + " aims " + off + " off the circle");
            }
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            context.waitTicks(3);

            // With the wall under the cursor, a shot flies to that point, well away from the screen's centre.
            Vec3 target = context.computeOnClient(GhastFlightAimClientGameTest::aimedBlock);
            Vec3 face = context.computeOnClient(GhastFlightAimClientGameTest::face);
            context.runOnClient(client -> client.gui.setScreen(null));
            Vec3[] shot = shoot(context, server);
            double miss = target.subtract(shot[0]).cross(shot[1]).length();
            double angle = degreesBetween(shot[1], face);
            SuperHappyGhast.LOGGER.info("Aim test: the shot passes {} blocks from the target, {} degrees off centre",
                    miss, angle);
            check(miss < 3.0, "The shot passes " + miss + " blocks from the point under the cursor");
            check(angle > 8.0, "The shot went straight ahead instead, " + angle + " degrees off");

            // With only sky under the cursor, a shot goes the way the ghast faces.
            // One layer at a time, because a fill is limited to 32768 blocks.
            for (int ahead = 18; ahead <= 30; ahead++) {
                server.runCommand("execute at @p run fill ~-48 ~-40 ~" + ahead + " ~48 ~45 ~" + ahead
                        + " minecraft:air");
            }
            server.runCommand("kill @e[type=superhappyghast:charged_fireball]");
            context.waitTicks(15);
            check(context.computeOnClient(client -> clip(client) == null), "The cursor should be over the sky");
            Vec3 cursorAim = context.computeOnClient(GhastFlightAimClientGameTest::direction);
            face = context.computeOnClient(GhastFlightAimClientGameTest::face);
            shot = shoot(context, server);
            double offFace = degreesBetween(shot[1], face);
            double offCursor = degreesBetween(shot[1], cursorAim);
            SuperHappyGhast.LOGGER.info("Aim test: with no target the shot is {} degrees from the face, {} from the "
                    + "cursor", offFace, offCursor);
            // The ghast keeps turning toward the cursor for the few ticks between measuring and firing.
            check(offFace < 8.0 && offFace < offCursor, "The shot should follow the face, not the cursor");
        }
    }

    /** Taps V and returns the new shot's position and direction. */
    private static Vec3[] shoot(ClientGameTestContext context, TestServerContext server) {
        context.getInput().pressKey(InputConstants.KEY_V);
        for (int i = 0; i < 10; i++) {
            context.waitTicks(1);
            Vec3[] shot = server.computeOnServer(mc -> {
                var fireballs = mc.overworld().getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL, f -> true);
                return fireballs.isEmpty() ? new Vec3[0] : new Vec3[] {
                        fireballs.getFirst().getBoundingBox().getCenter(),
                        fireballs.getFirst().getDeltaMovement().normalize()};
            });
            if (shot.length > 0) {
                return shot;
            }
        }
        throw new AssertionError("V didn't fire");
    }

    private static Vec3 direction(Minecraft client) {
        Vec3 direction = FlightAim.direction(client);
        if (direction == null) {
            throw new AssertionError("Not in fly mode");
        }
        return direction;
    }

    private static Vec3 face(Minecraft client) {
        Vector3d face = GhastFlight.attitude(ghast(client)).rotation().transform(new Vector3d(0.0, 0.0, 1.0));
        return new Vec3(face.x, face.y, face.z);
    }

    /** What the server's ray would hit: from the pilot's eyes along the aim. */
    private static @Nullable Vec3 clip(Minecraft client) {
        LocalPlayer player = player(client);
        Vec3 eye = GhastFlight.pilotEye(ghast(client), player);
        HitResult hit = player.level().clip(new ClipContext(eye, eye.add(direction(client).scale(128.0)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : null;
    }

    private static Vec3 aimedBlock(Minecraft client) {
        Vec3 hit = clip(client);
        if (hit == null) {
            throw new AssertionError("The cursor should be over the wall");
        }
        return hit;
    }

    /** Distance on screen between a point in the world and the drawn circle, in halves of the screen's height. */
    private static double screenDistance(Minecraft client, Vec3 point) {
        Camera camera = client.gameRenderer.mainCamera();
        Vec3 offset = point.subtract(camera.position());
        Vector3f screen = camera.getViewRotationProjectionMatrix(new Matrix4f())
                .transformProject(new Vector3f((float) offset.x, (float) offset.y, (float) offset.z));
        FlightCursor cursor = FlightControls.cursor();
        if (cursor == null) {
            throw new AssertionError("Not in fly mode");
        }
        double aspect = (double) client.getWindow().getWidth() / client.getWindow().getHeight();
        return Math.hypot(screen.x * aspect - cursor.x() * 2.0 * FlightCursor.SCREEN_REACH,
                screen.y + cursor.y() * 2.0 * FlightCursor.SCREEN_REACH);
    }

    private static double degreesBetween(Vec3 from, Vec3 to) {
        return Math.toDegrees(Math.acos(Math.clamp(from.normalize().dot(to.normalize()), -1.0, 1.0)));
    }

    private static LocalPlayer player(Minecraft client) {
        if (client.player == null) {
            throw new AssertionError("No player");
        }
        return client.player;
    }

    private static HappyGhast ghast(Minecraft client) {
        if (player(client).getVehicle() instanceof HappyGhast ghast) {
            return ghast;
        }
        throw new AssertionError("Rider is not on a Happy Ghast");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
