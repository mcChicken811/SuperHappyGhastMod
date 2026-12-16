package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckGrid;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import io.github.mcchicken811.superhappyghast.flight.PilotFraming;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.board;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.check;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.covered;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.forward;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.place;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.player;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.shot;
import static io.github.mcchicken811.superhappyghast.GhastCameraClientGameTest.view;

/** The pilot's camera with builds of every shape on the ghast, and building from that view. */
public class GhastCameraBuildClientGameTest implements FabricClientGameTest {
    private static final double TOLERANCE = 0.03;

    @Override
    public void runTest(ClientGameTestContext context) {
        ClientOptions.delete();
        int fov = context.computeOnClient(client -> client.options.fov().get());
        int[] window = context.computeOnClient(client -> new int[] {client.getWindow().getWidth(),
                client.getWindow().getHeight()});
        try (var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("gamemode creative @p");
            view(context, CameraType.FIRST_PERSON);
            board(context, server);

            for (Map.Entry<String, List<BlockPos>> build : builds().entrySet()) {
                String name = build.getKey();
                build(server, build.getValue());
                for (int pitch : new int[] {0, 45, 89, -45, -75}) {
                    context.getInput().lookAt(0.0F, pitch);
                    context.waitTicks(40);
                    expectFramed(context, name + " at pitch " + pitch, true);
                    if (pitch == 0 || name.equals("house") || name.equals("tower")) {
                        context.takeScreenshot(TestScreenshotOptions.of("build_" + name + "_hover_" + pitch));
                    }
                }
                context.getInput().lookAt(0.0F, 0.0F);
                context.waitTicks(20);
                context.getInput().pressKey(InputConstants.KEY_X);
                context.waitTicks(40);
                expectCentred(context, name + " in fly mode");
                context.getInput().holdKeyFor(options -> options.keyRight, 15);
                context.waitTicks(30);
                expectCentred(context, name + " rolled in fly mode");
                context.takeScreenshot(TestScreenshotOptions.of("build_" + name + "_fly"));
                context.getInput().pressKey(InputConstants.KEY_X);
                context.waitTicks(40);
            }

            otherScreens(context, server);
            context.runOnClient(client -> client.options.fov().set(fov));
            context.getInput().resizeWindow(window[0], window[1]);
            context.waitTicks(5);
            shotsPassTheBuild(context, server);
            easesWhenBuilt(context, server);
            easesBetweenModes(context, server);
            clicksPassTheBuildInFlyMode(context, server);
            buildsFromTheSeat(context, server);
        } finally {
            context.runOnClient(client -> client.options.fov().set(fov));
            context.getInput().resizeWindow(window[0], window[1]);
        }
    }

