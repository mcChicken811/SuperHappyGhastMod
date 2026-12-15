package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.armor.GhastArmor;
import io.github.mcchicken811.superhappyghast.armor.GhastArmorMaterial;
import io.github.mcchicken811.superhappyghast.armor.HappyGhastInventoryMenu;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GhastArmorGameTest {
    private static HappyGhast ghast(GameTestHelper test, int x) {
        return test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, x, 2, 2);
    }

    private static ItemStack armor(GhastArmorMaterial material) {
        return new ItemStack(GhastArmor.item(material));
    }

    @GameTest
    public void eachMaterialGivesItsHorseArmourStats(GameTestHelper test) {
        List<HappyGhast> ghasts = new ArrayList<>();
        for (GhastArmorMaterial material : GhastArmorMaterial.values()) {
            HappyGhast ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 1 + ghasts.size(), 2, 2);
            ghast.setItemSlot(GhastArmor.SLOT, armor(material));
            test.assertTrue(ghast.isEquippableInSlot(armor(material), GhastArmor.SLOT),
                    material + " should fit the armour slot");
            ghasts.add(ghast);
        }
        // Vanilla applies equipment stats on the wearer's next tick.
        test.succeedWhen(() -> {
            for (GhastArmorMaterial material : GhastArmorMaterial.values()) {
                HappyGhast ghast = ghasts.get(material.ordinal());
                var vanilla = material.vanilla();
                double armor = ghast.getAttributeValue(Attributes.ARMOR);
                double toughness = ghast.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
                double knockback = ghast.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                test.assertTrue(armor == vanilla.defense().getOrDefault(ArmorType.BODY, -1), material + " armour " + armor);
                test.assertTrue(Math.abs(toughness - vanilla.toughness()) < 1.0E-6, material + " toughness " + toughness);
                test.assertTrue(Math.abs(knockback - vanilla.knockbackResistance()) < 1.0E-6,
                        material + " knockback resistance " + knockback);
            }
            test.assertTrue(ghasts.getLast().getAttributeValue(Attributes.ARMOR) == 19, "Netherite horse armour gives 19");
        });
    }

    @GameTest(maxTicks = 40)
    public void armourReducesDamageWithVanillaFormulaAndWears(GameTestHelper test) {
        // One ghast, fully inside the arena so its walls cannot hurt it between hits.
        HappyGhast ghast = ghast(test, 3);
        var attacker = test.spawnWithNoFreeWill(EntityTypes.ZOMBIE, 3, 1, 6);
        float damage = 12.0F;
        float health = ghast.getHealth();
        ghast.hurtServer(test.getLevel(), test.getLevel().damageSources().mobAttack(attacker), damage);
        float bareLoss = health - ghast.getHealth();
        test.assertTrue(Math.abs(bareLoss - damage) < 1.0E-4, "Unarmoured ghast should take full damage: " + bareLoss);
        ghast.setHealth(ghast.getMaxHealth());
        ghast.setItemSlot(GhastArmor.SLOT, armor(GhastArmorMaterial.DIAMOND));
        // Wait out the hurt cooldown, which also lets the armour's stats apply.
        test.runAfterDelay(20, () -> {
            DamageSource source = test.getLevel().damageSources().mobAttack(attacker);
            test.assertTrue(ghast.getArmorValue() == 11, "Diamond horse armour gives 11, got " + ghast.getArmorValue());
            float expected = CombatRules.getDamageAfterAbsorb(ghast, damage, source, ghast.getArmorValue(),
                    (float) ghast.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
            float before = ghast.getHealth();
            ghast.hurtServer(test.getLevel(), source, damage);
            float armouredLoss = before - ghast.getHealth();
            test.assertTrue(Math.abs(armouredLoss - expected) < 1.0E-4,
                    "Expected " + expected + " after diamond armour, got " + armouredLoss);
            test.assertTrue(armouredLoss < bareLoss, "Armour should reduce damage");
            test.assertTrue(ghast.getItemBySlot(GhastArmor.SLOT).getDamageValue() == 3,
                    "12 damage should cost 3 durability, as for player armour");
            test.succeed();
        });
    }

    @GameTest(maxTicks = 40)
    public void armourAlwaysDropsOnDeath(GameTestHelper test) {
        HappyGhast ghast = ghast(test, 3);
        ghast.setItemSlot(GhastArmor.SLOT, armor(GhastArmorMaterial.GOLD));
        ghast.kill(test.getLevel());
        test.succeedWhen(() -> test.assertTrue(test.getEntities(EntityTypes.ITEM).stream()
                        .anyMatch(item -> item.getItem().is(GhastArmor.item(GhastArmorMaterial.GOLD))),
                "The gold armour did not drop"));
    }

    @GameTest
    public void menuSlotsTakeOnlyHarnessAndGhastArmour(GameTestHelper test) {
        HappyGhast ghast = ghast(test, 3);
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(0, armor(GhastArmorMaterial.IRON));
        player.getInventory().setItem(1, new ItemStack(Items.HARNESS.white()));
        HappyGhastInventoryMenu menu = new HappyGhastInventoryMenu(1, player.getInventory(), ghast);
        var harnessSlot = menu.getSlot(0);
        var armorSlot = menu.getSlot(1);
        test.assertTrue(harnessSlot.mayPlace(new ItemStack(Items.HARNESS.white())), "Harness slot takes harnesses");
        test.assertFalse(harnessSlot.mayPlace(armor(GhastArmorMaterial.IRON)), "Harness slot refuses armour");
        test.assertTrue(armorSlot.mayPlace(armor(GhastArmorMaterial.IRON)), "Armour slot takes Happy Ghast armour");
        test.assertFalse(armorSlot.mayPlace(new ItemStack(Items.IRON_CHESTPLATE)), "No player chestplates");
        test.assertFalse(armorSlot.mayPlace(new ItemStack(Items.IRON_HORSE_ARMOR)), "No horse armour");

        // Shift-click from the hotbar, which follows the player inventory's 27 slots.
        int hotbarStart = menu.slots.size() - 9;
        menu.quickMoveStack(player, hotbarStart);
        menu.quickMoveStack(player, hotbarStart + 1);
        test.assertTrue(ghast.getItemBySlot(GhastArmor.SLOT).is(GhastArmor.item(GhastArmorMaterial.IRON)),
                "Shift-click should put armour on the ghast");
        test.assertTrue(ghast.getItemBySlot(EquipmentSlot.BODY).is(Items.HARNESS.white()),
                "Shift-click should put the harness on the ghast");
        test.succeed();
    }

    @GameTest
    public void armourIsCraftedAroundAHarness(GameTestHelper test) {
        craft(test, Items.IRON_INGOT, GhastArmorMaterial.IRON);
        craft(test, Items.IRON_CHAIN, GhastArmorMaterial.CHAINMAIL);
        craft(test, Items.LEATHER, GhastArmorMaterial.LEATHER);
        craft(test, Items.DIAMOND, GhastArmorMaterial.DIAMOND);
        test.succeed();
    }

    private static void craft(GameTestHelper test, net.minecraft.world.item.Item material, GhastArmorMaterial result) {
        List<ItemStack> grid = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
        for (int i = 0; i < 9; i++) {
            grid.set(i, i == 4 ? new ItemStack(Items.HARNESS.orange()) : new ItemStack(material));
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        var recipe = test.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, test.getLevel(),
                (net.minecraft.resources.ResourceKey<net.minecraft.world.item.crafting.Recipe<?>>) null);
        test.assertTrue(recipe.isPresent(), "No recipe for " + result);
        ItemStack crafted = recipe.get().value().assemble(input);
        test.assertTrue(crafted.is(GhastArmor.item(result)), "Expected " + result + ", got " + crafted);
    }
}
