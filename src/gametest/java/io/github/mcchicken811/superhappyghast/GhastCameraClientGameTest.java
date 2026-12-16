package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.client.PilotCamera;
import io.github.mcchicken811.superhappyghast.flight.PilotView;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.Locale;

/** The pilot's third-person view: switching to it and back, where the camera stands, and what the crosshair aims at. */
public class GhastCameraClientGameTest implements FabricClientGameTest {
    static final String GHAST = "@e[type=minecraft:happy_ghast,limit=1,sort=nearest]";

    @Override
    public void runTest(ClientGameTestContext context) {
        ClientOptions.delete();
        try (var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("gamerule immediate_respawn true");
            // Falling after leaving a ghast would hurt.
            server.runCommand("gamemode creative @p");

            switchesAndRestores(context, server);
            hoverCamera(context, server);
            crosshairAims(context, server);
            wallBehind(context, server);
            flyCamera(context, server);
            optionsOff(context, server);

            // Leaving the world from the pilot's seat.
            view(context, CameraType.FIRST_PERSON);
            board(context, server);
            expectView(context, CameraType.THIRD_PERSON_BACK, "after boarding the last ghast");
        }
        context.waitTicks(2);
        expectView(context, CameraType.FIRST_PERSON, "after leaving the world");
        ClientOptions.delete();
    }

    private static void switchesAndRestores(ClientGameTestContext context, TestServerContext server) {
        // From first person. The view changes with F5 stay until the pilot leaves, and don't change what they get back.
        view(context, CameraType.FIRST_PERSON);
        board(context, server);
        expectView(context, CameraType.THIRD_PERSON_BACK, "in the pilot's seat");
        context.getInput().pressKey(options -> options.keyTogglePerspective);
        context.waitTicks(5);
        expectView(context, CameraType.THIRD_PERSON_FRONT, "after F5");
        context.getInput().pressKey(InputConstants.KEY_Z);
        context.waitFor(client -> player(client).getVehicle() == null);
        context.waitTicks(2);
        expectView(context, CameraType.FIRST_PERSON, "after leaving with the key");

        // From the front view, until the ghast dies.
        view(context, CameraType.THIRD_PERSON_FRONT);
        board(context, server);
        expectView(context, CameraType.THIRD_PERSON_BACK, "after boarding from the front view");
        server.runCommand("kill " + GHAST);
        context.waitFor(client -> !PilotCamera.active(client) && player(client).getVehicle() == null);
        context.waitTicks(2);
        expectView(context, CameraType.THIRD_PERSON_FRONT, "after the ghast died");

        // Until the pilot dies.
        view(context, CameraType.FIRST_PERSON);
        board(context, server);
        expectView(context, CameraType.THIRD_PERSON_BACK, "after boarding again");
        server.runCommand("kill @p");
        context.waitTicks(40);
        expectView(context, CameraType.FIRST_PERSON, "after the pilot died");

        // Until the pilot goes to another dimension.
        board(context, server);
        expectView(context, CameraType.THIRD_PERSON_BACK, "after boarding a third time");
        server.runCommand("execute in minecraft:the_end run tp @p 0 120 0");
        context.waitTicks(60);
        expectView(context, CameraType.FIRST_PERSON, "in another dimension");
        server.runCommand("execute in minecraft:overworld run tp @p 0 110 0");
        context.waitTicks(60);

        // A passenger's view is their own.
        server.runCommand("kill @e[type=minecraft:happy_ghast]");
        summon(server);
        server.runCommand("summon minecraft:pig 0 106 0 {NoAI:1b}");
        server.runCommand("ride @e[type=minecraft:pig,limit=1] mount " + GHAST);
        mount(context, server);
        check(context.computeOnClient(client -> ShootFireballPayload.frontSeatMount(player(client)) == null),
                "The pig should have the pilot's seat");
        expectView(context, CameraType.FIRST_PERSON, "in a passenger seat");
        leave(context, server);
        server.runCommand("kill @e[type=minecraft:pig]");
    }

    private static void hoverCamera(ClientGameTestContext context, TestServerContext server) {
        board(context, server);
        // Something to look at: a wall with a target in the crosshair's way.
        server.runCommand("execute at " + GHAST + " run fill ~-30 ~-20 ~40 ~30 ~25 ~40 minecraft:light_blue_concrete");
        for (float pitch : new float[] {0.0F, 35.0F, -35.0F}) {
            context.getInput().lookAt(0.0F, pitch);
            context.waitTicks(20);
            expectUsualPlace(context, "hovering with pitch " + pitch);
            context.takeScreenshot(TestScreenshotOptions.of("pilot_hover_" + (int) pitch));
        }
    }

