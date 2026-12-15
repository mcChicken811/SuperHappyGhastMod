package io.github.mcchicken811.superhappyghast;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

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
}
