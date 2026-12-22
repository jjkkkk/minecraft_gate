package dev.timca.customenchants.listener;

import dev.timca.customenchants.CustomEnchantsPlugin;
import dev.timca.customenchants.command.MiningToggle;
import dev.timca.customenchants.enchant.CustomEnchant;
import dev.timca.customenchants.util.MiningUtils;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

public class ExcavatorListener implements Listener {
   private final Set<Material> blacklist = new HashSet<>();
   private boolean enabled;
   private boolean sneakBypass;

   public ExcavatorListener() {
      this.reload();
   }

   public void reload() {
      FileConfiguration var1 = CustomEnchantsPlugin.getInstance().getConfig();
      this.enabled = var1.getBoolean("excavator.enabled", true);
      this.sneakBypass = var1.getBoolean("excavator.sneak-bypass", true);
      this.blacklist.clear();

      for (String var3 : var1.getStringList("excavator.blacklist")) {
         try {
            this.blacklist.add(Material.valueOf(var3.toUpperCase()));
         } catch (IllegalArgumentException var5) {
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
   public void onBlockBreak(BlockBreakEvent var1) {
      if (this.enabled && !MiningUtils.isSyntheticBreak()) {
         Player var2 = var1.getPlayer();
         if (var2.getGameMode() == GameMode.SURVIVAL && MiningToggle.EXCAVATOR.enabledFor(var2)) {
            if (!this.sneakBypass || !var2.isSneaking()) {
               ItemStack var3 = var2.getInventory().getItemInMainHand();
               if (var3 != null && !var3.getType().isAir() && var3.getType().name().endsWith("_SHOVEL")) {
                  if (CustomEnchant.hasEnchant(var3, CustomEnchant.EXCAVATOR)) {
                     int var4 = CustomEnchant.getLevel(var3, CustomEnchant.EXCAVATOR);
                     if (var4 >= 1) {
                        Block var5 = var1.getBlock();
                        if (!this.blacklist.contains(var5.getType())) {
                           if (MiningUtils.isMineableWith(var5.getType(), "mineable/shovel")) {
                              BlockFace var6 = MiningUtils.getFacing(var2);
                              List var7 = MiningUtils.getAreaBlocks(var5, var6, var4);
                              var7.remove(var5);
                              MiningUtils.breakAreaBlocks(
                                 var2,
                                 var3,
                                 var7,
                                 this.blacklist,
                                 var0 -> MiningUtils.isMineableWith(var0, "mineable/shovel"),
                                 CustomEnchant.hasEnchant(var3, CustomEnchant.SMELTER),
                                 CustomEnchant.hasEnchant(var3, CustomEnchant.MAGNET)
                              );
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
