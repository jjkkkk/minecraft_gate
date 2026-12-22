package gate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Material;
import org.bukkit.block.ShulkerBox;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;

final class AdventureLoot {
   static List<gate.AdventureLoot.Entry> entries(FileConfiguration var0, String var1) {
      LinkedHashMap var2 = new LinkedHashMap();

      for (Map var4 : var0.getMapList(var1)) {
         if (var4.get("item") instanceof String var5 && var4.get("min") instanceof Integer var6 && var4.get("max") instanceof Integer var7) {
            Material var11 = Material.matchMaterial(var5.trim().toUpperCase(Locale.ROOT));
            if (var11 != null && var11.isItem() && !var11.isAir() && var6 >= 1 && var7 >= var6 && var7 <= var11.getMaxStackSize()) {
               var2.put(var11, new gate.AdventureLoot.Entry(var11, var6, var7));
            }
         }
      }

      return new ArrayList<>(var2.values());
   }

   static ItemStack visit(FileConfiguration var0) {
      List var1 = entries(var0, "visit.loot");
      ThreadLocalRandom var2 = ThreadLocalRandom.current();
      if (!var1.isEmpty()) {
         return ((gate.AdventureLoot.Entry)var1.get(var2.nextInt(var1.size()))).roll(var2);
      } else {
         Material var3 = Material.matchMaterial(var0.getString("visit.item", "EMERALD"));
         if (var3 == null || !var3.isItem() || var3.isAir()) {
            var3 = Material.EMERALD;
         }

         return new ItemStack(var3, Math.clamp((long)var0.getInt("visit.count", 1), 1, var3.getMaxStackSize()));
      }
   }

   static ItemStack captureBox(CaptureGifts var0, int var1, String var2) {
      ItemStack var3 = var0.box(var1);
      BlockStateMeta var4 = (BlockStateMeta)var3.getItemMeta();
      ShulkerBox var5 = (ShulkerBox)var4.getBlockState();
      capture(var0.f.g.getConfig(), var5.getInventory(), var2);
      var4.setBlockState(var5);
      var3.setItemMeta(var4);
      return var3;
   }

   static void capture(FileConfiguration var0, Inventory var1, String var2) {
      List var3 = entries(var0, "capture.loot");
      Random var4 = new Random(UUID.nameUUIDFromBytes(var2.getBytes(StandardCharsets.UTF_8)).getMostSignificantBits());
      Collections.shuffle(var3, var4);
      int var5 = Math.min(4, var3.size());
      int var6 = Math.clamp((long)var0.getInt("capture.min-types", 1), 0, var5);
      int var7 = Math.clamp((long)var0.getInt("capture.max-types", 3), var6, var5);
      int var8 = var6 + var4.nextInt(var7 - var6 + 1);

      for (int var9 = 0; var9 < var8; var9++) {
         int var10 = var1.firstEmpty();
         if (var10 < 0) {
            break;
         }

         var1.setItem(var10, ((gate.AdventureLoot.Entry)var3.get(var9)).roll(var4));
      }
   }

   record Entry(Material item, int min, int max) {
      ItemStack roll(Random var1) {
         return new ItemStack(this.item, this.min + var1.nextInt(this.max - this.min + 1));
      }
   }
}
