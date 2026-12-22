package dev.timca.customenchants.listener;

import dev.timca.customenchants.CustomEnchantsPlugin;
import dev.timca.customenchants.enchant.CustomEnchant;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;

public class InsightListener implements Listener {
   private boolean enabled;
   private Map<Integer, Double> multiplier;

   public InsightListener() {
      this.reload();
   }

   public void reload() {
      FileConfiguration config = CustomEnchantsPlugin.getInstance().getConfig();
      this.enabled = config.getBoolean("insight.enabled", true);
      this.multiplier = new HashMap<>();
      if (config.isConfigurationSection("insight.xp-multiplier")) {
         for (String key : config.getConfigurationSection("insight.xp-multiplier").getKeys(false)) {
            try {
               this.multiplier.put(Integer.parseInt(key), config.getDouble("insight.xp-multiplier." + key));
            } catch (NumberFormatException var5) {
            }
         }
      }

      if (!this.multiplier.containsKey(1)) {
         this.multiplier.put(1, 1.5);
      }

      if (!this.multiplier.containsKey(2)) {
         this.multiplier.put(2, 2.0);
      }
   }

   @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
   public void onEntityDeath(EntityDeathEvent event) {
      if (this.enabled) {
         Player killer = event.getEntity().getKiller();
         if (killer != null) {
            ItemStack weapon = killer.getInventory().getItemInMainHand();
            if (weapon != null) {
               int level = CustomEnchant.getLevel(weapon, CustomEnchant.INSIGHT);
               if (level >= 1) {
                  int base = event.getDroppedExp();
                  if (base > 0) {
                     double mult = this.multiplier.getOrDefault(level, 1.5);
                     int boosted = (int)Math.round(base * mult);
                     event.setDroppedExp(Math.max(boosted, base));
                  }
               }
            }
         }
      }
   }
}
