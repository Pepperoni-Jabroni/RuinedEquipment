package pepjebs.ruined_equipment.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pepjebs.ruined_equipment.RuinedComponents;
import pepjebs.ruined_equipment.RuinedEquipmentMod;
import pepjebs.ruined_equipment.utils.RuinedEquipmentUtils;

import java.util.ArrayList;
import java.util.List;

@Mixin(AnvilMenu.class)
public abstract class RuinedAnvilScreenHandlerMixin extends ItemCombinerMenu {

    @Unique
    private static final double REPAIR_MODIFIER = 0.25;

    @Shadow @Final private DataSlot cost;
    @Shadow private int repairItemCountCost;
    @Shadow private String itemName;

    public RuinedAnvilScreenHandlerMixin(@Nullable MenuType<?> type, int containerId, Inventory inventory,
                                         ContainerLevelAccess access, ItemCombinerMenuSlotDefinition slots) {
        super(type, containerId, inventory, access, slots);
    }

    @Inject(method = "createResult", at = @At("RETURN"))
    private void updateRuinedRepair(CallbackInfo ci) {
        ItemStack leftStack = this.inputSlots.getItem(0).copy();
        ItemStack rightStack = this.inputSlots.getItem(1).copy();
        if (!RuinedEquipmentUtils.isRuinedItem(leftStack.getItem())) return;
        Item vanillaItem = RuinedEquipmentUtils.getVanillaItem(leftStack);
        if (vanillaItem == null) return;
        var registries = this.player.level().registryAccess();
        Item empowermentItem = RuinedEquipmentUtils.getEmpowermentApplicationItem();
        Identifier vanillaItemId = BuiltInRegistries.ITEM.getKey(vanillaItem);
        int vanillaMaxDamage = new ItemStack(vanillaItem).getMaxDamage() - 1;

        // Is the right stack a repair material for the item? (modded items: from the config map)
        boolean isRepairMaterial;
        var ashesRepairItems = RuinedEquipmentUtils.getParsedRuinedItemsAshesRepairItems();
        if (!vanillaItemId.getNamespace().equals("minecraft") && ashesRepairItems != null) {
            Identifier repairingItemId = ashesRepairItems.get(vanillaItemId);
            if (repairingItemId == null) return;
            isRepairMaterial = BuiltInRegistries.ITEM.getKey(rightStack.getItem()).equals(repairingItemId);
        } else {
            isRepairMaterial = !rightStack.isEmpty() && new ItemStack(vanillaItem).isValidRepairItem(rightStack);
        }

        ItemStack output = ItemStack.EMPTY;
        int maxLevel = 4;
        if (isRepairMaterial) {
            if (RuinedEquipmentMod.CONFIG != null && !RuinedEquipmentMod.CONFIG.enableAnvilRuinedRepair) return;
            double targetFraction = 1.0 - (rightStack.getCount() * REPAIR_MODIFIER);
            output = RuinedEquipmentUtils.generateRepairedItemByFraction(leftStack, Math.min(targetFraction, 1.0), registries);
            this.repairItemCountCost = 4;
        } else if (rightStack.is(vanillaItem)) {
            if (RuinedEquipmentMod.CONFIG != null && !RuinedEquipmentMod.CONFIG.enableAnvilRuinedRepair) return;
            int targetDamage = rightStack.getDamageValue() - (int) (REPAIR_MODIFIER * rightStack.getMaxDamage());
            output = RuinedEquipmentUtils.generateRepairedItemByDamage(
                    leftStack, Math.min(targetDamage, vanillaMaxDamage), registries);
            maxLevel = 2;
            this.repairItemCountCost = 0;
        } else if (rightStack.is(empowermentItem) &&
                (RuinedEquipmentMod.CONFIG == null || RuinedEquipmentMod.CONFIG.enableSmithingRuinedEmpowered)) {
            output = leftStack.copy();
            output.set(RuinedComponents.EMPOWERED, true);
            this.repairItemCountCost = 1;
        } else if (rightStack.is(Items.NAME_TAG)) {
            if (RuinedEquipmentMod.CONFIG != null && !RuinedEquipmentMod.CONFIG.enableLoreSetWithNameTag) return;
            Component nameTagName = rightStack.get(DataComponents.CUSTOM_NAME);
            if (nameTagName != null) {
                List<String> newLines = chunkStringArray(nameTagName.getString().split(" "), 25);
                List<Component> lore = new ArrayList<>(leftStack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
                if (newLines.stream().anyMatch(t -> t.equals("clear"))) {
                    lore.clear();
                } else {
                    newLines.forEach(line -> lore.add(Component.literal(line)));
                }
                leftStack.set(DataComponents.LORE, new ItemLore(lore));
            }
            output = leftStack;
            this.repairItemCountCost = 1;
        }

        boolean setName = itemName != null && !itemName.isEmpty();
        if (setName) {
            output = output.isEmpty() ? leftStack.copy() : output;
            output.set(DataComponents.CUSTOM_NAME, Component.literal(itemName));
        }
        if (!output.isEmpty()) {
            int levelCost = RuinedEquipmentUtils.generateAnvilLevelCost(output, maxLevel);
            this.cost.set(setName ? levelCost + 1 : levelCost);
        }
        this.resultSlots.setItem(0, output);
        this.broadcastChanges();
    }

    @Unique
    private static List<String> chunkStringArray(String[] inputArray, int maxLength) {
        List<String> chunkedList = new ArrayList<>();
        StringBuilder currentChunk = new StringBuilder();
        for (String word : inputArray) {
            if (currentChunk.length() + word.length() <= maxLength) {
                currentChunk.append(word).append(" ");
            } else {
                chunkedList.add(currentChunk.toString().trim());
                currentChunk = new StringBuilder(word).append(" ");
            }
        }
        chunkedList.add(currentChunk.toString().trim());
        return chunkedList;
    }
}
