package crazypants.enderzoo.enchantment;

import net.minecraft.enchantment.Enchantment;

import crazypants.enderzoo.Log;
import crazypants.enderzoo.config.Config;

public class Enchantments {

    private static Enchantments instance;

    public static Enchantments getInstance() {
        if (instance == null) {
            instance = new Enchantments();
            instance.registerEnchantments();
        }
        return instance;
    }

    private void registerEnchantments() {
        int arrowId = resolveId(Config.enchantmentWitherArrowId, "enderzoo.witherArrow");
        if (arrowId < 0) {
            Log.error("Could not find an empty enchantment ID to add the wither arrow enchantment");
        } else {
            addToBookList(new EnchantmentWitherArrow(arrowId), "enderzoo.witherArrow");
        }

        int weaponId = resolveId(Config.enchantmentWitherWeaponId, "enderzoo.witherWeapon");
        if (weaponId < 0) {
            Log.error("Could not find an empty enchantment ID to add the wither weapon enchantment");
        } else {
            addToBookList(new EnchantmentWitherWeapon(weaponId), "enderzoo.witherWeapon");
        }
    }

    /**
     * The enchanting table and every other random enchantment source pick their candidates from
     * {@code Enchantment.enchantmentsBookList}, which vanilla fills once with the vanilla enchantments. Forge allows mods
     * to append to it, and without this call the two enchantments of this mod can never be found in survival - not at an
     * enchanting table, not on loot books, not from a villager.
     */
    private static void addToBookList(Enchantment enchantment, String name) {
        try {
            Enchantment.addToBookList(enchantment);
        } catch (Exception e) {
            Log.error(
                    "Could not add the "
                            + name
                            + " enchantment to the enchantment book list, it will not be obtainable at an enchanting table: "
                            + e);
        }
    }

    /**
     * Picks the enchantment id to register under. A configured id is only used when it is inside the id array and not
     * taken already: writing over an id that another mod owns silently deletes that enchantment, and an id outside of
     * the array crashed the game while loading. In both cases a free id is used instead.
     */
    private static int resolveId(int configuredId, String enchantmentName) {
        if (configuredId >= Enchantment.enchantmentsList.length) {
            Log.warn(
                    "The enchantment id "
                            + configuredId
                            + " configured for "
                            + enchantmentName
                            + " is outside of the usable range and will be ignored");
        } else if (configuredId >= 0) {
            Enchantment existing = Enchantment.enchantmentsList[configuredId];
            if (existing == null) {
                return configuredId;
            }
            Log.warn(
                    "The enchantment id "
                            + configuredId
                            + " configured for "
                            + enchantmentName
                            + " is already used by "
                            + existing.getName()
                            + ", a free id will be used instead");
        }
        return getEmptyEnchantId();
    }

    private static int getEmptyEnchantId() {
        for (int i = 0; i < Enchantment.enchantmentsList.length; i++) {
            if (Enchantment.enchantmentsList[i] == null) {
                return i;
            }
        }
        return -1;
    }

}
