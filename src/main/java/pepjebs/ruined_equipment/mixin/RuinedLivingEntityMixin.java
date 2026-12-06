package pepjebs.ruined_equipment.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pepjebs.ruined_equipment.utils.RuinedEquipmentUtils;

@Mixin(LivingEntity.class)
public class RuinedLivingEntityMixin {

    // 26.3: ItemStack#hurtAndBreak copies the stack before shrinking it and passes the copy here
    @Inject(method = "onEquippedItemBroken", at = @At("HEAD"))
    private void onEquippedItemBroken(ItemStack brokenStack, EquipmentSlot slot, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer serverPlayer) {
            RuinedEquipmentUtils.onEquipmentBroken(serverPlayer, brokenStack, slot);
        }
    }
}
