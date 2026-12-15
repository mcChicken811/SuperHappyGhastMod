package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckCell;
import io.github.mcchicken811.superhappyghast.deck.DeckPreview;
import io.github.mcchicken811.superhappyghast.deck.DeckSpot;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.animal.ghast.HappyGhastModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.block.model.BlockStateModelWrapper;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.HappyGhastRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.SortedSet;

/**
 * Draws the blocks on Happy Ghasts' decks as they look in the world, with their block entities' own renderers, lights
 * the ghast with the light they give off, and lets the crosshair aim at them.
 */
public final class GhastDeckClient {
    private static final RenderStateDataKey<List<DrawnBlock>> DECK =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":deck");
    private static final BlockDisplayContext DISPLAY = BlockDisplayContext.create();
    private static final Matrix4fc IDENTITY = new Matrix4f();
    // Any fixed number: it picks one look for blocks whose models vary at random.
    private static final long MODEL_SEED = 42L;

    private GhastDeckClient() {}

    static void register() {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (type == EntityTypes.HAPPY_GHAST && renderer instanceof HappyGhastRenderer ghastRenderer) {
                helper.register(new DeckLayer(ghastRenderer));
            }
        });
        LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION.register((context, hit) ->
                outlinePlacement(context.levelState(), hit));
    }

    // Outlines the block that a click would place on a ghast. Vanilla draws it like the outline of an aimed block, and
    // moveToBlock moves it onto the ghast.
    private static void outlinePlacement(LevelRenderState level, @Nullable HitResult hit) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || !(hit instanceof EntityHitResult entityHit)
                || !(entityHit.getEntity() instanceof HappyGhast ghast)) {
            return;
        }
        // Vanilla tries the second hand when the first does nothing.
        for (InteractionHand hand : InteractionHand.values()) {
            DeckPreview preview = GhastDeck.preview(player, hand, ghast, hit.getLocation());
            if (preview != null) {
                level.blockOutlineRenderState = new BlockOutlineRenderState(preview.cell().anchor(), false,
                        minecraft.options.highContrastBlockOutline().get(),
                        preview.outline(CollisionContext.of(player)));
                return;
            }
        }
    }

    /**
     * Copies a ghast's deck blocks into its render state.
     *
     * @param ghast the ghast
     * @param state its render state
     * @param partialTick the frame's partial tick
     */
    public static void extract(HappyGhast ghast, HappyGhastRenderState state, float partialTick) {
        List<DrawnBlock> drawn = new ArrayList<>();
        for (DeckBlock block : DeckBlocks.of(ghast).all()) {
            int crack = crack(block.anchor());
            drawn.add(new DrawnBlock(block.spot(), extractModel(block.state()),
                    extractEntity(ghast, block, partialTick), LightCoordsUtil.pack(block.state().getLightEmission(), 0),
                    crack, crack < 0 ? List.of() : crackedParts(block.state())));
        }
        state.setData(DECK, drawn);
        // Vanilla pushes an empty ghast's goggles up onto its head, through anything standing at the front.
        state.isRidden |= drawn.stream().anyMatch(block -> block.spot.forward() > 0.0);
    }

    // As chunks draw the block. Vanilla's own models for blocks on entities would draw a chest twice, because they
    // stand in for its block entity.
    private static BlockModelRenderState extractModel(BlockState state) {
        BlockModelRenderState model = new BlockModelRenderState();
        if (state.getRenderShape() == RenderShape.MODEL) {
            Minecraft minecraft = Minecraft.getInstance();
            new BlockStateModelWrapper(minecraft.getModelManager().getBlockStateModelSet().get(state),
                    minecraft.getBlockColors().getTintSources(state), IDENTITY)
                    .update(model, state, DISPLAY, MODEL_SEED);
            model.blockLightCoords = state.emissiveRendering() ? LightCoordsUtil.FULL_BRIGHT
                    : LightCoordsUtil.pack(state.getLightEmission(), 0);
        }
        return model;
    }

    // How far a player has got breaking a block, from 0 to 9, or -1 if nobody is.
    private static int crack(BlockPos anchor) {
        ClientLevel level = Minecraft.getInstance().level;
        SortedSet<BlockDestructionProgress> breaking =
                level != null ? level.destructionProgress().get(anchor.asLong()) : null;
        return breaking != null && !breaking.isEmpty() ? breaking.last().getProgress() : -1;
    }

    private static List<BlockStateModelPart> crackedParts(BlockState state) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        if (state.getRenderShape() == RenderShape.MODEL) {
            Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state)
                    .collectParts(RandomSource.create(MODEL_SEED), parts);
        }
        return parts;
    }

    private static @Nullable BlockEntityRenderState extractEntity(HappyGhast ghast, DeckBlock block,
            float partialTick) {
        BlockEntity entity = block.entity();
        if (entity == null) {
            return null;
        }
        Minecraft minecraft = Minecraft.getInstance();
        BlockEntityRenderer<BlockEntity, BlockEntityRenderState> renderer =
                minecraft.getBlockEntityRenderDispatcher().getRenderer(entity);
        if (renderer == null) {
            return null;
        }
        Vec3 camera = block.spot().toBlock(GhastFrame.toLocal(ghast,
                minecraft.gameRenderer.mainCamera().position())).add(Vec3.atLowerCornerOf(block.anchor()));
        BlockEntityRenderState state = renderer.createRenderState();
        renderer.extractRenderState(entity, state, partialTick, camera, null);
        return state;
    }

    /**
     * Returns the block light on an entity, raised by the deck blocks of the ghast it is or rides. Every renderer and
     * shader pack lights an entity from this, so they need nothing else to show it.
     *
     * @param entity the entity
     * @param light the block light where it is
     * @return the light to draw it in, from 0 to 15
     */
    public static int blockLight(Entity entity, int light) {
        HappyGhast ghast = entity instanceof HappyGhast self ? self
                : entity.getVehicle() instanceof HappyGhast mount ? mount : null;
        // One block away, as the light of a placed block falls.
        return ghast == null ? light : Math.max(light, DeckBlocks.of(ghast).light() - 1);
    }

    /**
     * Returns a hit on the nearest deck block along the crosshair, if it is nearer than what the crosshair hit.
     *
     * @param player this client's player
     * @param camera the camera entity
     * @param partialTick the frame's partial tick
     * @param current what vanilla's crosshair hit
     * @return a hit on the deck block, or null to keep {@code current}
     */
    public static @Nullable HitResult pick(LocalPlayer player, Entity camera, float partialTick, HitResult current) {
        double range = player.blockInteractionRange();
        Vec3 from = camera.getEyePosition(partialTick);
        Vec3 to = from.add(camera.getViewVector(partialTick).scale(range));
        // A miss ends where something out of reach is in the way, such as the ghast's body below its blocks.
        double nearest = Math.min(range * range, current.getLocation().distanceToSqr(from));
        BlockHitResult best = null;
        for (HappyGhast ghast : player.level().getEntities(EntityTypes.HAPPY_GHAST,
                camera.getBoundingBox().inflate(range + 4.0), ghast -> !GhastDeck.deck(ghast).fixtures().isEmpty())) {
            BlockHitResult hit = GhastDeck.clip(ghast, from, to, ghast.getPosition(partialTick),
                    GhastFrame.rotation(ghast, partialTick));
            DeckCell cell = hit != null ? DeckCell.at(player.level(), hit.getBlockPos()) : null;
            if (hit == null || cell == null) {
                continue;
            }
            Vec3 inBlock = hit.getLocation().subtract(Vec3.atLowerCornerOf(hit.getBlockPos()));
            Vec3 local = cell.spot().fromBlock(inBlock);
            double distance = local.distanceToSqr(GhastFrame.toLocal(ghast, from, ghast.getPosition(partialTick),
                    GhastFrame.rotation(ghast, partialTick)));
            if (distance < nearest) {
                nearest = distance;
                best = hit;
            }
        }
        return best;
    }

    /**
     * Moves a pose from a deck block's anchor to the block on its ghast, for drawing the crosshair's outline.
     *
     * @param poseStack the pose, at the camera
     * @param pos the outlined block
     * @param camera the camera's position
     * @return false if the position isn't a deck block, leaving the pose alone
     */
    public static boolean moveToBlock(PoseStack poseStack, BlockPos pos, Vec3 camera) {
        Minecraft minecraft = Minecraft.getInstance();
        DeckCell cell = minecraft.level != null ? DeckCell.at(minecraft.level, pos) : null;
        if (cell == null) {
            return false;
        }
        float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        HappyGhast ghast = cell.ghast();
        Quaterniond rotation = GhastFrame.rotation(ghast, partialTick);
        Vec3 corner = ghast.getPosition(partialTick)
                .add(GhastFrame.fromFeet(ghast, cell.spot().fromBlock(Vec3.ZERO), rotation)).subtract(camera);
        poseStack.translate(corner.x, corner.y, corner.z);
        poseStack.rotateAround(new Quaternionf(rotation), 0.0F, 0.0F, 0.0F);
        // Deck plants stand in the middle of their spot, not shifted at random.
        Vec3 shift = ghast.level().getBlockState(pos).getOffset(pos);
        poseStack.translate(-shift.x, -shift.y, -shift.z);
        return true;
    }

    private record DrawnBlock(DeckSpot spot, BlockModelRenderState model, @Nullable BlockEntityRenderState entity,
            int light, int crack, List<BlockStateModelPart> crackedParts) {}

    private static final class DeckLayer extends RenderLayer<HappyGhastRenderState, HappyGhastModel> {
        // The model's origin sits this far above the feet, with +y pointing down.
        private static final float MODEL_ORIGIN = 1.501F;

        DeckLayer(RenderLayerParent<HappyGhastRenderState, HappyGhastModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords,
                HappyGhastRenderState state, float yRot, float xRot) {
            List<DrawnBlock> deck = state.getData(DECK);
            if (state.isBaby || deck == null) {
                return;
            }
            for (DrawnBlock block : deck) {
                poseStack.pushPose();
                // The model already turns with the drawn body, the frame the deck uses, so blocks move with it frame
                // by frame. Model x is the ghast's left, y is down from the origin, and -z is its face.
                poseStack.translate(block.spot.left(), MODEL_ORIGIN - DeckSpot.TOP, -block.spot.forward());
                poseStack.rotateDegrees(Axis.XP, 180.0F);
                poseStack.translate(-0.5F, 0.0F, -0.5F);
                block.model.submit(poseStack, collector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
                if (!block.crackedParts.isEmpty()) {
                    // Strictly after the block, which Sodium would otherwise draw over them.
                    collector.order(1).submitBreakingBlockModel(poseStack, block.crackedParts, block.crack, false);
                }
                if (block.entity != null) {
                    block.entity.breakProgress = block.crack < 0 ? null
                            : new ModelFeatureRenderer.CrumblingOverlay(block.crack, poseStack.last());
                    block.entity.lightCoords = LightCoordsUtil.max(lightCoords, block.light);
                    Minecraft minecraft = Minecraft.getInstance();
                    minecraft.getBlockEntityRenderDispatcher().submit(block.entity, poseStack, collector,
                            minecraft.gameRenderer.gameRenderState().levelRenderState.cameraRenderState);
                }
                poseStack.popPose();
            }
        }
    }
}
