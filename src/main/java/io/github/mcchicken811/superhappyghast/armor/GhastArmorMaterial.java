package io.github.mcchicken811.superhappyghast.armor;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;

/** The materials Happy Ghast armour comes in: the seven player armour materials. */
public enum GhastArmorMaterial implements StringRepresentable {
    /** Dyeable leather. */
    LEATHER("leather", ArmorMaterials.LEATHER),
    /** Copper. */
    COPPER("copper", ArmorMaterials.COPPER),
    /** Chainmail, crafted from iron chains. */
    CHAINMAIL("chainmail", ArmorMaterials.CHAINMAIL),
    /** Iron. */
    IRON("iron", ArmorMaterials.IRON),
    /** Gold. */
    GOLD("gold", ArmorMaterials.GOLD),
    /** Diamond. */
    DIAMOND("diamond", ArmorMaterials.DIAMOND),
    /** Netherite, upgraded from diamond at a smithing table. It does not burn. */
    NETHERITE("netherite", ArmorMaterials.NETHERITE);

    private final String name;
    private final ArmorMaterial vanilla;

    GhastArmorMaterial(String name, ArmorMaterial vanilla) {
        this.name = name;
        this.vanilla = vanilla;
    }

    /**
     * Returns the vanilla material whose stats, repair item and sounds this one uses.
     *
     * @return the vanilla armour material
     */
    public ArmorMaterial vanilla() {
        return vanilla;
    }

    /**
     * Reports whether the item survives fire and lava, as netherite does.
     *
     * @return true for netherite
     */
    public boolean fireResistant() {
        return this == NETHERITE;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
