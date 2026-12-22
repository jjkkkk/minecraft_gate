package gate;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

final class ManualRuins {
   static final int FIRST = 1500000000;
   static final int RADIUS = 16;

   static String cell(int var0, int var1) {
      return "manual.cells." + (var0 >> 4) + "_" + (var1 >> 4);
   }

   static int region(Frontier var0, Location var1) {
      if (var1.getWorld() == var0.world()) {
         int var2 = var1.getBlockX();
         int var3 = var1.getBlockZ();
         int var4 = var0.db.getInt(cell(var2, var3));
         if (var4 >= 1500000000 && var0.built(var4)) {
            Location var5 = var0.altar(var4);
            if (Math.abs(var2 - var5.getBlockX()) <= 16 && Math.abs(var3 - var5.getBlockZ()) <= 16) {
               return var4;
            }
         }
      }

      return var0.naturalRegion(var1);
   }

   static Location center(Frontier var0, int var1) {
      return var1 >= 1500000000 && var0.built(var1) ? var0.altar(var1) : var0.naturalCenter(var1);
   }

   static Territory area(Frontier var0, int var1) {
      Territory var2 = var0.naturalArea(var1);
      if (var1 >= 1500000000 && var2.vertices.size() != 8) {
         Location var3 = var0.altar(var1);
         int var4 = var3.getBlockX();
         int var5 = var3.getBlockZ();
         byte var6 = 16;
         var2.bounds.reset();
         var2.vertices.clear();

         for (int[] var10 : new int[][]{
            {var4 - var6, var5 - var6}, {var4 + var6 + 1, var5 - var6}, {var4 + var6 + 1, var5 + var6 + 1}, {var4 - var6, var5 + var6 + 1}
         }) {
            var2.bounds.addPoint(var10[0], var10[1]);
            var2.vertices.add(var10[0]);
            var2.vertices.add(var10[1]);
         }
      }

      return var2;
   }

   static boolean site(Frontier var0, int var1, int var2, int var3) {
      for (int var7 : new int[]{-4, 0, 4}) {
         for (int var11 : new int[]{-4, 0, 4}) {
            if (var0.db.getInt(cell(var2 + var7, var3 + var11)) >= 1500000000) {
               return false;
            }
         }
      }

      return var0.naturalSite(var1, var2, var3);
   }

