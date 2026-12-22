package gate;

import gate.Gate.Session;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.TreeSet;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.scheduler.BukkitTask;

final class Waystones implements Listener {
   final Gate g;
   private final Path file;
   private final YamlConfiguration records;

   Waystones(Gate var1) throws Exception {
      this.g = var1;
      this.file = this.g.getDataFolder().toPath().resolve("waystones.yml");
      YamlConfiguration var2 = this.records = Files.exists(this.file) ? Profiles.read(this.file) : new YamlConfiguration();
      if (this.records.getInt("ownership-version") < 2) {
         this.transaction(() -> {
            ConfigurationSection var1x = this.records.getConfigurationSection("characters");
            if (var1x != null) {
               for (String var3 : var1x.getKeys(false)) {
                  String var4 = "characters." + var3;
                  this.transfer(var4, this.records.getString(var4 + ".guild", ""));
               }
            }

            this.records.set("ownership-version", 2);
         });
      }
   }

   String key(Session var1) {
      return var1.data().getString("map.key");
   }

   boolean personal(Session var1, int var2) {
      return this.records.getIntegerList("characters." + this.key(var1) + ".points").contains(var2);
   }

   boolean allowedOwner(Session var1, int var2) {
      return this.g.land.occupied(var2) && this.g.frontier.owns(var1, var2);
   }

   boolean access(Session var1, int var2) {
      if (!this.allowedOwner(var1, var2)) {
         return false;
      } else if (this.personal(var1, var2)) {
         return true;
      } else {
         String var3 = var1.data().getString("guild", "");
         return !var3.isEmpty() && this.records.getIntegerList("guilds." + var3).contains(var2);
      }
   }

   void addPoints(String var1, Collection<Integer> var2) {
      TreeSet var3 = new TreeSet(this.records.getIntegerList(var1));
      if (var3.addAll(var2)) {
         this.records.set(var1, new ArrayList(var3));
      }
   }

   void transfer(String var1, String var2) {
      if (!var2.isEmpty()) {
         List var3 = this.records.getIntegerList(var1 + ".points");
         if (!var3.isEmpty()) {
            this.addPoints("guilds." + var2, var3);
            this.addPoints(var1 + ".contributed", var3);
            this.records.set(var1 + ".points", null);
         }
      }
   }

   void sync(Session var1) {
      String var3 = var1.data().getString("guild", "");
      String var2;
      if (!var3.equals(this.records.getString((var2 = "characters." + this.key(var1)) + ".guild", ""))) {
         this.transaction(() -> {
            this.transfer(var2, var3);
            this.records.set(var2 + ".guild", var3);
         });
      }
   }

   void transaction(Runnable var1) {
      String var2 = this.records.saveToString();

      try {
         var1.run();
         Profiles.write(this.file, this.records);
      } catch (Exception var6) {
         try {
            this.records.loadFromString(var2);
         } catch (Exception var5) {
         }

         throw new IllegalStateException("웨이포인트 저장 실패", var6);
      }
   }

   Block core(int var1) {
      return this.g.frontier.altar(var1).getBlock().getRelative(0, -1, 0);
   }

   boolean valid(Player var1, Session var2, int var3) {
      return var3 > 0
            && this.g.frontier.built(var3)
            && var1.isOnline()
            && !var1.isDead()
            && this.g.live.get(var1.getUniqueId()) == var2
            && this.g.frontier.inside(var1.getLocation(), var3, 5.0)
         ? this.core(var3).getType() == Material.CHISELED_STONE_BRICKS && this.access(var2, var3)
         : false;
   }

