package io.github.mcchicken811.superhappyghast.shield;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Tells the server the pilot pressed or released the raise-shields key.
 *
 * @param raised whether the key is held
 */
public record RaiseShieldsPayload(boolean raised) implements CustomPacketPayload {
    /** Channel advertised by servers that support raising shields. */
    public static final Type<RaiseShieldsPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "raise_shields"));

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE,
                ByteBufCodecs.BOOL.map(RaiseShieldsPayload::new, RaiseShieldsPayload::raised));
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (request, context) ->
                GhastShields.request(context.player(), request.raised()));
    }

    @Override
    public Type<RaiseShieldsPayload> type() {
        return TYPE;
    }
}
