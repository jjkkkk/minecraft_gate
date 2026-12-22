package dev.timca.customenchants.listener;

import dev.timca.customenchants.CustomEnchantsPlugin;
import dev.timca.customenchants.enchant.CustomEnchant;
import dev.timca.customenchants.util.MiningUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public class FarmerListener implements Listener {
   private boolean enabled;
   private static final Map<Material, Material> PLANT_MAP = new HashMap<>();

   public FarmerListener() {
      this.reload();
   }

   public void reload() {
      FileConfiguration config = CustomEnchantsPlugin.getInstance().getConfig();
      this.enabled = config.getBoolean("farmer.enabled", true);
   }

   @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
   public void onBlockBreak(BlockBreakEvent event) {
      if (this.enabled && !MiningUtils.isSyntheticBreak()) {
         Player player = event.getPlayer();
         if (player.getGameMode() == GameMode.SURVIVAL) {
            ItemStack item = player.getInventory().getItemInMainHand();
            if (item != null && !item.getType().isAir() && item.getType().name().endsWith("_HOE")) {
               if (CustomEnchant.hasEnchant(item, CustomEnchant.FARMER)) {
                  Block block = event.getBlock();
                  Material type = block.getType();
                  Material seed = PLANT_MAP.get(type);
                  if (seed != null) {
                     if (block.getBlockData() instanceof Ageable ageable) {
                        if (ageable.getAge() >= ageable.getMaximumAge()) {
                           boolean magnet = CustomEnchant.hasEnchant(item, CustomEnchant.MAGNET);
                           event.setCancelled(true);
                           BlockData before = block.getBlockData();
                           List<ItemStack> drops = new ArrayList<>(block.getDrops(item));
                           block.setType(Material.AIR);
                           boolean seedFound = false;

                           for (ItemStack drop : drops) {
                              if (!seedFound && drop.getType() == seed && drop.getAmount() > 0) {
                                 drop.setAmount(drop.getAmount() - 1);
                                 seedFound = true;
                              }

                              if (drop.getAmount() > 0) {
                                 if (magnet) {
                                    MiningUtils.addToInventory(player, drop);
                                 } else {
                                    player.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), drop);
                                 }
                              }
                           }

                           MiningUtils.damageTool(item, 1, player);
                           if (seedFound && before instanceof Ageable a) {
                              a.setAge(0);
                              block.setBlockData(a, false);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
   public void onBerryInteract(PlayerInteractEvent event) {
      if (this.enabled && !MiningUtils.isSyntheticBreak()) {
         if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            Block block = event.getClickedBlock();
            if (block != null && block.getType() == Material.SWEET_BERRY_BUSH) {
               Player player = event.getPlayer();
               if (player.getGameMode() == GameMode.SURVIVAL) {
                  ItemStack item = player.getInventory().getItemInMainHand();
                  if (item != null && !item.getType().isAir() && item.getType().name().endsWith("_HOE")) {
                     boolean farmer = CustomEnchant.hasEnchant(item, CustomEnchant.FARMER);
                     boolean magnet = CustomEnchant.hasEnchant(item, CustomEnchant.MAGNET);
                     if (farmer || magnet) {
                        if (block.getBlockData() instanceof Ageable ageable) {
                           if (ageable.getAge() >= 1) {
                              event.setCancelled(true);
                              Collection<ItemStack> drops = block.getDrops(item);
                              ageable.setAge(1);
                              block.setBlockData(ageable, false);

                              for (ItemStack d : drops) {
                                 if (magnet) {
                                    MiningUtils.addToInventory(player, d);
                                 } else {
                                    player.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), d);
                                 }
                              }

                              MiningUtils.damageTool(item, 1, player);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   static {
      PLANT_MAP.put(Material.WHEAT, Material.WHEAT_SEEDS);
      PLANT_MAP.put(Material.CARROTS, Material.CARROT);
      PLANT_MAP.put(Material.POTATOES, Material.POTATO);
      PLANT_MAP.put(Material.BEETROOTS, Material.BEETROOT_SEEDS);
      PLANT_MAP.put(Material.NETHER_WART, Material.NETHER_WART);
      PLANT_MAP.put(Material.COCOA, Material.COCOA_BEANS);
   }
}
