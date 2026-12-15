package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.client.ClientConfig;
import io.github.mcchicken811.superhappyghast.client.FlightAim;
import io.github.mcchicken811.superhappyghast.client.FlightControls;
import io.github.mcchicken811.superhappyghast.flight.AimCircle;
import io.github.mcchicken811.superhappyghast.flight.AimSway;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;

public class GhastFlightLockClientGameTest implements FabricClientGameTest {
    private static final String HUSK = " {NoAI:1b,NoGravity:1b,PersistenceRequired:1b}";

    @Override
    public void runTest(ClientGameTestContext context) {
        // As left behind by an earlier version, without the option.
        write("{\"flee\": {\"allowShooting\": true}}");
        try (var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            var input = context.getInput();
            server.runCommand("time set noon");
            server.runCommand("difficulty normal");
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~60 ~ "
                    + "{equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            server.runCommand("execute at @p run ride @p mount @e[type=minecraft:happy_ghast,limit=1,sort=nearest]");
            context.waitFor(client -> connection.getClientPlayer().getVehicle() instanceof HappyGhast);
            input.lookAt(0, 0);
            context.waitTicks(40);
            int slot = context.computeOnClient(client -> client.player == null ? -1
                    : client.player.getInventory().getSelectedSlot());
            input.pressKey(InputConstants.KEY_X);
            context.waitTicks(15);

            // Open sky: one circle with the cross in its middle.
            check(!context.computeOnClient(client -> FlightAim.onTarget()), "There should be nothing to aim at");
            context.takeScreenshot(TestScreenshotOptions.of("fly_lock_nothing"));

            // Auto-aim is off by default. Even a husk right under the largest circle leaves the cross in the centre.
            check(read().contains("allowShooting") && read().contains("autoAim"),
                    "Entering fly mode should add the option and keep the rest: " + read());
            input.scroll(100.0);
            server.runCommand("execute at @p run summon minecraft:husk ~-1 ~1 ~20" + HUSK);
            context.waitTicks(5);
            check(context.computeOnClient(client -> !ClientConfig.autoAim() && FlightAim.lockedMob() == null
                    && FlightAim.lockedAim(1.0F) == null), "The aim locked on with auto-aim off");
            context.takeScreenshot(TestScreenshotOptions.of("fly_lock_off"));
            server.runCommand("kill @e[type=minecraft:husk]");

            // A mistake in the file keeps it off and leaves the file alone.
            write("{\"autoAim\": \"yes\"}");
            reenterFlyMode(context);
            check(context.computeOnClient(client -> !ClientConfig.autoAim()) && read().contains("yes"),
                    "A broken option should count as off and stay in the file");

            // Turning it on applies the next time the player enters fly mode.
            write("{\"autoAim\": true}");
            reenterFlyMode(context);
            check(context.computeOnClient(client -> ClientConfig.autoAim()), "Auto-aim should be on now");
            context.runOnClient(client -> FlightControls.circle().scroll(-1_000.0));
            for (int notch = 0; notch < 100; notch++) {
                context.runOnClient(client -> {
                    if (FlightControls.circle().radius() < AimCircle.DEFAULT_RADIUS) {
                        FlightControls.circle().scroll(0.1);
                    }
                });
            }
            double before = radius(context);

            // Friendly mobs are never locked, even right under the cross.
            server.runCommand("execute at @p run summon minecraft:cow ~ ~1 ~15" + HUSK);
            context.waitTicks(5);
            check(context.computeOnClient(client -> FlightAim.lockedMob() == null), "The aim locked onto a cow");
            server.runCommand("kill @e[type=minecraft:cow]");
            context.waitTicks(25);

            // A husk off to the side is outside the circle until scrolling enlarges it. The ghast faces south.
            server.runCommand("execute at @p run summon minecraft:husk ~-3 ~1 ~25" + HUSK);
            context.waitTicks(5);
            check(context.computeOnClient(client -> FlightAim.lockedMob() == null), "The husk is outside the circle");
            for (int notch = 0; notch < 6; notch++) {
                input.scroll(1.0);
            }
            context.waitTicks(3);
            double swayAtFirst = sway(context);
            double enlarged = radius(context);
            SuperHappyGhast.LOGGER.info("Lock test: six notches took the radius from {} to {}",
                    before, enlarged);
            check(enlarged > before * 1.5, "Scrolling should enlarge the circle, now " + enlarged);
            check(context.computeOnClient(client -> FlightAim.onTarget() && FlightAim.lockedMob() != null
                    && FlightAim.lockedMob().getType() == EntityTypes.HUSK), "The husk should be locked");
            check(context.computeOnClient(client -> client.player == null ? -1
                    : client.player.getInventory().getSelectedSlot()) == slot, "Scrolling switched items");
            context.takeScreenshot(TestScreenshotOptions.of("fly_lock_swaying"));
            context.waitTicks(AimSway.STEADY_TICKS / 2);
            double swayLater = sway(context);
            SuperHappyGhast.LOGGER.info("Lock test: the sway went from {} to {}", swayAtFirst, swayLater);
            check(swayAtFirst > 0.7 * AimSway.START && swayLater < 0.6 * AimSway.START && swayLater > 0.0,
                    "The sway should shrink while the lock holds: " + swayAtFirst + " to " + swayLater);
            context.waitTicks(AimSway.STEADY_TICKS);
            check(sway(context) == 0.0, "The aim should be steady by now");
            context.takeScreenshot(TestScreenshotOptions.of("fly_lock_husk"));
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.waitTicks(3);
            check(context.computeOnClient(client -> FlightAim.lockedMob() != null), "Third person lost the lock");
            context.takeScreenshot(TestScreenshotOptions.of("fly_lock_husk_third_person"));
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

            // The ghast keeps cruising, so put the husk back at its distance.
            server.runCommand("execute at @p run tp @e[type=minecraft:husk] ~-3 ~1 ~25");
            context.waitTicks(5);
            check(context.computeOnClient(client -> FlightAim.lockedMob() != null), "The husk should be locked again");

            // Behind a wall it can't be locked, but the wall itself is something to hit.
            server.runCommand("execute at @p run fill ~-12 ~-10 ~15 ~12 ~12 ~15 minecraft:stone");
            context.waitTicks(5);
            check(context.computeOnClient(client -> FlightAim.lockedMob() == null && FlightAim.onTarget()),
                    "A wall should break the lock and count as a target");
            context.takeScreenshot(TestScreenshotOptions.of("fly_lock_wall"));
            server.runCommand("execute at @p run fill ~-14 ~-12 ~12 ~14 ~14 ~18 minecraft:air");
            server.runCommand("execute at @p run tp @e[type=minecraft:husk] ~-3 ~1 ~25");
            context.waitTicks(5);
            check(context.computeOnClient(client -> FlightAim.lockedMob() != null), "The lock should return");
            check(sway(context) > 0.7 * AimSway.START, "A broken lock should start swaying again, not " + sway(context));

            // Walk the husk across the view. Once the aim is steady, it points ahead of the husk and a shot hits it.
            for (int i = 0; i < AimSway.STEADY_TICKS + 5; i++) {
                walk(server);
                context.waitTicks(1);
            }
            Vec3 ahead = context.computeOnClient(client -> {
                Vec3 aim = FlightAim.lockedAim(1.0F);
                return aim == null || FlightAim.lockedMob() == null ? Vec3.ZERO
                        : aim.subtract(FlightAim.lockedMob().getBoundingBox().getCenter());
            });
            SuperHappyGhast.LOGGER.info("Lock test: the aim leads the walking husk by {}", ahead);
            check(ahead.x > 1.0 && Math.abs(ahead.y) < 0.5, "The aim should lead the husk, which walks toward +x");
            context.takeScreenshot(TestScreenshotOptions.of("fly_lock_leading"));
            input.holdKey(InputConstants.KEY_V);
            for (int i = 0; i < 3; i++) {
                walk(server);
                context.waitTicks(1);
            }
            input.releaseKey(InputConstants.KEY_V);
            boolean hit = false;
            for (int i = 0; i < 60 && !hit; i++) {
                walk(server);
                context.waitTicks(1);
                hit = server.computeOnServer(mc -> {
                    var husks = mc.overworld().getEntities(EntityTypes.HUSK, husk -> true);
                    return husks.isEmpty() || husks.getFirst().getHealth() < husks.getFirst().getMaxHealth();
                });
            }
            check(hit, "The shot missed the locked husk");

            // Both limits hold, and the size stays for the next flight.
            for (int notch = 0; notch < 40; notch++) {
                input.scroll(1.0);
            }
            context.waitTicks(2);
            check(Math.abs(radius(context) - AimCircle.MAX_RADIUS) < 1.0E-6, "Wrong largest size " + radius(context));
            context.takeScreenshot(TestScreenshotOptions.of("fly_lock_largest"));
            for (int notch = 0; notch < 40; notch++) {
                input.scroll(-1.0);
            }
            context.waitTicks(2);
            check(Math.abs(radius(context) - AimCircle.MIN_RADIUS) < 1.0E-6, "Wrong smallest size " + radius(context));
            context.takeScreenshot(TestScreenshotOptions.of("fly_lock_smallest"));
            input.pressKey(InputConstants.KEY_X);
            context.waitTicks(30);
            input.pressKey(InputConstants.KEY_X);
            context.waitTicks(3);
            check(Math.abs(radius(context) - AimCircle.MIN_RADIUS) < 1.0E-6, "The size should stay between flights");
        } finally {
            delete();
        }
    }

