package io.github.mcchicken811.superhappyghast.armor;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityTypeIds;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Happy Ghast armour items, one for each {@link GhastArmorMaterial}.
 *
 * <p>The Happy Ghast's body slot already holds its harness, so armour is worn in the otherwise unused
 * {@linkplain #SLOT chest slot}. Each piece gives the armour, toughness and knockback resistance vanilla gives the
 * material's horse armour, so vanilla's armour formula reduces the ghast's damage as it does for horses and players.
 * Pieces lose durability as the ghast is hurt and can be repaired with their material. They can be enchanted as easily
 * as the player's armour of that material, with {@link #ENCHANTMENTS}.
 */
public final class GhastArmor {
    /** The equipment slot a Happy Ghast wears armour in. */
    public static final EquipmentSlot SLOT = EquipmentSlot.CHEST;

    /**
     * Items the armour slot accepts. Vanilla chestplates fit the chest slot of any entity, so the slot also requires
     * this tag.
     */
    public static final TagKey<Item> TAG = TagKey.create(Registries.ITEM,
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "happy_ghast_armor"));

    /** The enchantments that do something for a ghast, which its armour takes in survival. */
    public static final TagKey<Enchantment> ENCHANTMENTS = TagKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "happy_ghast_armor"));

    private static final Map<GhastArmorMaterial, Item> ITEMS = new EnumMap<>(GhastArmorMaterial.class);

    static {
        for (GhastArmorMaterial material : GhastArmorMaterial.values()) {
            ITEMS.put(material, register(material));
        }
    }

    private GhastArmor() {}

    /** Registers the items and lists them in the Combat creative tab after vanilla's horse armour. */
    public static void register() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output ->
                output.insertAfter(Items.NETHERITE_HORSE_ARMOR, ITEMS.values().toArray(Item[]::new)));
    }

    /**
     * Returns the armour item of a material.
     *
     * @param material the material
     * @return its Happy Ghast armour
     */
    public static Item item(GhastArmorMaterial material) {
        // Every material is registered in the static initialiser.
        return Objects.requireNonNull(ITEMS.get(material));
    }

    /**
     * Returns the equipment asset that draws a material's armour on the ghast.
     *
     * @param material the material
     * @return the asset key, which names the client's equipment definition
     */
    public static ResourceKey<EquipmentAsset> asset(GhastArmorMaterial material) {
        return ResourceKey.create(EquipmentAssets.ROOT_ID,
                Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, material.getSerializedName() + "_happy_ghast"));
    }

    /**
     * Builds the stats a piece adds while worn in {@link #SLOT}: the material's horse armour values.
     *
     * @param material the vanilla armour material
     * @return the armour, toughness and knockback resistance modifiers
     */
    public static ItemAttributeModifiers attributes(ArmorMaterial material) {
        Identifier id = Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "armor.happy_ghast");
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(SLOT);
        ItemAttributeModifiers.Builder modifiers = ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(id, material.defense().getOrDefault(ArmorType.BODY, 0),
                        AttributeModifier.Operation.ADD_VALUE), group)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, material.toughness(),
                        AttributeModifier.Operation.ADD_VALUE), group);
        if (material.knockbackResistance() > 0.0F) {
            modifiers.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, material.knockbackResistance(),
                    AttributeModifier.Operation.ADD_VALUE), group);
        }
        return modifiers.build();
    }

    private static Item register(GhastArmorMaterial material) {
        ArmorMaterial vanilla = material.vanilla();
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, material.getSerializedName() + "_happy_ghast_armor"));
        ResourceKey<EquipmentAsset> asset = asset(material);
        Item.Properties properties = new Item.Properties()
                .durability(ArmorType.BODY.getDurability(vanilla.durability()))
                .attributes(attributes(vanilla))
                .repairable(vanilla.repairIngredient())
                .enchantable(vanilla.enchantmentValue())
                .delayedComponent(DataComponents.EQUIPPABLE, context -> Equippable.builder(SLOT)
                        .setEquipSound(vanilla.equipSound())
                        .setAsset(asset)
                        .setAllowedEntities(HolderSet.direct(context.getOrThrow(EntityTypeIds.HAPPY_GHAST)))
                        .build())
                .stacksTo(1);
        if (material.fireResistant()) {
            properties.fireResistant();
        }
        return Registry.register(BuiltInRegistries.ITEM, key, new GhastArmorItem(properties.setId(key)));
    }
}
