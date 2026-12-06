package pepjebs.ruined_equipment;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Item data for ruined items (replaces the pre-1.20.5 NBT tags "RuinedEnchantments", "IsUpgrading" and "ItemKey").
 */
public final class RuinedComponents {

    /** Enchantments the item had when it broke (restored on repair). */
    public static final DataComponentType<ItemEnchantments> RUINED_ENCHANTMENTS = register("ruined_enchantments",
            DataComponentType.<ItemEnchantments>builder()
                    .persistent(ItemEnchantments.CODEC)
                    .networkSynchronized(ItemEnchantments.STREAM_CODEC)
                    .build());

    /** "Empowered": enchantments are restored at max level on repair. */
    public static final DataComponentType<Boolean> EMPOWERED = register("empowered",
            DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    /** For Ruined Item's Ashes: the id of the (modded) item that broke. */
    public static final DataComponentType<Identifier> ITEM_KEY = register("item_key",
            DataComponentType.<Identifier>builder()
                    .persistent(Identifier.CODEC)
                    .networkSynchronized(Identifier.STREAM_CODEC)
                    .build());

    private static <T> DataComponentType<T> register(String path, DataComponentType<T> type) {
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
                Identifier.fromNamespaceAndPath(RuinedEquipmentMod.MOD_ID, path), type);
    }

    public static void init() {
        // class load registers the component types
    }

    private RuinedComponents() {}
}
