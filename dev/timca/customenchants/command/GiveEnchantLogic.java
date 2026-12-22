package dev.timca.customenchants.command;

import addon.Enchant;
import dev.timca.customenchants.CustomEnchantsPlugin;
import dev.timca.customenchants.enchant.CustomEnchant;
import dev.timca.customenchants.util.SmeltUtils;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class GiveEnchantLogic {
   private GiveEnchantLogic() {
   }

   public static void execute(CommandSender sender, String[] args) {
      if (args.length < 1) {
         sendUsage(sender);
      } else {
         String var2 = args[0].toLowerCase();
         switch (var2) {
            case "give":
               handleGive(sender, args);
               break;
            case "apply":
               handleApply(sender, args);
               break;
            case "list":
               handleList(sender);
               break;
            case "reload":
               handleReload(sender);
               break;
            default:
               sendUsage(sender);
         }
      }
   }

   public static List<String> suggest(String[] args) {
      if (args.length == 1) {
         return List.of("give", "apply", "list", "reload");
      } else if (args.length == 2 && ("give".equalsIgnoreCase(args[0]) || "apply".equalsIgnoreCase(args[0]))) {
         List<String> keys = new ArrayList<>();

         for (CustomEnchant e : CustomEnchant.values()) {
            keys.add(e.getKey());
         }

         return keys;
      } else {
         return List.of();
      }
   }

   private static void handleApply(CommandSender sender, String[] args) {
      if (sender instanceof Player player) {
         if (args.length < 2) {
            player.sendMessage("§cUsage: /cenchant apply <key> [level]");
         } else {
            CustomEnchant ench = CustomEnchant.byKey(args[1].toLowerCase());
            if (ench == null) {
               player.sendMessage("§cUnknown enchantment. Use: " + keyList());
            } else {
               int level = 1;
               if (args.length >= 3) {
                  try {
                     level = Integer.parseInt(args[2]);
                  } catch (NumberFormatException var6) {
                     player.sendMessage("§cInvalid level.");
                     return;
                  }
               }

               level = Math.max(1, Math.min(level, ench.getMaxLevel()));
               ItemStack item = player.getInventory().getItemInMainHand();
               if (item == null || item.getType().isAir()) {
                  player.sendMessage("§cHold an item in your main hand first.");
               } else if (Enchant.allowed(player, item, ench)) {
                  CustomEnchant.applyTo(item, ench, level);
                  player.sendMessage("§aApplied " + ench.getDisplayName() + " " + level + " to the item in your hand");
               }
            }
         }
      } else {
         sender.sendMessage("Only players can use this!");
      }
   }

   private static void handleGive(CommandSender sender, String[] args) {
      if (sender instanceof Player player) {
         if (args.length < 2) {
            player.sendMessage("§cUsage: /cenchant give <key> [level]");
         } else {
            CustomEnchant ench = CustomEnchant.byKey(args[1].toLowerCase());
            if (ench == null) {
               player.sendMessage("§cUnknown enchantment. Use: " + keyList());
            } else {
               int level = 1;
               if (args.length >= 3) {
                  try {
                     level = Integer.parseInt(args[2]);
                  } catch (NumberFormatException var6) {
                     player.sendMessage("§cInvalid level.");
                     return;
                  }
               }

               level = Math.max(1, Math.min(level, ench.getMaxLevel()));
               ItemStack book = CustomEnchant.createBook(ench, level);
               player.getInventory().addItem(new ItemStack[]{book}).values().forEach(extra -> player.getWorld().dropItemNaturally(player.getLocation(), extra));
               player.sendMessage("§aGiven " + ench.getDisplayName() + " " + level + " book");
            }
         }
      } else {
         sender.sendMessage("Only players can use this!");
      }
   }

   private static void handleList(CommandSender sender) {
      sender.sendMessage("§6Custom Enchants:");

      for (CustomEnchant e : CustomEnchant.values()) {
         sender.sendMessage("§7- §f" + e.getKey() + "§7 (" + e.getDisplayName() + ", max " + e.getMaxLevel() + ")");
      }
   }

   private static void handleReload(CommandSender sender) {
      CustomEnchantsPlugin plugin = CustomEnchantsPlugin.getInstance();
      plugin.reloadConfig();
      plugin.getDrillListener().reload();
      plugin.getMagnetListener().reload();
      plugin.getFarmerListener().reload();
      plugin.getHarpoonListener().reload();
      plugin.getLootListener().reload();
      plugin.getVeinMinerListener().reload();
      plugin.getLumberjackListener().reload();
      plugin.getExcavatorListener().reload();
      plugin.getInsightListener().reload();
      SmeltUtils.loadCustomRecipes(plugin.getConfig());
      sender.sendMessage("§aConfig reloaded");
   }

   private static String keyList() {
      StringBuilder sb = new StringBuilder();

      for (CustomEnchant e : CustomEnchant.values()) {
         if (sb.length() > 0) {
            sb.append(", ");
         }

         sb.append(e.getKey());
      }

      return sb.toString();
   }

   private static void sendUsage(CommandSender sender) {
      sender.sendMessage("§cUsage: /cenchant <give|apply|list|reload>");
   }
}
