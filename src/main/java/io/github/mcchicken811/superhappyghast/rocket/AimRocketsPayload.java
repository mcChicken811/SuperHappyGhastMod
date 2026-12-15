package io.github.mcchicken811.superhappyghast.rocket;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Tells the server which way the pilot's next boost points. The client sends it just before it uses the rockets, because
 * the server doesn't know about the descend key.
 *
 * @param angle the direction in degrees, as in {@link RocketBoost}
 */
public record AimRocketsPayload(float angle) implements CustomPacketPayload {
    /** Channel advertised by servers that support rocket boosts. */
    public static final Type<AimRocketsPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "aim_rockets"));

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE,
                ByteBufCodecs.FLOAT.map(AimRocketsPayload::new, AimRocketsPayload::angle).cast());
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (request, context) ->
                GhastRockets.aim(context.player(), request.angle()));
    }

    @Override
    public Type<AimRocketsPayload> type() {
        return TYPE;
    }
}
