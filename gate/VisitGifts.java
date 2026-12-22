package gate;

import gate.Gate.Session;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

final class VisitGifts {
   private static final Map<UUID, Long> nextRefresh = new HashMap<>();

   private static String timer(UUID var0, int var1) {
      return "visit-site-after." + var0 + "." + var1;
   }

   static long remaining(LandRules var0, UUID var1, int var2) {
      return var0.setting("visit.account-minutes", 30) == 0 ? 0L : Math.max(0L, var0.f.db.getLong(timer(var1, var2)) - System.currentTimeMillis());
   }

   static String marker(LandRules var0, Session var1, int var2, String var3) {
      if (!var0.g.getConfig().getBoolean("visit.show-" + var3, true) || !var0.g.getConfig().getBoolean("visit.enabled", true) || !var0.occupied(var2)) {
         return "";
      } else if (!var0.unclaimed(var1, var2)) {
         return " [오늘 수령 완료]";
      } else {
         for (Entry var4 : var0.g.live.entrySet()) {
            if (var4.getValue() == var1) {
               long var6 = remaining(var0, (UUID)var4.getKey(), var2);
               return var6 == 0L ? " [수령 가능]" : " [이 점령지 " + (var6 + 59999L) / 60000L + "분 후 가능]";
            }
         }

         return "";
      }
   }

   static ItemStack[] packed(PlayerInventory var0, ItemStack var1) {
      ItemStack[] var2 = (ItemStack[])var0.getStorageContents().clone();
      int var3 = var1.getAmount();
      int var4 = Math.min(var1.getMaxStackSize(), var0.getMaxStackSize());

      for (int var5 = 0; var5 < var2.length && var3 > 0; var5++) {
         ItemStack var6 = var2[var5];
         if (var6 != null && var1.isSimilar(var6)) {
            int var7 = Math.min(var3, Math.max(0, var4 - var6.getAmount()));
            if (var7 > 0) {
               var2[var5] = var6.asQuantity(var6.getAmount() + var7);
               var3 -= var7;
            }
         }
      }

      for (int var8 = 0; var8 < var2.length && var3 > 0; var8++) {
         if (var2[var8] == null || var2[var8].isEmpty()) {
            int var9 = Math.min(var3, var4);
            var2[var8] = var1.asQuantity(var9);
            var3 -= var9;
         }
      }

      return var3 == 0 ? var2 : null;
   }

   static void visit(LandRules var0, Player var1, Session var2, int var3) {
      YamlConfiguration var4 = var0.f.db;
      String var5 = "visit-pending." + var2.id();
      if (var4.contains(var5)) {
         deliver(var0, var1, var2);
         if (var4.contains(var5)) {
            var1.sendMessage("이전 방문 선물이 보관 중입니다. 가방 공간을 확인하세요.");
            return;
         }
      }

      if (var0.unclaimed(var2, var3)) {
         long var6 = remaining(var0, var1.getUniqueId(), var3);
         if (var6 > 0L) {
            var1.sendMessage(var0.f.name(var3) + " 방문 선물 · " + (var6 + 59999L) / 60000L + "분 후 수령 가능");
         } else {
            ItemStack var10000 = AdventureLoot.visit(var0.g.getConfig());
            int var9 = var10000.getAmount();
            Material var8 = var10000.getType();
            if (packed(var1.getInventory(), new ItemStack(var8, var9)) == null) {
               var1.sendMessage("방문 선물 전체를 담을 공간이 필요합니다.");
            } else {
               long var10 = System.currentTimeMillis();
               long var12 = var0.day(var10);
               String var14 = var4.saveToString();
               String var15 = var0.claim(var2, var3);
               int var16 = var4.getLong(var15 + ".day", -1L) == var12 ? var4.getInt(var15 + ".count") : 0;
               var4.set(var15 + ".day", var12);
               var4.set(var15 + ".count", var16 + 1);
               var4.set(timer(var1.getUniqueId(), var3), var10 + 60000L * var0.setting("visit.account-minutes", 30));
               var4.set(var5 + ".token", UUID.randomUUID().toString());
               var4.set(var5 + ".item", var8.name());
               var4.set(var5 + ".count", var9);
               var4.set(var5 + ".site", var3);
               var0.save(var14);
               nextRefresh.remove(var1.getUniqueId());
               deliver(var0, var1, var2);
               var0.g.atlas.send(var1);
            }
         }
      }
   }

   static void deliver(LandRules var0, Player var1, Session var2) {
      YamlConfiguration var3 = var0.f.db;
      String var4 = "visit-pending." + var2.id();
      String var5 = var3.getString(var4 + ".token");
      if (var5 != null) {
         String var6 = var2.data().getString("visit-receipt");
         if (!var5.equals(var6)) {
            Material var7 = Material.matchMaterial(var3.getString(var4 + ".item", ""));
            int var8 = var3.getInt(var4 + ".count");
            if (var7 == null || var8 < 1 || var8 > var7.getMaxStackSize()) {
               return;
            }

            PlayerInventory var9 = var1.getInventory();
            ItemStack[] var10 = (ItemStack[])var9.getStorageContents().clone();
            ItemStack[] var11 = packed(var9, new ItemStack(var7, var8));
            if (var11 == null) {
               return;
            }

            var9.setStorageContents(var11);
            var2.data().set("visit-receipt", var5);
            boolean var12 = false;

            try {
               CharacterState.capture(var1, var2.data());
               var12 = var0.g.persist(var2);
            } finally {
               if (!var12) {
                  var9.setStorageContents(var10);
                  var2.data().set("visit-receipt", var6);
                  CharacterState.capture(var1, var2.data());
               }
            }

            if (!var12) {
               return;
            }

            var1.sendMessage("§a" + (var3.contains(var4 + ".site") ? var0.f.name(var3.getInt(var4 + ".site")) : "이전 방문지") + " 방문 선물을 받았습니다.");
         }

         String var16 = var3.saveToString();
         var3.set(var4, null);
         var0.save(var16);
      }
   }

   static void refresh(LandRules var0) {
      long var1 = System.currentTimeMillis();
      long var3 = var0.day(var1);
      boolean var5 = var0.shownDay != var3;
      var0.shownDay = var3;
      nextRefresh.keySet().retainAll(var0.g.live.keySet());

      for (Player var6 : Bukkit.getOnlinePlayers()) {
         UUID var8 = var6.getUniqueId();
         if (var0.g.live.containsKey(var8) && (var5 || var1 >= nextRefresh.getOrDefault(var8, 0L))) {
            long var9 = Long.MAX_VALUE;
            ConfigurationSection var11 = var0.f.db.getConfigurationSection("visit-site-after." + var8);
            if (var11 != null) {
               for (String var12 : var11.getKeys(false)) {
                  long var14 = var11.getLong(var12) - var1;
                  if (var14 > 0L) {
                     var9 = Math.min(var9, var1 + 1L + (var14 - 1L) % 60000L);
                  }
               }
            }

            var0.g.atlas.send(var6);
            nextRefresh.put(var8, var9);
         }
      }
   }
}
