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
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
                expectFramed(context, name + " in fly mode", true);
                context.getInput().holdKeyFor(options -> options.keyRight, 15);
                context.waitTicks(30);
                expectFramed(context, name + " rolled in fly mode", true);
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

    // The pilot turns round to their ghast. What is under the crosshair is outlined, and a click places there.
    private static void buildsFromTheSeat(ClientGameTestContext context, TestServerContext server) {
        build(server, List.of());
        server.runCommand("give @p minecraft:oak_planks 16");
        context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
        context.getInput().lookAt(0.0F, 0.0F);
        context.waitTicks(40);
        context.getInput().lookAt(180.0F, 60.0F);
        BlockPos aimed = null;
        for (int i = 0; i < 12 && aimed == null; i++) {
            context.waitTick();
            aimed = context.computeOnClient(GhastCameraBuildClientGameTest::agreedCell);
        }
        check(aimed != null, "The crosshair never reached the ghast's top");
        // At once, because the ghast keeps turning after its pilot.
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(3);
        context.takeScreenshot(TestScreenshotOptions.of("build_from_seat_placed"));
        List<BlockPos> placed = server.computeOnServer(mc -> cells(mc.overworld().getEntities(
                EntityTypes.HAPPY_GHAST, ghast -> true).getFirst()));
        SuperHappyGhast.LOGGER.info("Camera test: aimed at {} and placed {}", aimed, placed);
        // The ghast turns on while the key goes down, so the square beside can come under the crosshair.
        check(placed.size() == 1 && aimed != null && placed.getFirst().distManhattan(aimed.above()) <= 1,
                "Aimed at " + aimed + " but placed " + placed);

        // Mine a block of a small wall with the same view. In creative one hit breaks it.
        List<BlockPos> wall = new ArrayList<>(line(new BlockPos(-2, 0, -1), 1, 0, 0, 4));
        wall.addAll(line(new BlockPos(-2, 1, -1), 1, 0, 0, 4));
        build(server, wall);
        server.runCommand("clear @p");
        context.getInput().lookAt(0.0F, 0.0F);
        context.waitTicks(40);
        float yaw = context.computeOnClient(client -> player(client).getYRot());
        context.getInput().lookAt(yaw + 180.0F, 35.0F);
        aimed = null;
        for (int i = 0; i < 12 && aimed == null; i++) {
            context.waitTick();
            aimed = context.computeOnClient(GhastCameraBuildClientGameTest::agreedCell);
        }
        check(aimed != null, "The crosshair never reached the blocks");
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(3);
        check(server.computeOnServer(mc -> cells(mc.overworld().getEntities(EntityTypes.HAPPY_GHAST, ghast -> true)
                .getFirst()).size()) == wall.size() - 1, "The pilot should mine the block under the crosshair");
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

    /** Checks through the game's camera that the middle of the screen is free, and that everything is on screen. */
    private static void expectFramed(ClientGameTestContext context, String what, boolean fits) {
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
            double clear = PilotFraming.CLEAR - TOLERANCE;
            if (maxY > -clear && maxX > -clear && minX < clear) {
                return "the middle isn't free";
            }
            boolean visible = minX >= -aspect - TOLERANCE && maxX <= aspect + TOLERANCE && maxY <= 1.0 + TOLERANCE
                    && minY >= hotbar - TOLERANCE;
            return fits && !visible ? "it isn't all on screen" : "";
        });
        check(problem.isEmpty(), what + ": " + problem);
    }
}