    private static void crosshairAims(ClientGameTestContext context, TestServerContext server) {
        // A block well within reach, under the crosshair but above the pilot's look.
        context.getInput().lookAt(0.0F, 0.0F);
        context.waitTicks(20);
        Vec3 near = context.computeOnClient(client -> {
            Camera camera = client.gameRenderer.mainCamera();
            return camera.position().add(forward(camera).scale(place(client).z + 2.5));
        });
        server.runCommand("setblock " + block(near) + " minecraft:gold_block");
        context.waitTicks(5);
        check(context.computeOnClient(client -> client.hitResult instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(
                BlockPos.containing(near))), "The pilot should reach the block under the crosshair");
        context.takeScreenshot(TestScreenshotOptions.of("pilot_hover_reach"));
        server.runCommand("setblock " + block(near) + " minecraft:air");
        context.waitTicks(2);

        // A mob under the crosshair, above the pilot's look.
        server.runCommand(String.format(Locale.ROOT, "summon minecraft:husk %.2f %.2f %.2f "
                + "{NoAI:1b,NoGravity:1b,Silent:1b}", near.x, near.y - 1.0, near.z));
        context.waitTicks(5);
        check(context.computeOnClient(client -> client.hitResult instanceof EntityHitResult), "The husk should be "
                + "under the crosshair");
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(3);
        check(server.computeOnServer(mc -> mc.overworld().getEntities(EntityTypes.HUSK, husk ->
                husk.getHealth() < husk.getMaxHealth()).size() == 1), "The attack should hit the husk");
        server.runCommand("kill @e[type=minecraft:husk]");
        context.waitTicks(25);

        // An egg and an arrow fly to what the crosshair covers. It is near, so the pilot's own look points well below.
        server.runCommand("execute at " + GHAST + " run fill ~-12 ~ ~14 ~12 ~14 ~14 minecraft:stone");
        server.runCommand("give @p minecraft:egg 16");
        server.runCommand("give @p minecraft:bow");
        server.runCommand("give @p minecraft:arrow 16");
        context.waitTicks(5);
        context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
        context.waitTicks(2);
        context.getInput().pressKey(options -> options.keyUse);
        expectThrownAtCrosshair(context, server, EntityTypes.EGG);
        context.getInput().pressKey(options -> options.keyHotbarSlots[1]);
        context.waitTicks(2);
        context.getInput().holdKeyFor(options -> options.keyUse, 25);
        expectThrownAtCrosshair(context, server, EntityTypes.ARROW);
        check(context.computeOnClient(client -> Math.abs(player(client).getXRot()) < 0.01F),
                "The pilot's own look should be back");
        server.runCommand("clear @p");
        server.runCommand("execute at " + GHAST + " run fill ~-12 ~ ~14 ~12 ~14 ~14 minecraft:air");
        context.waitTicks(5);

        for (float[] look : new float[][] {{0.0F, 0.0F}, {12.0F, 8.0F}}) {
            context.getInput().lookAt(look[0], look[1]);
            context.waitTicks(20);
            Vec3 covered = context.computeOnClient(GhastCameraClientGameTest::covered);
            Vec3 alongLook = context.computeOnClient(client -> {
                Vec3 eye = player(client).getEyePosition();
                return clip(client, eye, eye.add(player(client).getLookAngle().scale(100.0)));
            });
            context.getInput().pressKey(InputConstants.KEY_V);
            Vec3[] shot = shot(context, server);
            double miss = covered.subtract(shot[0]).cross(shot[1]).length();
            double missLook = alongLook.subtract(shot[0]).cross(shot[1]).length();
            SuperHappyGhast.LOGGER.info("Camera test: a hover shot passes {} blocks from under the crosshair, {} from "
                    + "the pilot's look", miss, missLook);
            check(miss < 0.5 && missLook > 2.0, "The shot passes " + miss + " blocks from under the crosshair");
            server.runCommand("kill @e[type=superhappyghast:charged_fireball]");
            context.waitTicks(20);
        }
    }

