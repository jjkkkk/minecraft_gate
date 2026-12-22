package gate;

import gate.Gate.Session;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.EntityEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Particle.DustOptions;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

final class Reward implements Listener {
   final Gate g;
   final Map<UUID, Inventory> reels = new HashMap<>();
   final Map<UUID, Long> airborne = new HashMap<>();
   static final List<String> blanks = List.of("creeper", "jump", "door", "home", "totem", "anvil", "eyes", "again", "floor", "fox", "warden", "chicken");
   static final List<String> labels = List.of(
      "크리퍼 몰래카메라", "인간 폭죽", "누가 문 두드렸어?", "가짜 귀환", "토템 체험판", "모루 배송", "뒤돌아보지 마", "두 번째 뽑기", "발밑 조심", "내 책 어디 갔어?", "워든의 오판", "닭 한 마리"
   );
   static final List<Material> gear = List.of(
      Material.DIAMOND_SWORD,
      Material.DIAMOND_PICKAXE,
      Material.DIAMOND_AXE,
      Material.DIAMOND_SHOVEL,
      Material.DIAMOND_HOE,
      Material.DIAMOND_HELMET,
      Material.DIAMOND_CHESTPLATE,
      Material.DIAMOND_LEGGINGS,
      Material.DIAMOND_BOOTS
   );

   Reward(Gate var1) {
      this.g = var1;
      Bukkit.getScheduler().runTaskTimer(var1, this::land, 1L, 1L);
   }

   static String time(long var0) {
      return Instant.ofEpochMilli(var0).atZone(ZoneId.of("Asia/Seoul")).format(DateTimeFormatter.ofPattern("MM-dd HH:mm"));
   }

   static boolean customEnabled() {
      Plugin var0 = Bukkit.getPluginManager().getPlugin("CustomEnchants");
      return var0 != null && var0.isEnabled();
   }

   int level(Enchantment var1) {
      if (var1.getKey().getNamespace().equals("minecraft")) {
         return var1.getMaxLevel();
      } else {
         Plugin var2 = Bukkit.getPluginManager().getPlugin("CustomEnchants");
         return var2 != null && var2.isEnabled() && var2.getConfig().getBoolean(var1.getKey().getKey() + ".enabled", true)
            ? Math.min(var1.getMaxLevel(), var2.getConfig().getInt(var1.getKey().getKey() + ".max-level", var1.getMaxLevel()))
            : 0;
      }
   }

   String token(Enchantment var1, boolean var2) {
      int var3 = this.g.getConfig().getInt(var2 ? "reward.gear-level-cap" : "reward.book-level-cap", 0);
      return var1.getKey() + "@" + (var3 > 0 ? Math.min(var3, this.level(var1)) : this.level(var1));
   }

   double weight(Enchantment var1) {
      double var2 = this.g.getConfig().getDouble("reward.weights." + var1.getKey().getKey(), 1.0);
      return Double.isFinite(var2) && var2 > 0.0 ? var2 : 0.0;
   }

   String chooseBook(String var1) {
      ArrayList var2 = new ArrayList();

      for (Enchantment var3 : Registry.ENCHANTMENT) {
         if (var3.getKey().getNamespace().equals(var1) && this.level(var3) > 0 && this.weight(var3) > 0.0) {
            var2.add(var3);
         }
      }

      this.weightedOrder(var2);
      return var2.isEmpty() ? null : this.token((Enchantment)var2.getFirst(), false);
   }

   static boolean compatible(Enchantment var0, Enchantment var1) {
      return !var0.equals(var1) && !var0.conflictsWith(var1) && !var1.conflictsWith(var0);
   }

   void weightedOrder(List<Enchantment> var1) {
      HashMap<Enchantment,Double> var2 = new HashMap();

      for (Enchantment var3 : var1) {
         var2.put(var3, Math.log(-Math.log(1.0 - ThreadLocalRandom.current().nextDouble())) - Math.log(this.weight(var3)));
      }

      var1.sort(Comparator.comparingDouble(var2::get));
   }

