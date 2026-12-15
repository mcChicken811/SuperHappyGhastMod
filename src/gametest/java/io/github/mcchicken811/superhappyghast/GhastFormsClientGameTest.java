package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.form.GhastAttachments;
import io.github.mcchicken811.superhappyghast.form.GhastFeeding;
import io.github.mcchicken811.superhappyghast.form.GhastForm;
import io.github.mcchicken811.superhappyghast.form.GhastFormState;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class GhastFormsClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var ownView = ClientOptions.ownView(); var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~6 ~ {NoAI:1b}");
            server.runCommand("execute at @p run ride @p mount @e[type=minecraft:happy_ghast,limit=1,sort=nearest]");
            context.waitFor(client -> connection.getClientPlayer().getVehicle() instanceof HappyGhast);
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.getInput().lookAt(0, 0);
            server.runCommand("give @p minecraft:bone_block 64");
            context.waitFor(client -> client.player != null && client.player.getMainHandItem().is(Items.BONE_BLOCK));

            // Feed by right-clicking while riding, as a player would.
            for (int i = 0; i < GhastFormState.FEEDS_TO_TRANSFORM - 1; i++) {
                context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
                context.waitTicks(4);
            }
            connection.waitForServerboundPackets();
            server.runOnServer(mc -> {
                GhastFormState state = GhastAttachments.form(mount(connection.getServerPlayer()));
                check(state.streakForm() == GhastForm.BONE && state.streak() == 63, "Expected 63 bone blocks: " + state);
            });
            context.takeScreenshot(TestScreenshotOptions.of("feeding_bone_63"));
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitFor(client -> clientForm(client).transforming());
            context.waitTicks(GhastFormState.TRANSFORM_TICKS / 4);
            context.takeScreenshot(TestScreenshotOptions.of("transforming_bone_turning"));
            context.waitTicks(GhastFormState.TRANSFORM_TICKS / 4);
            context.takeScreenshot(TestScreenshotOptions.of("transforming_bone_swap"));
            context.waitFor(client -> clientForm(client).form() == GhastForm.BONE && !clientForm(client).transforming(),
                    GhastFormState.TRANSFORM_TICKS + 40);
            context.waitTicks(40); // Let the smoke clear.
            context.takeScreenshot(TestScreenshotOptions.of("bone_ghast"));
            shootAndCapture(context, "bone_ghast_shooting");

            // A soul fireball burns with blue flames, and its impact leaves soul fire on soul sand.
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            server.runOnServer(mc -> parkSoulFireball(connection.getServerPlayer()));
            context.waitTicks(5);
            context.takeScreenshot(TestScreenshotOptions.of("soul_fireball_burning"));
            server.runCommand("kill @e[type=superhappyghast:soul_fireball]");
            context.getInput().lookAt(0, 60);
            context.waitTicks(2);
            context.getInput().holdKey(InputConstants.KEY_V);
            context.waitTicks(10);
            context.getInput().releaseKey(InputConstants.KEY_V);
            context.waitTicks(40);
            context.takeScreenshot(TestScreenshotOptions.of("soul_fire_impact"));
            context.getInput().lookAt(0, 0);
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(10);

            // Feed dragon's breath on the server to save time, then watch the change.
            server.runOnServer(mc -> feedAll(connection.getServerPlayer(), new ItemStack(Items.DRAGON_BREATH, 64)));
            context.waitFor(client -> clientForm(client).form() == GhastForm.DRAGON && !clientForm(client).transforming(),
                    GhastFormState.TRANSFORM_TICKS + 40);
            context.waitTicks(40);
            context.takeScreenshot(TestScreenshotOptions.of("dragon_ghast"));
            shootAndCapture(context, "dragon_ghast_shooting");

            server.runOnServer(mc -> feedAll(connection.getServerPlayer(), new ItemStack(Items.SNOW_BLOCK, 64)));
            context.waitFor(client -> clientForm(client).form() == GhastForm.NORMAL && !clientForm(client).transforming(),
                    GhastFormState.TRANSFORM_TICKS + 40);
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
        }
    }

    private static void shootAndCapture(ClientGameTestContext context, String name) {
        context.getInput().lookAt(0, -20);
        context.waitTicks(2);
        context.getInput().holdKey(InputConstants.KEY_V);
        context.waitTicks(10);
        context.getInput().releaseKey(InputConstants.KEY_V);
        context.waitTicks(3);
        context.takeScreenshot(TestScreenshotOptions.of(name));
        context.getInput().lookAt(0, 0);
        context.waitTicks(15);
    }

    private static void parkSoulFireball(ServerPlayer player) {
        var level = player.level();
        SoulFireball ball = new SoulFireball(SuperHappyGhastEntities.SOUL_FIREBALL, level);
        ball.setStrength(GhastFireballs.STRONGEST);
        ball.accelerationPower = 0.0;
        ball.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        var eye = player.getEyePosition();
        ball.snapTo(eye.x, eye.y - ball.getBbHeight() / 2.0, eye.z + 7.0);
        level.addFreshEntity(ball);
    }

    private static void feedAll(ServerPlayer player, ItemStack food) {
        HappyGhast ghast = mount(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, food);
        for (int i = 0; i < GhastFormState.FEEDS_TO_TRANSFORM; i++) {
            GhastFeeding.tryFeed(player, ghast, InteractionHand.MAIN_HAND);
        }
        check(GhastAttachments.form(ghast).transforming(), "Feeding 64 " + food.getItem() + " should start a change");
    }

    private static HappyGhast mount(ServerPlayer player) {
        if (player.getVehicle() instanceof HappyGhast ghast) {
            return ghast;
        }
        throw new AssertionError("The player is not riding a Happy Ghast");
    }

    private static GhastFormState clientForm(Minecraft client) {
        return client.player != null && client.player.getVehicle() instanceof HappyGhast ghast
                ? GhastAttachments.form(ghast) : GhastFormState.DEFAULT;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