    private static void expectThrownAtCrosshair(ClientGameTestContext context, TestServerContext server,
            EntityType<?> type) {
        Vec3 covered = context.computeOnClient(GhastCameraClientGameTest::covered);
        Vec3 look = context.computeOnClient(client -> player(client).getLookAngle());
        for (int i = 0; i < 10; i++) {
            Vec3[] thrown = server.computeOnServer(mc -> {
                var found = mc.overworld().getEntities(type, entity -> true);
                return found.isEmpty() ? new Vec3[0] : new Vec3[] {found.getFirst().position(),
                        found.getFirst().getDeltaMovement().normalize()};
            });
            if (thrown.length > 0) {
                double off = degrees(thrown[1], covered.subtract(thrown[0]));
                double offLook = degrees(thrown[1], look);
                SuperHappyGhast.LOGGER.info("Camera test: {} flies {} degrees off the crosshair, {} off the look", type,
                        off, offLook);
                check(off < 4.0 && offLook > off + 2.0, type + " flies " + off + " degrees off the crosshair");
                return;
            }
            context.waitTick();
        }
        throw new AssertionError("No " + type);
    }

    private static double degrees(Vec3 from, Vec3 to) {
        return Math.toDegrees(Math.acos(Math.clamp(from.normalize().dot(to.normalize()), -1.0, 1.0)));
    }

    private static void wallBehind(ClientGameTestContext context, TestServerContext server) {
        context.getInput().lookAt(0.0F, 0.0F);
        server.runCommand("execute at " + GHAST + " run fill ~-12 ~-6 ~-9 ~12 ~18 ~-9 minecraft:stone");
        context.waitTicks(20);
        double back = context.computeOnClient(client -> place(client).z);
        check(back > 4.0 && back < 11.0, "The wall should stop the camera, but it is " + back + " back");
        // And a ceiling close above the pilot's head.
        server.runCommand("execute at " + GHAST + " run fill ~-12 ~7 ~-8 ~12 ~7 ~12 minecraft:stone");
        context.waitTicks(5);
        Vector3d place = context.computeOnClient(GhastCameraClientGameTest::place);
        check(place.y < 1.9, "The ceiling should keep the camera down, but it is " + place.y + " up");
        check(context.computeOnClient(client -> client.level != null && client.level.getBlockState(
                BlockPos.containing(client.gameRenderer.mainCamera().position())).isAir()),
                "The camera is in a block");
        context.takeScreenshot(TestScreenshotOptions.of("pilot_hover_walls"));
        server.runCommand("execute at " + GHAST + " run fill ~-12 ~-6 ~-9 ~12 ~18 ~-9 minecraft:air");
        server.runCommand("execute at " + GHAST + " run fill ~-12 ~7 ~-8 ~12 ~7 ~12 minecraft:air");
        context.waitTicks(5);
        leave(context, server);
    }

    private static void flyCamera(ClientGameTestContext context, TestServerContext server) {
        board(context, server);
        var input = context.getInput();
        input.lookAt(0.0F, 0.0F);
        context.waitTicks(20);
        input.pressKey(InputConstants.KEY_X);
        context.waitTicks(20);
        expectCentred(context, "in level flight");
        context.takeScreenshot(TestScreenshotOptions.of("pilot_fly_level"));
        // Roll and turn. The camera trails a little, and goes back to its place in the tilted view.
        input.holdKeyFor(options -> options.keyRight, 12);
        input.moveCursor(1, 0);
        input.moveCursor(200, -120);
        context.waitTicks(12);
        context.takeScreenshot(TestScreenshotOptions.of("pilot_fly_rolled"));
        input.moveCursor(-200, 120);
        context.waitTicks(30);
        expectCentred(context, "after a rolled turn");
        input.pressKey(InputConstants.KEY_X);
        context.waitTicks(60);
        expectUsualPlace(context, "hovering again");
        leave(context, server);
    }

    private static void optionsOff(ClientGameTestContext context, TestServerContext server) {
        ClientOptions.write("{\"pilotThirdPerson\": false, \"pilotCamera\": false}");
        view(context, CameraType.FIRST_PERSON);
        board(context, server);
        expectView(context, CameraType.FIRST_PERSON, "with the switch off");
        view(context, CameraType.THIRD_PERSON_BACK);
        context.waitTicks(5);
        // Vanilla's distance for a Happy Ghast.
        expectPlace(context, new PilotView(0.0, 0.0, 8.0), "with the camera option off");
        check(context.computeOnClient(client -> !PilotCamera.active(client)), "The pilot's camera should be off");
        context.takeScreenshot(TestScreenshotOptions.of("pilot_options_off"));
        leave(context, server);
        expectView(context, CameraType.THIRD_PERSON_BACK, "left alone with the switch off");
        ClientOptions.delete();
    }

