package io.github.mcchicken811.superhappyghast.form;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;

/** Data the mod stores on Happy Ghasts. Both kinds are saved with the ghast. */
public final class GhastAttachments {
    /** The form and feeding state. Every client that sees the ghast receives it. */
    public static final AttachmentType<GhastFormState> FORM = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "form"),
            builder -> builder.initializer(() -> GhastFormState.DEFAULT)
                    .persistent(GhastFormState.CODEC)
                    .syncWith(GhastFormState.STREAM_CODEC, AttachmentSyncPredicate.all()));

    /** Recent ride time per player. It stays on the server. */
    public static final AttachmentType<RideHistory> RIDE_HISTORY = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "ride_history"),
            builder -> builder.initializer(RideHistory::new).persistent(RideHistory.CODEC));

    private GhastAttachments() {}

    /** Loads this class so its attachment types register during mod initialization. */
    public static void register() {}

    /**
     * Returns a ghast's form state.
     *
     * @param ghast the ghast
     * @return its state, {@link GhastFormState#DEFAULT} if it has never been fed
     */
    public static GhastFormState form(HappyGhast ghast) {
        return ghast.getAttachedOrElse(FORM, GhastFormState.DEFAULT);
    }
}
