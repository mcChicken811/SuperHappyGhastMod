package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import io.github.mcchicken811.superhappyghast.client.ClientConfig;
import io.github.mcchicken811.superhappyghast.client.FlightAim;
import io.github.mcchicken811.superhappyghast.client.FlightControls;
import io.github.mcchicken811.superhappyghast.flight.CrosshairPixels;
import io.github.mcchicken811.superhappyghast.flight.FlightCursor;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

/**
 * Reads the flight crosshair's pixels from the screen. Each frame is drawn twice, with and without the HUD, so every
 * pixel can be compared with what lies behind it.
 */
public class GhastFlightCrosshairClientGameTest implements FabricClientGameTest {
    // Rounding in the blend.
    private static final int EXACT = 2;
    // Shaders smooth over time, so two frames differ. Less than half the contrast on the light and dark walls, so a
    // pixel there can't pass as both inverted and untouched. On grey ones it can.
    private static final int WITH_SHADERS = 40;

    @Override
    public void runTest(ClientGameTestContext context) {
        try (var ownView = ClientOptions.ownView(); var world = context.worldBuilder().create()) {
            // With the line, which is off by default.
            ClientOptions.write("{\"pilotThirdPerson\": false, \"cursorLine\": true}");
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            var input = context.getInput();
            server.runCommand("time set noon");
            // Just below the clouds.
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ 180 ~ "
                    + "{equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            // Almost no speed, so the walls stay where they are.
            server.runCommand("attribute @e[type=minecraft:happy_ghast,limit=1] minecraft:flying_speed base set 0.0001");
            server.runCommand("execute at @p run ride @p mount @e[type=minecraft:happy_ghast,limit=1,sort=nearest]");
            context.waitFor(client -> connection.getClientPlayer().getVehicle() instanceof HappyGhast);
            input.lookAt(0, 0);
            context.waitTicks(40);
            input.pressKey(InputConstants.KEY_X);
            context.waitTicks(10);
            // The ghast doesn't turn while chat is open, and the view holds still. The vignette goes with the HUD, so it
            // would count as a change.
            input.pressKey(options -> options.keyChat);
            context.waitFor(client -> client.gui.screen() != null);
            context.runOnClient(client -> client.options.vignette().set(false));

            // Nothing to hit, so one circle.
            resize(context, 0);
            place(context, 0.5, -0.4);
            compare(context, "sky", false);
            context.runOnClient(client -> client.options.cloudStatus().set(CloudStatus.FANCY));
            context.waitTicks(20);
            place(context, 0.9, -0.15);
            compare(context, "clouds", false);
            place(context, 0.5, -0.4);
            context.runOnClient(client -> client.options.cloudStatus().set(CloudStatus.OFF));
            server.runCommand("time set midnight");
            context.waitTicks(40);
            compare(context, "night_sky", false);
            server.runCommand("time set noon");
            context.waitTicks(40);

            for (String block : new String[] {"white_concrete", "black_concrete", "snow_block", "stone",
                    "smooth_stone", "dirt", "moss_block"}) {
                wall(context, server, block);
                for (int size : new int[] {-100, 0, 100}) {
                    resize(context, size);
                    compare(context, block + (size < 0 ? "_small" : size > 0 ? "_large" : ""), true);
                }
            }
            server.runCommand("time set midnight");
            wall(context, server, "deepslate");
            context.waitTicks(40);
            compare(context, "deepslate_at_night", true);
            server.runCommand("time set noon");
            context.waitTicks(40);

            // Every GUI scale that fits, odd window sizes, and the line at several angles.
            for (String block : new String[] {"white_concrete", "black_concrete"}) {
                wall(context, server, block);
                for (int[] window : new int[][] {{854, 480}, {1281, 721}, {601, 599}}) {
                    input.resizeWindow(window[0], window[1]);
                    context.waitTicks(10);
                    for (int scale = 1; scale <= 3; scale++) {
                        int wanted = scale;
                        context.runOnClient(client -> client.options.guiScale().set(wanted));
                        // A small window limits the scale.
                        if (context.computeOnClient(client -> client.getWindow().getGuiScale()) != scale) {
                            continue;
                        }
                        for (int size : new int[] {-100, 0, 100}) {
                            resize(context, size);
                            place(context, 0.9 * Math.cos(scale + size), -0.5 + 0.3 * Math.sin(scale + size));
                            compare(context, block + "_" + window[0] + "x" + window[1] + "_scale" + scale
                                    + (size < 0 ? "_small" : size > 0 ? "_large" : ""), true);
                        }
                    }
                }
                input.resizeWindow(854, 480);
                context.runOnClient(client -> client.options.guiScale().set(0));
            }

            // The same from behind the ghast.
            resize(context, 0);
            // Beside the ghast. Higher up, shaders draw the edge of the wall's shadow, whose grain changes every frame.
            place(context, -0.9, 0.2);
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.waitTicks(3);
            compare(context, "third_person", true);

            check(context.computeOnClient(client -> ClientConfig.cursorLine()), "The option should have turned the line on");

            // Without the option there is no line. A change applies the next time fly mode starts.
            ClientOptions.write("{\"pilotThirdPerson\": false}");
            context.runOnClient(client -> client.gui.setScreen(null));
            input.pressKey(InputConstants.KEY_X);
            context.waitTicks(40);
            input.pressKey(InputConstants.KEY_X);
            context.waitTicks(10);
            input.pressKey(options -> options.keyChat);
            context.waitFor(client -> client.gui.screen() != null);
            check(context.computeOnClient(client -> !ClientConfig.cursorLine()), "The line should be off by default");
            place(context, -0.9, 0.2);
            context.waitTicks(20);
            compare(context, "third_person_without_line", true);
        } finally {
            context.restoreDefaultGameOptions();
        }
    }