   static boolean command(Gate var0, CommandSender var1, Command var2, String var3, String[] var4) {
      if (var2.getName().equalsIgnoreCase("guide")) {
         boolean var24 = var0.originalCommand(var1, var2, var3, var4);
         var1.sendMessage("첫 탐험 ① 유적 한가운데 조각된 석재 벽돌을 우클릭하세요. ② 다른 유적도 등록하세요. ③ 출발석에서 목적지를 골라 이동하세요.");
         var1.sendMessage("선물 · 점령된 유적의 중앙 돌을 우클릭하세요. 점령 상자가 보관 중이면 가방 한 칸을 비우고 /캐릭터 보상 을 입력하세요.");
         return var24;
      } else if (!var2.getName().equalsIgnoreCase("createruin")) {
         return var0.originalCommand(var1, var2, var3, var4);
      } else if (var1 instanceof Player var5 && var1.hasPermission("charactergate.admin")) {
         String var6 = String.join(" ", var4).trim();
         if (!var6.matches("[가-힣a-zA-Z0-9 _-]{1,24}")) {
            var5.sendMessage("예시: /유적생성 별빛 언덕 (이름은 1~24자)");
            return true;
         } else {
            Frontier var7 = var0.frontier;
            Location var8 = var5.getLocation();
            World var9 = var8.getWorld();
            if (var9 != var7.world()) {
               var5.sendMessage("모험 지역이 있는 기본 월드에서 사용하세요.");
               return true;
            } else {
               int var10 = var8.getBlockX();
               int var11 = var8.getBlockY() - 1;
               int var12 = var8.getBlockZ();
               if (var11 >= var9.getMinHeight() && var11 + 2 < var9.getMaxHeight()) {
                  LinkedHashSet<String> var13 = new LinkedHashSet();

                  for (int var14 = var10 - 16 >> 4; var14 <= var10 + 16 >> 4; var14++) {
                     for (int var15 = var12 - 16 >> 4; var15 <= var12 + 16 >> 4; var15++) {
                        String var16 = cell(var14 << 4, var15 << 4);
                        if (var7.db.contains(var16)) {
                           var5.sendMessage("다른 수동 지역과 가깝습니다. 조금 더 떨어져 주세요.");
                           return true;
                        }

                        var13.add(var16);
                     }
                  }

                  HashSet<Integer> var25 = new HashSet();

                  for (int var18 : new int[]{-20, 0, 20}) {
                     for (int var22 : new int[]{-20, 0, 20}) {
                        var25.add(var7.naturalRegion(var9.getBlockAt(var10 + var18, var11, var12 + var22).getLocation()));
                     }
                  }

                  for (int var30 : var25) {
                     if (var7.built(var30)) {
                        Location var33 = var7.altar(var30);
                        if (Math.abs(var33.getBlockX() - var10) <= 20 && Math.abs(var33.getBlockZ() - var12) <= 20) {
                           var5.sendMessage("기존 유적이 너무 가깝습니다.");
                           return true;
                        }
                     }
                  }

                  LinkedHashMap<Block,org.bukkit.Material> var28 = new LinkedHashMap();

                  for (int var31 = -1; var31 <= 1; var31++) {
                     for (int var34 = -1; var34 <= 1; var34++) {
                        Block var36 = var9.getBlockAt(var10 + var31, var11, var12 + var34);
                        if (!Frontier.NATURAL.contains(var36.getType())
                           || !var9.getBlockAt(var10 + var31, var11 + 1, var12 + var34).getType().isAir()
                           || !var9.getBlockAt(var10 + var31, var11 + 2, var12 + var34).getType().isAir()) {
                           var5.sendMessage("발밑에 평평한 자연 지형 3×3칸과 그 위로 빈 공간 2칸이 필요합니다.");
                           return true;
                        }

                        var28.put(var36, var36.getType());
                     }
                  }

                  int var32 = var7.db.getInt("manual.last", 1499999999);
                  if (var32 == Integer.MAX_VALUE) {
                     var5.sendMessage("지역 번호가 모두 사용되었습니다.");
                     return true;
                  } else {
                     int var35 = var32 + 1;
                     String var37 = var7.path(var35);
                     if (var7.db.contains(var37 + "name")) {
                        var5.sendMessage("지역 번호가 이미 사용 중입니다.");
                        return true;
                     } else {
                        try {
                           for (Block var42 : var28.keySet()) {
                              var42.setType(Material.MOSSY_STONE_BRICKS, false);
                           }

                           var9.getBlockAt(var10, var11, var12).setType(Material.CHISELED_STONE_BRICKS, false);
                           var7.db.set(var37 + "name", var6);
                           var7.db.set(var37 + "x", var10);
                           var7.db.set(var37 + "y", var11);
                           var7.db.set(var37 + "z", var12);
                           var7.db.set("manual.last", var35);

                           for (String var43 : var13) {
                              var7.db.set(var43, var35);
                           }

                           var7.save();
                        } catch (RuntimeException var23) {
                           var28.forEach((var0x, var1x) -> var0x.setType(var1x, false));
                           var7.db.set(var37.substring(0, var37.length() - 1), null);
                           var7.db.set("manual.last", var32);

                           for (String var45 : var13) {
                              var7.db.set(var45, null);
                           }

                           var5.sendMessage("저장에 실패해 새 유적을 취소했습니다.");
                           return true;
                        }

                        var5.sendMessage(var6 + " 지역과 순간이동 유적을 만들었습니다. 중앙의 조각된 석재 벽돌을 우클릭하세요.");

                        for (Player var44 : Bukkit.getOnlinePlayers()) {
                           var0.atlas.send(var44);
                        }

                        return true;
                     }
                  }
               } else {
                  var5.sendMessage("지상에 서서 사용하세요.");
                  return true;
               }
            }
         }
      } else {
         var1.sendMessage("게임 안에서 관리자가 사용할 수 있어요.");
         return true;
      }
   }
}
