package pepjebs.ruined_equipment.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pepjebs.ruined_equipment.RuinedEquipmentMod;
import pepjebs.ruined_equipment.utils.RuinedEquipmentUtils;

@Mixin(ExperienceOrb.class)
public abstract class RuinedExperienceOrbEntityMixin {

    // Vanilla Mending: 2 durability per XP point
    private static final int DURABILITY_PER_XP = 2;

    /**
     * Vanilla's Mending entry point: returns the XP left over after repairs. A ruined Mending item held in either
     * hand soaks up the XP first and turns back into its vanilla item.
     */
    @Inject(method = "repairPlayerItems", at = @At("HEAD"), cancellable = true)
    private void repairRuinedItems(ServerPlayer player, int value, CallbackInfoReturnable<Integer> cir) {
        if (RuinedEquipmentMod.CONFIG != null && !RuinedEquipmentMod.CONFIG.enableRuinedMendingRepair) return;
        var registries = player.level().registryAccess();
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack handStack = player.getItemInHand(hand);
            if (!RuinedEquipmentUtils.isRuinedItem(handStack.getItem())
                    || !RuinedEquipmentUtils.ruinedItemHasEnchantment(handStack, Enchantments.MENDING, registries)) {
                continue;
            }
            var vanillaItem = RuinedEquipmentUtils.getVanillaItem(handStack);
            if (vanillaItem == null) continue;
            int maxDamage = new ItemStack(vanillaItem).getMaxDamage();
            if (maxDamage <= 0) continue;
            int repairAmount = Math.min(value * DURABILITY_PER_XP, maxDamage);
            int xpUsed = (repairAmount + DURABILITY_PER_XP - 1) / DURABILITY_PER_XP;
            ItemStack repaired = RuinedEquipmentUtils.generateRepairedItemByDamage(
                    handStack, maxDamage - repairAmount, registries);
            if (RuinedEquipmentMod.CONFIG == null || RuinedEquipmentMod.CONFIG.enableSetRuinedItemInHand) {
                player.setItemInHand(hand, repaired);
            } else {
                player.setItemInHand(hand, ItemStack.EMPTY);
                player.getInventory().placeItemBackInInventory(repaired, Prediction.SERVER_ONLY);
            }
            cir.setReturnValue(Math.max(value - xpUsed, 0));
            return;
        }
    }
}
