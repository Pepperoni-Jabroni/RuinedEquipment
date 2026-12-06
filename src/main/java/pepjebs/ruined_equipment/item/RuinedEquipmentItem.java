package pepjebs.ruined_equipment.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantment;
import pepjebs.ruined_equipment.utils.RuinedEquipmentUtils;

import java.util.function.Consumer;

public class RuinedEquipmentItem extends Item {

    public RuinedEquipmentItem(Properties properties) {
        super(properties);
    }

    /** "Ruined " + the vanilla item's name. */
    @Override
    public Component getName(ItemStack stack) {
        Item vanillaItem = RuinedEquipmentItems.getVanillaItemMap().get(this);
        var name = Component.translatable("item.ruined_equipment.ruined_prefix");
        return vanillaItem == null ? name : name.append(Component.translatable(vanillaItem.getDescriptionId()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        appendRuinedTooltip(stack, context, tooltip);
    }

    public static void appendRuinedTooltip(ItemStack stack, TooltipContext context, Consumer<Component> tooltip) {
        var enchantments = RuinedEquipmentUtils.getRuinedEnchantments(stack, context.registries());
        for (var entry : enchantments.entrySet()) {
            tooltip.accept(Enchantment.getFullname(entry.getKey(), entry.getIntValue()).copy()
                    .withStyle(ChatFormatting.GRAY));
        }
        if (RuinedEquipmentUtils.isEmpowered(stack)) {
            tooltip.accept(Component.translatable("item.ruined_equipment.ruined_upgrading").withStyle(ChatFormatting.GRAY));
        }
        var banner = stack.get(DataComponents.BANNER_PATTERNS);
        if (RuinedEquipmentUtils.getVanillaItem(stack) == Items.SHIELD && banner != null && !banner.layers().isEmpty()) {
            tooltip.accept(Component.translatable("item.ruined_equipment.ruined_shield.banner")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return RuinedEquipmentUtils.hasRuinedEnchantments(stack);
    }
}
