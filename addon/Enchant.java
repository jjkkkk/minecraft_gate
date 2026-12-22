package addon;

import dev.timca.customenchants.enchant.CustomEnchant;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Particle.DustOptions;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class Enchant implements Listener {
   final Map<NamespacedKey, List<Component>> descriptions = new HashMap<>();
   static final String GUIDE_LINE = "customenchants:book_guide";
   final JavaPlugin plugin;
   final NamespacedKey count;
   final NamespacedKey end;
   final NamespacedKey seen;
   final Map<UUID, Long> active = new HashMap<>();
   final Set<Inventory> watched = new HashSet<>();
   final Set<Item> dropped = new HashSet<>();
   int tick;
   static final List<Component> LORE = List.of(
      Component.text("꺼져 가는 생명에 마지막 불씨가 타오릅니다."), Component.text("치명상을 버티고 10초간 체력을 빠르게 회복합니다."), Component.text("불씨가 꺼지면 장비의 내구도는 1만 남습니다.")
   );

   Enchant(JavaPlugin var1) {
      this.plugin = var1;
      this.count = new NamespacedKey(var1, "death_checks");
      this.end = new NamespacedKey(var1, "ember_end");
      this.seen = new NamespacedKey(var1, "guide_seen");
   }

   public static void install(JavaPlugin var0) {
      Enchant var1 = new Enchant(var0);
      if (!new File(var0.getDataFolder(), "guide.yml").exists()) {
         var0.saveResource("guide.yml", false);
      }

      var1.loadDescriptions();
      var0.getConfig().options().copyDefaults(true);
      var0.saveConfig();
      var0.getServer().getPluginManager().registerEvents(var1, var0);
      var0.registerCommand("enchants", (var1x, var2) -> {
         CommandSender var4;
         if ((var4 = var1x.getSender()) instanceof Player) {
            Player var3 = (Player)var4;
            var1.guide(var3, var2);
         }
      });
      Bukkit.getScheduler().runTaskTimer(var0, var1::pulse, 1L, 5L);
   }

   static boolean chest(ItemStack var0) {
      return var0 != null && var0.getType().name().endsWith("_CHESTPLATE");
   }

   public static boolean allowed(Player var0, ItemStack var1, CustomEnchant var2) {
      if (var2 == CustomEnchant.EMBER && (var1==null||var1.getType()!=Material.SHIELD)) {
         var0.sendMessage("잔불은 방패 전용입니다.");
         return false;
      } else {
         return true;
      }
   }

   static boolean has(ItemStack var0, CustomEnchant var1) {
      return var0 != null && !var0.getType().isAir() && CustomEnchant.getLevel(var0, var1) > 0;
   }

   int prior(ItemStack var1) {
      return (Integer)var1.getItemMeta().getPersistentDataContainer().getOrDefault(this.count, PersistentDataType.INTEGER, 0);
   }

   static double chance(int var0) {
      return Math.scalb(1.0, -Math.max(0, var0 - 2));
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void death(PlayerDeathEvent var1) {
      this.active.remove(var1.getEntity().getUniqueId());
      if (!var1.getKeepInventory() && this.plugin.getConfig().getBoolean("soulbound.enabled", true)) {
         PlayerInventory var2 = var1.getEntity().getInventory();
         boolean[] var3 = new boolean[var2.getSize()];
         ListIterator var4 = var1.getDrops().listIterator();

         while (var4.hasNext()) {
            ItemStack var5 = (ItemStack)var4.next();
            if (has(var5, CustomEnchant.SOULBOUND)) {
               int var6 = this.prior(var5);
               ItemStack var7 = var5.clone();
               var7.editMeta(
                  var2x -> var2x.getPersistentDataContainer().set(this.count, PersistentDataType.INTEGER, var6 == Integer.MAX_VALUE ? var6 : var6 + 1)
               );
               int var8 = -1;

               for (int var9 = 0; var9 < var3.length; var9++) {
                  if (!var3[var9] && var5.equals(var2.getItem(var9))) {
                     var3[var9] = true;
                     var8 = var9;
                     break;
                  }
               }

               if (ThreadLocalRandom.current().nextDouble() < chance(var6)) {
                  if (var8 >= 0) {
                     var2.setItem(var8, var7.clone());
                  }

                  var4.remove();
                  var1.getItemsToKeep().add(var7);
               } else {
                  var4.set(var7);
               }
            }
         }
      }
   }

   static int max(ItemStack var0, Damageable var1) {
      return var1.hasMaxDamage() ? var1.getMaxDamage() : var0.getType().getMaxDurability();
   }

   long due(ItemStack var1) {
      return var1 != null && var1.hasItemMeta()
         ? (Long)var1.getItemMeta().getPersistentDataContainer().getOrDefault(this.end, PersistentDataType.LONG, 0L)
         : 0L;
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void hurt(EntityDamageEvent var1) {
      Entity var3;
      if ((var3 = var1.getEntity()) instanceof Player) {
         Player var2 = (Player)var3;
         if (!(var1.getFinalDamage() < var2.getHealth())
            && !this.active.containsKey(var2.getUniqueId())
            && this.plugin.getConfig().getBoolean("ember.enabled", true)) {
            var gear=var2.getInventory();
            var slot=org.bukkit.inventory.EquipmentSlot.CHEST;
            for(var hand:List.of(org.bukkit.inventory.EquipmentSlot.OFF_HAND,org.bukkit.inventory.EquipmentSlot.HAND)){
               var shield=gear.getItem(hand);
               if(shield.getType()==Material.SHIELD&&has(shield,CustomEnchant.EMBER)&&due(shield)<=0L
                     &&shield.getItemMeta() instanceof Damageable d&&max(shield,d)-d.getDamage()>1){slot=hand;break;}
            }
            ItemStack var4=gear.getItem(slot);
            if ((chest(var4)||var4.getType()==Material.SHIELD) && has(var4, CustomEnchant.EMBER) && this.due(var4) <= 0L) {
               Damageable var5 = (Damageable)var4.getItemMeta();
               if (max(var4, var5) - var5.getDamage() <= 1) {
                  return;
               }

               long var6 = System.currentTimeMillis() + 10000L;
               var5.getPersistentDataContainer().set(this.end, PersistentDataType.LONG, var6);
               var4.setItemMeta(var5);
               gear.setItem(slot,var4);
               var1.setCancelled(true);
               var2.setHealth(1.0);
               this.active.put(var2.getUniqueId(), var6);
               var2.getWorld().playSound(var2.getLocation(), "minecraft:block.note_block.basedrum", 1.0F, 0.6F);
               return;
            }

            return;
         }
      }
   }

   boolean settle(ItemStack var1, long var2) {
      long var4 = this.due(var1);
      if (var4 != 0L && var4 <= var2) {
         Damageable var6 = (Damageable)var1.getItemMeta();
         var6.setDamage(Math.max(0, max(var1, var6) - 1));
         var6.getPersistentDataContainer().remove(this.end);
         var1.setItemMeta(var6);
         return true;
      } else {
         return false;
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   void loadDescriptions() {
      YamlConfiguration var1 = YamlConfiguration.loadConfiguration(new File(this.plugin.getDataFolder(), "guide.yml"));

      try {
         Throwable var2 = null;
         Object var3 = null;

         try {
            InputStream var4 = this.plugin.getResource("guide.yml");

            try {
               if (var4 != null) {
                  var1.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(var4, StandardCharsets.UTF_8)));
               }
            } finally {
               if (var4 != null) {
                  var4.close();
               }
            }
         } catch (Throwable var21) {
            if (var2 == null) {
               var2 = var21;
            } else if (var2 != var21) {
               var2.addSuppressed(var21);
            }

            throw var21;
         }
      } catch (IOException var22) {
         this.plugin.getLogger().warning("기본 마법부여 설명 읽기 실패");
      }

      for (Enchantment var23 : Registry.ENCHANTMENT) {
         NamespacedKey var25 = var23.getKey();
         String var5 = var25.getNamespace();
         String var6 = !var5.equals("minecraft") && !var5.equals("customenchants") ? var25.toString() : var25.getKey();
         String var7 = var1.getString(var6);
         if("ember".equals(var6)&&var7!=null)var7=var7.replace("가슴보호구 전용","방패 전용");
         if (var7 != null && !var7.isBlank()) {
            ArrayList var8 = new ArrayList();
            StringBuilder var9 = new StringBuilder();

            String[] var13;
            for (String var10 : var13 = var7.strip().split("\\s+")) {
               if (var9.length() > 0 && var9.length() + var10.length() > 30) {
                  var8.add(this.guideLine(var9.toString()));
                  var9.setLength(0);
               }

               if (var9.length() > 0) {
                  var9.append(' ');
               }

               var9.append(var10);
            }

            if (!var9.isEmpty()) {
               var8.add(this.guideLine(var9.toString()));
            }

            this.descriptions.put(var25, List.copyOf(var8));
         }
      }
   }

   Component guideLine(String var1) {
      return ((TextComponent)Component.text("  " + var1, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)).insertion("customenchants:book_guide");
   }

   boolean describeBook(ItemStack var1, EnchantmentStorageMeta var2) {
      List var3 = var2.lore();
      ArrayList<Component> var4 = var3 == null ? new ArrayList() : new ArrayList(var3);
      var4.removeIf(var0 -> "customenchants:book_guide".equals(var0.insertion()) || LORE.contains(var0));

      boolean grouped=var2.getStoredEnchants().size()>1 && var2.getStoredEnchants().keySet().stream().allMatch(e->descriptions.containsKey(e.getKey()));
      var flag=org.bukkit.inventory.ItemFlag.HIDE_STORED_ENCHANTS;
      var marker=new NamespacedKey(plugin,"grouped_book");
      var pdc=var2.getPersistentDataContainer();
      boolean changed=false;
      if(grouped&&!var2.hasItemFlag(flag)){
         var2.addItemFlags(flag);pdc.set(marker,PersistentDataType.BYTE,(byte)1);changed=true;
      }else if(!grouped&&pdc.has(marker)){
         var2.removeItemFlags(flag);pdc.remove(marker);changed=true;
      }
      for (Entry var5 : var2.getStoredEnchants()
         .entrySet()
         .stream()
         .sorted(Comparator.comparing(var0 -> ((Enchantment)var0.getKey()).getKey().toString()))
         .toList()) {
         Enchantment var7 = (Enchantment)var5.getKey();
         List var8 = this.descriptions.get(var7.getKey());
         if (var8 != null) {
            if(grouped||var2.hasItemFlag(flag))var4.add(
               ((TextComponent)((TextComponent)Component.empty().append(var7.displayName((Integer)var5.getValue()))).insertion("customenchants:book_guide"))
                  .decoration(TextDecoration.ITALIC, false)
            );
            var4.addAll(var8);
         }
      }

      if (changed || !var4.equals(var3) && (var3 != null || !var4.isEmpty())) {
         var2.lore(var4.isEmpty() ? null : var4);
         var1.setItemMeta(var2);
         return true;
      } else {
         return false;
      }
   }

   boolean describe(ItemStack var1) {
      if (var1 != null && (chest(var1) || var1.getType()==Material.SHIELD || var1.getType() == Material.ENCHANTED_BOOK) && var1.hasItemMeta()) {
         ItemMeta var2 = var1.getItemMeta();
         if (var2 instanceof EnchantmentStorageMeta var3) {
            return this.describeBook(var1, var3);
         } else {
            Enchantment var4 = CustomEnchant.EMBER.getEnchantment();
            if (var4 == null) {
               return false;
            } else {
               boolean var5 = var2 instanceof EnchantmentStorageMeta var6 ? var6.hasStoredEnchant(var4) : var2.hasEnchant(var4);
               List var7 = var2.lore();
               if (var5 && var7 != null && var7.containsAll(LORE)) {
                  return false;
               } else if (var5 || var7 != null && var7.contains(LORE.getFirst())) {
                  ArrayList var8 = var7 == null ? new ArrayList() : new ArrayList(var7);
                  var8.removeAll(LORE);
                  if (var5) {
                     var8.addAll(LORE);
                  }

                  var2.lore(var8.isEmpty() ? null : var8);
                  var1.setItemMeta(var2);
                  return true;
               } else {
                  return false;
               }
            }
         }
      } else {
         return false;
      }
   }

   boolean sweep(Inventory var1, long var2) {
      boolean var4 = false;

      for (int var5 = 0; var5 < var1.getSize(); var5++) {
         ItemStack var6 = var1.getItem(var5);
         boolean var7 = this.settle(var6, var2);
         if (!this.describe(var6) && !var7) {
            if (this.due(var6) > 0L) {
               var4 = true;
            }
         } else {
            var1.setItem(var5, var6);
         }
      }

      return var4;
   }

   @EventHandler
   public void wear(PlayerItemDamageEvent var1) {
      if (this.due(var1.getItem()) > System.currentTimeMillis()) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void touch(InventoryClickEvent var1) {
      if (this.due(var1.getCursor()) > 0L
         || this.due(var1.getCurrentItem()) > 0L
         || var1.getHotbarButton() >= 0 && this.due(var1.getWhoClicked().getInventory().getItem(var1.getHotbarButton())) > 0L) {
         this.watched.add(var1.getView().getTopInventory());
      }
   }

   @EventHandler
   public void drag(InventoryDragEvent var1) {
      if (this.due(var1.getOldCursor()) > 0L) {
         this.watched.add(var1.getView().getTopInventory());
      }
   }

   @EventHandler
   public void hopper(InventoryMoveItemEvent var1) {
      if (this.due(var1.getItem()) > 0L) {
         this.watched.add(var1.getDestination());
      }
   }

   @EventHandler
   public void open(InventoryOpenEvent var1) {
      this.sweep(var1.getInventory(), System.currentTimeMillis());
   }

   @EventHandler
   public void spawn(ItemSpawnEvent var1) {
      ItemStack var2 = var1.getEntity().getItemStack();
      if (this.describe(var2)) {
         var1.getEntity().setItemStack(var2);
      }

      if (this.due(var2) > 0L) {
         this.dropped.add(var1.getEntity());
      }
   }

   @EventHandler
   public void quit(PlayerQuitEvent var1) {
      this.active.remove(var1.getPlayer().getUniqueId());
   }

   @EventHandler
   public void switchMode(PlayerGameModeChangeEvent var1) {
      if (var1.getNewGameMode() == GameMode.SPECTATOR) {
         this.active.remove(var1.getPlayer().getUniqueId());
      }
   }

   void pulse() {
      long var1 = System.currentTimeMillis();
      this.tick++;

      for (Player var3 : Bukkit.getOnlinePlayers()) {
         Long var5 = this.active.get(var3.getUniqueId());
         if (var5 != null) {
            if (var1 >= var5 || var3.isDead()) {
               this.active.remove(var3.getUniqueId());
               var3.playSound(var3.getLocation(), "minecraft:block.note_block.basedrum", 1.0F, 0.5F);
            } else if (this.tick % 2 == 0) {
               var3.setHealth(
                  Math.min(
                     var3.getAttribute(Attribute.MAX_HEALTH).getValue(),
                     var3.getHealth() + Math.max(0.0, this.plugin.getConfig().getDouble("ember.heal-per-pulse", 4.0))
                  )
               );
               var3.getWorld().spawnParticle(Particle.DUST, var3.getLocation().add(0.0, 1.0, 0.0), 24, 0.45, 0.55, 0.45, new DustOptions(Color.RED, 1.4F));
               var3.playSound(var3.getLocation(), "minecraft:entity.warden.heartbeat", 0.6F, 1.4F);
               var3.sendActionBar(Component.text("잔불 · " + (var5 - var1 + 999L) / 1000L + "초"));
            }
         }

         if (var5 != null || this.tick % 4 == 0) {
            this.sweep(var3.getInventory(), var1);
            ItemStack var6 = var3.getItemOnCursor();
            if (this.settle(var6, var1) | this.describe(var6)) {
               var3.setItemOnCursor(var6);
            }
         }
      }

      this.watched.removeIf(var3x -> !this.sweep(var3x, var1));
      this.dropped.removeIf(var3x -> {
         if (!var3x.isValid()) {
            return true;
         } else {
            ItemStack var4 = var3x.getItemStack();
            if (this.settle(var4, var1)) {
               var3x.setItemStack(var4);
               return true;
            } else {
               return this.due(var4) == 0L;
            }
         }
      });
   }

   @EventHandler(ignoreCancelled = true)
   public void alias(PlayerCommandPreprocessEvent var1) {
      String[] var2 = var1.getMessage().split(" +");
      if (var2[0].equals("/인챈트")) {
         var1.setCancelled(true);
         this.guide(var1.getPlayer(), Arrays.copyOfRange(var2, 1, var2.length));
      }
   }

   @EventHandler
   public void join(PlayerJoinEvent var1) {
      Player var2 = var1.getPlayer();
      if (!var2.getPersistentDataContainer().has(this.seen)) {
         var2.getPersistentDataContainer().set(this.seen, PersistentDataType.BYTE, (byte)1);
         var2.sendMessage(Component.text("[인챈트 도감 열기]").clickEvent(ClickEvent.runCommand("/enchants")));
      }
   }

   void guide(Player var1, String[] var2) {
      String var3 = var2.length == 0 ? "" : var2[0];
      ArrayList var4 = new ArrayList();
      ItemStack var5 = var1.getInventory().getItemInMainHand();
      ItemMeta var8;
      Map var10000;
      if ((var8 = var5.getItemMeta()) instanceof EnchantmentStorageMeta) {
         EnchantmentStorageMeta var7 = (EnchantmentStorageMeta)var8;
         var10000 = var7.getStoredEnchants();
      } else {
         var10000 = var5.getEnchantments();
      }

      Map<Enchantment,Integer> var6 = var10000;
      if (var3.isEmpty()) {
         TextComponent var9 = Component.text("인챈트 도감\n\n");

         for (String var10 : List.of("손", "기본", "커스텀", "무기", "도구", "갑옷", "낚싯대", "전체")) {
            var9 = (TextComponent)var9.append(Component.text("▸ " + var10 + "\n").clickEvent(ClickEvent.runCommand("/enchants " + var10)));
         }

         var4.add(var9);
      } else {
         YamlConfiguration var19 = YamlConfiguration.loadConfiguration(new File(this.plugin.getDataFolder(), "guide.yml"));

         for (Enchantment var20 : Registry.ENCHANTMENT) {
            String var12;
            String var13;
            boolean var22;
            label100: {
               var12 = var20.getKey().getNamespace();
               var13 = var20.getKey().getKey();
               switch (var3.hashCode()) {
                  case 49552:
                     if (var3.equals("손")) {
                        var22 = var6.containsKey(var20);
                        break label100;
                     }
                     break;
                  case 1416262:
                     if (var3.equals("갑옷")) {
                        var22 = this.fits(var20, "DIAMOND_CHESTPLATE", "DIAMOND_HELMET", "DIAMOND_BOOTS", "DIAMOND_LEGGINGS");
                        break label100;
                     }
                     break;
                  case 1430728:
                     if (var3.equals("기본")) {
                        var22 = var12.equals("minecraft");
                        break label100;
                     }
                     break;
                  case 1471016:
                     if (var3.equals("도구")) {
                        var22 = this.fits(var20, "DIAMOND_PICKAXE", "DIAMOND_HOE", "DIAMOND_SHOVEL", "DIAMOND_AXE");
                        break label100;
                     }
                     break;
                  case 1530236:
                     if (var3.equals("무기")) {
                        var22 = this.fits(var20, "DIAMOND_SWORD", "BOW", "TRIDENT", "MACE", "DIAMOND_SPEAR", "CROSSBOW");
                        break label100;
                     }
                     break;
                  case 45039627:
                     if (var3.equals("낚싯대")) {
                        var22 = this.fits(var20, "FISHING_ROD");
                        break label100;
                     }
                     break;
                  case 52496640:
                     if (var3.equals("커스텀")) {
                        var22 = !var12.equals("minecraft");
                        break label100;
                     }
               }

               var22 = true;
            }

            boolean var14 = var22;
            if (var14) {
               String var15 = var19.getString(
                  !var12.equals("minecraft") && !var12.equals("customenchants") ? var20.getKey().toString() : var13, "운영자가 guide.yml에 추가할 수 있습니다."
               );
               if (var13.equals("soulbound") && var3.equals("손") && var5.getType() != Material.ENCHANTED_BOOK) {
                  var15 = var15 + "\n판정 " + this.prior(var5) + "회 · 다음 " + new DecimalFormat("0.####").format(100.0 * chance(this.prior(var5))) + "%";
               }

               if (var13.equals("veinminer")) {
                  var15 = var15 + " 최대 " + this.plugin.getConfig().getInt("veinminer.max-vein-size", 64) + "개.";
               }

               if (var13.equals("lumberjack")) {
                  var15 = var15 + " 최대 " + this.plugin.getConfig().getInt("lumberjack.max-tree-size", 256) + "개.";
               }

               if (var13.equals("ember")) {
                  var15 = var15 + " 0.5초당 하트 " + this.plugin.getConfig().getDouble("ember.heal-per-pulse", 4.0) / 2.0 + "칸.";
               }

               if (var13.equals("insight")) {
                  var15 = var15
                     + " Ⅰ "
                     + this.plugin.getConfig().getDouble("insight.xp-multiplier.1", 1.5)
                     + "배 / Ⅱ "
                     + this.plugin.getConfig().getDouble("insight.xp-multiplier.2", 2.0)
                     + "배.";
               }

               String var16 = var19.getString("equipment." + var13, "등록된 장비");
               if("ember".equals(var13)){var16="방패";var15=var15.replace("가슴보호구 전용","방패 전용");}
               if (var13.equals("harpoon")) {
                  var15 = var15
                     + " 최대 "
                     + this.plugin.getConfig().getInt("harpoon.max-distance", 80)
                     + "블록. 대기 "
                     + this.plugin.getConfig().getInt("harpoon.cooldown-seconds.1", 180)
                     + "/"
                     + this.plugin.getConfig().getInt("harpoon.cooldown-seconds.2", 120)
                     + "/"
                     + this.plugin.getConfig().getInt("harpoon.cooldown-seconds.3", 60)
                     + "초.";
               }

               Component var17 = var20.displayName(var6.getOrDefault(var20, 1))
                  .append(Component.text("\n" + var16 + " · 최대 " + var20.getMaxLevel() + "레벨\n\n"));

               for (int var18 = 0; var18 < var15.length(); var18 += 78) {
                  var4.add(var17.append(Component.text(var15.substring(var18, Math.min(var18 + 78, var15.length())))));
               }
            }
         }
      }

      if (var4.isEmpty()) {
         var4.add(Component.text("해당 인챈트가 없습니다."));
      }

      var1.openBook(Book.book(Component.text("인챈트 도감"), Component.text("서버"), var4));
   }

   boolean fits(Enchantment var1, String... var2) {
      for (String var3 : var2) {
         Material var7 = Material.matchMaterial(var3);
         if (var7 != null && var1.canEnchantItem(new ItemStack(var7))) {
            return true;
         }
      }

      return false;
   }
}
