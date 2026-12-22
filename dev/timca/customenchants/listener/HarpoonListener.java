package dev.timca.customenchants.listener;

import dev.timca.customenchants.CustomEnchantsPlugin;
import dev.timca.customenchants.enchant.CustomEnchant;
import dev.timca.customenchants.util.Compat;
import dev.timca.customenchants.util.FoliaDispatch;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

public class HarpoonListener implements Listener {
   private static final boolean FOG = Compat.harpoonFogSupported();
   private boolean enabled;
   private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();
   private final Map<UUID, HarpoonListener.Origin> tridentOrigins = new ConcurrentHashMap<>();
   private final Set<UUID> pullingPlayers = ConcurrentHashMap.newKeySet();
   private Map<Integer, Integer> cooldownSeconds;
   private double maxDistance = 80.0;
   private static final double PULL_SPEED = 0.5;
   private static final long MAX_PULL_TICKS = 80L;
   private static final long ORIGIN_TTL_MS = 300000L;
   private static final long FALL_GRACE_TICKS = 100L;

   public HarpoonListener() {
      this.reload();
      if (FOG) {
         try {
            FoliaDispatch.runGlobalFixedRate(CustomEnchantsPlugin.getInstance(), this::stampAllHeldTridents, 40L, 20L);
         } catch (Throwable var2) {
            CustomEnchantsPlugin.getInstance()
               .getServer()
               .getScheduler()
               .runTaskTimer(CustomEnchantsPlugin.getInstance(), this::stampAllHeldTridents, 40L, 20L);
         }
      }
   }

   public void reload() {
      FileConfiguration config = CustomEnchantsPlugin.getInstance().getConfig();
      this.enabled = config.getBoolean("harpoon.enabled", true);
      this.maxDistance = config.getDouble("harpoon.max-distance", 80.0);
      this.cooldownSeconds = new ConcurrentHashMap<>();
      if (config.isConfigurationSection("harpoon.cooldown-seconds")) {
         for (String key : config.getConfigurationSection("harpoon.cooldown-seconds").getKeys(false)) {
            try {
               this.cooldownSeconds.put(Integer.parseInt(key), config.getInt("harpoon.cooldown-seconds." + key));
            } catch (NumberFormatException var5) {
            }
         }
      }

      if (!this.cooldownSeconds.containsKey(1)) {
         this.cooldownSeconds.put(1, 180);
      }

      if (!this.cooldownSeconds.containsKey(2)) {
         this.cooldownSeconds.put(2, 120);
      }

      if (!this.cooldownSeconds.containsKey(3)) {
         this.cooldownSeconds.put(3, 60);
      }
   }

   private void stampAllHeldTridents() {
      if (this.enabled && FOG) {
         for (Player p : Bukkit.getOnlinePlayers()) {
            FoliaDispatch.runAtEntityLater(CustomEnchantsPlugin.getInstance(), p, () -> this.stampPlayer(p), 0L);
         }
      }
   }

   private void stampPlayer(Player player) {
      if (this.enabled && FOG) {
         for (ItemStack it : player.getInventory().getContents()) {
            if (it != null && it.getType() == Material.TRIDENT && CustomEnchant.getLevel(it, CustomEnchant.HARPOON) >= 1) {
               ensureHarpoonCooldownGroup(it);
            }
         }
      }
   }

