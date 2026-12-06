package pepjebs.ruined_equipment;

import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.serializer.JanksonConfigSerializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import pepjebs.ruined_equipment.config.RuinedEquipmentConfig;
import pepjebs.ruined_equipment.item.RuinedAshesItem;
import pepjebs.ruined_equipment.item.RuinedEquipmentItem;
import pepjebs.ruined_equipment.item.RuinedEquipmentItems;
import pepjebs.ruined_equipment.recipe.RuinedEquipmentCraftRepair;

import java.util.HashMap;
import java.util.Map;

public class RuinedEquipmentMod implements ModInitializer {

    public static final String MOD_ID = "ruined_equipment";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);
    public static final String RUINED_PREFIX = "ruined_";
    public static RuinedAshesItem RUINED_ASHES_ITEM = null;
    public static RuinedEquipmentConfig CONFIG = null;

    /** A ruined item waiting to be placed into an (empty) inventory slot on the next server tick. */
    public record PendingRuinedItem(int inventorySlot, ItemStack stack) {}
    public static final Map<String, PendingRuinedItem> ruinedEquipmentSetter = new HashMap<>();

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        if(FabricLoader.getInstance().isModLoaded("cloth-config")) {
            AutoConfig.register(RuinedEquipmentConfig.class, JanksonConfigSerializer::new);
            CONFIG = AutoConfig.getConfigHolder(RuinedEquipmentConfig.class).getConfig();
        }
        RuinedComponents.init();

        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("ruined_repair"), RuinedEquipmentCraftRepair.SERIALIZER);

        for (Item vanillaItem : RuinedEquipmentItems.SUPPORTED_VANILLA_ITEMS) {
            String path = RUINED_PREFIX + BuiltInRegistries.ITEM.getKey(vanillaItem).getPath();
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(path));
            Item ruined = Registry.register(BuiltInRegistries.ITEM, key,
                    new RuinedEquipmentItem(new Item.Properties().setId(key).stacksTo(1)));
            RuinedEquipmentItems.register(ruined, vanillaItem);
        }
        ResourceKey<Item> ashesKey = ResourceKey.create(Registries.ITEM, id("ruined_item_ashes"));
        RUINED_ASHES_ITEM = Registry.register(BuiltInRegistries.ITEM, ashesKey,
                new RuinedAshesItem(new Item.Properties().setId(ashesKey).stacksTo(1)));

        ServerTickEvents.START_SERVER_TICK.register((MinecraftServer server) -> {
            if (ruinedEquipmentSetter.isEmpty()) return;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                String key = player.getName().getString();
                PendingRuinedItem pending = ruinedEquipmentSetter.get(key);
                if (pending == null) continue;
                var inventory = player.getInventory();
                if (inventory.getItem(pending.inventorySlot()).isEmpty()) {
                    inventory.setItem(pending.inventorySlot(), pending.stack());
                    ruinedEquipmentSetter.remove(key);
                }
            }
        });
    }
}