   String gearToken() {
      var ember=Registry.ENCHANTMENT.get(new NamespacedKey("customenchants","ember"));
      if(ember!=null&&weight(ember)>0&&ThreadLocalRandom.current().nextInt(gear.size()+1)==0)return "ember_shield";
      ArrayList<Material> var1 = new ArrayList<>(gear);
      Collections.shuffle(var1);

      for (Material var2 : var1) {
         ItemStack var4 = new ItemStack(var2);
         ArrayList<Enchantment> var5 = new ArrayList();
         ArrayList<Enchantment> var6 = new ArrayList();

         for (Enchantment var7 : Registry.ENCHANTMENT) {
            if (!(this.weight(var7) <= 0.0) && this.level(var7) > 0 && var7.canEnchantItem(var4)) {
               NamespacedKey var9 = var7.getKey();
               if (var9.getNamespace().equals("minecraft") && !var9.getKey().contains("curse")) {
                  var5.add(var7);
               } else if (var9.getNamespace().equals("customenchants") && this.g.getConfig().getDouble("reward.weights." + var9.getKey(), 1.0) > 0.0) {
                  var6.add(var7);
               }
            }
         }

         this.weightedOrder(var5);
         this.weightedOrder(var6);

         for (Enchantment var13 : var6) {
            for (Enchantment var15 : var5) {
               for (Enchantment var11 : var5) {
                  if (compatible(var15, var11) && compatible(var15, var13) && compatible(var11, var13)) {
                     return "gear:" + var2.name() + "|" + this.token(var15, true) + "|" + this.token(var11, true) + "|" + this.token(var13, true);
                  }
               }
            }
         }
      }

      return null;
   }

   String draw(boolean var1) {
      ThreadLocalRandom var2 = ThreadLocalRandom.current();
      String var3 = null;
      if (customEnabled()) {
         String var4 = this.chooseBook("customenchants");
         if (var4 != null) {
            if (var2.nextDouble(100.0) < this.g.getConfig().getDouble("reward.gear-percent", 50.0)) {
               var3 = this.gearToken();
            }

            if (var3 == null) {
               var3 = var4;
            }
         }
      }

      if (var3 == null) {
         var3 = this.chooseBook("minecraft");
      }

      List var5 = this.g.getConfig().getStringList("reward.blanks").stream().filter(blanks::contains).toList();
      return var3 != null && var1 && !var5.isEmpty() && var2.nextDouble(100.0) < this.g.getConfig().getDouble("reward.blank-percent", 15.0)
         ? "!" + (String)var5.get(var2.nextInt(var5.size()))
         : var3;
   }

   static ItemStack book(String var0) {
      if (var0 != null && !var0.startsWith("!") && !var0.equals("?")) {
         try {
            if (var0.equals("ember_shield")||var0.startsWith("gear:DIAMOND_CHESTPLATE|")&&var0.contains("customenchants:ember@")){
               var e=Registry.ENCHANTMENT.get(new NamespacedKey("customenchants","ember"));
               if(e==null)return null;
               var shield=new ItemStack(Material.SHIELD);shield.addEnchantment(e,1);return shield;
            }
            if (var0.startsWith("gear:")) {
               if (!customEnabled()) {
                  return null;
               } else {
                  String[] var12 = var0.substring(5).split("\\|");
                  if (var12.length != 4) {
                     return null;
                  } else {
                     Material var13 = Material.valueOf(var12[0]);
                     if (!gear.contains(var13)) {
                        return null;
                     } else {
                        ItemStack var14 = new ItemStack(var13);
                        ItemMeta var15 = var14.getItemMeta();
                        int var5 = 0;
                        int var6 = 0;
                        int var7 = 1;

                        while (var7 < var12.length) {
                           String[] var8 = var12[var7].split("@");
                           Enchantment var9 = (Enchantment)Registry.ENCHANTMENT.get(NamespacedKey.fromString(var8[0]));
                           if (var9 != null && var9.canEnchantItem(var14) && !var15.hasEnchant(var9) && !var15.hasConflictingEnchant(var9)) {
                              int var10 = Integer.parseInt(var8[1]);
                              if (var10 >= 1 && var10 <= var9.getMaxLevel() && var15.addEnchant(var9, var10, false)) {
                                 if (var9.getKey().getNamespace().equals("minecraft")) {
                                    var5++;
                                 } else if (var9.getKey().getNamespace().equals("customenchants")) {
                                    var6++;
                                 }

                                 var7++;
                                 continue;
                              }

                              return null;
                           }

                           return null;
                        }

                        if (var5 >= 2 && var6 >= 1) {
                           var14.setItemMeta(var15);
                           return var14;
                        } else {
                           return null;
                        }
                     }
                  }
               }
            } else {
               String[] var1 = var0.split("@");
               Enchantment var2 = (Enchantment)Registry.ENCHANTMENT.get(NamespacedKey.fromString(var1[0]));
               if (var2 != null && (customEnabled() || !var2.getKey().getNamespace().equals("customenchants"))) {
                  ItemStack var3 = new ItemStack(Material.ENCHANTED_BOOK);
                  EnchantmentStorageMeta var4 = (EnchantmentStorageMeta)var3.getItemMeta();
                  var4.addStoredEnchant(var2, Integer.parseInt(var1[1]), true);
                  var3.setItemMeta(var4);
                  return var3;
               } else {
                  return null;
               }
            }
         } catch (IndexOutOfBoundsException | IllegalArgumentException var11) {
            return null;
         }
      } else {
         return null;
      }
   }