   public static void ensureHarpoonCooldownGroup(ItemStack item) {
      if (FOG) {
         HarpoonFog.ensure(item);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onInteract(PlayerInteractEvent event) {
      if (this.enabled && FOG) {
         Action action = event.getAction();
         if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
            ItemStack hand = event.getPlayer().getInventory().getItemInMainHand();
            if (hand.getType() == Material.TRIDENT) {
               if (CustomEnchant.getLevel(hand, CustomEnchant.HARPOON) >= 1) {
                  HarpoonFog.ensure(hand);
               }
            }
         }
      }
   }

   @EventHandler
   public void onQuit(PlayerQuitEvent event) {
      UUID uuid = event.getPlayer().getUniqueId();
      this.cooldowns.remove(uuid);
      this.pullingPlayers.remove(uuid);
   }

   @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
   public void onProjectileLaunch(ProjectileLaunchEvent event) {
      if (this.enabled) {
         if (event.getEntity() instanceof Trident trident) {
            if (trident.getShooter() instanceof Player player) {
               ItemStack item = trident.getItem();
               if (item != null) {
                  int level = CustomEnchant.getLevel(item, CustomEnchant.HARPOON);
                  if (level >= 1) {
                     ensureHarpoonCooldownGroup(item);
                     trident.setItem(item);
                     UUID pid = player.getUniqueId();
                     long now = System.currentTimeMillis();
                     this.tridentOrigins.values().removeIf(o -> now - o.created() > 300000L);
                     int cd = this.cooldownSeconds.getOrDefault(level, 10);
                     if (now - this.cooldowns.getOrDefault(pid, 0L) < cd * 1000L) {
                        event.setCancelled(true);
                        if (FOG) {
                           long remaining = (this.cooldowns.get(pid) + cd * 1000L - now) / 50L;
                           HarpoonFog.apply(player, (int)Math.max(1L, remaining));
                        }

                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0F, 0.5F);
                     } else {
                        this.tridentOrigins.put(trident.getUniqueId(), new HarpoonListener.Origin(player.getLocation(), now));
                     }
                  }
               }
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
   public void onProjectileHit(ProjectileHitEvent event) {
      if (this.enabled) {
         if (event.getEntity() instanceof Trident trident) {
            if (trident.getShooter() instanceof Player player) {
               ItemStack item = trident.getItem();
               if (item != null) {
                  int level = CustomEnchant.getLevel(item, CustomEnchant.HARPOON);
                  if (level >= 1) {
                     UUID pid = player.getUniqueId();
                     long now = System.currentTimeMillis();
                     HarpoonListener.Origin origin = this.tridentOrigins.remove(trident.getUniqueId());
                     int cd = this.cooldownSeconds.getOrDefault(level, 10);
                     if (now - this.cooldowns.getOrDefault(pid, 0L) >= cd * 1000L) {
                        Entity hitEntity = event.getHitEntity();
                        Block hitBlock = event.getHitBlock();
                        Location hitLoc = null;
                        if (hitEntity != null) {
                           hitLoc = hitEntity.getLocation();
                        } else {
                           if (hitBlock == null) {
                              return;
                           }

                           hitLoc = hitBlock.getLocation();
                        }

                        if (origin != null && origin.loc().distance(hitLoc) > this.maxDistance) {
                           player.getInventory().addItem(new ItemStack[]{item});
                           trident.remove();
                           player.sendMessage("§cToo far! Max " + (int)this.maxDistance + " blocks");
                        } else {
                           this.cooldowns.put(pid, now);
                           if (FOG) {
                              HarpoonFog.apply(player, cd * 20);
                           }

                           if (hitEntity != null && !hitEntity.equals(player)) {
                              this.pullEntityToPlayer(player, hitEntity);
                           } else if (hitBlock != null) {
                              BlockFace face = event.getHitBlockFace();
                              Location target = hitLoc.clone().add(0.5, 0.5, 0.5);
                              if (face != null) {
                                 target.add(face.getDirection().multiply(0.5));
                              }

                              this.pullPlayerToLocation(player, target);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
   public void onPlayerDamage(EntityDamageEvent event) {
      if (event.getEntity() instanceof Player player && this.pullingPlayers.contains(player.getUniqueId())) {
         DamageCause cause = event.getCause();
         if (cause == DamageCause.FALL || cause == DamageCause.FLY_INTO_WALL) {
            event.setCancelled(true);
         }
      }
   }

   private void releaseFallProtection(Player player) {
      if (Compat.cooldownKeyApi()) {
         try {
            FoliaDispatch.runAtEntityLater(CustomEnchantsPlugin.getInstance(), player, () -> this.pullingPlayers.remove(player.getUniqueId()), 100L);
            return;
         } catch (Throwable var3) {
            this.pullingPlayers.remove(player.getUniqueId());
         }
      }

      Bukkit.getScheduler().runTaskLater(CustomEnchantsPlugin.getInstance(), () -> this.pullingPlayers.remove(player.getUniqueId()), 100L);
   }

   private void pullEntityToPlayer(Player player, final Entity entity) {
      final Player[] pulledPlayer = new Player[]{null};
      if (entity instanceof Player pulled) {
         pulledPlayer[0] = pulled;
         this.pullingPlayers.add(pulled.getUniqueId());
      }

      final Location origin = player.getLocation();
      BooleanSupplier pullTask = new BooleanSupplier() {
         private long ticks = 0L;

         @Override
         public boolean getAsBoolean() {
            if (entity.isValid() && !(entity.getLocation().distance(origin) < 1.5) && ++this.ticks <= 80L) {
               Vector dir = origin.toVector().subtract(entity.getLocation().toVector());
               double dist = dir.length();
               if (dist < 1.5) {
                  if (pulledPlayer[0] != null) {
                     HarpoonListener.this.releaseFallProtection(pulledPlayer[0]);
                  }

                  return false;
               } else {
                  entity.setVelocity(dir.normalize().multiply(Math.min(dist * 0.5, 2.0)));
                  return true;
               }
            } else {
               if (pulledPlayer[0] != null) {
                  HarpoonListener.this.releaseFallProtection(pulledPlayer[0]);
               }

               return false;
            }
         }
      };
      if (Compat.cooldownKeyApi()) {
         try {
            FoliaDispatch.runAtEntityFixedRate(CustomEnchantsPlugin.getInstance(), entity, pullTask, 0L, 1L);
         } catch (Throwable var8) {
            BukkitTask[] holder = new BukkitTask[1];
            holder[0] = CustomEnchantsPlugin.getInstance().getServer().getScheduler().runTaskTimer(CustomEnchantsPlugin.getInstance(), () -> {
               if (!pullTask.getAsBoolean() && holder[0] != null) {
                  holder[0].cancel();
               }
            }, 0L, 1L);
         }
      } else {
         BukkitTask[] holder = new BukkitTask[1];
         holder[0] = CustomEnchantsPlugin.getInstance().getServer().getScheduler().runTaskTimer(CustomEnchantsPlugin.getInstance(), () -> {
            if (!pullTask.getAsBoolean() && holder[0] != null) {
               holder[0].cancel();
            }
         }, 0L, 1L);
      }

      player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_HIT, 1.0F, 1.0F);
   }

   private void pullPlayerToLocation(final Player player, final Location target) {
      UUID puid = player.getUniqueId();
      this.pullingPlayers.add(puid);
      player.getWorld().playSound(target, Sound.ITEM_TRIDENT_RIPTIDE_3, 1.0F, 1.0F);
      BooleanSupplier pullTask = new BooleanSupplier() {
         private long ticks = 0L;

         @Override
         public boolean getAsBoolean() {
            if (player.isOnline() && !(player.getLocation().distance(target) < 1.5) && ++this.ticks <= 80L) {
               Vector dir = target.toVector().subtract(player.getLocation().toVector());
               double dist = dir.length();
               if (dist < 1.5) {
                  HarpoonListener.this.releaseFallProtection(player);
                  return false;
               } else {
                  player.setVelocity(dir.normalize().multiply(Math.min(dist * 0.5, 2.0)));
                  return true;
               }
            } else {
               HarpoonListener.this.releaseFallProtection(player);
               return false;
            }
         }
      };
      if (Compat.cooldownKeyApi()) {
         try {
            FoliaDispatch.runAtEntityFixedRate(CustomEnchantsPlugin.getInstance(), player, pullTask, 0L, 1L);
         } catch (Throwable var7) {
            BukkitTask[] holder = new BukkitTask[1];
            holder[0] = CustomEnchantsPlugin.getInstance().getServer().getScheduler().runTaskTimer(CustomEnchantsPlugin.getInstance(), () -> {
               if (!pullTask.getAsBoolean() && holder[0] != null) {
                  holder[0].cancel();
               }
            }, 0L, 1L);
         }
      } else {
         BukkitTask[] holder = new BukkitTask[1];
         holder[0] = CustomEnchantsPlugin.getInstance().getServer().getScheduler().runTaskTimer(CustomEnchantsPlugin.getInstance(), () -> {
            if (!pullTask.getAsBoolean() && holder[0] != null) {
               holder[0].cancel();
            }
         }, 0L, 1L);
      }
   }

   private record Origin(Location loc, long created) {
   }
}
