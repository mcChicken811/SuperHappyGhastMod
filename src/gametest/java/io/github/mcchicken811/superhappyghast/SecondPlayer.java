package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.jspecify.annotations.Nullable;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.UncheckedIOException;
import java.lang.management.ManagementFactory;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * A second player: another whole game in its own process, which does what the test tells it. The test's game sends one
 * line per request over a local socket, and the other game answers with one line when it is done.
 */
final class SecondPlayer implements AutoCloseable {
    static final String NAME = "Guest";
    private static final String PORT = "superhappyghast.test.controlPort";
    // Long enough for a whole game to start on a busy computer.
    private static final int START_TICKS = 20 * 240;

    private final ClientGameTestContext context;
    private final Process process;
    private final ServerSocket control;
    private final BlockingQueue<String> answers = new LinkedBlockingQueue<>();
    private volatile @Nullable PrintWriter requests;

    private SecondPlayer(ClientGameTestContext context, Process process, ServerSocket control) {
        this.context = context;
        this.process = process;
        this.control = control;
    }

    /** What the other player's game shows. */
    record View(Map<String, String> values) {
        Vec3 vec(String key) {
            double[] v = numbers(key);
            return new Vec3(v[0], v[1], v[2]);
        }

        double number(String key) {
            return numbers(key)[0];
        }

        double[] numbers(String key) {
            return Arrays.stream(text(key).split(",")).mapToDouble(Double::parseDouble).toArray();
        }

        Quaterniond rotation() {
            double[] v = numbers("rotation");
            return new Quaterniond(v[0], v[1], v[2], v[3]);
        }

        String text(String key) {
            return values.getOrDefault(key, "");
        }
    }

    // The test's side.

