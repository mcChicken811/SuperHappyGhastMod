package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.deck.DeckBeds;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * Draws those who sleep on ghasts in their beds, and shows the player's own view from there. Vanilla turns sleepers the
 * way their bed points, which on a ghast is a direction in its region.
 */
public final class DeckSleepers {
    private static final RenderStateDataKey<Quaternionf> TURN =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":sleeper_turn");
    private static final Quaternionf NONE = new Quaternionf();

    private DeckSleepers() {}

    /**
     * Places a sleeper exactly where the ghast is drawn.
     *
     * @param entity the entity
     * @param state its render state
     * @param partialTick the frame's partial tick
     */
    public static void extract(LivingEntity entity, LivingEntityRenderState state, float partialTick) {
        DeckRegion region = DeckBeds.region(entity);
        Vec3 at = DeckBeds.lying(entity, partialTick);
        // Render states can be reused, so write the value every frame.
        state.setData(TURN, region != null && at != null
                ? new Quaternionf(GhastFrame.rotation(region.ghast(), partialTick)) : NONE);
        if (at != null) {
            state.x = at.x;
            state.y = at.y;
            state.z = at.z;
        }
    }

    /**
     * Turns a sleeper with the ghast, before vanilla lays them along their bed.
     *
     * @param state the render state
     * @param poseStack the pose, at the sleeper's position
     */
    public static void apply(LivingEntityRenderState state, PoseStack poseStack) {
        Quaternionf turn = state.getData(TURN);
        if (turn != null && turn != NONE) {
            poseStack.rotateAround(turn, 0.0F, 0.0F, 0.0F);
        }
    }

    /**
     * Returns where a sleeper's eyes are.
     *
     * @param entity the entity the camera follows
     * @param eyeHeight the height of its eyes
     * @param partialTick the frame's partial tick
     * @return the camera's place, or null for anyone who doesn't sleep on a ghast
     */
    public static @Nullable Vec3 eyes(Entity entity, double eyeHeight, float partialTick) {
        if (!(entity instanceof LivingEntity sleeper)) {
            return null;
        }
        DeckRegion region = DeckBeds.region(sleeper);
        Vec3 at = DeckBeds.lying(sleeper, partialTick);
        if (region == null || at == null) {
            return null;
        }
        Vector3d up = GhastFrame.rotation(region.ghast(), partialTick).transform(new Vector3d(0.0, eyeHeight, 0.0));
        return at.add(up.x, up.y, up.z);
    }

    /**
     * Returns the view from a bed on a ghast.
     *
     * @param entity the entity the camera follows
     * @param partialTick the frame's partial tick
     * @return the camera's rotation, or null for anyone who doesn't sleep on a ghast
     */
    public static @Nullable Quaterniond view(Entity entity, float partialTick) {
        DeckRegion region = entity instanceof LivingEntity sleeper ? DeckBeds.region(sleeper) : null;
        Direction bed = entity instanceof LivingEntity sleeper ? sleeper.getBedOrientation() : null;
        if (region == null || bed == null) {
            return null;
        }
        // As vanilla's Camera.setRotation, which gets the bed's direction less a half turn.
        return GhastFrame.rotation(region.ghast(), partialTick).rotateY(2.0 * Math.PI - Math.toRadians(bed.toYRot()));
    }
}
