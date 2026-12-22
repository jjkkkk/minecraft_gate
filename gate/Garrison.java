package gate;

import gate.Gate.Session;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Husk;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Spider;
import org.bukkit.entity.Vindicator;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

final class Garrison {
   final Frontier f;
   final NamespacedKey slot;
   final NamespacedKey epoch;

   Garrison(Frontier var1) {
      this.f = var1;
      this.slot = new NamespacedKey(var1.g, "guard_slot");
      this.epoch = new NamespacedKey(var1.g, "guard_epoch");
   }

   int level(int var1) {
      return this.f.db.getInt(this.f.path(var1) + "recaptures");
   }

   int defense(int var1) {
      return this.f.db.getInt(this.f.path(var1) + "guard-level", this.level(var1) + (this.f.holder(var1).isEmpty() ? 0 : 1));
   }

   int size(int var1) {
      return Math.min(Math.max(1, Math.min(32, this.f.g.getConfig().getInt("guards.maximum", 6))), 1 + (var1 + 1) / 2);
   }

   double hp(int var1) {
      return Math.max(1.0, this.f.g.getConfig().getDouble("guards.base-health", 20.0))
         * Math.pow(1.0 + Math.max(0.0, this.f.g.getConfig().getDouble("guards.growth-percent", 50.0)) / 100.0, var1)
         / this.size(var1);
   }

   int generation(int var1) {
      return this.f.db.getInt(this.f.path(var1) + "epoch");
   }

   int read(Mob var1, NamespacedKey var2) {
      return (Integer)var1.getPersistentDataContainer().getOrDefault(var2, PersistentDataType.INTEGER, 0);
   }