    /** Starts the other game, with this game's own Java, options and classes, in a folder of its own. */
    static SecondPlayer start(ClientGameTestContext context) {
        try {
            ServerSocket control = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
            Path folder = Path.of("").toAbsolutePath().resolveSibling("clientGameTestGuest");
            Files.createDirectories(folder);
            List<String> command = new ArrayList<>();
            command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
            for (String option : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
                if (!option.startsWith("-Xmx")) {
                    command.add(option);
                }
            }
            command.add("-Xmx1200m");
            if (Util.getPlatform() == Util.OS.OSX) {
                // A window needs it on macOS. Java doesn't list it among this game's options.
                command.add("-XstartOnFirstThread");
            }
            command.add("-D" + PORT + "=" + control.getLocalPort());
            command.add("-cp");
            command.add(Arrays.stream(System.getProperty("java.class.path").split(File.pathSeparator))
                    .map(entry -> Path.of(entry).toAbsolutePath().toString())
                    .reduce((a, b) -> a + File.pathSeparator + b).orElseThrow());
            command.add("net.fabricmc.devlaunchinjector.Main");
            command.addAll(List.of("--username", NAME));
            Process process = new ProcessBuilder(command).directory(folder.toFile()).redirectErrorStream(true)
                    .redirectOutput(folder.resolve("output.log").toFile()).start();
            Runtime.getRuntime().addShutdownHook(new Thread(process::destroyForcibly));
            SecondPlayer player = new SecondPlayer(context, process, control);
            Thread.ofPlatform().daemon().name("Second player").start(player::listen);
            player.answer("ready", START_TICKS);
            return player;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void listen() {
        try (Socket socket = control.accept()) {
            var in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            requests = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                answers.add(line);
            }
        } catch (IOException e) {
            SuperHappyGhast.LOGGER.info("The second player's game is gone");
        }
    }

    /** Asks for something without waiting, so that both players can act at once. Then call {@link #done}. */
    void begin(String request) {
        PrintWriter out = requests;
        if (out == null) {
            throw new AssertionError("The second player's game isn't connected");
        }
        out.println(request);
    }

    String done(String request) {
        return answer(request, 20 * 60);
    }

    String tell(String request) {
        begin(request);
        return done(request);
    }

    View look() {
        Map<String, String> values = new HashMap<>();
        for (String part : tell("state").split("\\|")) {
            int at = part.indexOf('=');
            values.put(part.substring(0, at), part.substring(at + 1));
        }
        return new View(values);
    }

    // This game and its server go on meanwhile.
    private String answer(String request, int ticks) {
        for (int i = 0; i < ticks; i++) {
            String answer = answers.poll();
            if (answer != null) {
                if (answer.startsWith("error")) {
                    throw new AssertionError("The second player couldn't " + request + ": " + answer);
                }
                return answer;
            }
            if (!process.isAlive()) {
                throw new AssertionError("The second player's game ended, see clientGameTestGuest/output.log");
            }
            context.waitTick();
        }
        throw new AssertionError("The second player didn't answer: " + request);
    }

    @Override
    public void close() throws IOException {
        if (requests != null && process.isAlive()) {
            begin("quit");
        }
        try {
            if (!process.waitFor(10, TimeUnit.SECONDS)) {
                process.destroyForcibly();
            }
        } catch (InterruptedException e) {
            process.destroyForcibly();
        }
        control.close();
    }

    // The other game's side.

    /** Returns whether this game is the second player's. */
    static boolean isThisGame() {
        return System.getProperty(PORT) != null;
    }

    /** Follows the test's requests until it says quit. Then the process ends, before other tests could run in it. */
    static void follow(ClientGameTestContext context) {
        try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), Integer.getInteger(PORT))) {
            BlockingQueue<String> queue = new LinkedBlockingQueue<>();
            var in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
            Thread.ofPlatform().daemon().start(() -> {
                try {
                    for (String line = in.readLine(); line != null; line = in.readLine()) {
                        queue.add(line);
                    }
                } catch (IOException e) {
                    // The test has ended.
                }
                queue.add("quit");
            });
            out.println("ready");
            while (true) {
                String request = queue.poll();
                if (request == null) {
                    context.waitTick();
                } else if (request.equals("quit")) {
                    Runtime.getRuntime().halt(0);
                } else {
                    out.println(answerTo(context, request.split(" ")));
                }
            }
        } catch (IOException e) {
            Runtime.getRuntime().halt(1);
        }
    }

    private static String answerTo(ClientGameTestContext context, String[] request) {
        try {
            return obey(context, request);
        } catch (AssertionError | RuntimeException e) {
            SuperHappyGhast.LOGGER.error("Could not {}", String.join(" ", request), e);
            return "error " + e;
        }
    }

    private static String obey(ClientGameTestContext context, String[] request) {
        var input = context.getInput();
        switch (request[0]) {
            case "connect" -> {
                String address = "localhost:" + request[1];
                context.runOnClient(client -> ConnectScreen.startConnecting(new TitleScreen(), client,
                        ServerAddress.parseString(address), new ServerData("test", address, ServerData.Type.OTHER),
                        false, null));
                context.waitFor(client -> client.level != null && client.player != null && client.gui.screen() == null,
                        20 * 60);
            }
            case "disconnect" -> {
                context.runOnClient(client -> {
                    if (client.level != null) {
                        client.level.disconnect(Component.literal("Leaving"));
                    }
                    client.disconnectWithSavingScreen();
                });
                context.waitFor(client -> client.level == null);
                context.setScreen(TitleScreen::new);
            }
            case "select" -> {
                int slot = Integer.parseInt(request[1]);
                input.pressKey(options -> options.keyHotbarSlots[slot]);
                context.waitTicks(2);
            }
            case "aim" -> {
                Vec3 local = new Vec3(Double.parseDouble(request[1]), Double.parseDouble(request[2]),
                        Double.parseDouble(request[3]));
                float[] look = context.computeOnClient(client -> {
                    Vec3 to = GhastFrame.toWorld(ghast(client), local).subtract(player(client).getEyePosition());
                    return new float[] {(float) Math.toDegrees(Mth.atan2(to.z, to.x)) - 90.0F,
                            (float) -Math.toDegrees(Mth.atan2(to.y, to.horizontalDistance()))};
                });
                input.lookAt(look[0], look[1]);
                context.waitTicks(4);
            }
            case "look" -> input.lookAt(Float.parseFloat(request[1]), Float.parseFloat(request[2]));
            case "use" -> {
                input.pressKey(options -> options.keyUse);
                context.waitTick();
            }
            case "attack" -> input.holdKeyFor(options -> options.keyAttack, Integer.parseInt(request[1]));
            case "walk" -> input.holdKeyFor(options -> options.keyUp, Integer.parseInt(request[1]));
            case "leave" -> input.pressKey(InputConstants.KEY_Z);
            case "close" -> {
                input.pressKey(options -> options.keyInventory);
                context.waitFor(client -> client.gui.screen() == null);
            }
            case "picture" -> context.takeScreenshot(TestScreenshotOptions.of(request[1]));
            case "state" -> {
                return context.computeOnClient(SecondPlayer::describe);
            }
            default -> throw new IllegalArgumentException(String.join(" ", request));
        }
        return "ok";
    }

    private static String describe(Minecraft client) {
        LocalPlayer player = player(client);
        HappyGhast ghast = ghast(client);
        Vec3 local = GhastFrame.toLocal(ghast, player.position());
        Quaterniond rotation = GhastFrame.rotation(ghast);
        StringBuilder text = new StringBuilder();
        text.append("ghast=").append(numbers(ghast.getX(), ghast.getY(), ghast.getZ()));
        text.append("|heading=").append(ghast.getYRot()).append("|body=").append(ghast.yBodyRot);
        text.append("|rotation=").append(numbers(rotation.x, rotation.y, rotation.z, rotation.w));
        text.append("|flying=").append(GhastFlight.inFlyMode(ghast));
        text.append("|local=").append(numbers(local.x, local.y, local.z));
        text.append("|riding=").append(player.getVehicle() == ghast);
        text.append("|blocks=").append(blocks(ghast));
        text.append("|cracks=").append(client.level != null ? client.level.destructionProgress().size() : 0);
        text.append("|held=").append(player.getMainHandItem().getCount());
        text.append("|slot4=").append(player.containerMenu.slots.size() > 60
                ? player.containerMenu.getSlot(4).getItem().getCount() : -1);
        return text.toString();
    }

    /** Returns every block on a ghast in a fixed order, to compare what two games see. */
    static String blocks(HappyGhast ghast) {
        return DeckBlocks.of(ghast).all().stream().map(SecondPlayer::name).sorted().toList().toString();
    }

    private static String name(DeckBlock block) {
        BlockPos cell = block.cell();
        return "%d,%d,%d:%s".formatted(cell.getX(), cell.getY(), cell.getZ(),
                BuiltInRegistries.BLOCK.getKey(block.state().getBlock()).getPath());
    }

    private static String numbers(double... values) {
        return String.join(",", Arrays.stream(values).mapToObj(Double::toString).toList());
    }

    private static LocalPlayer player(Minecraft client) {
        if (client.player == null) {
            throw new AssertionError("Not in a world");
        }
        return client.player;
    }

    static HappyGhast ghast(Minecraft client) {
        if (client.level != null) {
            for (HappyGhast ghast : client.level.getEntities(EntityTypes.HAPPY_GHAST,
                    player(client).getBoundingBox().inflate(100.0), ghast -> true)) {
                return ghast;
            }
        }
        throw new AssertionError("No ghast in sight");
    }
}
