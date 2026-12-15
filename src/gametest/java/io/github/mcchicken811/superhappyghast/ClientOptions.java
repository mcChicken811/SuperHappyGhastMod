package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.client.ClientConfig;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;

/** The mod's options file in the test game's own config folder, under build/run/clientGameTest. */
final class ClientOptions implements AutoCloseable {
    private ClientOptions() {}

    /** Keeps the player's own view when they board, for tests that look through their eyes. Closing it restores the defaults. */
    static ClientOptions ownView() {
        write("{\"pilotThirdPerson\": false}");
        return new ClientOptions();
    }

    static String read() {
        try {
            return Files.readString(ClientConfig.FILE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void write(String text) {
        try {
            Files.createDirectories(ClientConfig.FILE.toAbsolutePath().getParent());
            Files.writeString(ClientConfig.FILE, text);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void delete() {
        try {
            Files.deleteIfExists(ClientConfig.FILE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void close() {
        delete();
    }
}
