package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.mcchicken811.superhappyghast.armor.GhastArmor;
import io.github.mcchicken811.superhappyghast.armor.GhastArmorMaterial;
import io.github.mcchicken811.superhappyghast.client.GhastArmorClient;
import io.github.mcchicken811.superhappyghast.client.GhastArmorModel;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.form.GhastAttachments;
import io.github.mcchicken811.superhappyghast.form.GhastForm;
import io.github.mcchicken811.superhappyghast.form.GhastFormState;
import io.github.mcchicken811.superhappyghast.rocket.GhastRockets;
import io.github.mcchicken811.superhappyghast.rocket.RocketBoost;
import io.github.mcchicken811.superhappyghast.shield.GhastShields;
import io.github.mcchicken811.superhappyghast.shield.ShieldGuard;
import io.github.mcchicken811.superhappyghast.shield.ShieldSide;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.animal.ghast.HappyGhastHarnessModel;
import net.minecraft.client.model.animal.ghast.HappyGhastModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Photographs worn armour between the skin and the harness from close by: every material, and one with everything else
 * that sits on a ghast.
 */
public class GhastArmorLayersClientGameTest implements FabricClientGameTest {
    private static final String HARNESS = "body:{id:\"minecraft:white_harness\",count:1}";
    private static final String IRON = chest(GhastArmorMaterial.IRON, "");
    // From the middle of the ghast. It faces south, toward +z.
    private static final Vec3 FRONT = new Vec3(0.0, 0.3, 7.0);
    private static final Vec3 CORNER = new Vec3(4.6, -1.2, 5.2);
    private static final Vec3 BACK = new Vec3(-4.6, 1.8, -5.4);
    private static final Vec3 SIDE = new Vec3(7.0, 0.0, 0.0);
    // Level with the top, where blocks stand.
    private static final Vec3 TOP_EDGE = new Vec3(4.2, 2.6, 5.4);

    private Vec3 middle = Vec3.ZERO;

    @Override
    public void runTest(ClientGameTestContext context) {
        try (var ownView = ClientOptions.ownView(); var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksDownload();
            context.runOnClient(GhastArmorLayersClientGameTest::checkSizes);
            TestServerContext server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("gamemode spectator @p");
            Vec3 start = context.computeOnClient(client -> world.getConnection().getClientPlayer().position());
            middle = new Vec3(Math.floor(start.x), 150.0, Math.floor(start.z));
            server.runCommand("tp @p %s %s %s".formatted(middle.x, middle.y, middle.z + 8.0));
            context.waitTicks(40);

            for (GhastArmorMaterial material : GhastArmorMaterial.values()) {
                String name = "armor_layer_" + material.getSerializedName();
                summon(context, server, HARNESS + "," + chest(material, ""), "");
                look(context, server, name + "_front", FRONT);
                look(context, server, name + "_corner", CORNER);
                look(context, server, name + "_back", BACK);
                closeUp(context, server, name + "_edge");
                summon(context, server, chest(material, ""), "");
                look(context, server, name + "_bare_corner", CORNER);
            }
            worn(context, server);
            mounted(context, server);
        }
    }

    // Skin, armour, ropes and harness, from the inside out, with room between them and nothing above where blocks stand.
    private static void checkSizes(Minecraft client) {
        var models = client.getEntityModels();
        var skin = new HappyGhastModel(models.bakeLayer(ModelLayers.HAPPY_GHAST));
        var harness = new HappyGhastHarnessModel(models.bakeLayer(ModelLayers.HAPPY_GHAST_HARNESS));
        var armor = new HappyGhastModel(models.bakeLayer(GhastArmorModel.LAYER));
        HappyGhastRenderState state = new HappyGhastRenderState();
        double bareSkin = halfWidth(skin, state, "body");
        check(near(bareSkin, 2.0), "A bare ghast is drawn " + bareSkin + " blocks to each side");

        state.bodyItem = new ItemStack(Items.HARNESS.white());
        double harnessed = halfWidth(skin, state, "body");
        double harnessSize = halfWidth(harness, state, "harness");
        check(near(harnessed, 1.875) && near(harnessSize, 2.0), "A harness without armour should look like vanilla's: "
                + harnessed + " in " + harnessSize);

        state.setData(GhastArmorClient.ARMOR, new ItemStack(GhastArmor.item(GhastArmorMaterial.IRON)));
        double worn = halfWidth(skin, state, "body");
        double shell = halfWidth(armor, state, "body");
        check(near(halfWidth(harness, state, "harness"), 2.0), "Armour moved the harness");
        check(shell - worn > 0.2, "The armour stands only " + (shell - worn) + " blocks off the skin");
        check(2.0 - shell > 0.04, "The armour reaches " + shell + " blocks to the side, into the harness");
        double ropes = halfWidth(new HappyGhastModel(models.bakeLayer(ModelLayers.HAPPY_GHAST_ROPES)), state, "body")
                * GhastArmorModel.ROPES_SCALE;
        check(ropes > shell && ropes < 2.0, "The ropes are at " + ropes + ", not between " + shell + " and 2");

        state.bodyItem = ItemStack.EMPTY;
        double bareShell = halfWidth(armor, state, "body");
        check(bareShell - halfWidth(skin, state, "body") > 0.2, "Armour without a harness lies on the skin");
        check(bareShell < 2.1, "Armour without a harness reaches " + bareShell);

        state.isBaby = true;
        check(near(halfWidth(skin, state, "body"), 2.0), "Babies wear no armour, so nothing should squeeze them");
    }

