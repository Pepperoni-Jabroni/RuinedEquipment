package pepjebs.ruined_equipment.recipe;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import pepjebs.ruined_equipment.RuinedEquipmentMod;
import pepjebs.ruined_equipment.item.RuinedEquipmentItems;
import pepjebs.ruined_equipment.utils.RuinedEquipmentUtils;

import java.util.List;
import java.util.Objects;

/**
 * Crafting-grid repair: two of the same ruined item / ruined + its vanilla item / two matching ashes / ashes + its item.
 */
public class RuinedEquipmentCraftRepair extends CustomRecipe {

    // Default bonus is 0.05
    public static final double REPAIR_MODIFIER = 0.07;

    public static final RuinedEquipmentCraftRepair INSTANCE = new RuinedEquipmentCraftRepair();
    public static final RecipeSerializer<RuinedEquipmentCraftRepair> SERIALIZER =
            new RecipeSerializer<>(MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE));

    private static List<ItemStack> nonEmpty(CraftingInput input) {
        return input.items().stream().filter(s -> !s.isEmpty()).toList();
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (RuinedEquipmentMod.CONFIG != null && !RuinedEquipmentMod.CONFIG.enableCraftingGridRuinedRepair)
            return false;
        var stacks = nonEmpty(input);
        if (stacks.size() != 2) return false;
        ItemStack a = stacks.get(0), b = stacks.get(1);
        var ruinedMap = RuinedEquipmentItems.getVanillaItemMap();
        if (a.getItem() == b.getItem()) {
            if (ruinedMap.containsKey(a.getItem())) return true;
            if (a.getItem() == RuinedEquipmentMod.RUINED_ASHES_ITEM) {
                Identifier one = RuinedEquipmentUtils.getItemKey(a);
                return one != null && one.equals(RuinedEquipmentUtils.getItemKey(b));
            }
            return false;
        }
        // ruined + its vanilla item (either order)
        if (ruinedMap.get(a.getItem()) == b.getItem() || ruinedMap.get(b.getItem()) == a.getItem()) return true;
        // ashes + the item it came from
        ItemStack ashes = a.getItem() == RuinedEquipmentMod.RUINED_ASHES_ITEM ? a
                : b.getItem() == RuinedEquipmentMod.RUINED_ASHES_ITEM ? b : null;
        if (ashes == null) return false;
        ItemStack other = ashes == a ? b : a;
        return Objects.equals(RuinedEquipmentUtils.getItemKey(ashes), BuiltInRegistries.ITEM.getKey(other.getItem()));
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack repairingItem = ItemStack.EMPTY;
        ItemStack ruinedItem = ItemStack.EMPTY;
        for (ItemStack stack : nonEmpty(input)) {
            if (RuinedEquipmentUtils.isRuinedItem(stack.getItem())) {
                ruinedItem = stack;
            } else {
                repairingItem = stack;
            }
        }
        ItemStack newStack;
        int targetDamage;
        if (!repairingItem.isEmpty()) {
            // Ruined + a working copy: the working copy gets a bit of durability back (and loses its enchantments)
            newStack = repairingItem.copyWithCount(1);
            newStack.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
            targetDamage = newStack.getDamageValue() - (int) (REPAIR_MODIFIER * newStack.getMaxDamage());
        } else {
            // Two ruined items: a fresh, nearly-broken item
            var item = RuinedEquipmentUtils.getVanillaItem(ruinedItem);
            if (item == null) return ItemStack.EMPTY;
            newStack = new ItemStack(item);
            targetDamage = (int) ((1.0 - REPAIR_MODIFIER) * newStack.getMaxDamage());
        }
        if (newStack.isDamageableItem()) {
            newStack.setDamageValue(Math.max(targetDamage, 0));
        }
        return newStack;
    }

    @Override
    public RecipeSerializer<RuinedEquipmentCraftRepair> getSerializer() {
        return SERIALIZER;
    }
}
