package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.deck.DeckBeds;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckGrid;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableMesh;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.render.AltModelBlockRenderer;
import net.fabricmc.fabric.api.client.renderer.v1.render.ChunkSectionLayerHelper;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.animal.ghast.HappyGhastModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.entity.HappyGhastRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;

/**
 * Draws the blocks on Happy Ghasts' decks as they look in the world, with their block entities' own renderers, lights
 * the ghast with the light they give off, and lets the crosshair aim at them.
 */
public final class GhastDeckClient {
    private static final RenderStateDataKey<DrawnDeck> DECK =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":deck");
    // Any fixed number: it picks one look for blocks whose models vary at random.
    private static final long MODEL_SEED = 42L;
    // Room around the crosshair's ray for a ghast that moves between ticks, in blocks.
    private static final double NEAR = 1.0;
    private static final double SAME_POINT = 1.0E-3;

    // Client thread only. What vanilla's crosshair hit, while it aims at a face of a ghast's body.
    private static @Nullable HitResult behindBodyFace;

    private GhastDeckClient() {}

    static void register() {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (type == EntityTypes.HAPPY_GHAST && renderer instanceof HappyGhastRenderer ghastRenderer) {
                helper.register(new DeckLayer(ghastRenderer));
            }
        });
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
        DeckBlocks blocks = DeckBlocks.of(ghast);
        for (DeckBlock block : blocks.all()) {
            int crack = crack(block.anchor());
            drawn.add(new DrawnBlock(block.cell(), extractEntity(ghast, block, partialTick), crack,
                    crack < 0 ? List.of() : modelParts(block.state())));
        }
        state.setData(DECK, new DrawnDeck(extractModels(ghast, blocks, partialTick), drawn));
        // Vanilla pushes an empty ghast's goggles up onto its head, through anything standing at the front.
        state.isRidden |= drawn.stream().anyMatch(block -> block.cell.getZ() >= DeckGrid.MAX && block.cell.getY() >= 0
                && block.cell.getY() <= 1 && block.cell.getX() >= DeckGrid.MIN && block.cell.getX() <= DeckGrid.MAX);
    }

    // Vanilla's way to draw blocks that move, such as falling sand, with the light of each cell blended over the faces,
    // and without the faces against other blocks. Vanilla submits one block at a time and draws all its faces, which
    // would show between panes of glass, so this asks Fabric's renderer, which vanilla's goes through too.
    private static MutableMesh extractModels(HappyGhast ghast, DeckBlocks blocks, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        MutableMesh mesh = Renderer.get().mutableMesh();
        if (blocks.all().isEmpty() || !(ghast.level() instanceof ClientLevel level)) {
            return mesh;
        }
        DeckView view = new DeckView(level, ghast, partialTick);
        AltModelBlockRenderer renderer = Renderer.get().altModelBlockRenderer(
                minecraft.options.ambientOcclusion().get(), true, minecraft.getBlockColors());
        QuadEmitter output = mesh.emitter();
        for (DeckBlock block : blocks.all()) {
            BlockState state = block.state();
            if (state.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            BlockPos cell = block.cell();
            // Plants stand in the middle of their cell, not shifted at random.
            Vec3 shift = state.getOffset(block.anchor());
            renderer.tesselateBlock(output, (float) (cell.getX() - shift.x), (float) (cell.getY() - shift.y),
                    (float) (cell.getZ() - shift.z), view, block.anchor(), state,
                    minecraft.getModelManager().getBlockStateModelSet().get(state), MODEL_SEED);
        }
        return mesh;
    }

    private static List<BlockStateModelPart> modelParts(BlockState state) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        if (state.getRenderShape() == RenderShape.MODEL) {
            Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state)
                    .collectParts(RandomSource.create(MODEL_SEED), parts);
        }
        return parts;
    }

    // How far a player has got breaking a block, from 0 to 9, or -1 if nobody is.
    private static int crack(BlockPos anchor) {
        ClientLevel level = Minecraft.getInstance().level;
        SortedSet<BlockDestructionProgress> breaking =
                level != null ? level.destructionProgress().get(anchor.asLong()) : null;
        return breaking != null && !breaking.isEmpty() ? breaking.last().getProgress() : -1;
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
        Vec3 camera = block.region().fromWorld(minecraft.gameRenderer.mainCamera().position());
        BlockEntityRenderState state = renderer.createRenderState();
        renderer.extractRenderState(entity, state, partialTick, camera, null);
        return state;
    }

    /**
     * Returns the block light on an entity, raised by the deck blocks of the ghast it is or rides. A rider or
     * sleeper gets the light at their head. A ghast gets the average over its skin, because its model has one light for all of it. Every
     * renderer and shader pack lights an entity from this, so they need nothing else to show it.
     *
     * @param entity the entity
     * @param light the block light where it is
     * @return the light to draw it in, from 0 to 15
     */
    public static int blockLight(Entity entity, int light) {
        if (entity instanceof HappyGhast ghast) {
            return Math.max(light, DeckBlocks.of(ghast).bodyLight());
        }
        if (entity.getVehicle() instanceof HappyGhast ghast) {
            Vec3 seat = GhastFrame.toLocal(ghast, entity.position());
            // Riders tip with the ghast, so their head is above their seat in its frame.
            double head = Math.max(0.0, seat.y + entity.getEyeHeight() - DeckGrid.TOP);
            return DeckBlocks.of(ghast).light(LightLayer.BLOCK, BlockPos.containing(seat.x, head, seat.z), light);
        }
        DeckRegion region = entity instanceof LivingEntity sleeper ? DeckBeds.region(sleeper) : null;
        if (region != null) {
            BlockPos head = region.cell(BlockPos.containing(region.fromWorld(entity.position())));
            return DeckBlocks.of(region.ghast()).light(LightLayer.BLOCK, head, light);
        }
        return light;
    }

    /**
     * Returns a hit on the nearest block on a ghast along the crosshair, or with a block in hand on a face of a ghast's
     * body that takes blocks, if it is nearer than what the crosshair hit. In the pilot's third-person view, their own
     * ghast is searched along the camera's line of sight instead of from their eyes, as far as their hands reach. In fly
     * mode that view has the ghast behind the cross, so clicks go past it to the world, as shots do.
     *
     * @param player this client's player
     * @param camera the camera entity
     * @param partialTick the frame's partial tick
     * @param current what vanilla's crosshair hit
     * @return the hit in the ghast's region, or null to keep {@code current}
     */
    public static @Nullable HitResult pick(LocalPlayer player, Entity camera, float partialTick, HitResult current) {
        behindBodyFace = null;
        double range = player.blockInteractionRange();
        Vec3 from = camera.getEyePosition(partialTick);
        PilotPick.Sight sight = PilotPick.sight();
        HappyGhast own = sight != null && player.getVehicle() instanceof HappyGhast mount ? mount : null;
        if (sight != null && own != null && !FlightControls.inFlyMode()) {
            BlockHitResult hit = clipOwn(player, own, sight, from, range, partialTick);
            if (hit != null) {
                behindBodyFace = isBodyFace(player.level(), hit) ? current : null;
                return hit;
            }
        }
        Vec3 to = from.add(camera.getViewVector(partialTick).scale(range));
        AABB ray = new AABB(from, to);
        Set<HappyGhast> ghasts = new LinkedHashSet<>(DeckBlocks.near(player.level(), ray.inflate(NEAR)));
        boolean building = GhastDeck.isBuilding(player);
        if (building) {
            ghasts.addAll(player.level().getEntities(EntityTypes.HAPPY_GHAST, ray.inflate(NEAR), GhastDeck::canBuildOn));
        }
        if (own != null) {
            ghasts.remove(own);
        }
        if (ghasts.isEmpty()) {
            return null;
        }
        double nearest = Math.min(range * range, limit(current, from, to, ghasts));
        BlockHitResult best = null;
        for (HappyGhast ghast : ghasts) {
            BlockHitResult hit = GhastDeck.clip(ghast, from, to, ghast.getPosition(partialTick),
                    GhastFrame.rotation(ghast, partialTick), CollisionContext.of(camera), building);
            if (hit == null) {
                continue;
            }
            double distance = new DeckRegion(ghast).toLocal(hit.getLocation()).distanceToSqr(GhastFrame.toLocal(ghast,
                    from, ghast.getPosition(partialTick), GhastFrame.rotation(ghast, partialTick)));
            if (distance < nearest) {
                nearest = distance;
                best = hit;
            }
        }
        if (best != null && isBodyFace(player.level(), best)) {
            behindBodyFace = current;
        }
        return best;
    }

    // What the crosshair covers on the pilot's own ghast, if they can reach it and nothing in the world is in front.
    private static @Nullable BlockHitResult clipOwn(LocalPlayer player, HappyGhast ghast, PilotPick.Sight sight,
            Vec3 eyes, double range, float partialTick) {
        Vec3 position = ghast.getPosition(partialTick);
        Quaterniond rotation = GhastFrame.rotation(ghast, partialTick);
        BlockHitResult hit = GhastDeck.clip(ghast, sight.camera(), sight.covered(), position, rotation,
                CollisionContext.of(player), GhastDeck.isBuilding(player));
        return hit != null && new DeckRegion(ghast).toLocal(hit.getLocation())
                .closerThan(GhastFrame.toLocal(ghast, eyes, position, rotation), range) ? hit : null;
    }

    // How far the crosshair reaches, squared. Vanilla stops at the ghasts' upright hit boxes, even out of reach, but
    // clip compares with their bodies as they are drawn.
    private static double limit(HitResult current, Vec3 from, Vec3 to, Set<HappyGhast> ghasts) {
        double distance = current.getLocation().distanceToSqr(from);
        if (current instanceof EntityHitResult entity && entity.getEntity() instanceof HappyGhast ghast
                && ghasts.contains(ghast)) {
            return Double.MAX_VALUE;
        }
        if (current.getType() == HitResult.Type.MISS && ghasts.stream().anyMatch(ghast ->
                ghast.getBoundingBox().clip(from, to).filter(hit ->
                        Math.abs(hit.distanceToSqr(from) - distance) < SAME_POINT).isPresent())) {
            return Double.MAX_VALUE;
        }
        return distance;
    }

    private static boolean isBodyFace(Level level, BlockHitResult hit) {
        DeckRegion region = DeckRegion.at(level, hit.getBlockPos());
        return region != null && DeckGrid.isBody(region.cell(hit.getBlockPos()));
    }

    /**
     * Returns what the crosshair would hit without the faces of a ghast's body, which are only there for building.
     *
     * @param aimed what the crosshair hit
     * @return the same, unless it is a face of the body
     */
    public static @Nullable HitResult behindBodyFace(@Nullable HitResult aimed) {
        Level level = Minecraft.getInstance().level;
        return behindBodyFace != null && level != null && aimed instanceof BlockHitResult hit && isBodyFace(level, hit)
                ? behindBodyFace : aimed;
    }

    /**
     * Moves a pose from a block's position in a ghast's region to where it is on the ghast, for drawing the crosshair's outline.
     *
     * @param poseStack the pose, at the camera
     * @param pos the outlined block
     * @param camera the camera's position
     * @return false if the position isn't a deck block, leaving the pose alone
     */
    public static boolean moveToBlock(PoseStack poseStack, BlockPos pos, Vec3 camera) {
        Minecraft minecraft = Minecraft.getInstance();
        DeckRegion region = minecraft.level != null ? DeckRegion.at(minecraft.level, pos) : null;
        if (region == null) {
            return false;
        }
        float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        HappyGhast ghast = region.ghast();
        Quaterniond rotation = GhastFrame.rotation(ghast, partialTick);
        Vec3 corner = ghast.getPosition(partialTick)
                .add(GhastFrame.fromFeet(ghast, region.toLocal(Vec3.atLowerCornerOf(pos)), rotation)).subtract(camera);
        poseStack.translate(corner.x, corner.y, corner.z);
        poseStack.rotateAround(new Quaternionf(rotation), 0.0F, 0.0F, 0.0F);
        // Plants stand in the middle of their cell, not shifted at random.
        Vec3 shift = ghast.level().getBlockState(pos).getOffset(pos);
        poseStack.translate(-shift.x, -shift.y, -shift.z);
        return true;
    }

    private record DrawnDeck(MutableMesh models, List<DrawnBlock> blocks) {}

    private record DrawnBlock(BlockPos cell, @Nullable BlockEntityRenderState entity, int crack,
            List<BlockStateModelPart> crackedParts) {}

    private static final class DeckLayer extends RenderLayer<HappyGhastRenderState, HappyGhastModel> {
        // The model's origin sits this far above the feet, with +y pointing down.
        private static final float MODEL_ORIGIN = 1.501F;

        DeckLayer(RenderLayerParent<HappyGhastRenderState, HappyGhastModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords,
                HappyGhastRenderState state, float yRot, float xRot) {
            DrawnDeck deck = state.getData(DECK);
            if (state.isBaby || deck == null) {
                return;
            }
            poseStack.pushPose();
            // The model already turns with the drawn body, the frame the deck uses, so blocks move with it frame by
            // frame. Model x is the ghast's left, y is down from the origin, and -z is its face.
            poseStack.translate(0.0F, MODEL_ORIGIN, 0.0F);
            poseStack.rotateDegrees(Axis.XP, 180.0F);
            poseStack.translate(0.0F, (float) DeckGrid.TOP, 0.0F);
            // Menus draw the ghast in full light, wherever it is.
            boolean fullLight = lightCoords == LightCoordsUtil.FULL_BRIGHT;
            submitModels(deck.models, poseStack, collector, fullLight, state.outlineColor);
            for (DrawnBlock block : deck.blocks) {
                poseStack.pushPose();
                poseStack.translate(block.cell.getX(), block.cell.getY(), block.cell.getZ());
                if (!block.crackedParts.isEmpty()) {
                    // Strictly after the block, which Sodium would otherwise draw over them.
                    collector.order(1).submitBreakingBlockModel(poseStack, block.crackedParts, block.crack, false);
                }
                if (block.entity != null) {
                    block.entity.breakProgress = block.crack < 0 ? null
                            : new ModelFeatureRenderer.CrumblingOverlay(block.crack, poseStack.last());
                    if (fullLight) {
                        block.entity.lightCoords = lightCoords;
                    }
                    Minecraft minecraft = Minecraft.getInstance();
                    minecraft.getBlockEntityRenderDispatcher().submit(block.entity, poseStack, collector,
                            minecraft.gameRenderer.gameRenderState().levelRenderState.cameraRenderState);
                }
                poseStack.popPose();
            }
            poseStack.popPose();
        }

        private static void submitModels(MutableMesh models, PoseStack poseStack, SubmitNodeCollector collector,
                boolean fullLight, int outlineColor) {
            Set<ChunkSectionLayer> layers = EnumSet.noneOf(ChunkSectionLayer.class);
            models.forEach(quad -> layers.add(quad.chunkLayer()));
            for (ChunkSectionLayer layer : layers) {
                RenderType type = ChunkSectionLayerHelper.getMovingBlockRenderType(layer);
                collector.submitCustomGeometry(poseStack, type, (pose, buffer) ->
                        models.outputTo(Renderer.get().quadEmitter(quad -> {
                            if (quad.chunkLayer() == layer) {
                                if (fullLight) {
                                    quad.minLightmap(LightCoordsUtil.FULL_BRIGHT);
                                }
                                quad.buffer(OverlayTexture.NO_OVERLAY, pose, buffer);
                            }
                        })));
                if (outlineColor != 0 && type.outline().isPresent()) {
                    collector.submitCustomGeometry(poseStack, type.outline().get(), (pose, buffer) ->
                            models.outputTo(Renderer.get().quadEmitter(quad -> {
                                if (quad.chunkLayer() == layer) {
                                    quad.color(outlineColor, outlineColor, outlineColor, outlineColor);
                                    quad.buffer(OverlayTexture.NO_OVERLAY, pose, buffer);
                                }
                            })));
                }
            }
        }
    }
}
