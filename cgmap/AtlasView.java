package cgmap;

import net.minecraft.client.Minecraft;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.IClientPlugin;
import journeymap.api.v2.client.display.DisplayType;
import journeymap.api.v2.client.display.PolygonOverlay;
import journeymap.api.v2.client.model.MapPolygon;
import journeymap.api.v2.client.model.ShapeProperties;
import journeymap.api.v2.common.JourneyMapPlugin;
import journeymap.api.v2.common.Context.UI;
import journeymap.client.waypoint.ClientWaypointImpl;
import journeymap.common.waypoint.WaypointGroupStore;
import journeymap.common.waypoint.WaypointIcon;
import journeymap.common.waypoint.WaypointPos;
import journeymap.common.waypoint.WaypointScope;
import journeymap.common.waypoint.WaypointSettings;
import journeymap.common.waypoint.WaypointStore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

@JourneyMapPlugin(apiVersion = "2.0.0")
public final class AtlasView implements IClientPlugin {
   static final String ID = "charactermap";
   static IClientAPI api;
   static final Set<String> ruins = new HashSet<>();
   public static String regionName = "";
   static String key = "";
   static final List<JsonArray> rows = new ArrayList<>();
   static boolean ready;
   record Site(int id,String name,String dimension,int x,int z,String state,PolygonOverlay outline){}
   static final List<Site> sites=new ArrayList<>();
   static PolygonOverlay hovered,shown;
   public static boolean replaces(ClientWaypointImpl point){
      return !sites.isEmpty()&&ID.equals(point.getModId())&&ruins.contains(point.getGuid());
   }
   static void updateOutline(Minecraft mc)throws Exception{
      if(!(mc.gui.screen() instanceof journeymap.client.ui.fullscreen.Fullscreen))hovered=null;
      if(shown!=hovered){
         if(shown!=null)api.remove(shown);
         shown=null;
         if(hovered!=null){api.show(hovered);shown=hovered;}
      }
   }

   public String getModId() {
      return "charactermap";
   }

   public void initialize(IClientAPI var1) {
      api = var1;
   }

   static void receive(String var0) {
      JsonArray var1 = JsonParser.parseString(var0).getAsJsonArray();
      String var2 = var1.get(0).getAsString();
      String var3 = var1.get(1).getAsString();
      if (var3.equals("begin")) {
         rows.clear();
         key = var2;
         ready = false;
      } else if (key.equals(var2)) {
         if (var3.equals("end")) {
            ready = true;
         } else {
            rows.add(var1);
         }
      }
   }

   static void clear() {
      regionName = "";
      FogHint.clear();
      ruins.clear();
      sites.clear();hovered=shown=null;
      if (api != null) {
         api.removeAll("charactermap", DisplayType.Polygon);
      }


   }

   static void apply() throws Exception {
      if (ready && api != null && Bridge.held != null && Bridge.requested != null && key.equals(Bridge.requested.key().toString())) {
         clear();
         WaypointStore var0 = WaypointStore.getInstance();
         WaypointScope var1 = WaypointScope.self();
         HashSet var2 = new HashSet();

         for (JsonArray var3 : rows) {
            String var5 = var3.get(1).getAsString();
            String var6 = var3.get(2).getAsString();
            String var7 = var3.get(3).getAsString();
            String var8 = var3.get(4).getAsString();
            if (var5.equals("place")) {
               if (!var6.startsWith("region")) {
                  String var15 = UUID.nameUUIDFromBytes((key + var6).getBytes(StandardCharsets.UTF_8)).toString();
                  var2.add(var15);
                  if (var6.startsWith("ruin")) {
                     ruins.add(var15);
                  }

                  BlockPos var10 = new BlockPos(var3.get(5).getAsInt(), var3.get(6).getAsInt(), var3.get(7).getAsInt());
                  ClientWaypointImpl var11 = var0.get(var15);
                  if (var11 == null
                     || !var11.getName().equals(var7)
                     || !var11.getBlockPos().equals(var10)
                     || var11.getColor() != var3.get(8).getAsInt()
                     || !var11.getPrimaryDimension().equals(var8)) {
                     ClientWaypointImpl var12 = new ClientWaypointImpl(
                        var7,
                        "1",
                        "charactermap",
                        var15,
                        "charactermap",
                        WaypointGroupStore.DEFAULT.getGuid(),
                        new WaypointPos(var10, var8),
                        var3.get(8).getAsInt(),
                        new WaypointIcon(WaypointIcon.DEFAULT_ICON_NORMAL),
                        new WaypointSettings(var11 == null || var11.isEnabled(), false, true),
                        new TreeSet<>(Set.of(var8)),
                        Optional.empty(),
                        Optional.empty()
                     );
                     var0.save(var12, false, false, var1);
                  }
               }
            } else if (var5.equals("hint")) {
               FogHint.dimension = var8;
               FogHint.point = new Nearby.Point(var6, var7, new BlockPos(var3.get(5).getAsInt(), var3.get(6).getAsInt(), var3.get(7).getAsInt()), false);
            } else if (var5.equals("area") || var5.equals("owned")) {
               if (var5.equals("area")) {
                  regionName = var7;
               }

               PolygonOverlay var9 = boundary(var3, var8, var7);
               if(var3.size()>=13){
                  int id=Integer.parseInt(var6.substring(4));
                  sites.add(new Site(id,var7,var8,var3.get(10).getAsInt(),var3.get(11).getAsInt(),var3.get(12).getAsString(),var9));
               }
            }
         }

         for (ClientWaypointImpl var13 : List.copyOf(var0.getAll())) {
            if ("charactermap".equals(var13.getModId()) && !var2.contains(var13.getGuid())) {
               var0.remove(var13, true, var1);
            }
         }

         ready = false;
      }
   }

   static PolygonOverlay boundary(JsonArray var0, String var1, String var2) {
      ArrayList var3 = new ArrayList();
      JsonArray var4 = var0.get(5).getAsJsonArray();
      int var5 = var0.get(7).getAsInt();

      for (int var6 = 0; var6 < var4.size(); var6 += 2) {
         var3.add(new BlockPos(var4.get(var6).getAsInt(), var5, var4.get(var6 + 1).getAsInt()));
      }

      ResourceKey var8 = ResourceKey.create(Registries.DIMENSION, Identifier.parse(var1));
      PolygonOverlay var7 = new PolygonOverlay(
         "charactermap",
         var8,
         new ShapeProperties().setStrokeColor(15912067).setStrokeOpacity(0.8F).setStrokeWidth(2.4F).setFillColor(15912067).setFillOpacity(0.0F),
         new MapPolygon(var3)
      );
      var7.setLabel("");
      var7.setActiveUIs(new UI[]{UI.Fullscreen});
      return var7;
   }
}
