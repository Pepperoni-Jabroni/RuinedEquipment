package pepjebs.ruined_equipment.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import pepjebs.ruined_equipment.utils.RuinedEquipmentUtils;

import java.util.function.Consumer;

public class RuinedAshesItem extends Item {

    public RuinedAshesItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        var id = RuinedEquipmentUtils.getItemKey(stack);
        if (id == null) return;
        var item = BuiltInRegistries.ITEM.getOptional(id);
        if (item.isEmpty()) return;
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            tooltip.accept(Component.translatable(this.getDescriptionId()).withStyle(ChatFormatting.GRAY));
        }
        tooltip.accept(Component.translatable(item.get().getDescriptionId()).withStyle(ChatFormatting.GRAY));
        RuinedEquipmentItem.appendRuinedTooltip(stack, context, tooltip);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return RuinedEquipmentUtils.hasRuinedEnchantments(stack);
    }
}
