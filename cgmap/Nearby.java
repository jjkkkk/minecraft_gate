package cgmap;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import journeymap.api.v2.client.display.Displayable;
import journeymap.api.v2.client.display.PolygonOverlay;
import journeymap.api.v2.client.model.MapPolygon;
import journeymap.api.v2.client.model.ShapeProperties;
import journeymap.api.v2.common.Context.UI;
import journeymap.client.JourneymapClient;
import journeymap.client.waypoint.ClientWaypointImpl;
import journeymap.common.waypoint.WaypointStore;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

final class Nearby {
   static final int RANGE = 512;
   private static final Map<Nearby.Point, PolygonOverlay> visible = new HashMap<>();
   private static String dimension;
   private static int ticks;

   static void reset() {
      visible.clear();
      dimension = null;
      ticks = 0;
   }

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

   static void tick(Minecraft var0) throws Exception {
      if (AtlasView.api != null && ++ticks % 20 == 0) {
         for (PolygonOverlay var1 : AtlasView.boundaries) {
            if (!AtlasView.api.exists(var1)) {
               AtlasView.api.show(var1);
            }
         }

         ResourceKey var8 = var0.level.dimension();
         if (!var8.identifier().toString().equals(dimension)) {
            visible.values().forEach(AtlasView.api::remove);
            visible.clear();
            dimension = var8.identifier().toString();
         }

         HashSet var3 = new HashSet();

         for (Nearby.Hit var4 : find(var0, 512, false)) {
            Nearby.Point var6 = var4.point;
            if (!AtlasView.ruins.contains(var6.guid())) {
               var3.add(var6);
               PolygonOverlay var7 = visible.get(var6);
               if (var7 == null) {
                  var7 = halo(var6, var8);
                  visible.put(var6, var7);
                  AtlasView.api.show(var7);
               } else if (!AtlasView.api.exists(var7)) {
                  AtlasView.api.show(var7);
               }
            }
         }

         Iterator var9 = visible.entrySet().iterator();

         while (var9.hasNext()) {
            Entry var10 = (Entry)var9.next();
            if (!var3.contains(var10.getKey())) {
               AtlasView.api.remove((Displayable)var10.getValue());
               var9.remove();
            }
         }
      }
   }

   static PolygonOverlay halo(Nearby.Point var0, ResourceKey<Level> var1) {
      ArrayList var2 = new ArrayList();

      for (int var3 = 0; var3 < 32; var3++) {
         double var4 = var3 * Math.PI / 16.0;
         var2.add(var0.pos.offset((int)Math.round(24.0 * Math.cos(var4)), 0, (int)Math.round(24.0 * Math.sin(var4))));
      }

      ShapeProperties var6 = new ShapeProperties()
         .setFillColor(16307603)
         .setFillOpacity(0.13F)
         .setStrokeColor(15846786)
         .setStrokeOpacity(0.45F)
         .setStrokeWidth(1.4F);
      PolygonOverlay var7 = new PolygonOverlay("charactermap", var1, var6, new MapPolygon(var2));
      var7.setActiveUIs(new UI[]{UI.Fullscreen});
      var7.setTitle(var0.name);
      return var7;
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
