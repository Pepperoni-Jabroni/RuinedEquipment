package pepjebs.ruined_equipment.utils;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jetbrains.annotations.Nullable;
import pepjebs.ruined_equipment.RuinedComponents;
import pepjebs.ruined_equipment.RuinedEquipmentMod;
import pepjebs.ruined_equipment.item.RuinedEquipmentItems;

import java.util.*;
import java.util.stream.Collectors;

public class RuinedEquipmentUtils {

    // Pre-1.20.5 NBT keys. Old worlds' ruined items keep these inside minecraft:custom_data after the vanilla datafix.
    private static final String LEGACY_ENCHANTS_TAG = "RuinedEnchantments";
    private static final String LEGACY_EMPOWERED_TAG = "IsUpgrading";
    private static final String LEGACY_ITEM_KEY_TAG = "ItemKey";

    // ---------- reading ruined data (component first, legacy custom_data fallback) ----------

    private static CompoundTag legacyTag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? null : data.copyTag();
    }

    public static boolean hasRuinedEnchantments(ItemStack stack) {
        var ench = stack.get(RuinedComponents.RUINED_ENCHANTMENTS);
        if (ench != null && !ench.isEmpty()) return true;
        var legacy = legacyTag(stack);
        return legacy != null && !legacy.getStringOr(LEGACY_ENCHANTS_TAG, "").isEmpty();
    }

    /** Enchantments stored on a ruined item. Reading legacy (string-encoded) data needs registries; without them it's skipped. */
    public static ItemEnchantments getRuinedEnchantments(ItemStack stack, @Nullable HolderLookup.Provider registries) {
        var ench = stack.get(RuinedComponents.RUINED_ENCHANTMENTS);
        if (ench != null) return ench;
        var legacy = legacyTag(stack);
        if (legacy == null || registries == null) return ItemEnchantments.EMPTY;
        String encoded = legacy.getStringOr(LEGACY_ENCHANTS_TAG, "");
        if (encoded.isEmpty()) return ItemEnchantments.EMPTY;
        var lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
        var mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        // Format: "minecraft:sharpness>3,minecraft:unbreaking>2"
        for (String encodedEnchant : encoded.split(",")) {
            String[] parts = encodedEnchant.split(">");
            if (parts.length != 2) continue;
            try {
                var key = ResourceKey.create(Registries.ENCHANTMENT, Identifier.parse(parts[0]));
                int level = Integer.parseInt(parts[1]);
                lookup.get(key).ifPresent(holder -> mutable.set(holder, level));
            } catch (Exception e) {
                RuinedEquipmentMod.LOGGER.warn("Skipping legacy ruined enchantment '{}'", encodedEnchant);
            }
        }
        return mutable.toImmutable();
    }

    public static boolean ruinedItemHasEnchantment(ItemStack ruinedItem, ResourceKey<Enchantment> enchantment,
                                                   @Nullable HolderLookup.Provider registries) {
        return getRuinedEnchantments(ruinedItem, registries).keySet().stream().anyMatch(h -> h.is(enchantment));
    }

    public static boolean isEmpowered(ItemStack stack) {
        if (Boolean.TRUE.equals(stack.get(RuinedComponents.EMPOWERED))) return true;
        var legacy = legacyTag(stack);
        return legacy != null && legacy.getBooleanOr(LEGACY_EMPOWERED_TAG, false);
    }

    @Nullable
    public static Identifier getItemKey(ItemStack ruinedItemAshes) {
        var key = ruinedItemAshes.get(RuinedComponents.ITEM_KEY);
        if (key != null) return key;
        var legacy = legacyTag(ruinedItemAshes);
        if (legacy == null) return null;
        String id = legacy.getStringOr(LEGACY_ITEM_KEY_TAG, "");
        return id.isEmpty() ? null : Identifier.tryParse(id);
    }

    // ---------- item lookups ----------

    public static boolean isRuinedItem(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(RuinedEquipmentMod.MOD_ID);
    }

    /** The item a ruined item / ashes repairs into, or null. */
    @Nullable
    public static Item getVanillaItem(ItemStack ruined) {
        Item vanillaItem = RuinedEquipmentItems.getVanillaItemMap().get(ruined.getItem());
        if (vanillaItem != null) return vanillaItem;
        Identifier modItemId = getItemKey(ruined);
        return modItemId == null ? null : BuiltInRegistries.ITEM.getOptional(modItemId).orElse(null);
    }

    public static Item getEmpowermentApplicationItem() {
        if (RuinedEquipmentMod.CONFIG != null) {
            var id = Identifier.tryParse(RuinedEquipmentMod.CONFIG.empowermentSmithingItem);
            if (id != null) {
                var item = BuiltInRegistries.ITEM.getOptional(id);
                if (item.isPresent()) return item.get();
            }
            RuinedEquipmentMod.LOGGER.warn("Unknown empowermentSmithingItem '{}'", RuinedEquipmentMod.CONFIG.empowermentSmithingItem);
        }
        return Items.NETHERITE_SCRAP;
    }

    public static int generateAnvilLevelCost(ItemStack repaired, int maxLevel) {
        if (repaired.getMaxDamage() == 0) {
            return 1;
        }
        int targetLevel = maxLevel * (repaired.getMaxDamage() - repaired.getDamageValue()) / repaired.getMaxDamage();
        return Math.max(targetLevel, 1);
    }

    // ---------- repairing ----------

    public static ItemStack generateRepairedItemByFraction(ItemStack ruined, double damageFraction,
                                                           @Nullable HolderLookup.Provider registries) {
        Item vanillaItem = getVanillaItem(ruined);
        if (vanillaItem == null) return ItemStack.EMPTY;
        int maxDamage = new ItemStack(vanillaItem).getMaxDamage();
        return generateRepairedItemByDamage(ruined, (int) (damageFraction * (double) maxDamage), registries);
    }

    /** Turns a ruined item back into its vanilla item, keeping its other data and restoring its enchantments. */
    public static ItemStack generateRepairedItemByDamage(ItemStack ruined, int targetDamage,
                                                         @Nullable HolderLookup.Provider registries) {
        Item vanillaItem = getVanillaItem(ruined);
        if (vanillaItem == null) return ItemStack.EMPTY;
        boolean empowered = isEmpowered(ruined);
        ItemEnchantments enchantments = getRuinedEnchantments(ruined, registries);

        ItemStack repaired = new ItemStack(vanillaItem);
        repaired.applyComponents(ruined.getComponentsPatch().forget(type ->
                type == RuinedComponents.RUINED_ENCHANTMENTS
                        || type == RuinedComponents.EMPOWERED
                        || type == RuinedComponents.ITEM_KEY
                        || type == DataComponents.RARITY
                        || type == DataComponents.CUSTOM_DATA));
        // Keep any unrelated custom_data, minus our legacy keys
        var legacy = legacyTag(ruined);
        if (legacy != null) {
            legacy.remove(LEGACY_ENCHANTS_TAG);
            legacy.remove(LEGACY_EMPOWERED_TAG);
            legacy.remove(LEGACY_ITEM_KEY_TAG);
            if (!legacy.isEmpty()) repaired.set(DataComponents.CUSTOM_DATA, CustomData.of(legacy));
        }
        if (!enchantments.isEmpty()) {
            var mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            for (var entry : enchantments.entrySet()) {
                Holder<Enchantment> holder = entry.getKey();
                mutable.set(holder, empowered ? holder.value().getMaxLevel() : entry.getIntValue());
            }
            EnchantmentHelper.setEnchantments(repaired, mutable.toImmutable());
        }
        if (repaired.isDamageableItem()) {
            repaired.setDamageValue(Math.clamp(targetDamage, 0, repaired.getMaxDamage() - 1));
        }
        return repaired;
    }

    // ---------- breaking ----------

    public static List<Identifier> getParsedBlocklistForRuinedAshesItems() {
        if (RuinedEquipmentMod.CONFIG == null || RuinedEquipmentMod.CONFIG.blocklistForRuinedAshesItems == null
                || RuinedEquipmentMod.CONFIG.blocklistForRuinedAshesItems.isEmpty())
            return List.of();
        return Arrays.stream(RuinedEquipmentMod.CONFIG.blocklistForRuinedAshesItems.split(";"))
                .map(String::trim)
                .map(Identifier::tryParse)
                .filter(Objects::nonNull)
                .toList();
    }

    @Nullable
    public static Map<Identifier, Identifier> getParsedRuinedItemsAshesRepairItems() {
        if (RuinedEquipmentMod.CONFIG == null
                || RuinedEquipmentMod.CONFIG.ruinedItemsAshesRepairItems == null
                || RuinedEquipmentMod.CONFIG.ruinedItemsAshesRepairItems.isEmpty()) return null;
        try {
            // Format: "mod:item/mod:repair_item;..."
            return Arrays.stream(RuinedEquipmentMod.CONFIG.ruinedItemsAshesRepairItems.split(";"))
                    .filter(s -> !s.isBlank())
                    .map(s -> s.trim().split("/"))
                    .collect(Collectors.toMap(p -> Identifier.parse(p[0]), p -> Identifier.parse(p[1])));
        } catch (Exception e) {
            RuinedEquipmentMod.LOGGER.warn("Ill-formed Config field ruinedItemsAshesRepairItems");
            return null;
        }
    }

    /**
     * Called with a copy of the item that just broke (26.3 passes it to LivingEntity#onEquippedItemBroken).
     */
    public static void onEquipmentBroken(ServerPlayer player, ItemStack brokenStack, EquipmentSlot slot) {
        if (brokenStack.isEmpty()) return;
        // Data carried over to the ruined item: everything except durability, anvil cost and enchantments
        DataComponentPatch carried = brokenStack.getComponentsPatch().forget(type ->
                type == DataComponents.DAMAGE || type == DataComponents.REPAIR_COST || type == DataComponents.ENCHANTMENTS);
        ItemEnchantments enchantments = brokenStack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (RuinedEquipmentMod.CONFIG != null && RuinedEquipmentMod.CONFIG.skipEmptyNBTEquipmentBreaks
                && carried.isEmpty() && enchantments.isEmpty()) {
            return;
        }

        ItemStack ruinedStack = null;
        for (Map.Entry<Item, Item> itemMap : RuinedEquipmentItems.getVanillaItemMap().entrySet()) {
            if (brokenStack.is(itemMap.getValue())) {
                ruinedStack = new ItemStack(itemMap.getKey());
                break;
            }
        }
        if (ruinedStack == null) {
            if (RuinedEquipmentMod.CONFIG != null && !RuinedEquipmentMod.CONFIG.enableRuinedItemsAshesGeneration) return;
            Identifier brokenId = BuiltInRegistries.ITEM.getKey(brokenStack.getItem());
            if (getParsedBlocklistForRuinedAshesItems().contains(brokenId)) return;
            ruinedStack = new ItemStack(RuinedEquipmentMod.RUINED_ASHES_ITEM);
            ruinedStack.set(RuinedComponents.ITEM_KEY, brokenId);
        }
        ruinedStack.applyComponents(carried);
        if (!enchantments.isEmpty()) {
            ruinedStack.set(RuinedComponents.RUINED_ENCHANTMENTS, enchantments);
            ruinedStack.set(DataComponents.RARITY, Rarity.RARE);
        }

        boolean inHand = slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND;
        if (RuinedEquipmentMod.CONFIG != null && !RuinedEquipmentMod.CONFIG.enableSetRuinedItemInHand) {
            inHand = false;
        }
        if (inHand) {
            // Placed on the next server tick, once the broken item's slot is definitely free
            int inventorySlot = slot == EquipmentSlot.OFFHAND
                    ? Inventory.SLOT_OFFHAND : player.getInventory().getSelectedSlot();
            RuinedEquipmentMod.ruinedEquipmentSetter.put(
                    player.getName().getString(), new RuinedEquipmentMod.PendingRuinedItem(inventorySlot, ruinedStack));
        } else {
            player.getInventory().placeItemBackInInventory(ruinedStack, Prediction.SERVER_ONLY);
        }
    }
}