    private static void wall(ClientGameTestContext context, TestServerContext server, String block) {
        server.runCommand("execute at @p run fill ~-45 ~-32 ~28 ~45 ~32 ~28 minecraft:" + block);
        context.waitTicks(15);
    }

    /** Puts the cursor somewhere without a mouse, because an open screen takes the mouse. */
    private static void place(ClientGameTestContext context, double x, double y) {
        context.runOnClient(client -> {
            FlightCursor cursor = cursor();
            cursor.centre();
            cursor.drag(x * FlightCursor.REACH_DEGREES, y * FlightCursor.REACH_DEGREES);
            cursor.follow(10.0);
        });
        context.waitTicks(2);
    }

    /** Makes the circle its default size, the smallest with a negative number or the largest with a positive one. */
    private static void resize(ClientGameTestContext context, int size) {
        context.runOnClient(client -> {
            var circle = FlightControls.circle();
            circle.scroll(-1_000.0);
            // From the smallest to the default size: the difference of their square roots, in notches of 0.02.
            circle.scroll(size == 0 ? (Math.sqrt(0.045) - Math.sqrt(0.025)) / 0.02 : size);
        });
        context.waitTicks(1);
    }

    private static FlightCursor cursor() {
        FlightCursor cursor = FlightControls.cursor();
        if (cursor == null) {
            throw new AssertionError("Not in fly mode");
        }
        return cursor;
    }

    private static void compare(ClientGameTestContext context, String name, boolean target) {
        check(context.computeOnClient(client -> FlightAim.onTarget()) == target, "Wrong number of rings for " + name);
        // Both in one go, so the game doesn't tick in between.
        Frames frames = context.computeOnClient(client -> {
            Crosshair crosshair = Crosshair.of(client, target);
            CompletableFuture<Picture> shown = frame(client, "crosshair_" + name);
            client.gui.hud.toggle();
            CompletableFuture<Picture> behind = frame(client, null);
            client.gui.hud.toggle();
            return new Frames(crosshair, shown, behind);
        });
        context.waitFor(client -> frames.shown.isDone() && frames.behind.isDone());
        check(name, frames.crosshair, frames.shown.join(), frames.behind.join());
    }

