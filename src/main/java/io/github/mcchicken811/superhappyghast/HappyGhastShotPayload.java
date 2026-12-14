package io.github.mcchicken811.superhappyghast;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Tells clients tracking a Happy Ghast that it just fired, so they can show its shooting face.
 *
 * @param ghastId network ID of the ghast that fired
 */
public record HappyGhastShotPayload(int ghastId) implements CustomPacketPayload {
    /** Channel for shot notifications. Clients without the mod do not receive them. */
    public static final Type<HappyGhastShotPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "ghast_shot"));

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE,
                ByteBufCodecs.VAR_INT.map(HappyGhastShotPayload::new, HappyGhastShotPayload::ghastId));
    }

    @Override
    public Type<HappyGhastShotPayload> type() {
        return TYPE;
    }
}