   Component prizeName(ItemStack var1) {
      ItemMeta var3;
      if ((var3 = var1.getItemMeta()) instanceof EnchantmentStorageMeta) {
         EnchantmentStorageMeta var2 = (EnchantmentStorageMeta)var3;
         Entry var4 = (Entry)var2.getStoredEnchants().entrySet().iterator().next();
         return ((Enchantment)var4.getKey()).displayName((Integer)var4.getValue());
      } else {
         return Component.translatable(var1.getType().translationKey());
      }
   }

   String label(String var1) {
      if (var1.startsWith("!")) {
         return labels.get(blanks.indexOf(var1.substring(1)));
      } else {
         ItemStack var2 = book(var1);
         if (var2 == null) {
            return var1;
         } else if (var2.getType() != Material.ENCHANTED_BOOK) {
            return switch (var2.getType()) {
               case SHIELD -> "잔불 방패";
               case DIAMOND_AXE -> "다이아몬드 도끼";
               case DIAMOND_BOOTS -> "다이아몬드 부츠";
               case DIAMOND_CHESTPLATE -> "다이아몬드 흉갑";
               case DIAMOND_HELMET -> "다이아몬드 투구";
               case DIAMOND_HOE -> "다이아몬드 괭이";
               default -> var2.getType().name();
               case DIAMOND_LEGGINGS -> "다이아몬드 각반";
               case DIAMOND_PICKAXE -> "다이아몬드 곡괭이";
               case DIAMOND_SHOVEL -> "다이아몬드 삽";
               case DIAMOND_SWORD -> "다이아몬드 검";
            };
         } else {
            return PlainTextComponentSerializer.plainText().serialize(this.prizeName(var2));
         }
      }
   }

   void prepare(YamlConfiguration var1, boolean var2) {
      List var3 = var1.getStringList("reward.queue");

      int var4;
      for (var4 = var1.getInt("pending-books"); var4 > 0; var4--) {
         String var5 = this.draw(false);
         if (var5 == null) {
            break;
         }

         var3.add(var5);
      }

      var1.set("pending-books", var4);
      if (var2) {
         var3.add("?");
      }

      var1.set("reward.queue", var3);
   }

   final NamespacedKey ticketKey() {
      return new NamespacedKey(this.g, "rest_coupon");
   }

   ItemStack coupon(String var1, String var2) {
      ItemStack var3 = new ItemStack(Material.PAPER);
      ItemMeta var4 = var3.getItemMeta();
      var4.displayName(Component.text("휴식 추첨 쿠폰", NamedTextColor.GOLD));
      var4.lore(List.of(Component.text("손에 들고 우클릭하면 추첨을 시작합니다."), Component.text("받는 캐릭터 · " + var1)));
      var4.getPersistentDataContainer().set(Starlight.ID,PersistentDataType.STRING,"charactergate:rest_coupon");
      var4.getPersistentDataContainer().set(this.ticketKey(), PersistentDataType.STRING, var2);
      var3.setItemMeta(var4);
      return var3;
   }

