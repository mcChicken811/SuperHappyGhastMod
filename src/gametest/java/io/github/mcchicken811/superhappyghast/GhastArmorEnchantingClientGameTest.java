package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.armor.GhastArmor;
import io.github.mcchicken811.superhappyghast.armor.GhastArmorMaterial;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Enchanting Happy Ghast armour in survival at a real table, with a real click on an offer. */
public class GhastArmorEnchantingClientGameTest implements FabricClientGameTest {
    // Vanilla's screen is 176 by 166, and its last offer starts 60 across and 52 down.
    private static final int OFFER_X = -176 / 2 + 60 + 50;
    private static final int OFFER_Y = -166 / 2 + 52 + 9;

    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("gamemode survival @p");
            server.runCommand("xp set @p 30 levels");
            server.runCommand("give @p superhappyghast:diamond_happy_ghast_armor");
            server.runCommand("give @p minecraft:lapis_lazuli 3");
            server.runOnServer(mc -> {
                BlockPos table = mc.overworld().players().getFirst().blockPosition().south(2);
                mc.overworld().setBlockAndUpdate(table, Blocks.ENCHANTING_TABLE.defaultBlockState());
                for (int x = -2; x <= 2; x++) {
                    for (int y = 0; y < 2; y++) {
                        mc.overworld().setBlockAndUpdate(table.offset(x, y, 2), Blocks.BOOKSHELF.defaultBlockState());
                    }
                }
                for (int y = 0; y < 2; y++) {
                    for (int z = -1; z < 2; z++) {
                        mc.overworld().setBlockAndUpdate(table.offset(2, y, z), Blocks.BOOKSHELF.defaultBlockState());
                    }
                }
            });
            context.getInput().lookAt(0.0F, 35.0F);
            context.waitTicks(10);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitForScreen(EnchantmentScreen.class);
            // The armour and then the lapis, from the first two hotbar slots.
            for (int slot = 29; slot <= 30; slot++) {
                int clicked = slot;
                context.runOnClient(client -> {
                    if (client.player != null && client.gameMode != null) {
                        client.gameMode.handleContainerInput(client.player.containerMenu.containerId, clicked, 0,
                                ContainerInput.QUICK_MOVE, client.player);
                    }
                });
                context.waitTicks(5);
            }
            context.takeScreenshot(TestScreenshotOptions.of("armor_enchanting_offers"));
            double[] offer = context.computeOnClient(client -> new double[] {
                    (client.getWindow().getGuiScaledWidth() / 2.0 + OFFER_X) * client.getWindow().getGuiScale(),
                    (client.getWindow().getGuiScaledHeight() / 2.0 + OFFER_Y) * client.getWindow().getGuiScale()});
            context.getInput().setCursorPos(offer[0], offer[1]);
            context.waitTicks(2);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(10);
            context.takeScreenshot(TestScreenshotOptions.of("armor_enchanting_done"));
            String problem = server.computeOnServer(mc -> {
                var player = mc.overworld().players().getFirst();
                ItemStack made = player.containerMenu.getSlot(0).getItem();
                return made.is(GhastArmor.item(GhastArmorMaterial.DIAMOND)) && made.isEnchanted()
                        && player.experienceLevel == 27 ? ""
                        : made + " with " + made.getEnchantments() + " at level " + player.experienceLevel;
            });
            if (!problem.isEmpty()) {
                throw new AssertionError("The click should enchant the armour for 3 levels, but it is " + problem);
            }
        }
    }
}
