package gate;

import gate.Gate.Session;
import java.util.Objects;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerRespawnEvent.RespawnReason;

final class Guilds implements Listener {
   final Gate g;

   Guilds(Gate var1) {
      this.g = var1;
   }

   void command(Player var1, Session var2, String[] var3) {
      FileConfiguration var4 = this.g.getConfig();
      ConfigurationSection var5 = var4.getConfigurationSection("guilds");
      if (var5 == null) {
         var1.sendMessage("등록된 길드가 없습니다.");
      } else {
         String var6 = var2.data().getString("guild");
         if (var3.length == 0 || var3[0].equals("목록")) {
            var1.sendMessage("내 길드 · " + Objects.toString(var6, "미가입") + "  |  /길드 가입 <이름> · /길드 탈퇴");

            for (String var18 : var5.getKeys(false)) {
               var1.sendMessage(var18 + " · 스폰 중심 X " + var5.getInt(var18 + ".x") + " / Z " + var5.getInt(var18 + ".z"));
            }

            if (var1.hasPermission("charactergate.admin")) {
               var1.sendMessage("/길드 생성 <이름> <X> <Z>");
            }
         } else if (var3[0].equals("생성") && var3.length == 4 && var1.hasPermission("charactergate.admin")) {
            String var17 = var3[1];
            if (var17.matches("[가-힣a-zA-Z0-9_-]{1,24}") && !var5.contains(var17)) {
               try {
                  int var19 = Integer.parseInt(var3[2]);
                  int var21 = Integer.parseInt(var3[3]);
                  if (Math.abs((long)var19) > 29999000L || Math.abs((long)var21) > 29999000L) {
                     throw new NumberFormatException();
                  }

                  var5.set(var17 + ".x", var19);
                  var5.set(var17 + ".z", var21);
                  this.g.saveConfig();
                  var1.sendMessage(var17 + " 길드를 생성했습니다.");
               } catch (NumberFormatException var16) {
                  var1.sendMessage("올바른 월드 좌표를 입력하세요.");
               }
            } else {
               var1.sendMessage("새 길드 이름을 확인하세요.");
            }
         } else {
            String var7;
            if (var3.length == 2 && var3[0].equals("가입") && var5.getKeys(false).contains(var3[1])) {
               var7 = var3[1];
            } else {
               if (var3.length != 1 || !var3[0].equals("탈퇴")) {
                  var1.sendMessage("/길드 목록 · /길드 가입 <이름> · /길드 탈퇴");
                  return;
               }

               var7 = null;
            }

            if (Objects.equals(var6, var7)) {
               var1.sendMessage("현재 소속과 같습니다.");
            } else {
               YamlConfiguration var8 = var2.data();
               String var9 = var8.getString("guild-last");
               long var10 = var8.getLong("guild-transfer-until");
               long var12 = System.currentTimeMillis();
               if (var7 != null && !var7.equals(var9) && var10 > var12) {
                  var1.sendMessage("다른 길드 가입까지 " + (var10 - var12 + 59999L) / 60000L + "분 남았습니다.");
               } else if (var6 != null && var7 != null) {
                  var1.sendMessage("다른 길드로 이적하려면 먼저 탈퇴하세요.");
               } else {
                  if (var6 != null) {
                     var8.set("guild-last", var6);
                     var8.set("guild-transfer-until", var12 + 60000L * Math.max(0, this.g.getConfig().getInt("guild-transfer-minutes", 1440)));
                  }

                  var8.set("guild", var7);
                  if (!this.g.persist(var2)) {
                     var8.set("guild", var6);
                     var8.set("guild-last", var9);
                     var8.set("guild-transfer-until", var10);
                     var1.sendMessage("길드 정보를 저장하지 못했습니다.");
                  } else {
                     this.g.waystones.sync(var2);

                     for (Player var14 : Bukkit.getOnlinePlayers()) {
                        this.g.atlas.send(var14);
                     }

                     var1.sendMessage(var7 == null ? "길드에서 탈퇴했습니다." : var7 + " 길드에 가입했습니다. 개인 부활 지점이 없으면 길드 중심 근처에서 부활합니다.");
                  }
               }
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.NORMAL)
   public void respawn(PlayerRespawnEvent var1) {
      if (var1.getRespawnReason() == RespawnReason.DEATH && !var1.isBedSpawn() && !var1.isAnchorSpawn()) {
         Session var2 = (Session)this.g.live.get(var1.getPlayer().getUniqueId());
         if (var2 != null) {
            String var3 = var2.data().getString("guild");
            if (var3 != null) {
               ConfigurationSection var4 = this.g.getConfig().getConfigurationSection("guilds." + var3);
               if (var4 != null) {
                  World var5 = this.g.spawn().getWorld();
                  int var6 = var4.getInt("x");
                  int var7 = var4.getInt("z");

                  for (int var8 = 0; var8 <= 64; var8 += 8) {
                     for (int var9 = -var8; var9 <= var8; var9 += 8) {
                        for (int var10 = -var8; var10 <= var8; var10 += 8) {
                           if (Math.max(Math.abs(var9), Math.abs(var10)) == var8) {
                              Block var11 = var5.getHighestBlockAt(var6 + var9, var7 + var10, HeightMap.MOTION_BLOCKING_NO_LEAVES);
                              if (var11.getType().isSolid()
                                 && !Set.of(Material.MAGMA_BLOCK, Material.CACTUS, Material.CAMPFIRE, Material.SOUL_CAMPFIRE, Material.POWDER_SNOW)
                                    .contains(var11.getType())) {
                                 Location var12 = var11.getLocation().add(0.5, 1.0, 0.5);
                                 if (var5.getWorldBorder().isInside(var12) && var11.getRelative(0, 1, 0).isEmpty() && var11.getRelative(0, 2, 0).isEmpty()) {
                                    var1.setRespawnLocation(var12);
                                    return;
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
   }
}
