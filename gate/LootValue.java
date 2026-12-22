package gate;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;

final class LootValue {
   static final List<gate.LootValue.Option> options = List.of(
      new gate.LootValue.Option("방문품목", "visit.item", 0, 0, false, "EMERALD"),
      new gate.LootValue.Option("방문수량", "visit.count", 1, 99, false, 1),
      new gate.LootValue.Option("점령가치", "capture.base-nuggets", 1, 1000000, false, 45),
      new gate.LootValue.Option("재점령증가율", "capture.growth-percent", 0, 1000, true, 20.0),
      new gate.LootValue.Option("책레벨", "reward.book-level-cap", 0, 255, false, 0),
      new gate.LootValue.Option("장비레벨", "reward.gear-level-cap", 0, 255, false, 0),
      new gate.LootValue.Option("장비확률", "reward.gear-percent", 0, 100, true, 50.0),
      new gate.LootValue.Option("꽝확률", "reward.blank-percent", 0, 100, true, 15.0),
      new gate.LootValue.Option("횃불수량", "reward.torch-count", 1, 64, false, 64)
   );

   static void run(Gate var0, CommandSender var1, String[] var2) {
      if (var1.hasPermission("charactergate.admin")) {
         if (var2.length == 0 || var2.length == 1 && var2[0].equals("목록")) {
            var1.sendMessage("/전리품가치 <항목> <값> · 점령가치 단위는 철 조각, 레벨 0은 원래 최대치");

            for (gate.LootValue.Option var9 : options) {
               var1.sendMessage(var9.label + " = " + var0.getConfig().get(var9.key, var9.fallback) + " (" + var9.key + ")");
            }
         } else {
            gate.LootValue.Option var3 = options.stream().filter(var1x -> var1x.label.equals(var2[0])).findFirst().orElse(null);
            if (var2.length == 2 && var3 != null) {
               Object var4;
               if (var3.label.equals("방문품목")) {
                  Material var11 = Material.matchMaterial(var2[1]);
                  if (var11 == null || !var11.isItem() || var11.isAir()) {
                     var1.sendMessage("지급 가능한 아이템 이름을 입력하세요.");
                     return;
                  }

                  if (var0.getConfig().getInt("visit.count", 1) > var11.getMaxStackSize()) {
                     var1.sendMessage("먼저 방문수량을 " + var11.getMaxStackSize() + " 이하로 낮추세요.");
                     return;
                  }

                  var4 = var11.name();
               } else {
                  try {
                     label69: {
                        double var5 = Double.parseDouble(var2[1]);
                        if (Double.isFinite(var5) && !(var5 < var3.min) && !(var5 > var3.max)) {
                           if (var3.decimal) {
                              var4 = var5;
                           } else {
                              var4 = Integer.valueOf(var2[1]);
                           }

                           if (!var3.label.equals("방문수량")) {
                              break label69;
                           }

                           Material var7 = Material.matchMaterial(var0.getConfig().getString("visit.item", "EMERALD"));
                           if (var7 != null && !(var5 > var7.getMaxStackSize())) {
                              break label69;
                           }

                           var1.sendMessage("방문 품목 한 묶음 이내로 설정하세요.");
                           return;
                        }

                        throw new NumberFormatException();
                     }
                  } catch (NumberFormatException var8) {
                     var1.sendMessage(var3.label + " 범위: " + var3.min + "~" + var3.max + (var3.decimal ? "" : " (정수)"));
                     return;
                  }
               }

               var0.getConfig().set(var3.key, var4);
               var0.saveConfig();
               var1.sendMessage(var3.label + " = " + var4 + " 저장 완료");
            } else {
               var1.sendMessage("/전리품가치 목록에서 항목을 확인하세요.");
            }
         }
      }
   }

   record Option(String label, String key, int min, int max, boolean decimal, Object fallback) {
   }
}