    private static CompletableFuture<Picture> frame(Minecraft client, @Nullable String saveAs) {
        client.gameRenderer.update(DeltaTracker.ONE);
        client.gameRenderer.extract(DeltaTracker.ONE, true);
        client.gameRenderer.render();
        RenderSystem.getDevice().createCommandEncoder().submit();
        CompletableFuture<Picture> result = new CompletableFuture<>();
        Screenshot.takeScreenshot(client.gameRenderer.mainRenderTarget(), image -> {
            try (image) {
                if (saveAs != null) {
                    save(image, saveAs);
                }
                result.complete(new Picture(image.getWidth(), image.getPixels()));
            } catch (RuntimeException e) {
                result.completeExceptionally(e);
            }
        });
        return result;
    }

    private static void save(NativeImage image, String name) {
        Path folder = FabricLoader.getInstance().getGameDir().resolve("screenshots");
        try {
            Files.createDirectories(folder);
            image.writeToFile(folder.resolve(name + ".png"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void check(String name, Crosshair crosshair, Picture shown, Picture behind) {
        boolean shaders = FabricLoader.getInstance().isModLoaded("iris");
        int tolerance = shaders ? WITH_SHADERS : EXACT;
        // Shaders change the rest of the picture too, most of all at its borders. An edge would be right by the lines.
        double beside = shaders ? 12.0 : Double.MAX_VALUE;
        int height = shown.pixels.length / shown.width;
        int inverted = 0;
        int middle = 0;
        double contrast = 0.0;
        boolean[][] lines = new boolean[height][shown.width];
        // The hotbar, bars and chat are below.
        for (int y = 0; y < height * 0.68; y++) {
            for (int x = 0; x < shown.width; x++) {
                int now = shown.at(x, y);
                int before = behind.at(x, y);
                double off = crosshair.distance(x + 0.5, y + 0.5);
                // Between the middle of a line and its surroundings lies only rounding.
                if (off > 1.5) {
                    check(off > beside || difference(now, before) <= tolerance, name + ": something is drawn beside the lines at " + x
                            + ", " + y + ", " + hex(before) + " became " + hex(now));
                } else {
                    lines[y][x] = difference(now, ~before) <= tolerance;
                    check(lines[y][x] || difference(now, before) <= tolerance, name + ": neither inverted nor "
                            + "untouched at " + x + ", " + y + ", " + hex(before) + " became " + hex(now));
                    if (lines[y][x]) {
                        inverted++;
                    }
                    // Without the cross, whose open middle counts as part of it here.
                    if (off < -0.25 && Math.hypot(x - crosshair.x, y - crosshair.y) > 5.0 * crosshair.scale) {
                        middle++;
                        contrast += Math.abs(brightness(now) - brightness(before));
                    }
                }
            }
        }
        SuperHappyGhast.LOGGER.info("Crosshair test: {} inverted {} pixels, {} of full contrast", name, inverted,
                contrast / middle);
        check(inverted > 50, name + ": only " + inverted + " pixels are inverted");
        crosshair.checkMiddles(name, lines);
        crosshair.checkClosed(name, lines);
    }

    /** The largest difference of any colour. */
    private static int difference(int a, int b) {
        int most = 0;
        for (int shift = 0; shift < 24; shift += 8) {
            most = Math.max(most, Math.abs((a >> shift & 255) - (b >> shift & 255)));
        }
        return most;
    }

    private static double brightness(int colour) {
        return (0.299 * (colour >> 16 & 255) + 0.587 * (colour >> 8 & 255) + 0.114 * (colour & 255)) / 255.0;
    }

    private static String hex(int colour) {
        return Integer.toHexString(colour & 0xFFFFFF);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private record Frames(Crosshair crosshair, CompletableFuture<Picture> shown, CompletableFuture<Picture> behind) {}

    private record Picture(int width, int[] pixels) {
        int at(int x, int y) {
            return pixels[y * width + x];
        }
    }

    /** Where the lines should be, worked out apart from the code that draws them. In the window's pixels. */
    private record Crosshair(double centreX, double centreY, double x, double y, double[] radii, boolean line, int scale,
            int thickness) {
        static Crosshair of(Minecraft client, boolean target) {
            int width = client.getWindow().getWidth();
            int height = client.getWindow().getHeight();
            int scale = client.getWindow().getGuiScale();
            int thickness = Math.max(1, Math.round(0.75F * scale));
            CrosshairPixels grid = new CrosshairPixels(width, height, thickness);
            double reach = height * FlightCursor.SCREEN_REACH;
            double radius = FlightControls.circle().radius() * height;
            return new Crosshair(width / 2.0, height / 2.0, grid.snap(width / 2.0 + cursor().x() * reach),
                    grid.snap(height / 2.0 + cursor().y() * reach),
                    target ? new double[] {radius, radius + 3.0 * scale} : new double[] {radius},
                    ClientConfig.cursorLine(), scale, thickness);
        }

        /** Distance from a point to the edge of the nearest line, negative inside it. */
        double distance(double atX, double atY) {
            double fromMiddle = Math.hypot(atX - x, atY - y);
            double nearest = Math.max(Math.min(Math.abs(atX - x), Math.abs(atY - y)), fromMiddle - 4.5 * scale);
            for (double radius : radii) {
                nearest = Math.min(nearest, Math.abs(fromMiddle - radius));
            }
            double length = Math.hypot(x - centreX, y - centreY);
            double along = length == 0.0 ? 0.0
                    : ((atX - centreX) * (x - centreX) + (atY - centreY) * (y - centreY)) / length;
            along = Math.clamp(along, 0.0, Math.max(0.0, length - radii[0]));
            if (line && length > radii[0]) {
                nearest = Math.min(nearest, Math.hypot(atX - centreX - along * (x - centreX) / length,
                        atY - centreY - along * (y - centreY) / length));
            }
            return nearest - thickness / 2.0;
        }

        /** The middle of every line is inverted, also where lines meet or cross. */
        void checkMiddles(String name, boolean[][] lines) {
            if (thickness < 2) {
                // One pixel wide, the middle of a slanted line can lie on the edge of its pixels.
                return;
            }
            for (double radius : radii) {
                for (int step = 0; step < 5000; step++) {
                    double angle = 2.0 * Math.PI * step / 5000;
                    checkAt(name + ", circle", lines, x + radius * Math.cos(angle), y + radius * Math.sin(angle));
                }
            }
            double length = Math.hypot(x - centreX, y - centreY);
            for (double along = 1.0; line && along < length - radii[0]; along += 0.25) {
                checkAt(name + ", line", lines, centreX + along * (x - centreX) / length,
                        centreY + along * (y - centreY) / length);
            }
            for (double out = 1.5 * scale; out < 3.5 * scale; out += 0.5) {
                for (int[] arm : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    checkAt(name + ", cross", lines, x + arm[0] * out, y + arm[1] * out);
                }
            }
        }

        private static void checkAt(String name, boolean[][] lines, double atX, double atY) {
            check(lines[(int) atY][(int) atX], name + ": a hole at " + (int) atX + ", " + (int) atY);
        }

        /** Paint poured into the circle stays inside. */
        void checkClosed(String name, boolean[][] lines) {
            boolean[][] seen = new boolean[lines.length][lines[0].length];
            int[] queue = new int[lines.length * lines[0].length];
            int wide = lines[0].length;
            int size = 1;
            queue[0] = (int) y * wide + (int) x;
            for (int i = 0; i < size; i++) {
                for (int step : new int[] {1, -1, wide, -wide}) {
                    int next = queue[i] + step;
                    int row = next / wide;
                    int column = next % wide;
                    if (next >= 0 && row < lines.length && !lines[row][column] && !seen[row][column]) {
                        check(Math.hypot(column + 0.5 - x, row + 0.5 - y) < radii[0], name + ": the circle is open at "
                                + column + ", " + row);
                        seen[row][column] = true;
                        queue[size++] = next;
                    }
                }
            }
        }
    }
}
