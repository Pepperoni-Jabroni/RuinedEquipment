package pepjebs.ruined_equipment.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class RuinedEquipmentItems {

    public static Item[] SUPPORTED_VANILLA_ITEMS = {
            Items.DIAMOND_PICKAXE, Items.GOLDEN_PICKAXE, Items.IRON_PICKAXE, Items.NETHERITE_PICKAXE,
            Items.STONE_PICKAXE, Items.WOODEN_PICKAXE,
            Items.DIAMOND_SWORD, Items.GOLDEN_SWORD, Items.IRON_SWORD, Items.NETHERITE_SWORD,
            Items.STONE_SWORD, Items.WOODEN_SWORD,
            Items.DIAMOND_SHOVEL, Items.GOLDEN_SHOVEL, Items.IRON_SHOVEL, Items.NETHERITE_SHOVEL,
            Items.STONE_SHOVEL, Items.WOODEN_SHOVEL,
            Items.DIAMOND_AXE, Items.GOLDEN_AXE, Items.IRON_AXE, Items.NETHERITE_AXE,
            Items.STONE_AXE, Items.WOODEN_AXE,
            Items.DIAMOND_HOE, Items.GOLDEN_HOE, Items.IRON_HOE, Items.NETHERITE_HOE,
            Items.STONE_HOE, Items.WOODEN_HOE,
            Items.BOW, Items.FISHING_ROD, Items.SHEARS, Items.TRIDENT, Items.FLINT_AND_STEEL,
            Items.CROSSBOW, Items.SHIELD,
            Items.DIAMOND_HELMET, Items.GOLDEN_HELMET, Items.IRON_HELMET, Items.NETHERITE_HELMET,
            Items.CHAINMAIL_HELMET, Items.TURTLE_HELMET,
            Items.DIAMOND_CHESTPLATE, Items.GOLDEN_CHESTPLATE, Items.IRON_CHESTPLATE, Items.NETHERITE_CHESTPLATE,
            Items.CHAINMAIL_CHESTPLATE,
            Items.DIAMOND_LEGGINGS, Items.GOLDEN_LEGGINGS, Items.IRON_LEGGINGS, Items.NETHERITE_LEGGINGS,
            Items.CHAINMAIL_LEGGINGS,
            Items.DIAMOND_BOOTS, Items.GOLDEN_BOOTS, Items.IRON_BOOTS, Items.NETHERITE_BOOTS,
            Items.CHAINMAIL_BOOTS,
            Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS
    };

    private static final Map<Item, Item> RUINED_TO_VANILLA = new LinkedHashMap<>();

    public static void register(Item ruined, Item vanilla) {
        RUINED_TO_VANILLA.put(ruined, vanilla);
    }

    /** Ruined item -> vanilla item it came from. */
    public static Map<Item, Item> getVanillaItemMap() {
        return Collections.unmodifiableMap(RUINED_TO_VANILLA);
    }
}