    private static Map<String, List<BlockPos>> builds() {
        Map<String, List<BlockPos>> builds = new LinkedHashMap<>();
        builds.put("bare", List.of());
        // Walls around the edge, open at the pilot's seat, with a roof behind: 50 blocks.
        List<BlockPos> house = new ArrayList<>();
        for (int y = 0; y < 4; y++) {
            for (int x = DeckGrid.MIN; x <= DeckGrid.MAX; x++) {
                for (int z = DeckGrid.MIN; z <= DeckGrid.MAX; z++) {
                    boolean edge = x == DeckGrid.MIN || x == DeckGrid.MAX || z == DeckGrid.MIN;
                    boolean seat = z == DeckGrid.MAX && x > DeckGrid.MIN && x < DeckGrid.MAX;
                    if (y < 3 ? edge && !seat : z < DeckGrid.MAX) {
                        house.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        builds.put("house", house);
        builds.put("tower", line(new BlockPos(-2, 0, -2), 0, 1, 0, 20));
        builds.put("wide", line(new BlockPos(1, 0, -1), 1, 0, 0, 20));
        builds.put("ahead", line(new BlockPos(-2, 0, 1), 0, 0, 1, 15));
        builds.put("tail", line(new BlockPos(0, 0, -2), 0, 0, -1, 15));
        List<BlockPos> hanging = new ArrayList<>(line(new BlockPos(1, 0, -1), 1, 0, 0, 2));
        hanging.addAll(line(new BlockPos(2, -1, -1), 0, -1, 0, 15));
        builds.put("hanging", hanging);
        return builds;
    }

    private static List<BlockPos> line(BlockPos from, int dx, int dy, int dz, int count) {
        List<BlockPos> cells = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cells.add(from.offset(dx * i, dy * i, dz * i));
        }
        return cells;
    }

    // The camera depends on the field of view and the window, and still does its best when nothing fits.
    private static void otherScreens(ClientGameTestContext context, TestServerContext server) {
        for (int[] screen : new int[][] {{110, 854, 480}, {50, 854, 480}, {70, 1280, 480}, {70, 600, 600}}) {
            context.runOnClient(client -> client.options.fov().set(screen[0]));
            context.getInput().resizeWindow(screen[1], screen[2]);
            for (String name : List.of("house", "tower")) {
                build(server, builds().getOrDefault(name, List.of()));
                context.getInput().lookAt(0.0F, 0.0F);
                context.waitTicks(40);
                String screenName = screen[0] + "_" + screen[1] + "x" + screen[2];
                expectFramed(context, name + " on a screen of " + screenName, true);
                context.takeScreenshot(TestScreenshotOptions.of("build_" + name + "_" + screenName));
            }
        }
        // Fifty blocks straight up through a narrow view don't fit. The middle still stays free.
        context.runOnClient(client -> client.options.fov().set(30));
        context.getInput().resizeWindow(854, 480);
        build(server, line(new BlockPos(0, 0, -2), 0, 1, 0, DeckGrid.LIMIT));
        context.waitTicks(40);
        expectFramed(context, "a tower that can't fit", false);
        check(Math.abs(context.computeOnClient(client -> place(client).z) - PilotFraming.FARTHEST) < 0.5,
                "The camera should go no further than its limit");
        context.takeScreenshot(TestScreenshotOptions.of("build_too_tall"));
        context.runOnClient(client -> client.options.fov().set(70));
        context.waitTicks(40);
        expectFramed(context, "fifty blocks up", true);
        context.takeScreenshot(TestScreenshotOptions.of("build_fifty_up"));
    }

    private static void shotsPassTheBuild(ClientGameTestContext context, TestServerContext server) {
        build(server, builds().getOrDefault("tower", List.of()));
        server.runCommand("execute at @p run fill ~-30 ~-20 ~40 ~30 ~25 ~40 minecraft:light_blue_concrete");
        context.getInput().lookAt(0.0F, 0.0F);
        context.waitTicks(40);
        check(context.computeOnClient(client -> client.level != null && !(client.hitResult instanceof BlockHitResult hit
                && DeckRegion.at(client.level, hit.getBlockPos()) != null)), "The crosshair should be clear of the build");
        Vec3 target = context.computeOnClient(client -> covered(client));
        context.getInput().pressKey(InputConstants.KEY_V);
        Vec3[] shot = shot(context, server);
        double miss = target.subtract(shot[0]).cross(shot[1]).length();
        SuperHappyGhast.LOGGER.info("Camera test: past a tower, the shot misses by {}", miss);
        check(miss < 0.5, "The shot passes " + miss + " blocks from under the crosshair");
        server.runCommand("kill @e[type=superhappyghast:charged_fireball]");
        // The pilot flies on from here later.
        server.runCommand("execute at @p run fill ~-30 ~-20 ~40 ~30 ~25 ~40 minecraft:air");
    }

    private static void easesWhenBuilt(ClientGameTestContext context, TestServerContext server) {
        build(server, List.of());
        context.waitTicks(40);
        Vector3d last = context.computeOnClient(client -> place(client));
        build(server, builds().getOrDefault("tower", List.of()));
        double fastest = 0.0;
        double travelled = 0.0;
        for (int i = 0; i < 40; i++) {
            context.waitTick();
            Vector3d now = context.computeOnClient(client -> place(client));
            fastest = Math.max(fastest, now.distance(last));
            travelled += now.distance(last);
            last = now;
        }
        SuperHappyGhast.LOGGER.info("Camera test: building a tower moves the camera {} blocks, at most {} in a tick",
                travelled, fastest);
        check(travelled > 4.0 && fastest < travelled * 0.35, "The camera should ease, but moved " + fastest + " of "
                + travelled + " blocks in one tick");
    }

    // The camera goes from beside a tower to behind its middle and back, and gathers speed softly.
    private static void easesBetweenModes(ClientGameTestContext context, TestServerContext server) {
        for (String name : List.of("bare", "house", "tower")) {
            build(server, builds().getOrDefault(name, List.of()));
            context.getInput().lookAt(0.0F, 0.0F);
            context.waitTicks(50);
            for (String mode : List.of("fly", "hover")) {
                Vector3d start = context.computeOnClient(GhastCameraBuildClientGameTest::placeAtTick);
                Vector3d last = start;
                double lastSpeed = 0.0;
                double fastest = 0.0;
                double jolt = 0.0;
                double travelled = 0.0;
                // Pressing a key as a whole takes a tick, which would go unmeasured.
                context.getInput().holdKey(InputConstants.KEY_X);
                for (int tick = 1; tick <= 50; tick++) {
                    context.waitTick();
                    if (tick == 1) {
                        context.getInput().releaseKey(InputConstants.KEY_X);
                    }
                    Vector3d now = context.computeOnClient(GhastCameraBuildClientGameTest::placeAtTick);
                    double speed = now.distance(last);
                    fastest = Math.max(fastest, speed);
                    jolt = Math.max(jolt, Math.abs(speed - lastSpeed));
                    travelled += speed;
                    last = now;
                    lastSpeed = speed;
                }
                double straight = last.distance(start);
                SuperHappyGhast.LOGGER.info("Camera test: {} to {} moves the camera {} blocks over {}, at most {} in a tick, "
                        + "changing by at most {}", name, mode, straight, travelled, fastest, jolt);
                check(straight > 3.0, "The modes should have different places");
                check(travelled < straight * 1.1 + 0.5, "The camera should go straight there, but took " + travelled
                        + " blocks for " + straight);
                check(fastest < straight * 0.15 + 0.1 && jolt < straight * 0.08 + 0.1, name + " to " + mode
                        + " should be smooth, but moved " + fastest + " blocks in a tick, changing by " + jolt);
            }
        }
        // Again for pictures, with the tower still there. Taking one lets the game go on, so it can't be done above.
        for (String mode : List.of("fly", "hover")) {
            context.getInput().pressKey(InputConstants.KEY_X);
            for (int picture = 1; picture <= 3; picture++) {
                context.waitTicks(3);
                context.takeScreenshot(TestScreenshotOptions.of("build_tower_to_" + mode + "_" + picture));
            }
            context.waitTicks(40);
        }
    }

    // At the end of the tick, because the last frame can be from any moment of it.
    private static Vector3d placeAtTick(Minecraft client) {
        client.gameRenderer.update(DeltaTracker.ONE);
        Camera camera = client.gameRenderer.mainCamera();
        Vec3 offset = camera.position().subtract(player(client).getEyePosition(1.0F));
        return new Quaterniond(camera.rotation()).transformInverse(new Vector3d(offset.x, offset.y, offset.z));
    }

    // The cross is in front of the ghast and its build in fly mode. What the pilot clicks is behind them.
    private static void clicksPassTheBuildInFlyMode(ClientGameTestContext context, TestServerContext server) {
        for (String name : List.of("bare", "house")) {
            build(server, builds().getOrDefault(name, List.of()));
            int blocks = placed(server).size();
            context.getInput().lookAt(0.0F, 0.0F);
            context.waitTicks(20);
            context.getInput().pressKey(InputConstants.KEY_X);
            context.waitTicks(40);
            String inTheWay = context.computeOnClient(client -> {
                HitResult result = client.hitResult;
                return result == null || result.getType() == HitResult.Type.MISS ? "" : result instanceof EntityHitResult entity
                        ? entity.getEntity().toString() : result instanceof BlockHitResult block && client.level != null
                        ? client.level.getBlockState(block.getBlockPos()) + " at " + block.getBlockPos() : result.toString();
            });
            check(inTheWay.isEmpty(), "With nothing in reach ahead of the " + name + " ghast, the cross hit " + inTheWay);
            context.getInput().pressKey(options -> options.keyAttack);
            context.waitTicks(5);
            check(placed(server).size() == blocks, "The click took a block off the ghast");

            // Just ahead of the ghast, within reach.
            Vec3 near = context.computeOnClient(client -> {
                Camera camera = client.gameRenderer.mainCamera();
                return camera.position().add(forward(camera).scale(place(client).z + 3.0));
            });
            server.runCommand("setblock " + GhastCameraClientGameTest.block(near) + " minecraft:gold_block");
            context.waitTicks(3);
            check(context.computeOnClient(client -> client.hitResult instanceof BlockHitResult hit
                    && hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(BlockPos.containing(near))),
                    "The pilot should reach the block behind the cross, past the " + name + " ghast");
            context.takeScreenshot(TestScreenshotOptions.of("build_" + name + "_fly_reach"));
            server.runCommand("setblock " + GhastCameraClientGameTest.block(near) + " minecraft:air");
            context.getInput().pressKey(InputConstants.KEY_X);
            context.waitTicks(40);
        }
    }

    // The pilot turns round to their ghast and works on it in their own time. It holds its heading meanwhile.
    private static void buildsFromTheSeat(ClientGameTestContext context, TestServerContext server) {
        build(server, List.of());
        server.runCommand("gamemode survival @p");
        server.runCommand("clear @p");
        server.runCommand("give @p minecraft:oak_planks 16");
        context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
        context.getInput().lookAt(0.0F, 0.0F);
        context.waitTicks(40);

        // Three in a row, each where the outline was.
        List<BlockPos> expected = new ArrayList<>();
        for (float[] look : new float[][] {{150.0F, 60.0F}, {180.0F, 60.0F}, {210.0F, 60.0F}}) {
            context.getInput().lookAt(look[0], look[1]);
            context.waitTicks(40);
            BlockPos aimed = context.computeOnClient(GhastCameraBuildClientGameTest::agreedCell);
            if (aimed == null) {
                throw new AssertionError("Looking at " + look[0] + " should put the crosshair on the ghast");
            }
            check(Objects.equals(aimed, outlined(context)), "The outline is at " + outlined(context) + ", not at " + aimed);
            context.takeScreenshot(TestScreenshotOptions.of("build_from_seat_" + (int) look[0]));
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(5);
            expected.add(aimed.above());
            check(placed(server).size() == expected.size() && placed(server).containsAll(expected),
                    "Expected " + expected + " but found " + placed(server));
        }

        // Mine one by hand. Dirt takes a rider almost four seconds.
        List<BlockPos> wall = line(new BlockPos(-2, 0, -1), 1, 0, 0, 4);
        build(server, wall);
        server.runOnServer(mc -> {
            HappyGhast ghast = mc.overworld().getEntities(EntityTypes.HAPPY_GHAST, any -> true).getFirst();
            wall.forEach(cell -> mc.overworld().setBlockAndUpdate(new DeckRegion(ghast).anchor(cell),
                    Blocks.DIRT.defaultBlockState()));
        });
        server.runCommand("clear @p");
        context.getInput().lookAt(180.0F, 45.0F);
        context.waitTicks(40);
        BlockPos mined = context.computeOnClient(GhastCameraBuildClientGameTest::agreedCell);
        check(mined != null && wall.contains(mined), "The crosshair should be on the dirt, not " + mined);
        context.getInput().holdKey(options -> options.keyAttack);
        context.waitTicks(40);
        check(placed(server).size() == 4, "Mining should take a while");
        context.takeScreenshot(TestScreenshotOptions.of("build_from_seat_mining"));
        for (int i = 0; i < 80 && placed(server).size() == 4; i++) {
            context.waitTick();
        }
        context.getInput().releaseKey(options -> options.keyAttack);
        check(placed(server).size() == 3 && !placed(server).contains(mined), "The pilot should have mined " + mined);

        // Open a chest.
        BlockPos chest = new BlockPos(0, 0, -1);
        build(server, List.of());
        server.runOnServer(mc -> {
            HappyGhast ghast = mc.overworld().getEntities(EntityTypes.HAPPY_GHAST, any -> true).getFirst();
            mc.overworld().setBlockAndUpdate(new DeckRegion(ghast).anchor(chest), Blocks.CHEST.defaultBlockState());
        });
        // It stands a little to the side of straight behind.
        context.getInput().lookAt(-166.0F, 45.0F);
        context.waitTicks(40);
        check(Blocks.CHEST == context.computeOnClient(client -> client.hitResult instanceof BlockHitResult hit
                && client.level != null ? client.level.getBlockState(hit.getBlockPos()).getBlock() : Blocks.AIR),
                "The crosshair should be on the chest");
        context.getInput().pressKey(options -> options.keyUse);
        context.waitFor(client -> client.player != null && client.player.containerMenu instanceof ChestMenu);
        context.waitTicks(10);
        context.takeScreenshot(TestScreenshotOptions.of("build_from_seat_chest"));
        check(context.computeOnClient(client -> client.player != null
                && client.player.containerMenu instanceof ChestMenu), "The chest should stay open");
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitFor(client -> client.gui.screen() == null);

        movingOffAndStopping(context, server);
    }

    // With a tall build, the camera has the furthest to go when a key is pressed or let go. It mustn't jump.
    private static void movingOffAndStopping(ClientGameTestContext context, TestServerContext server) {
        build(server, builds().getOrDefault("tower", List.of()));
        float heading = context.computeOnClient(client -> player(client).getVehicle() instanceof HappyGhast ghast
                ? ghast.getYRot() : 0.0F);
        context.getInput().lookAt(heading + 150.0F, 20.0F);
        context.waitTicks(40);
        double fastest = 0.0;
        double jolt = 0.0;
        Vector3d last = context.computeOnClient(client -> place(client));
        double lastSpeed = 0.0;
        for (int tick = 0; tick < 50; tick++) {
            if (tick == 5) {
                context.getInput().holdKey(options -> options.keyUp);
            } else if (tick == 12) {
                context.getInput().releaseKey(options -> options.keyUp);
            }
            context.waitTick();
            Vector3d now = context.computeOnClient(client -> place(client));
            double speed = now.distance(last);
            fastest = Math.max(fastest, speed);
            jolt = Math.max(jolt, Math.abs(speed - lastSpeed));
            last = now;
            lastSpeed = speed;
        }
        SuperHappyGhast.LOGGER.info("Camera test: moving off and stopping under a tower moves the camera at most {} blocks "
                + "in a tick, changing by at most {}", fastest, jolt);
        check(fastest < 2.0 && jolt < 0.8, "The camera moved " + fastest + " blocks in a tick, changing by " + jolt);
    }

    private static List<BlockPos> placed(TestServerContext server) {
        return server.computeOnServer(mc -> cells(mc.overworld().getEntities(EntityTypes.HAPPY_GHAST, any -> true)
                .getFirst()));
    }

    private static @Nullable BlockPos outlined(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            BlockOutlineRenderState outline =
                    client.gameRenderer.gameRenderState().levelRenderState.blockOutlineRenderState;
            DeckRegion region = client.level != null && outline != null
                    ? DeckRegion.at(client.level, outline.pos()) : null;
            return region != null && outline != null ? region.cell(outline.pos()) : null;
        });
    }

    /** The ghast's cell the game picked, if the camera's own line of sight meets the same one within reach. */
    private static @Nullable BlockPos agreedCell(Minecraft client) {
        if (client.level == null || !(client.hitResult instanceof BlockHitResult picked)) {
            return null;
        }
        DeckRegion region = DeckRegion.at(client.level, picked.getBlockPos());
        if (region == null) {
            return null;
        }
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Camera camera = client.gameRenderer.mainCamera();
        BlockHitResult seen = GhastDeck.clip(region.ghast(), camera.position(),
                camera.position().add(forward(camera).scale(60.0)), region.ghast().getPosition(partialTick),
                GhastFrame.rotation(region.ghast(), partialTick), CollisionContext.empty(),
                GhastDeck.isBuilding(player(client)));
        BlockPos cell = region.cell(picked.getBlockPos());
        SuperHappyGhast.LOGGER.info("Camera test: picked {}, and the crosshair covers {}", cell,
                seen != null ? region.cell(seen.getBlockPos()) : null);
        return seen != null && region.cell(seen.getBlockPos()).equals(cell) ? cell : null;
    }

    private static List<BlockPos> cells(HappyGhast ghast) {
        return DeckBlocks.of(ghast).all().stream().map(DeckBlock::cell).toList();
    }

    /** Replaces what stands on the ghast, checkered to show its size. */
    private static void build(TestServerContext server, List<BlockPos> cells) {
        server.runOnServer(mc -> {
            HappyGhast ghast = mc.overworld().getEntities(EntityTypes.HAPPY_GHAST, any -> true).getFirst();
            int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
            for (BlockPos cell : cells(ghast)) {
                mc.overworld().setBlock(new DeckRegion(ghast).anchor(cell), Blocks.AIR.defaultBlockState(), flags);
            }
            for (BlockPos cell : cells) {
                BlockState state = ((cell.getX() + cell.getY() + cell.getZ()) & 1) == 0
                        ? Blocks.OAK_PLANKS.defaultBlockState() : Blocks.BRICKS.defaultBlockState();
                check(mc.overworld().setBlock(new DeckRegion(ghast).anchor(cell), state, flags), "No room at " + cell);
            }
        });
    }

    /** Checks that the middle of the screen is free while hovering, and that everything is on screen. */
    private static void expectFramed(ClientGameTestContext context, String what, boolean fits) {
        expectOnScreen(context, what, fits, false);
    }

    /** Checks that the middle of the ghast and its build is in the middle of the screen, and everything on screen. */
    private static void expectCentred(ClientGameTestContext context, String what) {
        expectOnScreen(context, what, true, true);
    }

    // Through the game's camera.
    private static void expectOnScreen(ClientGameTestContext context, String what, boolean fits, boolean centred) {
        String problem = context.computeOnClient(client -> {
            HappyGhast ghast = ShootFireballPayload.frontSeatMount(player(client));
            if (ghast == null) {
                return "nobody pilots";
            }
            float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            Vec3 position = ghast.getPosition(partialTick);
            Quaterniond body = GhastFrame.rotation(ghast, partialTick);
            Camera camera = client.gameRenderer.mainCamera();
            List<AABB> parts = new ArrayList<>(List.of(new AABB(-2.0, 0.0, -2.0, 2.0, 4.0, 2.0)));
            cells(ghast).forEach(cell -> parts.add(new AABB(cell).move(0.0, DeckGrid.TOP, 0.0)));
            double half = Math.tan(Math.toRadians(client.options.fov().get()) / 2.0);
            double minX = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE;
            double minY = Double.MAX_VALUE;
            double maxY = -Double.MAX_VALUE;
            for (AABB part : parts) {
                for (int i = 0; i < 8; i++) {
                    Vec3 corner = position.add(GhastFrame.fromFeet(ghast, new Vec3((i & 1) == 0 ? part.minX : part.maxX,
                            (i & 2) == 0 ? part.minY : part.maxY, (i & 4) == 0 ? part.minZ : part.maxZ), body))
                            .subtract(camera.position());
                    Vector3d seen = new Quaterniond(camera.rotation()).transformInverse(
                            new Vector3d(corner.x, corner.y, corner.z));
                    minX = Math.min(minX, seen.x / -seen.z / half);
                    maxX = Math.max(maxX, seen.x / -seen.z / half);
                    minY = Math.min(minY, seen.y / -seen.z / half);
                    maxY = Math.max(maxY, seen.y / -seen.z / half);
                }
            }
            double aspect = (double) client.getWindow().getWidth() / client.getWindow().getHeight();
            double hotbar = -1.0 + 2.0 * 40.0 / client.getWindow().getGuiScaledHeight();
            SuperHappyGhast.LOGGER.info("Camera test: {}: camera at {}, seen from {}, {} to {}, {} in half heights",
                    what, place(client), minX, minY, maxX, maxY);
            if (centred) {
                AABB all = parts.stream().reduce(AABB::minmax).orElseThrow();
                Vec3 middle = position.add(GhastFrame.fromFeet(ghast, all.getCenter(), body)).subtract(camera.position());
                Vector3d seen = new Quaterniond(camera.rotation()).transformInverse(
                        new Vector3d(middle.x, middle.y, middle.z));
                if (Math.hypot(seen.x, seen.y) / -seen.z / half > TOLERANCE) {
                    return "its middle is at " + seen;
                }
            }
            double clear = PilotFraming.CLEAR - TOLERANCE;
            if (!centred && maxY > -clear && maxX > -clear && minX < clear) {
                return "the middle isn't free";
            }
            boolean visible = minX >= -aspect - TOLERANCE && maxX <= aspect + TOLERANCE && maxY <= 1.0 + TOLERANCE
                    && minY >= hotbar - TOLERANCE;
            return fits && !visible ? "it isn't all on screen" : "";
        });
        check(problem.isEmpty(), what + ": " + problem);
    }
}
