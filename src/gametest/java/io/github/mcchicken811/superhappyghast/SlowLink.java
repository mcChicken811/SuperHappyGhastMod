package io.github.mcchicken811.superhappyghast;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Random;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Passes a game's connection on to a server on this computer, as late as a slow connection would. Each direction waits
 * for the delay plus a random bit more. Nothing is lost or reordered, as over TCP.
 */
final class SlowLink implements AutoCloseable {
    private record Chunk(byte[] bytes, long due) {}

    private final ServerSocket entrance;
    private final int serverPort;
    private final int delay;
    private final int jitter;

    /**
     * Opens the link.
     *
     * @param serverPort the server's port
     * @param delay milliseconds each way
     * @param jitter at most this many milliseconds more
     */
    SlowLink(int serverPort, int delay, int jitter) throws IOException {
        this.entrance = new ServerSocket(0, 4, InetAddress.getLoopbackAddress());
        this.serverPort = serverPort;
        this.delay = delay;
        this.jitter = jitter;
        start(this::accept);
    }

    int port() {
        return entrance.getLocalPort();
    }

    private static void start(Runnable task) {
        Thread.ofPlatform().daemon().name("Slow link").start(task);
    }

    private void accept() {
        while (!entrance.isClosed()) {
            try {
                Socket client = entrance.accept();
                Socket server = new Socket(InetAddress.getLoopbackAddress(), serverPort);
                client.setTcpNoDelay(true);
                server.setTcpNoDelay(true);
                pass(client, server);
                pass(server, client);
            } catch (IOException e) {
                // Closed: the test is over, or the server is.
            }
        }
    }

    private void pass(Socket from, Socket to) {
        BlockingQueue<Chunk> underWay = new LinkedBlockingQueue<>();
        start(() -> {
            Random random = new Random(1L);
            byte[] buffer = new byte[65536];
            long last = 0L;
            try {
                for (int read = from.getInputStream().read(buffer); read >= 0; read = from.getInputStream().read(buffer)) {
                    last = Math.max(last, System.nanoTime() + (delay + random.nextInt(jitter + 1)) * 1_000_000L);
                    underWay.add(new Chunk(java.util.Arrays.copyOf(buffer, read), last));
                }
            } catch (IOException e) {
                // Either side has gone.
            }
            underWay.add(new Chunk(new byte[0], last));
        });
        start(() -> {
            try (from; to) {
                for (Chunk chunk = underWay.take(); chunk.bytes.length > 0; chunk = underWay.take()) {
                    long left = chunk.due - System.nanoTime();
                    if (left > 0L) {
                        Thread.sleep(left / 1_000_000L, (int) (left % 1_000_000L));
                    }
                    to.getOutputStream().write(chunk.bytes);
                }
            } catch (IOException | InterruptedException e) {
                // Either side has gone.
            }
        });
    }

    @Override
    public void close() throws IOException {
        entrance.close();
    }
}
