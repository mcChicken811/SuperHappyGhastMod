package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.armor.GhastArmor;
import io.github.mcchicken811.superhappyghast.armor.GhastArmorMaterial;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Enchanting Happy Ghast armour in survival, with vanilla's own anvil and enchanting table. */
public final class GhastArmorEnchantingGameTest {
    private static final Set<ResourceKey<Enchantment>> FROM_TABLE = Set.of(Enchantments.PROTECTION,
            Enchantments.FIRE_PROTECTION, Enchantments.BLAST_PROTECTION, Enchantments.PROJECTILE_PROTECTION,
            Enchantments.THORNS, Enchantments.UNBREAKING);
    private static final Set<ResourceKey<Enchantment>> CURSES = Set.of(Enchantments.BINDING_CURSE,
            Enchantments.VANISHING_CURSE);

    private static HolderLookup.RegistryLookup<Enchantment> enchantments(GameTestHelper test) {
        return test.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
    }

    private static ItemStack armor(GhastArmorMaterial material) {
        return new ItemStack(GhastArmor.item(material));
    }

    private static ContainerLevelAccess at(GameTestHelper test, BlockPos pos) {
        return ContainerLevelAccess.create(test.getLevel(), test.absolutePos(pos));
    }

    @GameTest
    public void anvilsTakeOnlyBooksThatHelpAGhast(GameTestHelper test) {
        ServerPlayer player = MockPlayers.survivalInLevel(test);
        player.setExperienceLevels(30);
        for (GhastArmorMaterial material : GhastArmorMaterial.values()) {
            for (Holder.Reference<Enchantment> enchantment : enchantments(test).listElements().toList()) {
                int level = enchantment.value().getMaxLevel();
                AnvilMenu anvil = new AnvilMenu(1, player.getInventory(), at(test, new BlockPos(1, 1, 1)));
                anvil.getSlot(0).set(armor(material));
                anvil.getSlot(1).set(EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, level)));
                ItemStack result = anvil.getSlot(2).getItem();
                boolean wanted = FROM_TABLE.contains(enchantment.key()) || CURSES.contains(enchantment.key());
                test.assertTrue(result.getEnchantments().getLevel(enchantment) == (wanted ? level : 0)
                        && result.isEmpty() != wanted, material + " armour with " + enchantment.key().identifier()
                        + " became " + result + " with " + result.getEnchantments());
                test.assertTrue(!wanted || anvil.getSlot(2).mayPickup(player), "The player should afford "
                        + enchantment.key().identifier() + " for " + anvil.getCost() + " levels");
                anvil.getSlot(0).set(ItemStack.EMPTY);
                anvil.getSlot(1).set(ItemStack.EMPTY);
            }
        }
        MockPlayers.leave(player);
        test.succeed();
    }

    // Every offer that any cost can bring. Curses only come from books, as for all armour.
    @GameTest
    public void tablesOfferWhatHelpsAGhast(GameTestHelper test) {
        for (GhastArmorMaterial material : GhastArmorMaterial.values()) {
            Set<ResourceKey<Enchantment>> offered = new HashSet<>();
            for (int cost = 1; cost <= 100; cost++) {
                EnchantmentHelper.getAvailableEnchantmentResults(cost, armor(material), enchantments(test)
                        .getOrThrow(EnchantmentTags.IN_ENCHANTING_TABLE).stream())
                        .forEach(offer -> offered.add(offer.enchantment().unwrapKey().orElseThrow()));
            }
            test.assertTrue(offered.equals(FROM_TABLE), material + " armour is offered " + offered.stream()
                    .map(key -> key.identifier().getPath()).collect(Collectors.joining(", ")));
        }
        test.succeed();
    }

    @GameTest
    public void playersEnchantArmourAtATable(GameTestHelper test) {
        BlockPos table = new BlockPos(4, 1, 4);
        test.setBlock(table, Blocks.ENCHANTING_TABLE);
        for (BlockPos shelf : BlockPos.betweenClosed(2, 1, 2, 6, 2, 6)) {
            if (shelf.getX() == 2 || shelf.getX() == 6 || shelf.getZ() == 2 || shelf.getZ() == 6) {
                test.setBlock(shelf, Blocks.BOOKSHELF);
            }
        }
        ServerPlayer player = MockPlayers.survivalInLevel(test);
        player.setExperienceLevels(30);
        EnchantmentMenu menu = new EnchantmentMenu(1, player.getInventory(), at(test, table));
        menu.getSlot(0).set(armor(GhastArmorMaterial.DIAMOND));
        menu.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 3));
        test.assertTrue(menu.costs[2] == 30, "The last offer should cost 30 levels with 15 shelves, not "
                + menu.costs[2]);
        test.assertTrue(menu.clickMenuButton(player, 2), "The table should enchant the armour");
        ItemStack made = menu.getSlot(0).getItem();
        test.assertTrue(made.is(GhastArmor.TAG) && made.isEnchanted() && made.getEnchantments().keySet().stream()
                .allMatch(holder -> FROM_TABLE.contains(holder.unwrapKey().orElseThrow())),
                "The armour got " + made.getEnchantments());
        test.assertTrue(player.experienceLevel == 27 && menu.getSlot(1).getItem().isEmpty(),
                "It should cost 3 levels and 3 lapis");
        menu.getSlot(0).set(ItemStack.EMPTY);
        MockPlayers.leave(player);
        test.succeed();
    }

    // The same as on a horse, whose armour vanilla only enchants in creative mode.
    @GameTest(maxTicks = 40)
    public void enchantmentsProtectAGhastLikeAHorse(GameTestHelper test) {
        ItemStack ghastArmor = armor(GhastArmorMaterial.DIAMOND);
        ItemStack horseArmor = new ItemStack(Items.DIAMOND_HORSE_ARMOR);
        for (ItemStack stack : List.of(ghastArmor, horseArmor)) {
            stack.enchant(enchantments(test).getOrThrow(Enchantments.FIRE_PROTECTION), 4);
        }
        Mob ghast = wearer(test, test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 2, 2, 2), GhastArmor.SLOT,
                ghastArmor);
        Mob horse = wearer(test, test.spawnWithNoFreeWill(EntityTypes.HORSE, 6, 2, 6), EquipmentSlot.BODY, horseArmor);
        // Vanilla applies equipment stats on the wearer's next tick.
        test.runAfterDelay(5, () -> {
            DamageSource fire = test.getLevel().damageSources().inFire();
            ghast.hurtServer(test.getLevel(), fire, 20.0F);
            horse.hurtServer(test.getLevel(), fire, 20.0F);
            float lost = 100.0F - ghast.getHealth();
            test.assertTrue(lost > 0.0F && lost < 15.0F && Math.abs(lost - 100.0F + horse.getHealth()) < 1.0E-3,
                    "The ghast lost " + lost + " and the horse " + (100.0F - horse.getHealth()));
            test.succeed();
        });
    }

    // Vanilla's rate for armour, not the better one for tools.
    @GameTest
    public void unbreakingWorksAsOnPlayerArmour(GameTestHelper test) {
        double ghast = worn(test, armor(GhastArmorMaterial.DIAMOND));
        double player = worn(test, new ItemStack(Items.DIAMOND_CHESTPLATE));
        test.assertTrue(Math.abs(ghast - 0.7) < 0.03 && Math.abs(player - 0.7) < 0.03,
                "Unbreaking III should let 70% of the wear through, not " + ghast + " on a ghast and " + player
                        + " on a player");
        test.succeed();
    }

    // The share of the wear that still counts with Unbreaking III, over enough of it that chance hardly matters.
    private static double worn(GameTestHelper test, ItemStack stack) {
        int wear = 20_000;
        stack.enchant(enchantments(test).getOrThrow(Enchantments.UNBREAKING), 3);
        return (double) EnchantmentHelper.processDurabilityChange(test.getLevel(), stack, wear) / wear;
    }

    private static Mob wearer(GameTestHelper test, Mob mob, EquipmentSlot slot, ItemStack armor) {
        var health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) {
            throw test.assertionException("No health");
        }
        health.setBaseValue(100.0);
        mob.setHealth(100.0F);
        mob.setItemSlot(slot, armor);
        return mob;
    }
}