    // How far a part reaches to the side in blocks, without its children.
    private static <S> double halfWidth(Model<S> model, S state, String part) {
        model.setupAnim(state);
        double[] reach = {0.0};
        model.root().visit(new PoseStack(), (pose, path, index, cube) -> {
            if (path.equals("/" + part)) {
                for (var polygon : cube.polygons) {
                    for (var vertex : polygon.vertices()) {
                        reach[0] = Math.max(reach[0], Math.abs(pose.pose().transformPosition(vertex.worldX(),
                                vertex.worldY(), vertex.worldZ(), new Vector3f()).x()));
                    }
                }
            }
        });
        return reach[0];
    }

    private static boolean near(double value, double expected) {
        return Math.abs(value - expected) < 0.001;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    // The armour with the ghast's own states.
    private void worn(ClientGameTestContext context, TestServerContext server) {
        summon(context, server, HARNESS, "");
        look(context, server, "armor_layer_none_corner", CORNER);
        summon(context, server, HARNESS + "," + chest(GhastArmorMaterial.DIAMOND,
                ",components:{enchantments:{protection:1}}"), "");
        look(context, server, "armor_layer_glint", CORNER);
        summon(context, server, HARNESS + "," + IRON, ",Glowing:1b");
        look(context, server, "armor_layer_glowing", CORNER);
        summon(context, server, HARNESS + "," + IRON, ",active_effects:[{id:invisibility,duration:9999}]");
        look(context, server, "armor_layer_invisible", CORNER);
        summon(context, server, HARNESS + "," + IRON, "");
        look(context, server, "armor_layer_above", new Vec3(3.0, 7.0, 5.0));
        look(context, server, "armor_layer_below", new Vec3(3.0, -6.0, 4.0));
        look(context, server, "armor_layer_side", SIDE);
        look(context, server, "armor_layer_far", new Vec3(30.0, 5.0, 45.0));
        server.runCommand("damage @e[type=minecraft:happy_ghast,limit=1] 1 minecraft:generic");
        context.waitTicks(2);
        look(context, server, "armor_layer_hurt", CORNER, 1);
        server.runCommand("execute at @e[type=minecraft:happy_ghast] run summon minecraft:pig ~ ~5 ~ "
                + "{NoAI:1b,Tags:[\"rider\"]}");
        server.runCommand("ride @e[tag=rider,limit=1] mount @e[type=minecraft:happy_ghast,limit=1]");
        context.waitTicks(5);
        look(context, server, "armor_layer_goggles_front", FRONT);
        look(context, server, "armor_layer_goggles_corner", CORNER);
        for (String form : new String[] {"bone", "dragon"}) {
            summon(context, server, HARNESS + "," + IRON, "");
            each(server, ghast -> ghast.setAttached(GhastAttachments.FORM, formState(form)));
            context.waitTicks(5);
            look(context, server, "armor_layer_" + form, CORNER);
        }
        summon(context, server, "", ",Age:-24000");
        look(context, server, "armor_layer_baby", new Vec3(2.0, -2.5, 2.5));
    }

    // Everything else that sits on a ghast, around the armour.
    private void mounted(ClientGameTestContext context, TestServerContext server) {
        summon(context, server, HARNESS + "," + IRON, "");
        each(server, GhastArmorLayersClientGameTest::build);
        context.waitTicks(10);
        look(context, server, "armor_layer_blocks_corner", CORNER);
        look(context, server, "armor_layer_blocks_top", TOP_EDGE);
        look(context, server, "armor_layer_blocks_hanging", new Vec3(-5.5, 0.5, 5.5));

        for (boolean harness : new boolean[] {true, false}) {
            String suffix = harness ? "" : "_bare";
            summon(context, server, (harness ? HARNESS + "," : "") + IRON, "");
            each(server, ghast -> {
                for (int index = 0; index < ShieldSide.MOUNTABLE; index++) {
                    GhastShields.setShield(ghast, ShieldSide.mountableSlot(index), new ItemStack(Items.SHIELD));
                }
            });
            context.waitTicks(10);
            look(context, server, "armor_layer_shields_lowered" + suffix, CORNER);
            look(context, server, "armor_layer_shields_lowered_side" + suffix, SIDE);
            // Without a pilot the server would lower them, so only this client raises them.
            onClient(context, ghast -> ghast.setAttached(GhastShields.GUARD, new ShieldGuard(true, 0L, 0L, -1)));
            look(context, server, "armor_layer_shields_raised" + suffix, CORNER);
            look(context, server, "armor_layer_shields_raised_side" + suffix, new Vec3(5.0, 0.5, -6.0));
        }

        summon(context, server, HARNESS + "," + IRON, "");
        onClient(context, ghast -> ghast.setAttached(GhastRockets.BOOST, new RocketBoost(1L, 400, 0.0F)));
        context.waitTicks(3);
        look(context, server, "armor_layer_rockets", SIDE);
        look(context, server, "armor_layer_rockets_corner", CORNER);

        summon(context, server, HARNESS + "," + IRON, "");
        each(server, ghast -> {
            Boat boat = EntityTypes.OAK_BOAT.create(ghast.level(), EntitySpawnReason.COMMAND);
            if (boat == null) {
                throw new AssertionError("No boat");
            }
            boat.snapTo(ghast.getX(), ghast.getY() - 4.0, ghast.getZ(), 0.0F, 0.0F);
            ghast.level().addFreshEntity(boat);
            boat.setLeashedTo(ghast, true);
        });
        context.waitTicks(40);
        look(context, server, "armor_layer_ropes_corner", CORNER);
        look(context, server, "armor_layer_ropes_side", SIDE);
    }

    // Blocks on the top, and down two sides, with shapes that don't fill their square.
    private static void build(HappyGhast ghast) {
        DeckRegion region = new DeckRegion(ghast);
        Map<BlockPos, Block> blocks = Map.ofEntries(Map.entry(new BlockPos(1, 0, 1), Blocks.SMOOTH_STONE_SLAB),
                Map.entry(new BlockPos(0, 0, 1), Blocks.STONE_PRESSURE_PLATE),
                Map.entry(new BlockPos(1, 0, -1), Blocks.MOSS_CARPET), Map.entry(new BlockPos(1, 0, 0), Blocks.CHEST),
                Map.entry(new BlockPos(-2, 0, 1), Blocks.OAK_PLANKS),
                Map.entry(new BlockPos(-3, 0, 1), Blocks.OAK_PLANKS), Map.entry(new BlockPos(-3, -1, 1), Blocks.CHEST),
                Map.entry(new BlockPos(-3, -2, 1), Blocks.OAK_PLANKS), Map.entry(new BlockPos(-3, -2, 0), Blocks.GLASS),
                Map.entry(new BlockPos(-3, -3, 1), Blocks.OAK_STAIRS),
                Map.entry(new BlockPos(2, 0, -1), Blocks.OAK_PLANKS),
                Map.entry(new BlockPos(2, -1, -1), Blocks.GLASS), Map.entry(new BlockPos(2, -2, -1), Blocks.OAK_FENCE));
        blocks.forEach((cell, block) -> ghast.level().setBlock(region.anchor(cell), block.defaultBlockState(),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
    }

    private static GhastFormState formState(String form) {
        var value = GhastForm.valueOf(form.toUpperCase(Locale.ROOT));
        return new GhastFormState(value, value, 0, value,
                GhastFormState.NOT_TRANSFORMING);
    }

    private static String chest(GhastArmorMaterial material, String more) {
        return "chest:{id:\"superhappyghast:%s_happy_ghast_armor\",count:1%s}"
                .formatted(material.getSerializedName(), more);
    }

    private void summon(ClientGameTestContext context, TestServerContext server, String equipment, String more) {
        server.runCommand("execute as @e[type=!minecraft:player] run tp @s ~ -1000 ~");
        server.runCommand("kill @e[type=!minecraft:player]");
        server.runCommand("summon minecraft:happy_ghast %s %s %s {NoAI:1b,Rotation:[0f,0f],equipment:{%s}%s}"
                .formatted(middle.x, middle.y - 2.0, middle.z, equipment, more));
        context.waitTicks(10);
    }

    private static void each(TestServerContext server, Consumer<HappyGhast> action) {
        server.runOnServer((MinecraftServer mc) -> mc.overworld().getEntities(EntityTypes.HAPPY_GHAST, HappyGhast::isAlive)
                .forEach(action));
    }

    private void onClient(ClientGameTestContext context, Consumer<HappyGhast> action) {
        context.runOnClient(client -> {
            if (client.level != null) {
                client.level.getEntitiesOfClass(HappyGhast.class,
                        AABB.ofSize(middle, 10.0, 10.0, 10.0)).forEach(action);
            }
        });
    }

    private void look(ClientGameTestContext context, TestServerContext server, String name, Vec3 from) {
        look(context, server, name, from, 4);
    }

    private void look(ClientGameTestContext context, TestServerContext server, String name, Vec3 from, int ticks) {
        photograph(context, server, name, middle.add(from), middle, ticks);
    }

    // The lower corner beside the face, from half a block away.
    private void closeUp(ClientGameTestContext context, TestServerContext server, String name) {
        photograph(context, server, name, middle.add(3.4, -1.4, 3.0), middle.add(1.5, -0.6, 1.5), 4);
    }

    private static void photograph(ClientGameTestContext context, TestServerContext server, String name, Vec3 eye,
            Vec3 target, int ticks) {
        Vec3 to = target.subtract(eye);
        double yaw = Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG;
        double pitch = -Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG;
        server.runCommand("tp @p %.3f %.3f %.3f %.2f %.2f".formatted(eye.x, eye.y - 1.62, eye.z, yaw, pitch));
        context.waitTicks(ticks);
        context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1708, 960));
    }
}
