package dev.timca.customenchants.listener;

import dev.timca.customenchants.CustomEnchantsPlugin;
import dev.timca.customenchants.enchant.CustomEnchant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.LootGenerateEvent;

public class LootListener implements Listener {
   private boolean enabled;
   private List<LootListener.LootEntry> entries;
   private final Random random = new Random();

   public LootListener() {
      this.reload();
   }

   public void reload() {
      FileConfiguration config = CustomEnchantsPlugin.getInstance().getConfig();
      this.enabled = config.getBoolean("loot.enabled", true);
      this.entries = new ArrayList<>();

      for (Map<?, ?> map : config.getMapList("loot.entries")) {
         Object tableObj = map.get("table");
         if (tableObj != null) {
            NamespacedKey tableKey = NamespacedKey.fromString(String.valueOf(tableObj));
            if (tableKey != null) {
               double chance = map.get("chance") instanceof Number n ? n.doubleValue() : 0.05;
               int maxLevel = map.get("max-level") instanceof Number nx ? nx.intValue() : 1;
               List<CustomEnchant> enchants = new ArrayList<>();
               Object var11 = map.get("enchantments");
               if (var11 instanceof List) {
                  for (Object o : (List)var11) {
                     CustomEnchant ench = CustomEnchant.byKey(String.valueOf(o));
                     if (ench != null) {
                        enchants.add(ench);
                     }
                  }
               }

               if (!enchants.isEmpty()) {
                  this.entries.add(new LootListener.LootEntry(tableKey, chance, maxLevel, enchants));
               }
            }
         }
      }

      if (this.enabled) {
         CustomEnchantsPlugin.getInstance().getLogger().info("Loot: loaded " + this.entries.size() + " loot table entries");
      }
   }

   @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
   public void onLootGenerate(LootGenerateEvent event) {
      if (this.enabled) {
         if (event.getLootTable() != null) {
            NamespacedKey tableKey = event.getLootTable().getKey();

            for (LootListener.LootEntry entry : this.entries) {
               if (entry.table.equals(tableKey) && !(this.random.nextDouble() >= entry.chance)) {
                  CustomEnchant enchant = entry.enchants.get(this.random.nextInt(entry.enchants.size()));
                  int level = entry.maxLevel > 1 ? this.random.nextInt(entry.maxLevel) + 1 : 1;
                  event.getLoot().add(CustomEnchant.createBook(enchant, level));
               }
            }
         }
      }
   }

   private record LootEntry(NamespacedKey table, double chance, int maxLevel, List<CustomEnchant> enchants) {
   }
}
