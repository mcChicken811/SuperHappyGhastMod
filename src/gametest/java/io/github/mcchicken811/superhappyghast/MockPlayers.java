package io.github.mcchicken811.superhappyghast;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Mock players for server game tests. */
final class MockPlayers {
    private MockPlayers() {}

    /**
     * Makes a survival player inside the test's arena.
     *
     * <p>Vanilla makes mock players at the world's origin. On a rider's first tick its pickup area spans the rider and
     * its mount, so a rider still at the origin collects loose items from every arena in between.
     */
    static Player survival(GameTestHelper test) {
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        Vec3 centre = test.getBounds().getCenter();
        player.snapTo(centre.x, centre.y, centre.z, 0.0F, 0.0F);
        return player;
    }

    /**
     * Makes a survival player who is in the level's list of players, so mobs find them. Vanilla's own is always creative,
     * and mobs leave those alone. Take them out again with {@link #leave}.
     */
    static ServerPlayer survivalInLevel(GameTestHelper test) {
        var server = test.getLevel().getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-survivor"), false);
        ServerPlayer player = new ServerPlayer(server, test.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 centre = test.getBounds().getCenter();
        player.snapTo(centre.x, centre.y, centre.z, 0.0F, 0.0F);
        return player;
    }

    static void leave(ServerPlayer player) {
        player.stopRiding();
        player.level().getServer().getPlayerList().remove(player);
    }
}