   @EventHandler(ignoreCancelled = false)
   public void click(PlayerInteractEvent var1) {
      if (var1.getAction() == Action.RIGHT_CLICK_BLOCK && var1.getHand() == EquipmentSlot.HAND) {
         Player var2 = var1.getPlayer();
         Session var3 = (Session)this.g.live.get(var2.getUniqueId());
         if (var3 != null) {
            Block var4 = var1.getClickedBlock();
            if (var4 != null && var4.getType() == Material.CHISELED_STONE_BRICKS) {
               int var5 = this.g.frontier.region(var4.getLocation());
               if (this.g.frontier.built(var5) && this.g.frontier.inside(var2.getLocation(), var5, 5.0) && this.core(var5).equals(var4)) {
                  var1.setCancelled(true);
                  if (!this.g.land.occupied(var5)) {
                     var2.sendMessage("중립 이동석은 사용할 수 없습니다.");
                  } else if (!this.allowedOwner(var3, var5)) {
                     this.g.land.visit(var2, var3, var5);
                     var2.sendMessage("다른 소유자의 점령지에서는 웨이포인트 이동을 사용할 수 없습니다.");
                  } else {
                     if (!this.access(var3, var5)) {
                        String var6 = "characters." + this.key(var3);
                        String var7 = var3.data().getString("guild", "");
                        this.transaction(() -> {
                           this.addPoints(var6 + ".points", List.of(var5));
                           this.transfer(var6, var7);
                           this.records.set(var6 + ".guild", var7);
                        });
                        var2.sendMessage("§6" + this.g.frontier.name(var5) + " 웨이포인트를 활성화했습니다.");

                        for (Player var9 : Bukkit.getOnlinePlayers()) {
                           this.g.atlas.send(var9);
                        }
                     }

                     this.g.land.visit(var2, var3, var5);
                     if (!this.g.travelMap.open(var2, var3, var5, this.destinations(var3, var5))) {
                        this.menu(var2, var3, var5, 0);
                     }
                  }
               }
            }
         }
      }
   }

   List<Integer> destinations(Session var1, int var2) {
      ArrayList var3 = new ArrayList();
      TreeSet<Integer> var4 = new TreeSet(this.records.getIntegerList("characters." + this.key(var1) + ".points"));
      String var5 = var1.data().getString("guild", "");
      if (!var5.isEmpty()) {
         var4.addAll(this.records.getIntegerList("guilds." + var5));
      }

      for (int var7 : var4) {
         if (var7 != var2 && this.g.frontier.built(var7) && this.access(var1, var7)) {
            var3.add(var7);
         }
      }

      return var3;
   }

   void menu(Player var1, Session var2, int var3, int var4) {
      if (this.valid(var1, var2, var3)) {
         List var5 = this.destinations(var2, var3);
         Form var6 = new Form(
            var1,
            () -> this.valid(var1, var2, var3),
            "웨이포인트 이동",
            var5.isEmpty() ? "다른 유적의 중앙 블록도 활성화하면 두 지점 사이를 이동할 수 있습니다." : "목적지를 선택하세요. 출발석에서 벗어나면 이동이 취소됩니다."
         );

         for (int var7 = var4 * 8; var7 < Math.min(var5.size(), var4 * 8 + 8); var7++) {
            int var8 = (Integer)var5.get(var7);
            var6.actions.put(this.g.frontier.name(var8) + this.g.land.marker(var2, var8, "list"), () -> this.travel(var1, var2, var3, var8));
         }

         if (var4 > 0) {
            var6.actions.put("이전", () -> this.menu(var1, var2, var3, var4 - 1));
         }

         if ((var4 + 1) * 8 < var5.size()) {
            var6.actions.put("다음", () -> this.menu(var1, var2, var3, var4 + 1));
         }

         var6.actions.put("닫기", () -> var1.closeDialog());
         var6.show();
      }
   }

   void travel(Player var1, Session var2, int var3, int var4) {
      if (var3 != var4 && this.g.frontier.built(var4) && this.valid(var1, var2, var3) && this.access(var2, var4)) {
         Location var5 = this.g.frontier.altar(var4);
         var5.getWorld()
            .getChunkAtAsync(var5)
            .thenAccept(
               var6 -> {
                  BukkitTask var7 = Bukkit.getScheduler()
                     .runTask(
                        this.g,
                        () -> {
                           if (this.valid(var1, var2, var3)
                              && this.g.frontier.built(var4)
                              && this.access(var2, var4)
                              && this.core(var4).getType() == Material.CHISELED_STONE_BRICKS) {
                              if (var5.getWorld().getWorldBorder().isInside(var5)
                                 && var5.getBlock().isEmpty()
                                 && var5.getBlock().getRelative(0, 1, 0).isEmpty()) {
                                 if (var1.teleport(var5)) {
                                    var1.closeDialog();
                                    var1.sendMessage("§6" + this.g.frontier.name(var4) + " 웨이포인트에 도착했습니다.");
                                 }
                              } else {
                                 var1.sendMessage("도착석 위의 공간이 막혀 있습니다.");
                              }
                           }
                        }
                     );
               }
            );
      }
   }
}
