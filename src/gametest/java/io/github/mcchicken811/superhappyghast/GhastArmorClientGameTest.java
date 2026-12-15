package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.armor.GhastArmor;
import io.github.mcchicken811.superhappyghast.armor.GhastArmorMaterial;
import io.github.mcchicken811.superhappyghast.armor.HappyGhastInventoryMenu;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

public class GhastArmorClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~6 ~ "
                    + "{NoAI:1b,equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            server.runCommand("execute at @p run ride @p mount @e[type=minecraft:happy_ghast,limit=1,sort=nearest]");
            context.waitFor(client -> connection.getClientPlayer().getVehicle() instanceof HappyGhast);
            server.runCommand("give @p superhappyghast:diamond_happy_ghast_armor");
            server.runCommand("give @p superhappyghast:leather_happy_ghast_armor[dyed_color=11546150]");
            context.waitTicks(5);

            // The inventory key opens the ghast's screen while riding, as it does on a horse.
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitFor(client -> client.player != null && client.player.containerMenu instanceof HappyGhastInventoryMenu
                    && client.gui.screen() instanceof AbstractContainerScreen<?>);
            shiftClickHotbar(context, 0);
            context.waitFor(client -> wears(client, GhastArmor.item(GhastArmorMaterial.DIAMOND)));
            context.takeScreenshot(TestScreenshotOptions.of("armor_menu_diamond"));
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitFor(client -> client.gui.screen() == null);

            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.getInput().lookAt(0, 0);
            context.waitTicks(5);
            context.takeScreenshot(TestScreenshotOptions.of("armored_ghast_diamond"));

            // Swap to dyed leather: take the diamond off, then shift-click the leather in.
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitFor(client -> client.player != null && client.player.containerMenu instanceof HappyGhastInventoryMenu);
            context.runOnClient(client -> click(client, 1));
            context.waitFor(client -> wears(client, null));
            shiftClickHotbar(context, 1);
            context.waitFor(client -> wears(client, GhastArmor.item(GhastArmorMaterial.LEATHER)));
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitFor(client -> client.gui.screen() == null);
            context.waitTicks(5);
            context.takeScreenshot(TestScreenshotOptions.of("armored_ghast_dyed_leather"));

            server.runCommand("execute as @p run item replace entity @e[type=minecraft:happy_ghast,limit=1,sort=nearest]"
                    + " armor.chest with superhappyghast:netherite_happy_ghast_armor");
            context.waitFor(client -> wears(client, GhastArmor.item(GhastArmorMaterial.NETHERITE)));
            context.waitTicks(5);
            context.takeScreenshot(TestScreenshotOptions.of("armored_ghast_netherite"));
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
        }
    }

    // Shift-clicks a hotbar slot in the open ghast menu, as a player would.
    private static void shiftClickHotbar(ClientGameTestContext context, int hotbarSlot) {
        context.runOnClient(client -> {
            var player = client.player;
            if (player == null) {
                throw new AssertionError("No player");
            }
            click(client, player.containerMenu.slots.size() - 9 + hotbarSlot);
        });
    }

    private static void click(Minecraft client, int slot) {
        var player = client.player;
        if (player == null || client.gameMode == null) {
            throw new AssertionError("No player");
        }
        client.gameMode.handleContainerInput(player.containerMenu.containerId, slot, 0, ContainerInput.QUICK_MOVE, player);
    }

    private static boolean wears(Minecraft client, @Nullable Item item) {
        if (client.player == null || !(client.player.getVehicle() instanceof HappyGhast ghast)) {
            return false;
        }
        var worn = ghast.getItemBySlot(GhastArmor.SLOT);
        return item == null ? worn.isEmpty() : worn.is(item);
    }
}
