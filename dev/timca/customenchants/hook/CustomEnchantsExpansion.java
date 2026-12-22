package dev.timca.customenchants.hook;

import dev.timca.customenchants.enchant.CustomEnchant;
import java.util.ArrayList;
import java.util.List;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

public class CustomEnchantsExpansion extends PlaceholderExpansion {
   private final Plugin plugin;

   public CustomEnchantsExpansion(Plugin plugin) {
      this.plugin = plugin;
   }

   @NotNull
   public String getIdentifier() {
      return "customenchants";
   }

   @NotNull
   public String getAuthor() {
      return "TimCA";
   }

   @NotNull
   public String getVersion() {
      return this.plugin.getDescription().getVersion();
   }

   public boolean persist() {
      return true;
   }

   public String onRequest(OfflinePlayer player, @NotNull String params) {
      if (player instanceof Player online) {
         String param = params.toLowerCase();
         ItemStack hand = online.getInventory().getItemInMainHand();
         if (hand == null) {
            hand = new ItemStack(Material.AIR);
         }

         if (param.equals("list")) {
            List<String> parts = new ArrayList<>();

            for (CustomEnchant e : CustomEnchant.values()) {
               int level = CustomEnchant.getLevel(hand, e);
               if (level > 0) {
                  parts.add(e.getKey() + ":" + level);
               }
            }

            return String.join(", ", parts);
         } else if (param.startsWith("level_")) {
            CustomEnchant ex = CustomEnchant.byKey(param.substring("level_".length()));
            return ex == null ? null : String.valueOf(CustomEnchant.getLevel(hand, ex));
         } else if (param.startsWith("has_")) {
            CustomEnchant ex = CustomEnchant.byKey(param.substring("has_".length()));
            return ex == null ? null : String.valueOf(CustomEnchant.getLevel(hand, ex) > 0);
         } else {
            return null;
         }
      } else {
         return null;
      }
   }
}
