package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.client.GhastSleepClient;
import io.github.mcchicken811.superhappyghast.form.GhastAttachments;
import io.github.mcchicken811.superhappyghast.form.GhastFeeding;
import io.github.mcchicken811.superhappyghast.form.GhastForm;
import io.github.mcchicken811.superhappyghast.form.GhastFormState;
import io.github.mcchicken811.superhappyghast.sleep.GhastSleep;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Sleeping Happy Ghasts with a real click: a snowball fed at the mouth, the snoring face of every form and its "Z"s,
 * holding still with its AI on, and a pilot who wakes it.
 */
public class GhastSleepClientGameTest implements FabricClientGameTest {
    private static final String[] TAGS = {"sleepy_normal", "sleepy_bone", "sleepy_dragon"};

    @Override
    public void runTest(ClientGameTestContext context) {
        try (var ownView = ClientOptions.ownView(); var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("gamemode survival @p");
            server.runCommand("gamerule minecraft:show_advancement_messages false");
            // Three harnessed ghasts in a row north of the player, facing them. They hold still until they sleep.
            for (int i = 0; i < TAGS.length; i++) {
                server.runCommand("execute at @p run summon minecraft:happy_ghast ~" + (i * 5 - 5) + " ~1 ~-8 "
                        + "{NoAI:1b,Rotation:[0f,0f],Tags:[\"" + TAGS[i] + "\"],"
                        + "equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            }
            context.waitTicks(10);
            server.runOnServer(mc -> {
                become(ghast(mc, 1), GhastForm.BONE);
                become(ghast(mc, 2), GhastForm.DRAGON);
            });

            // Hop off, as it were, and feed the normal ghast a snowball at its mouth with a real right-click.
            server.runCommand("give @p minecraft:snowball 4");
            Vec3 mouth = server.computeOnServer(mc -> HappyGhastMouth.worldPosition(ghast(mc, 0)));
            server.runOnServer(mc -> connection.getServerPlayer().teleportTo(mouth.x, mouth.y - 1.0, mouth.z + 2.2));
            context.waitTicks(10);
            look(context, mouth);
            context.waitTicks(3);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(5);
            check(server.computeOnServer(mc -> GhastSleep.ticksLeft(ghast(mc, 0))) > 0,
                    "A snowball at the mouth should make the ghast sleep");
            context.waitFor(client -> asleep(client, 0));

            // The others eat their own sleep food: a bone and end stone.
            server.runOnServer(mc -> {
                feed(connection.getServerPlayer(), ghast(mc, 1), new ItemStack(Items.BONE));
                feed(connection.getServerPlayer(), ghast(mc, 2), new ItemStack(Items.END_STONE));
            });
            context.waitFor(client -> asleep(client, 2));

            // Asleep, they hold still with their AI on, where an awake ghast floats off.
            server.runCommand("execute as @e[type=minecraft:happy_ghast] run data merge entity @s {NoAI:0b}");
            Vec3 before = server.computeOnServer(mc -> ghast(mc, 0).position());

            // Watch their faces from in front, through a whole breath: closed, opening, and wide open with Zs.
            server.runOnServer(mc -> connection.getServerPlayer().teleportTo(mouth.x + 5.0, mouth.y - 0.5,
                    mouth.z + 12.0));
            context.waitTicks(10);
            look(context, mouth.add(5.0, 0.5, 0.0));
            int[] frames = {0, 1, 2};
            for (int frame : frames) {
                context.waitFor(client -> frame(client, 0) == frame, GhastSleepClient.BREATH_TICKS);
                context.takeScreenshot(TestScreenshotOptions.of("sleeping_frame_" + frame));
            }
            context.waitFor(client -> frame(client, 0) == 0, GhastSleepClient.BREATH_TICKS);
            context.waitTicks(4);
            context.takeScreenshot(TestScreenshotOptions.of("sleeping_zzz"));
            for (int i = 0; i < TAGS.length; i++) {
                int index = i;
                check(context.computeOnClient(client -> frame(client, index) >= 0), TAGS[i] + " should snore");
            }

            // A close look at each face, wide open.
            for (int i = 0; i < TAGS.length; i++) {
                int index = i;
                Vec3 face = server.computeOnServer(mc -> HappyGhastMouth.worldPosition(ghast(mc, index)));
                server.runOnServer(mc -> connection.getServerPlayer().teleportTo(face.x, face.y - 0.5, face.z + 4.5));
                context.waitTicks(5);
                look(context, face.add(0.0, 1.0, 0.0));
                context.waitFor(client -> frame(client, index) == 2, GhastSleepClient.BREATH_TICKS);
                context.takeScreenshot(TestScreenshotOptions.of("sleeping_close_" + TAGS[i]));
            }
            Vec3 after = server.computeOnServer(mc -> ghast(mc, 0).position());
            check(after.distanceTo(before) < 0.05, "A sleeping ghast moved " + after.distanceTo(before) + " blocks");

            // A pilot wakes it, and its face is its own again.
            server.runCommand("ride @p mount @e[type=minecraft:happy_ghast,tag=" + TAGS[0] + ",limit=1]");
            context.waitFor(client -> client.player != null && client.player.getVehicle() instanceof HappyGhast);
            check(server.computeOnServer(mc -> GhastSleep.ticksLeft(ghast(mc, 0))) == 0,
                    "The pilot should reset the sleep");
            context.waitFor(client -> clientGhast(client, 0) != null && !asleep(client, 0) && frame(client, 0) == -1);
            server.runCommand("ride @p dismount");
            server.runCommand("kill @e[type=minecraft:happy_ghast]");
        }
    }

    // Turns this client's player to look at a point.
    private static void look(ClientGameTestContext context, Vec3 target) {
        float[] rotation = context.computeOnClient(client -> {
            if (client.player == null) {
                throw new AssertionError("No player");
            }
            Vec3 toTarget = target.subtract(client.player.getEyePosition());
            float yaw = (float) Math.toDegrees(Mth.atan2(toTarget.z, toTarget.x)) - 90.0F;
            float pitch = (float) -Math.toDegrees(Mth.atan2(toTarget.y, toTarget.horizontalDistance()));
            return new float[] {yaw, pitch};
        });
        context.getInput().lookAt(rotation[0], rotation[1]);
    }

    private static void become(HappyGhast ghast, GhastForm form) {
        ghast.setAttached(GhastAttachments.FORM,
                new GhastFormState(form, form, 0, form, GhastFormState.NOT_TRANSFORMING));
    }

    private static void feed(ServerPlayer player, HappyGhast ghast, ItemStack food) {
        player.setItemInHand(InteractionHand.MAIN_HAND, food);
        GhastFeeding.tryFeed(player, ghast, InteractionHand.MAIN_HAND);
        check(GhastSleep.isAsleep(ghast), "The " + GhastAttachments.form(ghast).form() + " ghast should sleep on "
                + food.getItem());
    }

    private static HappyGhast ghast(MinecraftServer server, int index) {
        for (HappyGhast ghast : server.overworld().getEntities(EntityTypes.HAPPY_GHAST,
                ghast -> ghast.entityTags().contains(TAGS[index]))) {
            return ghast;
        }
        throw new AssertionError("No ghast " + TAGS[index]);
    }

    private static boolean asleep(Minecraft client, int index) {
        HappyGhast ghast = clientGhast(client, index);
        return ghast != null && GhastSleep.isAsleep(ghast);
    }

    // The snoring face's frame this client shows, or -1 while awake or missing.
    private static int frame(Minecraft client, int index) {
        HappyGhast ghast = clientGhast(client, index);
        return ghast != null ? GhastSleepClient.snoreFrame(ghast) : -1;
    }

    // Clients don't see entity tags, so tell the ghasts apart by where they are, west to east.
    private static @Nullable HappyGhast clientGhast(Minecraft client, int index) {
        if (client.level == null) {
            return null;
        }
        var ghasts = client.level.getEntities(EntityTypes.HAPPY_GHAST, new AABB(Vec3.ZERO, Vec3.ZERO).inflate(1000.0),
                ghast -> true);
        ghasts.sort((a, b) -> Double.compare(a.getX(), b.getX()));
        return index < ghasts.size() ? ghasts.get(index) : null;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
