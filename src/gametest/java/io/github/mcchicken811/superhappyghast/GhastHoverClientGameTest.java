package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.Vec3;

import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.GHAST;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.board;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.check;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.covered;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.leave;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.player;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.shot;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.view;

/** Steering in hover mode with real keys: the ghast holds its heading until the pilot moves it. */
public class GhastHoverClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        ClientOptions.delete();
        try (var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("gamemode creative @p");
            for (CameraType type : new CameraType[] {CameraType.FIRST_PERSON, CameraType.THIRD_PERSON_BACK}) {
                board(context, server);
                view(context, type);
                context.waitTicks(20);
                holds(context, server, type);
                turnsWhileMoving(context, server, type);
                leave(context, server);
            }
            shootsBehind(context, server);
        }
    }

    // Looking every way for five seconds, and going up and down, doesn't turn the ghast.
    private static void holds(ClientGameTestContext context, TestServerContext server, CameraType type) {
        float heading = heading(context);
        for (int tick = 0; tick < 100; tick++) {
            context.getInput().lookAt(tick * 11.0F, 60.0F * Mth.sin(tick * 0.2F));
            context.waitTick();
            expectHeading(context, server, heading, 0.01F, "looking round in " + type);
        }
        context.getInput().lookAt(heading + 135.0F, 20.0F);
        context.waitTicks(10);
        context.takeScreenshot(TestScreenshotOptions.of("hover_look_back_" + type.name().toLowerCase()));
        Vec3 start = position(context);
        context.getInput().holdKeyFor(options -> options.keyJump, 20);
        Vec3 high = position(context);
        context.getInput().holdKeyFor(InputConstants.KEY_LSHIFT, 20);
        Vec3 low = position(context);
        check(high.y > start.y + 0.5 && low.y < high.y - 0.2, "The ghast should rise and sink: " + start + high + low);
        check(high.subtract(start).horizontalDistance() < 0.1 && low.subtract(high).horizontalDistance() < 0.1,
                "The ghast should go straight up and down");
        expectHeading(context, server, heading, 0.01F, "rising and sinking in " + type);
    }

    // Forward while looking behind flies that way at once, and the ghast turns after the look without a jerk.
    private static void turnsWhileMoving(ClientGameTestContext context, TestServerContext server, CameraType type) {
        context.waitTicks(40);
        float heading = heading(context);
        float look = heading + 160.0F;
        context.getInput().lookAt(look, 0.0F);
        context.waitTicks(5);
        Vec3 last = position(context);
        float lastHeading = heading;
        double worst = 0.0;
        float fastest = 0.0F;
        context.getInput().holdKey(options -> options.keyUp);
        for (int tick = 0; tick < 12; tick++) {
            context.waitTick();
            Vec3 now = position(context);
            float nowHeading = heading(context);
            Vec3 moved = now.subtract(last);
            if (moved.horizontalDistance() > 0.02) {
                double course = Math.toDegrees(Math.atan2(-moved.x, moved.z));
                worst = Math.max(worst, Math.abs(Mth.wrapDegrees(course - look)));
            }
            float step = Mth.wrapDegrees(nowHeading - lastHeading);
            check(step >= 0.0F, "The ghast should turn the short way");
            fastest = Math.max(fastest, step);
            last = now;
            lastHeading = nowHeading;
        }
        SuperHappyGhast.LOGGER.info("Hover test: in {} the ghast turned {} degrees in 12 ticks, at most {} in one, and "
                + "flew at most {} degrees off the look", type, lastHeading - heading, fastest, worst);
        check(worst < 3.0, "The ghast flew " + worst + " degrees off the look");
        check(fastest < 11.0F && lastHeading - heading > 45.0F, "The ghast turned oddly, at most " + fastest);

        // Letting go stops the turn. The ghast's inertia carries it a little further.
        context.getInput().releaseKey(options -> options.keyUp);
        context.waitTicks(15);
        check(Mth.wrapDegrees(heading(context) - lastHeading) < 12.0F, "The turn ran on from " + lastHeading + " to "
                + heading(context));
        float stopped = heading(context);
        check(Math.abs(Mth.wrapDegrees(look - stopped)) > 30.0F, "The turn shouldn't be over yet");
        context.waitTicks(40);
        expectHeading(context, server, stopped, 0.01F, "after letting go in " + type);

        // Sideways and back turn it too, all the way.
        context.getInput().holdKeyFor(options -> options.keyLeft, 80);
        expectHeading(context, server, look, 3.0F, "flying sideways in " + type);
        context.getInput().lookAt(look - 90.0F, 0.0F);
        context.getInput().holdKeyFor(options -> options.keyDown, 80);
        expectHeading(context, server, look - 90.0F, 3.0F, "flying backward in " + type);
    }

    // The ghast keeps facing south while its pilot shoots at a wall behind it.
    private static void shootsBehind(ClientGameTestContext context, TestServerContext server) {
        view(context, CameraType.FIRST_PERSON);
        board(context, server);
        float heading = heading(context);
        server.runCommand("execute at " + GHAST + " run fill ~-25 ~-15 ~-30 ~25 ~25 ~-30 minecraft:stone");
        context.getInput().lookAt(180.0F, 0.0F);
        context.waitTicks(40);
        Vec3 target = context.computeOnClient(client -> covered(client));
        context.getInput().pressKey(InputConstants.KEY_V);
        Vec3[] shot = shot(context, server);
        double miss = target.subtract(shot[0]).cross(shot[1]).length();
        SuperHappyGhast.LOGGER.info("Hover test: a shot behind starts at {} on a ghast at {}, and misses by {}", shot[0],
                position(context), miss);
        check(miss < 0.5 && shot[1].z < -0.9, "The shot behind passes " + miss + " blocks from the crosshair");
        context.waitTicks(3);
        context.takeScreenshot(TestScreenshotOptions.of("hover_shot_behind"));
        // It flies back through the ghast and reaches the wall.
        for (int i = 0; i < 100 && shots(server) > 0; i++) {
            context.waitTick();
        }
        check(shots(server) == 0, "The shot should reach the wall");
        check(server.computeOnServer(mc -> {
            HappyGhast ghast = mc.overworld().getEntities(EntityTypes.HAPPY_GHAST, any -> true).getFirst();
            return ghast.getHealth() == ghast.getMaxHealth();
        }), "The shot shouldn't harm its own ghast");
        expectHeading(context, server, heading, 0.01F, "after shooting behind");
    }

    private static int shots(TestServerContext server) {
        return server.computeOnServer(mc -> mc.overworld().getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL,
                shot -> true).size());
    }

    /** Checks body and head on both sides. The server's ghast is what other players see. */
    private static void expectHeading(ClientGameTestContext context, TestServerContext server, float heading,
            float tolerance, String when) {
        context.runOnClient(client -> check(faces(mount(client), heading, tolerance), "The ghast should face " + heading
                + " " + when + ", not " + mount(client).getYRot()));
        server.runOnServer(mc -> {
            HappyGhast ghast = mc.overworld().getEntities(EntityTypes.HAPPY_GHAST, any -> true).getFirst();
            check(faces(ghast, heading, tolerance), "On the server the ghast should face " + heading + " " + when
                    + ", not " + ghast.getYRot() + " with its body at " + ghast.yBodyRot);
        });
    }

    private static boolean faces(HappyGhast ghast, float heading, float tolerance) {
        return Math.abs(Mth.wrapDegrees(ghast.getYRot() - heading)) <= tolerance
                && Math.abs(Mth.wrapDegrees(ghast.yBodyRot - heading)) <= tolerance
                && Math.abs(Mth.wrapDegrees(ghast.yHeadRot - heading)) <= tolerance;
    }

    private static float heading(ClientGameTestContext context) {
        return context.computeOnClient(client -> mount(client).getYRot());
    }

    private static Vec3 position(ClientGameTestContext context) {
        return context.computeOnClient(client -> mount(client).position());
    }

    private static HappyGhast mount(Minecraft client) {
        if (player(client).getVehicle() instanceof HappyGhast ghast) {
            return ghast;
        }
        throw new AssertionError("The player isn't on a ghast");
    }
}