   void deliver(Player var1, Session var2) {
      YamlConfiguration var3 = var2.data();
      if (var3.getBoolean("reward.land")) {
         this.airborne.putIfAbsent(var1.getUniqueId(), System.currentTimeMillis());
      }

      if (var3.getBoolean("reward.blast")) {
         this.blast(var1, var2, false);
      }

      this.prepare(var3, false);
      List var4 = var3.getStringList("reward.queue");
      ArrayList var5 = new ArrayList(var4);
      LinkedHashMap<Integer,String> var6 = new LinkedHashMap();
      PlayerInventory var7 = var1.getInventory();

      while (!var5.isEmpty() && var7.firstEmpty() >= 0) {
         String var8 = UUID.randomUUID().toString();
         int var9 = var7.firstEmpty();
         var7.setItem(var9, this.coupon(var2.id(), var8));
         var3.set("reward.tickets." + var8, var5.removeFirst());
         var6.put(var9, var8);
      }

      int var13 = var3.getInt("reward.torches");
      int var14 = var13 + var6.size();

      ArrayList<Integer> var10;
      for (var10 = new ArrayList(); var14 > 0 && var7.firstEmpty() >= 0; var14--) {
         int var11 = var7.firstEmpty();
         var7.setItem(var11, new ItemStack(Material.TORCH, Math.clamp((long)this.g.getConfig().getInt("reward.torch-count", 64), 1, 64)));
         var10.add(var11);
      }

      if (!var6.isEmpty() || !var10.isEmpty()) {
         var3.set("reward.torches", var14);
         var3.set("reward.queue", var5);
         CharacterState.capture(var1, var3);
         if (!this.g.persist(var2)) {
            for (int var15 : var10) {
               var7.setItem(var15, null);
            }

            var3.set("reward.torches", var13);
            var6.forEach((var2x, var3x) -> {
               var7.setItem(var2x, null);
               var3.set("reward.tickets." + var3x, null);
            });
            var3.set("reward.queue", var4);
            CharacterState.capture(var1, var3);
            var1.sendMessage("쿠폰 저장을 다시 시도하세요. /캐릭터 보상");
            return;
         }

         if (!var10.isEmpty()) {
            var1.sendMessage("횃불 " + var10.size() + "묶음 지급");
         }

         if (!var6.isEmpty()) {
            var1.sendMessage("휴식 추첨 쿠폰 " + var6.size() + "장 지급 · 손에 들고 우클릭하세요.");
         }
      }

      if (var14 > 0) {
         var1.sendMessage("횃불 보관 중 · 빈 칸을 만든 뒤 /캐릭터 보상");
      }

      if (!var5.isEmpty()) {
         var1.sendMessage("쿠폰 보관 중 · 공간을 확보한 뒤 /캐릭터 보상");
      }

      if (var3.contains("reward.active") && !this.reels.containsKey(var1.getUniqueId())) {
         var1.sendMessage("진행 중이던 추첨이 있습니다. /캐릭터 보상");
      }
   }

