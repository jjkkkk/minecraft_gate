package gate;

import gate.Gate.Session;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.ShulkerBox;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

final class CaptureGifts implements Listener {
   final Frontier f;
   final NamespacedKey credit;

   CaptureGifts(Frontier var1) {
      this.f = var1;
      this.credit = new NamespacedKey(var1.g, "iron_credit");
   }

   String status(int var1) {
      long var2 = this.f.db.getLong(this.f.path(var1) + "gift-after") - System.currentTimeMillis();
      return var2 <= 0L ? "점령 상자 가능" : "상자까지 " + (var2 + 59999L) / 60000L + "분";
   }

   void capture(Player var1, Session var2, int var3) {
      if (!this.f.owns(var2, var3)) {
         YamlConfiguration var4 = this.f.db;
         String var5 = var4.saveToString();
         String var6 = this.f.path(var3);
         String var7 = var2.data().getString("guild", "");
         int var8 = this.f.army.level(var3) + (this.f.holder(var3).isEmpty() ? 0 : 1);
         this.f.g.land.end(var3);
         var4.set(var6 + "guard-level", null);
         var4.set(var6 + "recaptures", var8);
         var4.set(var6 + "epoch", this.f.army.generation(var3) + 1);
         var4.set(var6 + "defeated", null);
         var4.set(var6 + "guild", var7.isEmpty() ? null : var7);
         var4.set(var6 + "character", var7.isEmpty() ? var2.id() : null);
         var4.set(var6 + "owner-name", var7.isEmpty() ? var2.data().getString("map.display-name", var2.id()) : null);
         long var9 = System.currentTimeMillis();
         boolean var11 = var9 >= var4.getLong(var6 + "gift-after");
         if (var11) {
            var4.set(var6 + "gift-after", var9 + 60000L * Math.max(0, this.f.g.getConfig().getInt("capture-gift-minutes", 60)));
            String var12 = "gifts." + var2.id();
            List var13 = var4.getStringList(var12);
            var13.add(UUID.randomUUID() + "@" + var8);
            var4.set(var12, var13);
         }

         try {
            this.f.save();
         } catch (RuntimeException var15) {
            try {
               var4.loadFromString(var5);
            } catch (Exception var14) {
            }

            throw var15;
         }

         if (var11) {
            this.deliver(var1, var2);
         } else {
            var1.sendMessage("점령 성공 · " + this.status(var3));
         }
      }
   }

   BigInteger value(int var1) {
      return BigDecimal.valueOf((long)Math.max(1, this.f.g.getConfig().getInt("capture.base-nuggets", 45)))
         .multiply(
            BigDecimal.ONE.add(BigDecimal.valueOf(Math.max(0.0, this.f.g.getConfig().getDouble("capture.growth-percent", 20.0))).movePointLeft(2)).pow(var1)
         )
         .setScale(0, RoundingMode.HALF_UP)
         .toBigIntegerExact();
   }

   ItemStack note(BigInteger var1) {
      ItemStack var2 = new ItemStack(Material.PAPER);
      ItemMeta var3 = var2.getItemMeta();
      var3.displayName(Component.text("유적 보관증 · 철 블록 " + var1 + "개"));
      var3.lore(List.of(Component.text("우클릭하면 최대 64개씩 꺼냅니다.")));
      var3.setMaxStackSize(1);
      var3.getPersistentDataContainer().set(Starlight.ID,PersistentDataType.STRING,"charactergate:iron_credit");
      var3.getPersistentDataContainer().set(this.credit, PersistentDataType.STRING, var1.toString());
      var2.setItemMeta(var3);
      return var2;
   }

