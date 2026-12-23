package gate;

import com.google.gson.Gson;
import gate.Gate.Session;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerRegisterChannelEvent;

final class Atlas implements Listener {
   static final String CHANNEL = "charactergate:atlas";
   final Gate g;
   final Gson json = new Gson();

   Atlas(Gate var1) {
      this.g = var1;
      Bukkit.getMessenger().registerOutgoingPluginChannel(var1, "charactergate:atlas");
   }

   @EventHandler
   public void join(PlayerRegisterChannelEvent var1) {
      if ("charactergate:atlas".equals(var1.getChannel())) {
         this.send(var1.getPlayer());
      }
   }

   void packet(Player var1, Object... var2) {
      var1.sendPluginMessage(this.g, "charactergate:atlas", this.json.toJson(var2).getBytes(StandardCharsets.UTF_8));
   }

   String status(Session session,int id){
      if(g.frontier.owns(session,id)&&g.land.occupied(id))return "내 소유";
      if(g.land.occupied(id))return "타인 소유";
      return g.frontier.built(id)?"점령 가능":"중립";
   }

   void send(Player var1) {
      Session var2 = (Session)this.g.live.get(var1.getUniqueId());
      if (var2 != null && var1.getListeningPluginChannels().contains("charactergate:atlas")) {
         String var3 = var2.data().getString("map.key");
         this.packet(var1, var3, "begin");
         Frontier var4 = this.g.frontier;
         int var5 = var4.region(var1.getLocation());
         if (var5 > 0 && var4.name(var5) != null) {
            Location var6 = var4.altar(var5);
            String var7 = var6.getWorld().getKey().toString();
            this.packet(
               var1,
               var3,
               "area",
               "area" + var5,
               var4.name(var5),
               var7,
               var4.area(var5).vertices,
               var4.center(var5).getBlockX(),
               var6.getBlockY(),
               var4.center(var5).getBlockZ(), var4.built(var5)?var6.getBlockX():var4.center(var5).getBlockX(),var4.built(var5)?var6.getBlockZ():var4.center(var5).getBlockZ(),status(var2,var5)
            );
            if (var4.built(var5) && this.g.waystones.access(var2, var5)) {
               this.packet(
                  var1,
                  var3,
                  "place",
                  "ruin" + var5,
                  var4.name(var5) + " 웨이포인트" + this.g.land.marker(var2, var5, "map"),
                  var7,
                  var6.getBlockX(),
                  var6.getBlockY() - 1,
                  var6.getBlockZ(),
                  14267758
               );
            } else if (var4.built(var5)) {
               this.packet(var1, var3, "hint", "ruin" + var5, var4.name(var5) + " 미활성 웨이포인트", var7, var6.getBlockX(), var6.getBlockY() - 1, var6.getBlockZ());
            }
         }

         ConfigurationSection var11 = var4.db.getConfigurationSection("exploration");
         if (var11 != null) {
            for (String var12 : var11.getKeys(false)) {
               int var9 = Integer.parseInt(var12);
               if (var9 != var5 && var4.name(var9) != null && var4.owns(var2, var9)) {
                  Location var10 = var4.altar(var9);
                  this.packet(
                     var1,
                     var3,
                     "owned",
                     "area" + var9,
                     var4.name(var9),
                     var10.getWorld().getKey().toString(),
                     var4.area(var9).vertices,
                     var4.center(var9).getBlockX(),
                     var10.getBlockY(),
                     var4.center(var9).getBlockZ(),var10.getBlockX(),var10.getBlockZ(),status(var2,var9)
                  );
               }
            }
         }

         int var13 = 0;

         for (String var14 : this.g.homes.cores(var2.id())) {
            Block var16 = this.g.homes.at(var14);
            if (var16 != null) {
               this.packet(
                  var1,
                  var3,
                  "place",
                  "home" + var14,
                  var2.data().getString("map.display-name", var2.id()) + "의 집 " + ++var13,
                  var16.getWorld().getKey().toString(),
                  var16.getX(),
                  var16.getY(),
                  var16.getZ(),
                  5818879
               );
            }
         }

         this.packet(var1, var3, "end");
      }
   }

   void info(CommandSender var1, String var2, String[] var3) {
      if (var2.equals("notice")) {
         if (var3.length > 0 && var3[0].equals("등록") && var1.hasPermission("charactergate.admin")) {
            if (var3.length < 2) {
               var1.sendMessage("/공지 등록 <내용>");
               return;
            }

            List var4 = this.g.getConfig().getStringList("notices");
            var4.add(String.join(" ", Arrays.copyOfRange(var3, 1, var3.length)));
            this.g.getConfig().set("notices", var4);
            this.g.saveConfig();
         }

         List<String> var5 = this.g.getConfig().getStringList("notices");
         var1.sendMessage("§6서버 공지");
         if (var5.isEmpty()) {
            var1.sendMessage("등록된 공지가 없습니다.");
         } else {
            var5.forEach(var1::sendMessage);
         }
      } else {
         var1.sendMessage("§6휴카페 모험 안내");
         var1.sendMessage("① 시작 지역을 고르고 캐릭터를 만드세요. 지역을 탐험하면 화면에 이름이 떠요.");
         var1.sendMessage("유적 중앙의 조각된 석재 벽돌을 우클릭하면 개인 웨이포인트가 열립니다. 그 자리에서 활성화한 목적지나 길드 공유 지점으로 이동하세요.");
         var1.sendMessage("② /길드 목록에서 동료를 찾으세요. 수비대를 모두 쓰러뜨리면 개인 또는 소속 길드가 점령해요. 소유자와 같은 길드원은 안전해요.");
         var1.sendMessage(
            "재점령마다 철 보상 가치는 "
               + this.g.getConfig().getDouble("capture.growth-percent", 20.0)
               + "%, 다음 점령전의 수비대 총체력은 "
               + this.g.getConfig().getDouble("guards.growth-percent", 50.0)
               + "%씩 누적 증가해요. 마지막 수비병을 쓰러뜨린 캐릭터가 보상을 받아요."
         );
         var1.sendMessage("소유된 유적의 웨이포인트를 우클릭하면 방문 선물을 받을 수 있어요. /점령지 소유자로 주인을 확인하세요.");
         var1.sendMessage("③ 침대 9개로 귀환석을 만들어 놓고 우클릭하세요. 집은 최대 3곳이며 네 번째 집을 지으면 가장 오래된 집이 폐허가 돼요.");
         var1.sendMessage("④ 휴식 후 받은 쿠폰을 우클릭해 추첨하세요. 횃불 64개도 함께 받아요. /제작목록 · /캐릭터 보상 · /캐릭터 비밀번호 · /공지");
      }
   }
}
