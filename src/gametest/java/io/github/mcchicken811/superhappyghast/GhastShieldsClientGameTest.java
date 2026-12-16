package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.armor.HappyGhastInventoryMenu;
import io.github.mcchicken811.superhappyghast.shield.GhastShields;
import io.github.mcchicken811.superhappyghast.shield.ShieldGuard;
import io.github.mcchicken811.superhappyghast.shield.ShieldSide;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public class GhastShieldsClientGameTest implements FabricClientGameTest {
    // The front's left third. The middle, in front of the mouth, takes no shield.
    private static final int FRONT_LEFT = ShieldSide.FRONT.slot(0);

    @Override
    public void runTest(ClientGameTestContext context) {
        try (var ownView = ClientOptions.ownView(); var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~6 ~ "
                    + "{NoAI:1b,equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            server.runCommand("execute at @p run ride @p mount @e[type=minecraft:happy_ghast,limit=1,sort=nearest]");
            context.waitFor(client -> connection.getClientPlayer().getVehicle() instanceof HappyGhast);
            server.runCommand("give @p minecraft:shield");
            context.waitTicks(5);

            // The equipment screen: empty shield slots name their side, and shift-clicking mounts a shield in front.
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitFor(client -> client.player != null
                    && client.player.containerMenu instanceof HappyGhastInventoryMenu);
            context.waitTicks(2);
            double[] cursor = context.computeOnClient(client -> shieldSlotCentre(client, FRONT_LEFT));
            context.getInput().setCursorPos(cursor[0], cursor[1]);
            context.waitTicks(2);
            context.takeScreenshot(TestScreenshotOptions.of("shield_menu_tooltip"));
            context.runOnClient(client -> quickMoveFirstHotbarSlot(client));
            context.waitFor(client -> pilotGhast(client) instanceof HappyGhast ghast
                    && GhastShields.mounts(ghast).get(ShieldSide.FRONT.slot(0)).is(Items.SHIELD));

            // Fill every slot with patterned shields, a different design per side.
            server.runOnServer(mc -> {
                ServerPlayer player = connection.getServerPlayer();
                if (player.getVehicle() instanceof HappyGhast ghast) {
                    fillShields(player.level(), ghast);
                }
            });
            context.waitTicks(5);
            context.takeScreenshot(TestScreenshotOptions.of("shield_menu_full"));
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitFor(client -> client.gui.screen() == null);

            // Look up at the ghast from in front and below, where the shields hang.
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.getInput().lookAt(0, -25);
            context.waitTicks(10);
            context.takeScreenshot(TestScreenshotOptions.of("shields_lowered"));

            // Holding B raises the shields, and the ghast can't shoot while they are up.
            context.getInput().holdKey(InputConstants.KEY_B);
            context.waitTicks(2);
            context.takeScreenshot(TestScreenshotOptions.of("shields_raising"));
            context.waitTicks(ShieldGuard.RAISE_TICKS + 3);
            check(server.computeOnServer(mc -> riddenGuard(connection.getServerPlayer()).raised()),
                    "Holding B should raise the shields");
            context.takeScreenshot(TestScreenshotOptions.of("shields_raised"));
            context.getInput().pressKey(InputConstants.KEY_V);
            context.waitTicks(3);
            connection.waitForServerboundPackets();
            check(server.computeOnServer(mc -> mc.overworld().getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL,
                    fireball -> true).isEmpty()), "The ghast fired with its shields up");

            // An arrow at the face's left third bounces off that shield, which recoils.
            server.runOnServer(mc -> {
                ServerPlayer player = connection.getServerPlayer();
                if (player.getVehicle() instanceof HappyGhast ghast) {
                    // The ghast faces south, so +x is its left.
                    Vec3 start = ghast.position().add(1.5, 2.0, 4.5);
                    Arrow arrow = new Arrow(player.level(), start.x, start.y, start.z, new ItemStack(Items.ARROW), null);
                    arrow.setDeltaMovement(0.0, 0.0, -1.5);
                    player.level().addFreshEntity(arrow);
                }
            });
            context.waitTicks(3);
            context.takeScreenshot(TestScreenshotOptions.of("shield_deflect"));
            context.waitTicks(3);
            check(server.computeOnServer(mc -> {
                ServerPlayer player = connection.getServerPlayer();
                return player.getVehicle() instanceof HappyGhast ghast
                        && GhastShields.mounts(ghast).get(FRONT_LEFT).getDamageValue() > 0
                        && ghast.getHealth() == ghast.getMaxHealth();
            }), "The front shield should have blocked the arrow and worn");

            context.getInput().releaseKey(InputConstants.KEY_B);
            context.waitTicks(2);
            context.takeScreenshot(TestScreenshotOptions.of("shields_lowering"));
            context.waitTicks(ShieldGuard.RAISE_TICKS + 2);
            check(server.computeOnServer(mc -> !riddenGuard(connection.getServerPlayer()).raised()),
                    "Releasing B should lower the shields");
            check(colours(context).orange == 0, "With the shields down the bar should be the charge bar");
            shieldHealth(context, server, connection::getServerPlayer);
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

            // Leave, and view a second shielded ghast at eye level from the front, its left side and a corner.
            context.getInput().pressKey(InputConstants.KEY_Z);
            context.waitFor(client -> pilotGhast(client) == null);
            server.runCommand("execute as @e[type=minecraft:happy_ghast] run tp @s ~ ~40 ~");
            context.waitTicks(40);
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~1 ~-9 {NoAI:1b,Tags:[\"display\"]}");
            context.waitTicks(2);
            server.runOnServer(mc -> {
                ServerPlayer player = connection.getServerPlayer();
                for (HappyGhast ghast : player.level().getEntities(EntityTypes.HAPPY_GHAST,
                        player.getBoundingBox().inflate(16), ghast -> ghast.entityTags().contains("display"))) {
                    fillShields(player.level(), ghast);
                }
            });
            // The display ghast faces south. Stand in front of it, at its left (east) side, then its front-left corner.
            String[] views = {"front ~ ~-1 ~9 180 0", "left ~9 ~-1 ~ 90 0", "corner ~6.5 ~-1 ~6.5 135 0"};
            for (String view : views) {
                String[] parts = view.split(" ", 2);
                server.runCommand("execute at @e[tag=display,limit=1] run tp @p " + parts[1]);
                context.waitTicks(10);
                context.takeScreenshot(TestScreenshotOptions.of("shields_view_" + parts[0]));
            }
            runningInto(context, server);
        }
    }

    // The bar of the shields' health, while axes wear it down, break the shields and the shields recover.
    private static void shieldHealth(ClientGameTestContext context, TestServerContext server,
            Supplier<ServerPlayer> pilot) {
        context.getInput().holdKey(InputConstants.KEY_B);
        context.waitTicks(ShieldGuard.RAISE_TICKS + 3);
        context.takeScreenshot(TestScreenshotOptions.of("shield_health_full"));
        Colours full = colours(context);
        check(full.orange > 150 && full.blue == 0, "The bar should be all orange, not " + full);
        for (int strike = 1; strike <= 5; strike++) {
            server.runOnServer(mc -> {
                ServerPlayer player = pilot.get();
                if (player.getVehicle() instanceof HappyGhast ghast) {
                    GhastShields.strike(player.level(), ghast, new ItemStack(Items.SHIELD), 5.0F);
                }
            });
            context.waitTicks(3);
            Colours now = colours(context);
            SuperHappyGhast.LOGGER.info("Shield test: after strike {} the bar is {}", strike, now);
            check(Math.abs(now.orange - full.orange * (5 - strike) / 5.0) < 12 && now.blue == 0, "After strike " + strike
                    + " the bar is " + now + " of " + full);
            if (strike == 2 || strike == 5) {
                context.takeScreenshot(TestScreenshotOptions.of("shield_health_" + strike));
            }
        }
        check(context.computeOnClient(client -> pilotGhast(client) instanceof HappyGhast ghast
                && !GhastShields.guard(ghast).raised()), "The fifth strike should lower the shields");
        // It shows how soon they are back, also without the key. After that the charge bar is back.
        context.getInput().releaseKey(InputConstants.KEY_B);
        context.waitTicks(45);
        context.takeScreenshot(TestScreenshotOptions.of("shield_health_recovering"));
        Colours recovering = colours(context);
        check(recovering.orange > 60 && recovering.orange < 120, "Halfway back the bar is " + recovering);
        context.waitTicks(60);
        check(colours(context).orange == 0, "The charge bar should be back");
    }

    /** How many columns of the bar over the hotbar are filled, in GUI pixels. */
    private record Colours(int orange, int blue) {}

    private static Colours colours(ClientGameTestContext context) {
        CompletableFuture<Colours> result = new CompletableFuture<>();
        context.runOnClient(client -> Screenshot.takeScreenshot(client.gameRenderer.mainRenderTarget(), image -> {
            try (image) {
                int scale = client.getWindow().getGuiScale();
                int left = (client.getWindow().getGuiScaledWidth() - 182) / 2;
                int top = client.getWindow().getGuiScaledHeight() - 24 - 5;
                int orange = 0;
                int blue = 0;
                for (int x = 1; x < 181; x++) {
                    int pixel = image.getPixel((left + x) * scale, (top + 2) * scale);
                    int red = pixel >> 16 & 255;
                    int blueness = pixel & 255;
                    // The empty bar is a dark grey.
                    if (red - blueness > 50) {
                        orange++;
                    } else if (blueness - red > 50) {
                        blue++;
                    }
                }
                result.complete(new Colours(orange, blue));
            } catch (RuntimeException e) {
                result.completeExceptionally(e);
            }
        }));
        context.waitFor(client -> result.isDone());
        return result.join();
    }

    // A player who runs at the ghast doesn't get in.
    private static void runningInto(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("execute at @e[tag=display,limit=1] run tp @p ~ ~-1 ~6 180 0");
        context.waitTicks(10);
        context.getInput().holdKey(options -> options.keySprint);
        context.getInput().holdKey(options -> options.keyUp);
        double nearest = Double.MAX_VALUE;
        for (int tick = 0; tick < 60; tick++) {
            context.waitTick();
            nearest = Math.min(nearest, context.computeOnClient(client -> {
                if (client.player == null || client.level == null) {
                    throw new AssertionError("No player");
                }
                HappyGhast ghast = client.level.getEntities(EntityTypes.HAPPY_GHAST,
                        client.player.getBoundingBox().inflate(12.0), any -> true).getFirst();
                Vec3 offset = client.player.position().subtract(ghast.position());
                return Math.max(Math.abs(offset.x), Math.abs(offset.z));
            }));
        }
        context.takeScreenshot(TestScreenshotOptions.of("shields_running_into"));
        context.getInput().releaseKey(options -> options.keyUp);
        context.getInput().releaseKey(options -> options.keySprint);
        SuperHappyGhast.LOGGER.info("Shield test: a running player gets to {} blocks from the ghast's middle", nearest);
        check(nearest > 1.8 && nearest < 2.6, "A running player got to " + nearest + " blocks from the ghast's middle");
    }

    private static ShieldGuard riddenGuard(ServerPlayer player) {
        return player.getVehicle() instanceof HappyGhast ghast ? GhastShields.guard(ghast) : ShieldGuard.LOWERED;
    }

    private static void fillShields(ServerLevel level, HappyGhast ghast) {
        for (int index = 0; index < ShieldSide.MOUNTABLE; index++) {
            int slot = ShieldSide.mountableSlot(index);
            GhastShields.setShield(ghast, slot, switch (ShieldSide.of(slot)) {
                case FRONT -> shield(level, DyeColor.WHITE, BannerPatterns.STRAIGHT_CROSS, DyeColor.RED);
                case BACK -> shield(level, DyeColor.BLUE, BannerPatterns.STRIPE_CENTER, DyeColor.YELLOW);
                case LEFT -> shield(level, DyeColor.LIME, BannerPatterns.CREEPER, DyeColor.BLACK);
                case RIGHT -> shield(level, DyeColor.ORANGE, BannerPatterns.FLOWER, DyeColor.WHITE);
            });
        }
    }

    private static ItemStack shield(ServerLevel level, DyeColor base, ResourceKey<BannerPattern> pattern,
            DyeColor color) {
        ItemStack stack = new ItemStack(Items.SHIELD);
        stack.set(DataComponents.BASE_COLOR, base);
        stack.set(DataComponents.BANNER_PATTERNS, new BannerPatternLayers.Builder()
                .add(level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN).getOrThrow(pattern), color)
                .build());
        return stack;
    }

    private static @Nullable HappyGhast pilotGhast(Minecraft client) {
        return client.player != null && client.player.getVehicle() instanceof HappyGhast ghast ? ghast : null;
    }

    // Returns a shield slot's centre in window pixels, for the cursor.
    private static double[] shieldSlotCentre(Minecraft client, int shieldSlot) {
        var screen = client.gui.screen();
        if (screen == null) {
            throw new AssertionError("No screen");
        }
        int left = (screen.width - 176) / 2;
        int top = (screen.height - (HappyGhastInventoryMenu.INVENTORY_Y + 82)) / 2;
        double scale = client.getWindow().getGuiScale();
        return new double[] {(left + HappyGhastInventoryMenu.slotX(shieldSlot) + 8) * scale,
                (top + HappyGhastInventoryMenu.slotY(shieldSlot) + 8) * scale};
    }

    private static void quickMoveFirstHotbarSlot(Minecraft client) {
        var player = client.player;
        if (player == null || client.gameMode == null) {
            throw new AssertionError("No player");
        }
        int slot = player.containerMenu.slots.size() - 9;
        client.gameMode.handleContainerInput(player.containerMenu.containerId, slot, 0, ContainerInput.QUICK_MOVE,
                player);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
