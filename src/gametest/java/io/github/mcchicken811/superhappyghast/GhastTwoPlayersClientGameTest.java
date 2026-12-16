package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.SecondPlayer.View;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckGrid;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Properties;
import java.util.function.Predicate;

/**
 * Two players in two games on a dedicated server: building together, standing on a ghast, riding and flying together,
 * and joining late. Everything runs twice, with the second player on a fast connection and on a slow one.
 *
 * <p>It needs the Minecraft EULA, see docs/code-base-setup.md. Without it the test does nothing. It must stay first in
 * the list of client game tests, because the second game runs this class too and then ends.
 */
public class GhastTwoPlayersClientGameTest implements FabricClientGameTest {
    private static final double TOP = DeckGrid.TOP;
    private static final Vec3 BEFORE = new Vec3(0.0, TOP, 3.4);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (SecondPlayer.isThisGame()) {
            try (ClientOptions options = ClientOptions.ownView()) {
                SecondPlayer.follow(context);
            }
            return;
        }
        if (!GhastDeckServerClientGameTest.eulaAccepted()) {
            SuperHappyGhast.LOGGER.info("Skipping the test with two players, because nobody accepted the Minecraft EULA");
            return;
        }
        Properties properties = new Properties();
        properties.setProperty("max-players", "4");
        try (ClientOptions options = ClientOptions.ownView();
                TestDedicatedServerContext server = context.worldBuilder().createServer(properties);
                SecondPlayer guest = SecondPlayer.start(context)) {
            try (var connection = server.connect()) {
                connection.waitForChunksDownload();
                server.runCommand("whitelist off");
                server.runCommand("time set noon");
                server.runCommand("gamerule minecraft:show_advancement_messages false");
                server.runCommand("gamerule minecraft:fall_damage false");
                int port = server.computeOnServer(MinecraftServer::getPort);
                new Scenes(context, server, guest, "fast", port).play();
                // A third of a second there and back, which is a bad connection to another continent.
                try (SlowLink slow = new SlowLink(port, 150, 40)) {
                    new Scenes(context, server, guest, "slow", slow.port()).play();
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        expectNoCorrections();
    }

    // The server logs every movement it takes back.
    private static void expectNoCorrections() {
        try {
            var corrections = Files.readAllLines(Path.of("logs", "latest.log")).stream()
                    .filter(line -> line.contains("moved wrongly") || line.contains("moved too quickly")).toList();
            check(corrections.isEmpty(), "The server corrected movement: " + corrections);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private record Scenes(ClientGameTestContext context, TestDedicatedServerContext server, SecondPlayer guest,
            String link, int port) {
        void play() {
            guest.tell("connect " + port);
            server.runCommand("gamemode survival @a");
            server.runCommand("clear @a");
            buildTogether();
            standWhileTheOtherActs();
            rideTogether();
            flyTogether();
            joinLate();
            guest.tell("disconnect");
            context.waitTicks(20);
        }

        // One player stands on the ghast and the other in front of it.
        private void buildTogether() {
            newGhast();
            give("Player0", "oak_planks", 16);
            give("Player0", "chest", 4);
            give(SecondPlayer.NAME, "bricks", 16);
            hostStandsInFront();
            guestStandsAt(new Vec3(1.5, TOP, 0.5));
            Vec3 stood = guest.look().vec("local");

            hostSelects(0);
            hostUses(new Vec3(0.5, TOP, 0.5));
            guest.tell("select 0");
            guest.tell("aim 1.5 4.0 -1.5");
            guest.tell("use");
            expectBlocks("[0,0,0:oak_planks, 1,0,-2:bricks]", "both built one block");
            log("the other player moved {} while blocks were placed next to them",
                    guest.look().vec("local").distanceTo(stood));
            check(guest.look().vec("local").distanceTo(stood) < 0.01, "Building shouldn't move who stands there");

            // Not where the other player stands.
            hostUses(new Vec3(1.95, TOP, 0.95));
            settle();
            expectBlocks("[0,0,0:oak_planks, 1,0,-2:bricks]", "a block was placed into a player");
            check(hostCount(Items.OAK_PLANKS) == 15, "A refused block shouldn't be used up");

            // Both want the same square at the same moment.
            hostAims(new Vec3(0.5, TOP, 1.5));
            guest.tell("aim 0.5 4.0 1.6");
            guest.begin("use");
            context.getInput().pressKey(options -> options.keyUse);
            guest.done("use");
            settle();
            String winner = serverBlocks().contains("0,0,1:oak_planks") ? "oak_planks" : "bricks";
            expectBlocks("[0,0,0:oak_planks, 0,0,1:" + winner + ", 1,0,-2:bricks]", "both clicked one square");
            int planks = hostCount(Items.OAK_PLANKS);
            int bricks = guestCount(Items.BRICKS);
            log("{} won the race for one square, leaving {} planks and {} bricks", winner, planks, bricks);
            check(planks + bricks == 15 + 15 - 1, "The race should use up one block, but " + planks + " planks and "
                    + bricks + " bricks are left");
            double shown = guest.look().number("held");
            double shownHere = context.computeOnClient(client -> client.player != null
                    ? client.player.getMainHandItem().getCount() : -1);
            check(shown == bricks && shownHere == planks, "The loser's game should give the block back, but it shows "
                    + shown + " bricks, and the other " + shownHere + " planks");

            // One mines what the other placed.
            guest.tell("aim 0.5 4.5 0.5");
            guest.begin("attack " + 80);
            waitFor("cracks from the other player", () -> context.computeOnClient(client -> client.level != null
                    && !client.level.destructionProgress().isEmpty()));
            context.takeScreenshot(TestScreenshotOptions.of("two_players_cracks_" + link));
            guest.done("attack");
            waitFor("the mined block to go", () -> !serverBlocks().contains("0,0,0:"));
            settle();
            expectBlocks("[0,0,1:" + winner + ", 1,0,-2:bricks]", "one mined the other's block");
            check(dropped(Items.OAK_PLANKS) + guestCount(Items.OAK_PLANKS) + hostCount(Items.OAK_PLANKS) == planks + 1,
                    "The planks should drop once");
            shareChest();
        }

        // Both look into one chest, and what one takes is gone for the other.
        private void shareChest() {
            hostSelects(1);
            hostUses(new Vec3(-0.5, TOP, 1.5));
            settle();
            server.runOnServer(mc -> {
                var chest = DeckBlocks.of(ghast(mc)).get(new BlockPos(-1, 0, 1));
                check(chest != null && chest.entity() instanceof Container, "There should be a chest");
                if (chest != null && chest.entity() instanceof Container items) {
                    items.setItem(4, new ItemStack(Items.DIAMOND, 7));
                }
            });
            hostSelects(8);
            hostUses(new Vec3(-0.5, TOP + 0.5, 1.9));
            context.waitFor(client -> client.player != null && client.player.containerMenu instanceof ChestMenu menu
                    && menu.getSlot(4).getItem().getCount() == 7);
            guest.tell("select 8");
            guest.tell("aim -0.5 4.8 1.1");
            guest.tell("use");
            waitFor("the other player to see the diamonds", () -> guest.look().number("slot4") == 7);
            context.runOnClient(client -> {
                if (client.player != null && client.gameMode != null) {
                    client.gameMode.handleContainerInput(client.player.containerMenu.containerId, 4, 0,
                            ContainerInput.QUICK_MOVE, client.player);
                }
            });
            waitFor("the diamonds to go for the other player", () -> guest.look().number("slot4") == 0);
            check(hostCount(Items.DIAMOND) == 7, "The diamonds should be taken once");
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitFor(client -> client.gui.screen() == null);
            guest.tell("close");
        }

        // The ghast holds still for the one who stands on it, whatever the other does.
        private void standWhileTheOtherActs() {
            newGhast();
            server.runCommand("data merge entity " + GhastCameraClientGameTest.GHAST + " {NoAI:0b}");
            guestStandsAt(new Vec3(-0.5, TOP, -0.5));
            context.waitTicks(20);
            Vec3 place = server.computeOnServer(mc -> ghast(mc).position());
            float yaw = server.computeOnServer(mc -> ghast(mc).getYRot());
            Vec3 stood = guest.look().vec("local");
            hostClicksFace();
            expectSeat("Player0", SeatChoice.FRONT);
            context.getInput().holdKey(options -> options.keyUp);
            double moved = 0.0;
            double slid = 0.0;
            for (int i = 0; i < 20; i++) {
                context.waitTicks(3);
                moved = Math.max(moved, server.computeOnServer(mc -> ghast(mc).position()).distanceTo(place));
                slid = Math.max(slid, guest.look().vec("local").distanceTo(stood));
            }
            context.getInput().releaseKey(options -> options.keyUp);
            log("with someone standing on it, the piloted ghast moved {} and they slid {}", moved, slid);
            check(moved < 0.05 && slid < 0.05 && Math.abs(Mth.wrapDegrees(server.computeOnServer(mc ->
                    ghast(mc).getYRot()) - yaw)) < 0.1F, "The ghast should hold still for who stands on it: " + moved);
            // Walking on it works meanwhile.
            guest.tell("look 180 0");
            guest.tell("walk 4");
            context.waitTicks(20);
            Vec3 seen = guest.look().vec("local");
            Vec3 real = server.computeOnServer(mc -> GhastFrame.toLocal(ghast(mc), player(mc, SecondPlayer.NAME)
                    .position()));
            check(seen.distanceTo(real) < 0.05 && Math.abs(real.y - TOP) < 0.01 && real.distanceTo(stood) > 0.3,
                    "Who walks on it should be where the server has them: " + seen + real);
            hostLeaves();
        }

        // A pilot and a passenger: headings, looking round, and building from both seats.
        private void rideTogether() {
            newGhast();
            server.runCommand("clear @a");
            give("Player0", "oak_planks", 16);
            give(SecondPlayer.NAME, "bricks", 16);
            hostSelects(8);
            guest.tell("select 8");
            hostClicksFace();
            expectSeat("Player0", SeatChoice.FRONT);
            // It would have wandered off before.
            server.runCommand("data merge entity " + GhastCameraClientGameTest.GHAST + " {NoAI:0b}");
            moveTo(SecondPlayer.NAME, new Vec3(0.0, 0.0, -4.5));
            settle();
            guest.tell("aim 0.0 2.0 -2.0");
            guest.tell("use");
            waitFor("the passenger to board", () -> guest.look().text("riding").equals("true"));
            expectSeat(SecondPlayer.NAME, SeatChoice.BACK);
            Vec3 seat = guest.look().vec("local");
            context.getInput().holdKeyFor(options -> options.keyJump, 60);
            settle();

            // Both look all the way round while it hovers. Nobody sees it turn.
            float heading = context.computeOnClient(client -> SecondPlayer.ghast(client).getYRot());
            double turned = 0.0;
            for (int i = 0; i < 18; i++) {
                context.getInput().lookAt(heading + i * 20.0F, 10.0F);
                guest.tell("look " + (heading - i * 20.0F) + " 10");
                context.waitTicks(2);
                View view = guest.look();
                turned = Math.max(turned, Math.abs(Mth.wrapDegrees(view.number("heading") - heading)));
                turned = Math.max(turned, Math.abs(Mth.wrapDegrees(view.number("body") - heading)));
            }
            log("while both looked round, the passenger saw the ghast turn by {} degrees", turned);
            check(turned < 1.5, "The passenger saw the ghast turn by " + turned);

            // The pilot flies off to the side and back. The passenger sees the same, a little later.
            double apart = 0.0;
            double off = 0.0;
            double unseated = 0.0;
            for (float look : new float[] {heading + 120.0F, heading - 60.0F}) {
                context.getInput().lookAt(look, 0.0F);
                context.getInput().holdKey(options -> options.keyUp);
                for (int i = 0; i < 12; i++) {
                    context.waitTicks(3);
                    View view = guest.look();
                    Vec3 real = server.computeOnServer(mc -> ghast(mc).position());
                    float realHeading = server.computeOnServer(mc -> ghast(mc).getYRot());
                    apart = Math.max(apart, view.vec("ghast").distanceTo(real));
                    off = Math.max(off, Math.abs(Mth.wrapDegrees(view.number("heading") - realHeading)));
                    unseated = Math.max(unseated, view.vec("local").distanceTo(seat));
                }
                context.getInput().releaseKey(options -> options.keyUp);
            }
            log("in flight the passenger's ghast was at most {} blocks and {} degrees behind, and they were {} off their "
                    + "seat", apart, off, unseated);
            check(unseated < 0.6, "The passenger should stay on their seat, not " + unseated + " off it");
            settle();
            expectSamePlace("after flying");

            // Both build from their seats.
            hostSelects(0);
            hostUses(new Vec3(1.5, TOP, 0.5));
            guest.tell("select 0");
            guest.tell("aim -1.5 4.0 -0.5");
            guest.tell("use");
            expectBlocks("[-2,0,-1:bricks, 1,0,0:oak_planks]", "both built from their seats");
            // Nothing goes on the passenger's seat.
            hostUses(new Vec3(0.9, TOP, -1.1));
            settle();
            expectBlocks("[-2,0,-1:bricks, 1,0,0:oak_planks]", "a block was placed on a taken seat");
            guest.tell("look " + (heading + 180.0F) + " 10");
            guest.tell("picture two_players_passenger_" + link);
            context.takeScreenshot(TestScreenshotOptions.of("two_players_pilot_" + link));
        }

        // The passenger sees the ghast roll and pitch, and gets off when they like.
        private void flyTogether() {
            context.getInput().holdKeyFor(options -> options.keyJump, 60);
            hostSelects(8);
            context.getInput().pressKey(InputConstants.KEY_X);
            context.waitTicks(10);
            context.getInput().holdKey(options -> options.keyRight);
            double off = 0.0;
            double apart = 0.0;
            for (int i = 0; i < 8; i++) {
                context.waitTicks(3);
                View view = guest.look();
                Quaterniond real = server.computeOnServer(mc -> GhastFrame.rotation(ghast(mc)));
                off = Math.max(off, degreesApart(view.rotation(), real));
                apart = Math.max(apart, view.vec("ghast").distanceTo(server.computeOnServer(mc -> ghast(mc)
                        .position())));
            }
            context.getInput().releaseKey(options -> options.keyRight);
            settle();
            View view = guest.look();
            Quaterniond real = server.computeOnServer(mc -> GhastFrame.rotation(ghast(mc)));
            double tilt = degreesApart(real, new Quaterniond().rotationY(0.0)) ;
            log("rolling, the passenger's view of the ghast was at most {} degrees and {} blocks behind. At rest it is {} "
                    + "degrees off, tilted by {}", off, apart, degreesApart(view.rotation(), real), tilt);
            check(view.text("flying").equals("true"), "The passenger should see fly mode");
            check(degreesApart(view.rotation(), real) < 2.0, "The passenger should see the same tilt");
            guest.tell("picture two_players_flying_" + link);
            expectBlocks("[-2,0,-1:bricks, 1,0,0:oak_planks]", "the build tilted");

            context.getInput().pressKey(InputConstants.KEY_X);
            context.waitTicks(40);
            settle();
            check(guest.look().text("flying").equals("false"), "The passenger should see it hover again");
            expectSamePlace("after fly mode");
            // The passenger gets off onto its back. Then it holds still for them.
            guest.tell("leave");
            waitFor("the passenger to get off", () -> guest.look().text("riding").equals("false"));
            settle();
            Vec3 stands = guest.look().vec("local");
            check(Math.abs(stands.y - TOP) < 0.05, "The passenger should stand on the ghast, not at " + stands);
            Vec3 place = server.computeOnServer(mc -> ghast(mc).position());
            context.getInput().holdKeyFor(options -> options.keyUp, 30);
            check(server.computeOnServer(mc -> ghast(mc).position()).distanceTo(place) < 0.05,
                    "The ghast should hold still for the one who got off");
        }

        // Someone who wasn't there while it was built sees all of it.
        private void joinLate() {
            guest.tell("disconnect");
            hostSelects(0);
            hostUses(new Vec3(1.5, TOP + 1.0, 0.5));
            context.waitTicks(20);
            guest.tell("connect " + port);
            context.waitTicks(20);
            expectBlocks("[-2,0,-1:bricks, 1,0,0:oak_planks, 1,1,0:oak_planks]", "joining late");
            expectSamePlace("after joining late");
            hostLeaves();
        }

        // Pieces of the scenes.

        private void newGhast() {
            server.runCommand("clear @a");
            server.runCommand("kill @e[type=minecraft:happy_ghast]");
            server.runCommand("kill @e[type=minecraft:item]");
            context.waitTicks(30);
            server.runCommand("kill @e[type=minecraft:item]");
            server.runCommand("summon minecraft:happy_ghast 0.5 -59 0.5 {NoAI:1b,Rotation:[0f,0f],"
                    + "equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            server.runCommand("tp @a 0.5 -60 8 180 0");
            settle();
        }

        private void give(String player, String item, int count) {
            server.runCommand("give " + player + " minecraft:" + item + " " + count);
        }

        private void hostStandsInFront() {
            server.runOnServer(mc -> {
                BlockPos below = BlockPos.containing(GhastFrame.toWorld(ghast(mc), BEFORE)).below();
                mc.overworld().setBlockAndUpdate(below, Blocks.GLASS.defaultBlockState());
                player(mc, "Player0").teleportTo(below.getX() + 0.5, below.getY() + 1.0, below.getZ() + 0.5);
            });
            settle();
        }

        private void guestStandsAt(Vec3 local) {
            moveTo(SecondPlayer.NAME, local.add(0.0, 0.01, 0.0));
            settle();
        }

        private void moveTo(String name, Vec3 local) {
            server.runOnServer(mc -> {
                Vec3 at = GhastFrame.toWorld(ghast(mc), local);
                player(mc, name).teleportTo(at.x, at.y, at.z);
            });
        }

        private void hostClicksFace() {
            moveTo("Player0", new Vec3(0.0, 0.0, 4.4));
            context.waitTicks(10);
            hostSelects(8);
            hostUses(new Vec3(0.0, 2.0, 2.0));
            context.waitFor(client -> client.player != null && client.player.getVehicle() instanceof HappyGhast);
            context.waitTicks(10);
        }

        private void hostLeaves() {
            server.runCommand("ride Player0 dismount");
            context.waitFor(client -> client.player != null && client.player.getVehicle() == null);
        }

        private void hostSelects(int slot) {
            context.getInput().pressKey(options -> options.keyHotbarSlots[slot]);
            context.waitTicks(2);
        }

        private void hostAims(Vec3 local) {
            float[] look = context.computeOnClient(client -> {
                Vec3 eyes = Objects.requireNonNull(client.player).getEyePosition();
                Vec3 to = GhastFrame.toWorld(SecondPlayer.ghast(client), local).subtract(eyes);
                return new float[] {(float) Math.toDegrees(Mth.atan2(to.z, to.x)) - 90.0F,
                        (float) -Math.toDegrees(Mth.atan2(to.y, to.horizontalDistance()))};
            });
            context.getInput().lookAt(look[0], look[1]);
            context.waitTicks(4);
        }

        private void hostUses(Vec3 local) {
            hostAims(local);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(5);
        }

        /** Waits until both games have heard of everything, at this connection's speed. */
        private void settle() {
            context.waitTicks(40);
        }

        private void waitFor(String what, java.util.function.BooleanSupplier condition) {
            for (int i = 0; i < 200; i++) {
                if (condition.getAsBoolean()) {
                    return;
                }
                context.waitTick();
            }
            throw new AssertionError("Waited too long for " + what + " on a " + link + " connection");
        }

        private void expectBlocks(String expected, String when) {
            // It may take a while to arrive, but then it has to stay.
            for (int i = 0; i < 200 && !(serverBlocks().equals(expected) && guest.look().text("blocks").equals(expected));
                    i++) {
                context.waitTick();
            }
            settle();
            String onServer = serverBlocks();
            String here = context.computeOnClient(client -> SecondPlayer.blocks(SecondPlayer.ghast(client)));
            String there = guest.look().text("blocks");
            check(onServer.equals(expected) && here.equals(expected) && there.equals(expected), "When " + when + " on a "
                    + link + " connection, there should be " + expected + ", but the server has " + onServer
                    + ", one player sees " + here + " and the other " + there);
        }

        private void expectSamePlace(String when) {
            View view = guest.look();
            Vec3 real = server.computeOnServer(mc -> ghast(mc).position());
            float heading = server.computeOnServer(mc -> ghast(mc).getYRot());
            Vec3 here = context.computeOnClient(client -> SecondPlayer.ghast(client).position());
            double off = Math.abs(Mth.wrapDegrees(view.number("heading") - heading));
            check(view.vec("ghast").distanceTo(real) < 0.1 && here.distanceTo(real) < 0.1 && off < 1.5, "Both should see "
                    + "the ghast at " + real + " facing " + heading + " " + when + ", not at " + view.vec("ghast")
                    + " facing " + view.number("heading") + " and at " + here);
        }

        private void expectSeat(String name, int seat) {
            check(server.computeOnServer(mc -> GhastSeats.riderIn(ghast(mc), seat) == player(mc, name)),
                    name + " should sit in seat " + seat);
        }

        private String serverBlocks() {
            return server.computeOnServer(mc -> SecondPlayer.blocks(ghast(mc)));
        }

        private int hostCount(Item item) {
            return server.computeOnServer(mc -> player(mc, "Player0").getInventory().countItem(item));
        }

        private int guestCount(Item item) {
            return server.computeOnServer(mc -> player(mc, SecondPlayer.NAME).getInventory().countItem(item));
        }

        private int dropped(Item item) {
            return server.computeOnServer(mc -> mc.overworld().getEntities(EntityTypes.ITEM,
                    entity -> entity.getItem().is(item)).stream().map(ItemEntity::getItem)
                    .mapToInt(ItemStack::getCount).sum());
        }

        private void log(String message, Object... values) {
            SuperHappyGhast.LOGGER.info("Two players, " + link + ": " + message, values);
        }
    }

    private static double degreesApart(Quaterniond a, Quaterniond b) {
        return Math.toDegrees(2.0 * Math.acos(Math.min(1.0, Math.abs(a.dot(b)))));
    }

    private static ServerPlayer player(MinecraftServer server, String name) {
        return Objects.requireNonNull(server.getPlayerList().getPlayerByName(name), name + " isn't on the server");
    }

    private static HappyGhast ghast(MinecraftServer server) {
        Predicate<Entity> alive = Entity::isAlive;
        return server.overworld().getEntities(EntityTypes.HAPPY_GHAST, alive).getFirst();
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