    static void summon(TestServerContext server) {
        // High up, with nothing around but what the test builds.
        server.runCommand("execute in minecraft:overworld run tp @p 0 110 0");
        server.runCommand("summon minecraft:happy_ghast 0 100 0 "
                + "{Rotation:[0f,0f],equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
    }

    static void mount(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("execute at @p run ride @p mount " + GHAST);
        context.waitFor(client -> player(client).getVehicle() instanceof HappyGhast);
        context.waitTicks(20);
    }

    /** Boards a new ghast as its pilot. */
    static void board(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("kill @e[type=minecraft:happy_ghast]");
        context.waitTicks(25);
        summon(server);
        mount(context, server);
    }

    static void leave(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("ride @p dismount");
        context.waitFor(client -> player(client).getVehicle() == null);
        context.waitTicks(2);
    }

    static void view(ClientGameTestContext context, CameraType view) {
        context.runOnClient(client -> client.options.setCameraType(view));
    }

    private static void expectView(ClientGameTestContext context, CameraType expected, String when) {
        CameraType view = context.computeOnClient(client -> client.options.getCameraType());
        check(view == expected, "The view should be " + expected + " " + when + ", not " + view);
    }

    private static void expectPlace(ClientGameTestContext context, PilotView expected, String when) {
        Vector3d place = context.computeOnClient(GhastCameraClientGameTest::place);
        check(place.distance(expected.right(), expected.up(), expected.back()) < 0.3,
                "The camera should be at " + expected + " " + when + ", not " + place);
    }

    // Behind and above, for a ghast without a build. The building test checks what that shows.
    private static void expectUsualPlace(ClientGameTestContext context, String when) {
        Vector3d place = context.computeOnClient(GhastCameraClientGameTest::place);
        SuperHappyGhast.LOGGER.info("Camera test: the camera is at {} {}", place, when);
        check(Math.abs(place.x) < 0.3 && place.y > 1.0 && place.y < 6.0 && place.z > 15.0 && place.z < 24.0,
                "The camera should be behind and above " + when + ", not at " + place);
    }

    // In fly mode, straight behind the middle of a ghast without a build, about as far away as while hovering.
    private static void expectCentred(ClientGameTestContext context, String when) {
        Vector3d middle = context.computeOnClient(client -> {
            HappyGhast ghast = ShootFireballPayload.frontSeatMount(player(client));
            if (ghast == null) {
                throw new AssertionError("Nobody pilots the ghast");
            }
            Camera camera = client.gameRenderer.mainCamera();
            Vec3 offset = ghast.getPosition(client.getDeltaTracker().getGameTimeDeltaPartialTick(true))
                    .add(0.0, ghast.getBbHeight() / 2.0, 0.0).subtract(camera.position());
            return new Quaterniond(camera.rotation()).transformInverse(new Vector3d(offset.x, offset.y, offset.z));
        });
        SuperHappyGhast.LOGGER.info("Camera test: the camera sees the ghast's middle at {} {}", middle, when);
        check(Math.hypot(middle.x, middle.y) < 0.3 && middle.z < -14.0 && middle.z > -24.0,
                "The ghast should be in the middle " + when + ", not at " + middle);
    }

    /** Where the camera is from the pilot's eyes, as right, up and back in its own view. */
    static Vector3d place(Minecraft client) {
        Camera camera = client.gameRenderer.mainCamera();
        LocalPlayer player = player(client);
        Vec3 offset = camera.position().subtract(player.getEyePosition(
                client.getDeltaTracker().getGameTimeDeltaPartialTick(true)));
        return new Quaterniond(camera.rotation()).transformInverse(new Vector3d(offset.x, offset.y, offset.z));
    }

    static Vec3 forward(Camera camera) {
        Vector3d forward = new Quaterniond(camera.rotation()).transform(new Vector3d(0.0, 0.0, -1.0));
        return new Vec3(forward.x, forward.y, forward.z);
    }

    /** The point in the middle of the screen, past the ghast. */
    static Vec3 covered(Minecraft client) {
        Camera camera = client.gameRenderer.mainCamera();
        Vec3 forward = forward(camera);
        Vec3 from = camera.position().add(forward.scale(place(client).z));
        return clip(client, from, from.add(forward.scale(100.0)));
    }

    static Vec3 clip(Minecraft client, Vec3 from, Vec3 to) {
        HitResult hit = player(client).level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player(client)));
        check(hit.getType() == HitResult.Type.BLOCK, "There should be a wall ahead");
        return hit.getLocation();
    }

    /** Waits for the new shot and returns its position and direction. */
    static Vec3[] shot(ClientGameTestContext context, TestServerContext server) {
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

    static String block(Vec3 at) {
        var pos = BlockPos.containing(at);
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    static LocalPlayer player(Minecraft client) {
        if (client.player == null) {
            throw new AssertionError("No player");
        }
        return client.player;
    }

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