   void tick(int var1) {
      Location var2 = this.f.altar(var1);
      int var3 = this.defense(var1);
      int var4 = this.size(var3);
      int var5 = this.generation(var1);
      Mob[] var6 = new Mob[var4];
      List var7 = this.f.db.getIntegerList(this.f.path(var1) + "defeated");

      for (Entity var8 : var2.getWorld().getNearbyEntities(var2, 32.0, 24.0, 32.0)) {
         if (var8 instanceof Mob var10 && this.f.tagged(var10) == var1) {
            int var11 = this.read(var10, this.slot);
            if (var10.getPersistentDataContainer().has(this.epoch, PersistentDataType.INTEGER)
               && var11 >= 0
               && var11 < var4
               && this.read(var10, this.epoch) == var5
               && !var7.contains(var11)
               && var6[var11] == null) {
               var6[var11] = var10;
            } else {
               var10.remove();
            }
         }
      }

      Player var24 = null;
      double var25 = Double.MAX_VALUE;

      for (Player var26 : var2.getWorld().getPlayers()) {
         if (this.f.enemy(var26, var1)) {
            double var13 = var2.distanceSquared(var26.getLocation());
            if (var13 < var25) {
               var25 = var13;
               var24 = var26;
            }
         }
      }

      long var27 = System.currentTimeMillis();
      long var28 = this.f.healAfter.getOrDefault(var1, var27);
      int var15 = var28 > var27 ? 0 : (int)Math.min(10L, 1L + (var27 - var28) / 1000L);
      if (var24 == null && var15 > 0) {
         this.f.healAfter.put(var1, var27 + 1000L);
      }

      if (var24 != null) {
         if (!var24.getUniqueId().equals(this.f.fighting.put(var1, var24.getUniqueId()))) {
            var24.sendMessage("§6" + this.f.status((Session)this.f.g.live.get(var24.getUniqueId()), var1));
         }

         this.f.healAfter.put(var1, System.currentTimeMillis() + 8000L);
      } else {
         UUID var16 = (UUID)this.f.fighting.remove(var1);
         if (var16 != null) {
            Player var17 = Bukkit.getPlayer(var16);
            if (var17 != null) {
               var17.sendMessage("8초 후 수비대가 회복을 시작합니다.");
            }
         }
      }

      int var29 = var24 == null ? 0 : this.f.pulses.merge(var1, 1, Integer::sum) % 8;
      Mob var30 = null;
      ArrayList var18 = new ArrayList();
      Map var19 = Map.of("HUSK", Husk.class, "ZOMBIE", Zombie.class, "SPIDER", Spider.class, "VINDICATOR", Vindicator.class);

      for (String var20 : this.f.g.getConfig().getStringList("guards.types")) {
         if (var19.containsKey(var20)) {
            var18.add((Class)var19.get(var20));
         }
      }

      if (var18.isEmpty()) {
         var18.add(Husk.class);
      }

      for (int var31 = 0; var31 < var4; var31++) {
         if (!var7.contains(var31)) {
            Mob var32 = var6[var31];
            if (var32 == null) {
               int var22 = var31;
               Class<? extends Mob> var23 = (Class)var18.get(var3 == 0 ? 0 : Math.floorMod(var1 + var3 + var31, var18.size()));
               var32 = (Mob)var2.getWorld().spawn(var2.clone().add(Math.cos(var31 * 2.4), 0.0, Math.sin(var31 * 2.4)), var23, var5x -> {
                  if (var5x instanceof Zombie var6x) {
                     var6x.setAdult();
                  }

                  var5x.setRemoveWhenFarAway(false);
                  var5x.setCanPickupItems(false);
                  var5x.getPersistentDataContainer().set(this.f.mark, PersistentDataType.INTEGER, var1);
                  var5x.getPersistentDataContainer().set(this.slot, PersistentDataType.INTEGER, var22);
                  var5x.getPersistentDataContainer().set(this.epoch, PersistentDataType.INTEGER, var5);
                  double var7x = Math.min(1000.0, this.hp(var3));
                  var5x.getAttribute(Attribute.MAX_HEALTH).setBaseValue(var7x);
                  var5x.setHealth(var7x);
                  if (var5x instanceof Zombie) {
                     var5x.getEquipment().setHelmet(new ItemStack(Material.CHAINMAIL_HELMET));
                     var5x.getEquipment().setHelmetDropChance(0.0F);
                  }
               });
            }

            if (var30 == null) {
               var30 = var32;
            }

            var32.setCustomName((this.f.holder(var1).isEmpty() ? "유적 수호자" : this.f.holder(var1) + " 수비대") + " · " + (var3 + 1) + "단계");
            var32.setCustomNameVisible(true);
            if (!this.f.inside(var32.getLocation(), var1, 16.0) || var32.isInsideVehicle()) {
               var32.leaveVehicle();
               var32.teleport(var2);
            }

            if (var32.getTarget() != var24) {
               var32.setTarget(var24);
            }

            if (var15 > 0 && var32.getHealth() < var32.getMaxHealth()) {
               var32.setHealth(Math.min(var32.getMaxHealth(), var32.getHealth() + var32.getMaxHealth() * 0.1 * var15));
            }
         }
      }

      if (var24 != null && var30 != null) {
         if (var29 == 6) {
            var24.sendActionBar("§6돌바닥이 울립니다. 수비대에서 떨어지세요!");
         }

         if (var29 == 0 && var24.getLocation().distanceSquared(var30.getLocation()) <= 49.0) {
            var24.damage(3.0, var30);
         }
      }
   }

   boolean last(int var1, Mob var2) {
      if (this.read(var2, this.epoch) != this.generation(var1)) {
         return false;
      } else {
         List var3 = this.f.db.getIntegerList(this.f.path(var1) + "defeated");
         int var4 = this.read(var2, this.slot);
         if (var3.contains(var4)) {
            return false;
         } else if (var3.size() + 1 >= this.size(this.defense(var1))) {
            return true;
         } else {
            var3.add(var4);
            this.f.db.set(this.f.path(var1) + "defeated", var3);
            this.f.save();
            return false;
         }
      }
   }
}