   @EventHandler
   public void redeem(PlayerInteractEvent var1) {
      if (var1.getAction().isRightClick() && var1.getHand() == EquipmentSlot.HAND && var1.hasItem()) {
         ItemStack var2 = var1.getItem();
         ItemMeta var3 = var2.getItemMeta();
         if (var3 != null) {
            if(var1.getItem().getType()!=Material.PAPER||!Starlight.id(var1.getItem()).equals("charactergate:iron_credit"))return;
            String var4 = (String)var3.getPersistentDataContainer().get(this.credit, PersistentDataType.STRING);
            if (var4 != null) {
               var1.setCancelled(true);
               if (this.f.g.live.containsKey(var1.getPlayer().getUniqueId())) {
                  BigInteger var5 = new BigInteger(var4);
                  int var6 = var5.min(BigInteger.valueOf(64L)).intValueExact();
                  PlayerInventory var7 = var1.getPlayer().getInventory();
                  ItemStack var8 = new ItemStack(Material.IRON_BLOCK, var6);
                  if (var5.equals(BigInteger.valueOf(var6))) {
                     var7.setItemInMainHand(var8);
                  } else {
                     int var9 = var7.firstEmpty();
                     if (var9 < 0) {
                        var1.getPlayer().sendMessage("철 블록을 받을 빈칸이 필요합니다.");
                     } else {
                        var7.setItemInMainHand(this.note(var5.subtract(BigInteger.valueOf(var6))));
                        var7.setItem(var9, var8);
                     }
                  }
               }
            }
         }
      }
   }

   ItemStack box(int var1) {
      ItemStack var2 = new ItemStack(Material.YELLOW_SHULKER_BOX);
      BlockStateMeta var3 = (BlockStateMeta)var2.getItemMeta();
      var3.getPersistentDataContainer().set(Starlight.ID,PersistentDataType.STRING,"charactergate:iron_box");
      ShulkerBox var4 = (ShulkerBox)var3.getBlockState();
      BigInteger[] var5 = this.value(var1).divideAndRemainder(BigInteger.valueOf(81L));
      Inventory var6 = var4.getInventory();
      BigInteger var7 = var5[0];
      int var8 = var7.min(BigInteger.valueOf(1280L)).intValueExact();

      for (int var9 = var8; var9 > 0; var9 -= 64) {
         var6.addItem(new ItemStack[]{new ItemStack(Material.IRON_BLOCK, Math.min(var9, 64))});
      }

      BigInteger var11 = var7.subtract(BigInteger.valueOf(var8));
      if (var11.signum() > 0) {
         var6.addItem(new ItemStack[]{this.note(var11)});
      }

      int var10 = var5[1].intValueExact();
      if (var10 / 9 > 0) {
         var6.addItem(new ItemStack[]{new ItemStack(Material.IRON_INGOT, var10 / 9)});
      }

      if (var10 % 9 > 0) {
         var6.addItem(new ItemStack[]{new ItemStack(Material.IRON_NUGGET, var10 % 9)});
      }

      var3.setBlockState(var4);
      var3.displayName(Component.text("점령 선물 상자 · " + (var1 + 1) + "단계"));
      var2.setItemMeta(var3);
      return var2;
   }

   void deliver(Player var1, Session var2) {
      String var3 = "gifts." + var2.id();
      List var4 = this.f.db.getStringList(var3);

      while (!var4.isEmpty()) {
         String var5 = (String)var4.getFirst();
         if (!var5.equals(var2.data().getString("capture-receipt"))) {
            int var6 = var1.getInventory().firstEmpty();
            if (var6 < 0) {
               var1.sendMessage("점령 상자 보관 중 · 빈칸을 만든 뒤 /캐릭터 보상");
               return;
            }

            Object var7 = var2.data().get("capture-receipt");
            var1.getInventory().setItem(var6, AdventureLoot.captureBox(this, Integer.parseInt(var5.split("@")[1]), var5));
            var2.data().set("capture-receipt", var5);
            CharacterState.capture(var1, var2.data());
            if (!this.f.g.persist(var2)) {
               var1.getInventory().setItem(var6, null);
               var2.data().set("capture-receipt", var7);
               CharacterState.capture(var1, var2.data());
               return;
            }

            var1.sendMessage("§6점령 선물 상자 1개를 받았습니다.");
         }

         List var9 = List.copyOf(var4);
         var4.removeFirst();
         this.f.db.set(var3, var4.isEmpty() ? null : var4);

         try {
            this.f.save();
         } catch (RuntimeException var8) {
            this.f.db.set(var3, var9);
            throw var8;
         }
      }
   }
}
