package cgmap;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import journeymap.client.JourneymapClient;
import journeymap.client.waypoint.ClientWaypointImpl;
import journeymap.common.waypoint.WaypointStore;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

final class Nearby {
   static final int RANGE = 512;
   static List<Nearby.Hit> find(Minecraft var0, int var1, boolean var2) {
      ArrayList var3 = new ArrayList();
      String var4 = var0.level.dimension().identifier().toString();

      for (ClientWaypointImpl var5 : WaypointStore.getInstance().getAll()) {
         if (var4.equals(var5.getPrimaryDimension())) {
            var3.add(new Nearby.Point(var5.getGuid(), var5.getName(), var5.getBlockPos(), var5.isEnabled()));
         }
      }

      if (var2 && FogHint.point != null && var4.equals(FogHint.dimension)) {
         var3.add(FogHint.point);
      }

      return within(var3, var0.player.getX(), var0.player.getZ(), var1, var2);
   }

   static List<Nearby.Hit> within(List<Nearby.Point> var0, double var1, double var3, int var5, boolean var6) {
      ArrayList var7 = new ArrayList();

      for (Nearby.Point var8 : var0) {
         if (!var6 || !var8.enabled) {
            double var10 = Math.hypot(var8.pos.getX() + 0.5 - var1, var8.pos.getZ() + 0.5 - var3);
            if (var10 <= var5) {
               var7.add(new Nearby.Hit(var8, var10));
            }
         }
      }

      var7.sort(Comparator.comparingDouble(Nearby.Hit::distance).thenComparing(var0x -> var0x.point.guid));
      return var7;
   }

   private static int outlineTicks;
   static void tick(Minecraft mc) throws Exception {
      if (AtlasView.api == null || ++outlineTicks % 20 != 0) return;
      for (var outline : AtlasView.outlines) {
         if (!AtlasView.api.exists(outline)) AtlasView.api.show(outline);
      }
   }

   static void register() {
      ClientCommandRegistrationCallback.EVENT.register((ClientCommandRegistrationCallback)(var0, var1) -> commands(var0));
   }

   static void commands(CommandDispatcher<FabricClientCommandSource> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommands.literal("근처웨이포인트")
               .executes(var0x -> report((FabricClientCommandSource)var0x.getSource(), 512)))
            .then(
               ClientCommands.argument("반경", IntegerArgumentType.integer(1, 4096))
                  .executes(var0x -> report((FabricClientCommandSource)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "반경")))
            )
      );
   }

   private static int report(FabricClientCommandSource var0, int var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (Bridge.held != null
         && Bridge.requested != null
         && Bridge.last != null
         && Bridge.last.key().equals(Bridge.requested.key())
         && JourneymapClient.getInstance().isMapping()) {
         List<Nearby.Hit> var3 = find(var2, var1, true);
         var0.sendFeedback(Component.literal("반경 " + var1 + "블록 · 비활성 웨이포인트 " + var3.size() + "곳"));

         for (Nearby.Hit var4 : var3) {
            BlockPos var6 = var4.point.pos;
            var0.sendFeedback(
               Component.literal(
                  var4.point.name + " · X " + var6.getX() + "  Y " + var6.getY() + "  Z " + var6.getZ() + " · " + Math.round(var4.distance) + "블록"
               )
            );
         }

         return var3.size();
      } else {
         var0.sendFeedback(Component.literal("캐릭터 로그인과 지도 로딩을 마친 뒤 사용하세요."));
         return 0;
      }
   }

   record Hit(Nearby.Point point, double distance) {
   }

   record Point(String guid, String name, BlockPos pos, boolean enabled) {
   }
}
