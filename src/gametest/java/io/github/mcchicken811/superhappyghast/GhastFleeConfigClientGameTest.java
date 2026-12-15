package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.client.FleeControls;
import io.github.mcchicken811.superhappyghast.client.SuperHappyGhastClient;
import io.github.mcchicken811.superhappyghast.config.ModConfig;
import io.github.mcchicken811.superhappyghast.flee.FleeRules;
import io.github.mcchicken811.superhappyghast.flee.FleeStamina;
import io.github.mcchicken811.superhappyghast.flee.GhastFlee;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class GhastFleeConfigClientGameTest implements FabricClientGameTest {
    // The test game's own config folder, under build/run/clientGameTest.
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve(ModConfig.FILE_NAME);

    @Override
    public void runTest(ClientGameTestContext context) {
        delete();
        try (var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            check(read().contains("allowShooting"), "Opening a world should write a config file listing the options");
            server.runCommand("time set noon");
            server.runCommand("gamemode survival @p");
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~60 ~ "
                    + "{equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            server.runCommand("execute at @p run ride @p mount @e[type=minecraft:happy_ghast,limit=1,sort=nearest]");
            context.waitFor(client -> connection.getClientPlayer().getVehicle() instanceof HappyGhast);
            context.getInput().lookAt(0, 0);
            context.waitTicks(40);

            // Edit the file and reload, as a player would. The stamina is empty, so only a free flee mode can start.
            write("{\"flee\": {\"allowShooting\": true, \"staminaDrainMultiplier\": 0}}");
            server.runCommand("reload");
            context.waitFor(client -> GhastFlee.serverRules().equals(new FleeRules(true, 0.0)), 200);
            context.waitTicks(40);
            server.runOnServer(mc -> {
                if (connection.getServerPlayer().getVehicle() instanceof HappyGhast ghast) {
                    ghast.setAttached(GhastFlee.STAMINA, new FleeStamina(0.0, ghast.level().getGameTime()));
                }
            });
            context.waitTicks(3);
            context.getInput().holdKey(InputConstants.KEY_X);
            context.getInput().holdKey(InputConstants.KEY_LSHIFT);
            context.waitTicks(30);
            check(context.computeOnClient(client -> FleeControls.isFleeing()),
                    "With no drain, an exhausted ghast should keep fleeing");
            check(context.computeOnClient(client -> SuperHappyGhastClient.pilotCharge(client) != null),
                    "The client should know the server allows shooting");

            // Charge and fire at full boost. The shot must stay ahead and not hit the ghast that fired it.
            context.getInput().holdKey(InputConstants.KEY_V);
            context.waitTicks(8);
            context.takeScreenshot(TestScreenshotOptions.of("flee_charging"));
            context.getInput().releaseKey(InputConstants.KEY_V);
            context.waitTicks(4);
            context.takeScreenshot(TestScreenshotOptions.of("flee_shooting"));
            for (int i = 0; i < 10; i++) {
                double lead = server.computeOnServer(mc -> {
                    var fireballs = mc.overworld().getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL, f -> true);
                    var ghast = connection.getServerPlayer().getVehicle();
                    return fireballs.size() == 1 && ghast != null ? fireballs.getFirst().getZ() - ghast.getZ() : -1.0;
                });
                SuperHappyGhast.LOGGER.info("Flee config test: the shot leads the ghast's centre by {} blocks", lead);
                check(lead > 2.0, "The boosting ghast caught its own shot, lead " + lead);
                context.waitTicks(3);
            }
            check(context.computeOnClient(client -> ridden(client).getHealth() == ridden(client).getMaxHealth()),
                    "The ghast hurt itself");
            context.getInput().releaseKey(InputConstants.KEY_LSHIFT);
            context.getInput().releaseKey(InputConstants.KEY_X);

            // Back to the defaults: no shooting again.
            write("{}");
            server.runCommand("reload");
            context.waitFor(client -> GhastFlee.serverRules().equals(FleeRules.DEFAULT), 200);
            context.waitTicks(40);
            context.getInput().holdKey(InputConstants.KEY_X);
            context.waitTicks(5);
            check(context.computeOnClient(client -> FleeControls.isFleeing()
                    && SuperHappyGhastClient.pilotCharge(client) == null), "The defaults should rule out shooting");
            context.getInput().releaseKey(InputConstants.KEY_X);
        } finally {
            delete();
        }
    }

    private static HappyGhast ridden(Minecraft client) {
        if (client.player != null && client.player.getVehicle() instanceof HappyGhast ghast) {
            return ghast;
        }
        throw new AssertionError("Rider is not on a Happy Ghast");
    }

    private static String read() {
        try {
            return Files.readString(CONFIG);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void write(String text) {
        try {
            Files.writeString(CONFIG, text);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void delete() {
        try {
            Files.deleteIfExists(CONFIG);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
