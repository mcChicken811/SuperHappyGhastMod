package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.charge.ChargeMeter;
import io.github.mcchicken811.superhappyghast.client.HappyGhastShootingFace;
import io.github.mcchicken811.superhappyghast.client.SuperHappyGhastClient;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.phys.Vec3;

public class FireballKeyGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var ownView = ClientOptions.ownView(); var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~6 ~ {NoAI:1b}");
            server.runCommand("execute at @p run ride @p mount @e[type=minecraft:happy_ghast,limit=1,sort=nearest]");
            context.waitFor(client -> connection.getClientPlayer().getVehicle() instanceof HappyGhast);
            // Face the camera toward the ghast so screenshots show its face and the charge bar.
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.getInput().lookAt(0, -45);
            context.waitTicks(3);
            context.takeScreenshot(TestScreenshotOptions.of("happy_ghast_idle"));

            // Hold to the peak of the horse curve, then release a large shot into the sky.
            context.getInput().holdKey(InputConstants.KEY_V);
            context.waitTicks(ChargeMeter.FULL_CHARGE_TICKS / 2);
            float halfway = context.computeOnClient(FireballKeyGameTest::charge);
            check(halfway > 0.2F && halfway < 0.8F, "Expected a partial charge while holding, got " + halfway);
            context.takeScreenshot(TestScreenshotOptions.of("happy_ghast_charging"));
            context.waitTicks(ChargeMeter.FULL_CHARGE_TICKS / 2 + 1);
            context.getInput().releaseKey(InputConstants.KEY_V);
            connection.waitForServerboundPackets();
            context.waitFor(FireballKeyGameTest::ghastShowsShootingFace);
            context.takeScreenshot(TestScreenshotOptions.of("happy_ghast_shooting"));
            server.runOnServer(mc -> {
                float size = takeRisingShot(connection.getServerPlayer(), "sky");
                check(size >= GhastFireballs.strengthFor(0.8F).size(), "Held shot should be large, size " + size);
            });

            // A tap during the cooldown is ignored.
            context.getInput().pressKey(InputConstants.KEY_V);
            context.waitTicks(2);
            connection.waitForServerboundPackets();
            server.runOnServer(mc -> check(shots(connection.getServerPlayer()).isEmpty(), "Tap during cooldown fired"));
            context.waitFor(client -> !ghastShowsShootingFace(client), HappyGhastShootingFace.DURATION_TICKS + 20);
            context.waitTicks(ChargeMeter.DEFAULT_COOLDOWN_TICKS);

            // The rider looks horizontally at a block beyond normal reach, above the ghast's mouth.
            // A rising shot therefore requires the view-ray target rather than the look direction.
            context.getInput().lookAt(0, 0);
            context.waitTicks(3);
            server.runCommand("execute as @p at @s anchored eyes run setblock ^ ^ ^10 minecraft:stone");
            context.waitTicks(2);
            context.getInput().pressKey(InputConstants.KEY_V);
            connection.waitForServerboundPackets();
            context.waitFor(FireballKeyGameTest::ghastShowsShootingFace);
            server.runOnServer(mc -> {
                float size = takeRisingShot(connection.getServerPlayer(), "block");
                check(size <= GhastFireballs.strengthFor(0.2F).size(), "A tap should fire a small shot, size " + size);
            });
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

            // Park still fireballs in view to compare sizes: charged 0.5, 1 and 2, then a vanilla one.
            context.getInput().lookAt(0, 0);
            context.waitTicks(2);
            server.runOnServer(mc -> parkFireballs(connection.getServerPlayer()));
            context.waitTicks(5);
            context.takeScreenshot(TestScreenshotOptions.of("fireball_sizes"));
        }
    }

    private static void parkFireballs(ServerPlayer pilot) {
        var level = pilot.level();
        float[] sizes = {0.5F, 1.0F, 2.0F};
        for (int i = 0; i <= sizes.length; i++) {
            AbstractHurtingProjectile ball = i < sizes.length
                    ? new ChargedFireball(SuperHappyGhastEntities.CHARGED_FIREBALL, level)
                    : new LargeFireball(EntityTypes.FIREBALL, level);
            if (ball instanceof ChargedFireball charged) {
                charged.setStrength(new FireballStrength(sizes[i], 0.0F, 0.0F));
            }
            ball.accelerationPower = 0.0;
            ball.setDeltaMovement(Vec3.ZERO);
            // Centre each ball on the rider's eye line, 8 blocks ahead, spaced 3 blocks apart from right to left.
            Vec3 eye = pilot.getEyePosition();
            ball.snapTo(eye.x + 4.5 - 3.0 * i, eye.y - ball.getBbHeight() / 2.0, eye.z + 8.0);
            level.addFreshEntity(ball);
        }
    }

    private static float charge(Minecraft client) {
        var indicator = SuperHappyGhastClient.pilotCharge(client);
        return indicator == null ? -1.0F : indicator.charge();
    }

    private static boolean ghastShowsShootingFace(Minecraft client) {
        return client.player != null && client.player.getVehicle() instanceof HappyGhast ghast
                && HappyGhastShootingFace.isShooting(ghast);
    }

    private static java.util.List<ChargedFireball> shots(ServerPlayer pilot) {
        return pilot.level().getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL, pilot.getBoundingBox().inflate(16),
                shot -> shot.getOwner() == pilot.getVehicle());
    }

    /** Checks for one rising shot, removes it and returns its size. */
    private static float takeRisingShot(ServerPlayer pilot, String target) {
        var shots = shots(pilot);
        check(shots.size() == 1 && shots.getFirst().getDeltaMovement().y() > 0,
                "Expected one rising fireball when targeting " + target);
        ChargedFireball shot = shots.getFirst();
        shot.discard();
        return shot.size();
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
