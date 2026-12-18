package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.client.RiderControls;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

public class GhastRiderControlsClientGameTest implements FabricClientGameTest {
    private static final int HOLD_TICKS = 30;
    private static final int SETTLE_TICKS = 60;

    @Override
    public void runTest(ClientGameTestContext context) {
        try (var ownView = ClientOptions.ownView(); var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("time set noon");
            // A harness lets the rider steer, as in survival play.
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~12 ~ "
                    + "{equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            server.runCommand("execute at @p run ride @p mount @e[type=minecraft:happy_ghast,limit=1,sort=nearest]");
            context.waitFor(client -> connection.getClientPlayer().getVehicle() instanceof HappyGhast);

            String prompt = context.computeOnClient(client -> {
                MutableComponent text = RiderControls.leavePrompt(client);
                return text == null ? "" : text.getString();
            });
            check(prompt.equals("Press Z to leave Happy Ghast"), "Unexpected boarding prompt: " + prompt);
            boolean flaggedWithSneak = context.computeOnClient(client -> KeyMappingContext.conflicts(
                    RiderControls.RIDING_HAPPY_GHAST, KeyMappingContext.of(client.options.keyShift)));
            check(!flaggedWithSneak, "The controls screen would flag Shift for descend and sneak");
            context.waitTicks(2);
            context.takeScreenshot(TestScreenshotOptions.of("rider_controls_prompt"));

            // Space lifts the ghast. Shift lowers it by the same amount and no longer dismounts.
            double rise = verticalMove(context, InputConstants.KEY_SPACE);
            context.waitTicks(SETTLE_TICKS);
            context.getInput().holdKey(InputConstants.KEY_LSHIFT);
            context.waitTicks(5);
            connection.waitForServerboundPackets();
            boolean serverSneaks = server.computeOnServer(mc -> connection.getServerPlayer().isShiftKeyDown());
            check(!serverSneaks, "Shift should not reach the server while riding");
            context.getInput().releaseKey(InputConstants.KEY_LSHIFT);
            context.waitTicks(SETTLE_TICKS);
            double fall = verticalMove(context, InputConstants.KEY_LSHIFT);
            SuperHappyGhast.LOGGER.info("Rider controls test: Space raised the ghast {} blocks, Shift lowered it {}",
                    rise, -fall);
            check(rise > 0.3, "Space should raise the ghast, moved " + rise);
            check(fall < -0.3, "Shift should lower the ghast, moved " + fall);
            double ratio = -fall / rise;
            check(ratio > 0.8 && ratio < 1.25, "Descending should mirror ascending: up " + rise + ", down " + fall);
            check(context.computeOnClient(client -> ghastOf(client) != null), "Shift dismounted the rider");
            boolean serverRides = server.computeOnServer(
                    mc -> connection.getServerPlayer().getVehicle() instanceof HappyGhast);
            check(serverRides, "The server dismounted the rider after Shift");

            // Z leaves.
            context.getInput().pressKey(InputConstants.KEY_Z);
            context.waitFor(client -> ghastOf(client) == null);
            connection.waitForServerboundPackets();
            boolean serverLeft = server.computeOnServer(mc -> connection.getServerPlayer().getVehicle() == null);
            check(serverLeft, "The server should have dismounted the rider");
        }

        // Every key of the mod is in its own group, which comes last in the key binds screen.
        context.runOnClient(client -> {
            List<KeyMapping> keys = Arrays.stream(client.options.keyMappings)
                    .filter(key -> key.getName().startsWith("key.superhappyghast.")).toList();
            check(keys.size() == 8, "Expected eight keys, found " + keys.size());
            for (KeyMapping key : keys) {
                check(key.getCategory().label().getString().equals("Better Happy Ghast Mod"),
                        key.getName() + " is under " + key.getCategory().label().getString());
            }
            client.gui.setScreen(new KeyBindsScreen(new TitleScreen(), client.options));
        });
        context.waitTicks(2);
        context.runOnClient(client -> {
            if (client.gui.screen() instanceof KeyBindsScreen screen) {
                for (var child : screen.children()) {
                    if (child instanceof KeyBindsList list) {
                        list.setScrollAmount(list.maxScrollAmount());
                    }
                }
            }
        });
        context.waitTicks(2);
        context.takeScreenshot(TestScreenshotOptions.of("key_binds"));
        context.setScreen(TitleScreen::new);
    }

    /** Holds a key and returns how far the ridden ghast moved vertically. */
    private static double verticalMove(ClientGameTestContext context, int key) {
        double before = context.computeOnClient(GhastRiderControlsClientGameTest::ghastY);
        context.getInput().holdKey(key);
        context.waitTicks(HOLD_TICKS);
        context.getInput().releaseKey(key);
        return context.computeOnClient(GhastRiderControlsClientGameTest::ghastY) - before;
    }

    private static double ghastY(Minecraft client) {
        HappyGhast ghast = ghastOf(client);
        if (ghast == null) {
            throw new AssertionError("Rider is not on a Happy Ghast");
        }
        return ghast.getY();
    }

    private static @Nullable HappyGhast ghastOf(Minecraft client) {
        return client.player != null && client.player.getVehicle() instanceof HappyGhast ghast ? ghast : null;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