    /** Switches to hover mode and back. */
    private static void reenterFlyMode(ClientGameTestContext context) {
        context.getInput().pressKey(InputConstants.KEY_X);
        context.waitTicks(25);
        context.getInput().pressKey(InputConstants.KEY_X);
        context.waitTicks(10);
        check(context.computeOnClient(client -> FlightControls.inFlyMode()), "X should switch back to fly mode");
    }

    private static String read() {
        try {
            return Files.readString(ClientConfig.FILE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // The test game's own config folder, under build/run/clientGameTest.
    private static void write(String text) {
        try {
            Files.writeString(ClientConfig.FILE, text);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void delete() {
        try {
            Files.deleteIfExists(ClientConfig.FILE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Moves the husk a tenth of a block toward +x, half a player's walking speed. */
    private static void walk(TestServerContext server) {
        server.runOnServer(mc -> mc.overworld().getEntities(EntityTypes.HUSK, husk -> true)
                .forEach(husk -> husk.setPos(husk.getX() + 0.1, husk.getY(), husk.getZ())));
    }

    private static double sway(ClientGameTestContext context) {
        return context.computeOnClient(client -> FlightAim.sway());
    }

    private static double radius(ClientGameTestContext context) {
        return context.computeOnClient(client -> FlightControls.circle().radius());
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