   @EventHandler
   public void redeem(PlayerInteractEvent var1) {
      if (var1.getAction().isRightClick() && var1.getHand() != null) {
         ItemStack var2 = var1.getItem();
         if (var2 != null && var2.getType() == Material.PAPER) {
            if(!Starlight.id(var2).equals("charactergate:rest_coupon"))return;
            String var3 = (String)var2.getPersistentDataContainer().get(this.ticketKey(), PersistentDataType.STRING);
            if (var3 != null) {
               var1.setCancelled(true);
               Player var4 = var1.getPlayer();
               Session var5 = (Session)this.g.live.get(var4.getUniqueId());
               if (var5 != null && !var4.isDead()) {
                  if (var3.matches("[a-f0-9-]{36}")) {
                     String var6 = "reward.tickets." + var3;
                     String var7 = var5.data().getString(var6);
                     if (var7 == null) {
                        var4.sendMessage("이 캐릭터가 사용할 수 있는 쿠폰이 아닙니다.");
                     } else if (var5.data().contains("reward.active")) {
                        var4.sendMessage("진행 중인 추첨을 먼저 마치세요. /캐릭터 보상");
                     } else {
                        String var8 = var7.equals("?") ? this.draw(true) : var7;
                        if (var8 == null) {
                           var4.sendMessage("추첨을 준비할 수 없습니다. 쿠폰은 보관됩니다.");
                        } else {
                           PlayerInventory var9 = var4.getInventory();
                           EquipmentSlot var10 = var1.getHand();
                           ItemStack var11 = var9.getItem(var10).clone();
                           if (var11.getAmount() == 1) {
                              var9.setItem(var10, null);
                           } else {
                              var9.setItem(var10, var11.asQuantity(var11.getAmount() - 1));
                           }

                           var5.data().set(var6, null);
                           var5.data().set("reward.active", var8);
                           CharacterState.capture(var4, var5.data());
                           if (!this.g.persist(var5)) {
                              var9.setItem(var10, var11);
                              var5.data().set(var6, var7);
                              var5.data().set("reward.active", null);
                              CharacterState.capture(var4, var5.data());
                           } else {
                              this.spin(var4, var5);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   void spin(Player var1, Session var2) {
      UUID var3 = var1.getUniqueId();
      YamlConfiguration var4 = var2.data();
      if (!this.reels.containsKey(var3) && !var1.isDead()) {
         String var5 = var4.getString("reward.active");
         if (var5 != null) {
            if (!var5.startsWith("!") && book(var5) == null) {
               String var6 = this.draw(false);
               if (var6 == null) {
                  return;
               }

               var4.set("reward.active", var6);
               if (!this.g.persist(var2)) {
                  var4.set("reward.active", var5);
                  return;
               }

               var1.sendMessage("이전 추첨 보상을 현재 환경에 맞는 보상으로 교환했습니다.");
            }

            String var13 = var4.getString("reward.active");
            if (var13.startsWith("!") || book(var13) != null && var1.getInventory().firstEmpty() >= 0) {
               Inventory var7 = Bukkit.createInventory(null, 9, Component.text("휴식 보상 · 가운데 칸"));
               this.reels.put(var3, var7);
               var1.openInventory(var7);
               ArrayList var8 = new ArrayList();

               for (int var9 = 0; var9 < 14; var9++) {
                  String var10 = this.draw(true);
                  ItemStack var11 = var10 == null ? null : book(var10);
                  var8.add(var11 == null ? new ItemStack(Material.GUNPOWDER) : var11);
               }

               int var14 = 1;

               for (int var15 = 0; var15 < 12; var15++) {
                  int var16 = var15;
                  int var12 = var14;
                  var14 += var15 < 6 ? 1 : var15 - 4;
                  Bukkit.getScheduler().runTaskLater(this.g, () -> {
                     if (this.g.live.get(var3) == var2 && this.reels.get(var3) == var7) {
                        for (int var8x = 0; var8x < 9; var8x++) {
                           var7.setItem(var8x, (ItemStack)var8.get((var8x + var16) % var8.size()));
                        }

                        var1.playSound(var1.getLocation(), "minecraft:block.note_block.hat", 0.45F, 1.1F);
                        if (var16 == 11) {
                           var7.clear();
                           var7.setItem(4, var13.startsWith("!") ? new ItemStack(Material.GUNPOWDER) : book(var13));
                        }
                     }
                  }, var12);
               }

               Bukkit.getScheduler().runTaskLater(this.g, () -> {
                  if (this.g.live.get(var3) == var2 && this.reels.get(var3) == var7) {
                     if (var1.getOpenInventory().getTopInventory() == var7) {
                        var1.closeInventory();
                     }

                     this.reels.remove(var3);
                     this.resolve(var1, var2, var13);
                  }
               }, var14 + 8);
            } else {
               var1.sendMessage("추첨 결과 보관 중 · 공간을 확보한 뒤 /캐릭터 보상");
            }
         }
      }
   }

   void resolve(Player var1, Session var2, String var3) {
      YamlConfiguration var4 = var2.data();
      if (var3.equals(var4.getString("reward.active")) && !var1.isDead()) {
         boolean var5 = var3.startsWith("!");
         int var6 = var1.getInventory().firstEmpty();
         if (!var5) {
            ItemStack var7 = book(var3);
            if (var6 < 0 || var7 == null) {
               var1.sendMessage("보상을 보관했습니다.");
               return;
            }

            var1.getInventory().setItem(var6, var7);
         }

         List var9 = var4.getStringList("reward.history");
         ArrayList var8 = new ArrayList(var9);
         var9.add(time(System.currentTimeMillis()) + " · " + (var5 ? "꽝 " : "받음 ") + this.label(var3));
         if (var9.size() > 80) {
            var9.removeFirst();
         }

         var4.set("reward.history", var9);
         var4.set("reward.active", null);
         if (var3.equals("!creeper")) {
            var4.set("reward.blast", true);
         }

         if (var3.equals("!jump")) {
            var4.set("reward.land", true);
         }

         CharacterState.capture(var1, var4);
         if (!this.g.persist(var2)) {
            var4.set("reward.active", var3);
            var4.set("reward.history", var8);
            var4.set("reward.blast", false);
            var4.set("reward.land", false);
            if (!var5) {
               var1.getInventory().setItem(var6, null);
            }

            CharacterState.capture(var1, var4);
         } else {
            var1.sendMessage((var5 ? "이번에는 꽝 · " : "당첨 · ") + this.label(var3));
            if (var5) {
               this.effect(var1, var2, var3.substring(1));
            } else {
               this.celebrate(var1, var2, var3);
            }
         }
      }
   }

   void celebrate(Player var1, Session var2, String var3) {
      ItemStack var4 = book(var3);
      if (var4 != null) {
         var1.showTitle(
            Title.title(
               Component.text("당첨!", NamedTextColor.GOLD).decorate(TextDecoration.BOLD),
               this.prizeName(var4),
               Times.times(Duration.ofMillis(180L), Duration.ofMillis(1800L), Duration.ofMillis(450L))
            )
         );
         var1.playSound(var1.getLocation(), "minecraft:entity.player.levelup", 0.68F, 1.15F);

         for (int var5 = 0; var5 < 3; var5++) {
            int var6 = var5;
            this.later(var1, var2, 1 + var5 * 6, () -> {
               Location var2x = var1.getLocation().add(0.0, 0.6 + 0.35 * var6, 0.0);
               float var3x = new float[]{1.0F, 1.26F, 1.5F}[var6];
               var1.playSound(var2x, "minecraft:block.note_block.bell", 0.55F, var3x);
               DustOptions var4x = new DustOptions(Color.fromRGB(255, 201, 55), 1.25F);

               for (int var5x = 0; var5x < 20; var5x++) {
                  double var6x = Math.PI * var5x / 10.0 + 0.2 * var6;
                  double var8 = 0.7 + 0.16 * var6;
                  var1.spawnParticle(Particle.DUST, var2x.clone().add(Math.cos(var6x) * var8, 0.0, Math.sin(var6x) * var8), 1, 0.0, 0.0, 0.0, var4x);
               }

               var1.spawnParticle(Particle.FIREWORK, var2x, 14, 0.5, 0.28, 0.5, 0.06);
            });
         }
      }
   }

   @EventHandler
   public void click(InventoryClickEvent var1) {
      if (this.reels.containsValue(var1.getView().getTopInventory())) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void drag(InventoryDragEvent var1) {
      if (this.reels.containsValue(var1.getView().getTopInventory())) {
         var1.setCancelled(true);
      }
   }

   void later(Player var1, Session var2, int var3, Runnable var4) {
      Bukkit.getScheduler().runTaskLater(this.g, () -> {
         if (this.g.live.get(var1.getUniqueId()) == var2 && !var1.isDead()) {
            var4.run();
         }
      }, var3);
   }

   void dust(Player var1, Location var2, Color var3) {
      var1.spawnParticle(Particle.DUST, var2, 18, 0.3, 0.35, 0.3, new DustOptions(var3, 1.3F));
   }

   void blast(Player var1, Session var2, boolean var3) {
      if (var2.data().getBoolean("reward.blast")) {
         if (var3) {
            var1.playSound(var1.getLocation(), "minecraft:entity.generic.explode", 0.8F, 1.0F);
            var1.spawnParticle(Particle.EXPLOSION, var1.getEyeLocation().add(var1.getLocation().getDirection()), 2);
         }

         var1.setHealth(1.0);
         var2.data().set("reward.blast", false);
         CharacterState.capture(var1, var2.data());
         this.g.persist(var2);
      }
   }

   void effect(Player var1, Session var2, String var3) {
      Vector var4 = var1.getLocation().getDirection();
      Location var5 = var1.getEyeLocation().subtract(var4);
      Location var6 = var1.getEyeLocation().add(var4.clone().multiply(1.8));
      switch (var3.hashCode()) {
         case -795021275:
            if (var3.equals("warden")) {
               var1.sendPotionEffectChange(var1, new PotionEffect(PotionEffectType.DARKNESS, 35, 0, false, false, false));

               for (int var14 = 1; var14 <= 4; var14++) {
                  int var16 = var14;
                  this.later(var1, var2, var14 * 6, () -> {
                     Location var4x = var1.getLocation();

                     for (int var5x = 0; var5x < 20; var5x++) {
                        double var6x = var5x * Math.PI / 10.0;
                        this.dust(var1, var4x.clone().add(Math.cos(var6x) * var16 * 0.45, 0.1, Math.sin(var6x) * var16 * 0.45), Color.TEAL);
                     }

                     var1.playSound(var5, var16 == 4 ? "minecraft:entity.warden.sniff" : "minecraft:entity.warden.heartbeat", 0.7F, 1.0F);
                  });
               }
            }
            break;
         case 101583:
            if (var3.equals("fox")) {
               var1.spawnParticle(Particle.ITEM, var6, 10, 0.25, 0.25, 0.25, new ItemStack(Material.ENCHANTED_BOOK));
               this.later(var1, var2, 14, () -> {
                  this.dust(var1, var6, Color.ORANGE);
                  var1.playSound(var6, "minecraft:entity.fox.ambient", 1.0F, 1.0F);
                  var1.sendActionBar(Component.text("여우가 먼저 수령했습니다."));
               });
            }
            break;
         case 3089326:
            if (var3.equals("door")) {
               int[] var11;
               for (int var13 : var11 = new int[]{1, 9, 18}) {
                  this.later(
                     var1,
                     var2,
                     var13,
                     () -> {
                        var1.playSound(
                           var5, var13 == 18 ? "minecraft:entity.zombie.break_wooden_door" : "minecraft:entity.zombie.attack_wooden_door", 0.7F, 1.0F
                        );
                        var1.spawnParticle(Particle.BLOCK, var5, 18, 0.25, 0.6, 0.25, Material.OAK_PLANKS.createBlockData());
                        if (var13 == 18) {
                           Vector var4x = new Vector(var4.getZ(), 0.0, -var4.getX());

                           for (int var5x = 0; var5x < 7; var5x++) {
                              int[] var9x;
                              for (int var6x : var9x = new int[]{-1, 1}) {
                                 var1.spawnParticle(
                                    Particle.DUST,
                                    var5.clone().add(var4x.clone().multiply(var6x * 0.4)).add(0.0, var5x * 0.24 - 0.8, 0.0),
                                    2,
                                    0.0,
                                    0.0,
                                    0.0,
                                    new DustOptions(Color.fromRGB(150, 91, 44), 1.0F)
                                 );
                              }
                           }
                        }
                     }
                  );
               }
            }
            break;
         case 3128418:
            if (var3.equals("eyes")) {
               this.dust(var1, var5, Color.PURPLE);
               var1.sendActionBar(Component.text("뒤돌아보지 마세요"));
               boolean[] var12 = new boolean[1];

               for (int var9 = 1; var9 <= 20; var9++) {
                  int var10 = var9;
                  this.later(var1, var2, var9 * 3, () -> {
                     if (!var12[0]) {
                        if (var1.getLocation().getDirection().dot(var4) < -0.4) {
                           var12[0] = true;
                           Location var6x = var1.getEyeLocation().add(var1.getLocation().getDirection());

                           double[] var11x;
                           for (double var7 : var11x = new double[]{-0.15, 0.15}) {
                              var1.spawnParticle(Particle.DUST, var6x.clone().add(var7, 0.0, 0.0), 2, 0.02, 0.01, 0.02, new DustOptions(Color.FUCHSIA, 1.0F));
                           }

                           var1.playSound(var6x, "minecraft:entity.enderman.teleport", 0.7F, 1.0F);
                        } else if (var10 == 20) {
                           var1.spawnParticle(Particle.ITEM, var6, 4, 0.1, 0.1, 0.1, new ItemStack(Material.FEATHER));
                           var1.playSound(var5, "minecraft:entity.chicken.ambient", 1.0F, 1.0F);
                        }
                     }
                  });
               }
            }
            break;
         case 3208415:
            if (var3.equals("home")) {
               var1.sendTitle("귀환 중…", "3 · 2 · 1", 2, 18, 2);
               this.later(var1, var2, 24, () -> var1.sendTitle("도착했습니다", "제자리입니다.", 1, 20, 6));
            }
            break;
         case 3273774:
            if (var3.equals("jump")) {
               this.airborne.put(var1.getUniqueId(), System.currentTimeMillis());
               var1.setVelocity(new Vector(0.0, 1.5, 0.0));
               var1.setFallDistance(0.0F);
               this.dust(var1, var1.getLocation(), Color.ORANGE);
               var1.playSound(var6, "minecraft:entity.firework_rocket.launch", 1.0F, 1.0F);
            }
            break;
         case 92746592:
            if (var3.equals("again")) {
               var1.sendTitle("한 번 더!", "◆ ◆ ◆", 1, 20, 3);
               this.later(var1, var2, 24, () -> var1.sendTitle("꽝 · 꽝 · 꽝", "", 1, 20, 5));
            }
            break;
         case 92975308:
            if (var3.equals("anvil")) {
               var1.spawnParticle(Particle.BLOCK, var6, 30, 0.2, 1.0, 0.2, Material.ANVIL.createBlockData());
               var1.playSound(var6, "minecraft:block.anvil.land", 0.8F, 1.0F);
               var1.sendActionBar(Component.text("배송 완료"));
            }
            break;
         case 97526796:
            if (var3.equals("floor")) {
               Block var8 = var1.getLocation().subtract(0.0, 1.0, 0.0).getBlock();
               var1.sendBlockDamage(var8.getLocation(), 0.9F);
               this.later(var1, var2, 14, () -> {
                  var1.sendBlockDamage(var8.getLocation(), 0.0F);
                  var1.spawnParticle(Particle.SQUID_INK, var1.getLocation(), 16, 0.3, 0.5, 0.3);
                  var1.playSound(var6, "minecraft:entity.bat.takeoff", 1.0F, 1.0F);
               });
            }
            break;
         case 110549953:
            if (var3.equals("totem")) {
               var1.sendEntityEffect(EntityEffect.TOTEM_RESURRECT, var1);
               var1.setHealth(1.0);
               var1.sendActionBar(Component.text("체험판이 종료되었습니다."));
            }
            break;
         case 746007989:
            if (var3.equals("chicken")) {
               this.dust(var1, var6, Color.RED);
               var1.playSound(var6, "minecraft:entity.lightning_bolt.thunder", 0.6F, 1.0F);
               this.later(var1, var2, 18, () -> {
                  var1.playSound(var6, "minecraft:entity.chicken.ambient", 1.0F, 1.0F);
                  var1.spawnParticle(Particle.ITEM, var6, 8, 0.2, 0.2, 0.2, new ItemStack(Material.FEATHER));
               });
            }
            break;
         case 1028669806:
            if (var3.equals("creeper")) {
               this.dust(var1, var5, Color.LIME);
               var1.playSound(var5, "minecraft:entity.creeper.primed", 1.0F, 1.0F);
               this.later(var1, var2, 22, () -> this.blast(var1, var2, true));
            }
      }
   }

   void off(UUID var1) {
      this.airborne.remove(var1);
      this.reels.remove(var1);
   }

   void land() {
      for (Entry var1 : new HashMap<>(this.airborne).entrySet()) {
         Player var3 = Bukkit.getPlayer((UUID)var1.getKey());
         if (var3 == null || this.g.live.get(var1.getKey()) == null) {
            this.off((UUID)var1.getKey());
         } else if (System.currentTimeMillis() - (Long)var1.getValue() >= 250L) {
            Material var4 = var3.getLocation().getBlock().getType();
            if (var3.isDead() || var3.isOnGround() || var3.isInWater() || var3.isInLava() || var4 == Material.COBWEB || var4 == Material.POWDER_SNOW) {
               this.landed(var3);
            }
         }
      }
   }

   void landed(Player var1) {
      this.airborne.remove(var1.getUniqueId());
      Session var2 = (Session)this.g.live.get(var1.getUniqueId());
      if (var2 != null) {
         var2.data().set("reward.land", false);
         var1.setFallDistance(0.0F);
         if (!var1.isDead()) {
            var1.setHealth(1.0);
         }

         CharacterState.capture(var1, var2.data());
         this.g.persist(var2);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void fall(EntityDamageEvent var1) {
      Entity var3;
      if (var1.getCause() == DamageCause.FALL && (var3 = var1.getEntity()) instanceof Player) {
         Player var2 = (Player)var3;
         if (this.airborne.containsKey(var2.getUniqueId())) {
            var1.setCancelled(true);
            this.landed(var2);
         }
      }
   }
}
