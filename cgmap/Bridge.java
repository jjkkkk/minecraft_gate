package cgmap;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.Map.Entry;
import journeymap.client.JourneymapClient;
import journeymap.client.model.region.RegionImageCache;
import journeymap.client.waypoint.ClientWaypointImpl;
import journeymap.client.waypoint.WaypointHandler;
import journeymap.common.waypoint.WaypointGroupStore;
import journeymap.common.waypoint.WaypointIcon;
import journeymap.common.waypoint.WaypointPos;
import journeymap.common.waypoint.WaypointScope;
import journeymap.common.waypoint.WaypointSettings;
import journeymap.common.waypoint.WaypointStore;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;

public final class Bridge implements ClientModInitializer {
   static final UUID WAIT = new UUID(0L, 0L);
   public static volatile File directory;
   public static volatile boolean managed;
   static SharedMap held;
   static MapPacket requested;
   static MapPacket last;
   static long retry;
   static String lastError = "";
   static boolean dirty;

   public void onInitializeClient() {
      Nearby.register();
      TravelView.register();
      PayloadTypeRegistry.clientboundPlay().register(AtlasPacket.TYPE, AtlasPacket.CODEC);
      ClientPlayNetworking.registerGlobalReceiver(AtlasPacket.TYPE, (var0, var1) -> AtlasView.receive(var0.row()));
      PayloadTypeRegistry.clientboundPlay().register(MapPacket.TYPE, MapPacket.CODEC);
      ClientPlayNetworking.registerGlobalReceiver(MapPacket.TYPE, (var0, var1) -> {
         requested = var0;
         dirty = true;
         retry = 0L;
      });
      ClientTickEvents.END_CLIENT_TICK.register(Bridge::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(var0, var1) -> disconnect());
   }

   static Path root() throws IOException {
      Path var0 = FabricLoader.getInstance().getConfigDir().resolve("character-map-share.txt");
      if (!Files.exists(var0)) {
         return Files.createDirectories(FabricLoader.getInstance().getGameDir().resolve("journeymap/local-characters"));
      } else {
         String var1 = Files.readString(var0).replace("\ufeff", "").strip();
         if (!var1.isEmpty() && Path.of(var1).isAbsolute()) {
            return Path.of(var1);
         } else {
            throw new IOException("공유 폴더의 절대 경로를 확인하세요.");
         }
      }
   }

   static void stop() {
      TravelView.reset();
      JourneymapClient var0 = JourneymapClient.getInstance();
      var0.setMappingSuspended(true);
      if (var0.isMapping()) {
         WaypointHandler.getInstance().getDao().save(false);
         var0.stopMapping(false);
      }

      RegionImageCache.INSTANCE.awaitPendingWrites(30000L);
      RegionImageCache.INSTANCE.clear();
   }

   static void release() {
      if (held != null) {
         try {
            held.close();
         } catch (IOException var1) {
            LoggerFactory.getLogger("CharacterMap").warn("지도 잠금 해제 실패", var1);
         }
      }

      held = null;
   }

   static void disconnect() {
      TravelView.reset();
      AtlasView.clear();
      AtlasView.ready = false;
      AtlasView.rows.clear();
      requested = null;
      last = null;
      dirty = false;
      retry = 0L;
      lastError = "";
      if (managed) {
         try {
            stop();
         } finally {
            release();
            directory = null;
            managed = false;
            JourneymapClient.getInstance().setMappingSuspended(false);
         }
      }
   }

   static void tick(Minecraft var0) {
      if (requested != null && var0.level != null && var0.player != null && System.currentTimeMillis() >= retry) {
         JourneymapClient var1 = JourneymapClient.getInstance();
         if (var1.isInitialized()) {
            try {
               if (last == null || !last.key().equals(requested.key())) {
                  AtlasView.clear();
                  stop();
                  release();
                  last = null;
                  managed = true;
                  directory = FabricLoader.getInstance().getGameDir().resolve("journeymap/character-waiting").toFile();
                  directory.mkdirs();
                  WaypointHandler.getInstance().reset(false, false);
                  if (!requested.key().equals(WAIT)) {
                     held = new SharedMap(root(), requested.key());
                     directory = held.directory.toFile();
                     var1.setMappingSuspended(false);
                     var1.startMapping();
                  }

                  last = requested;
                  dirty = true;
                  lastError = "";
               }

               if (held != null && var1.isMapping()) {
                  AtlasView.apply();
                  Nearby.tick(var0);
               }

               if (held != null && dirty && var1.isMapping()) {
                  applyDeaths(requested.deaths());
                  dirty = false;
               }
            } catch (Exception var4) {
               String var3 = Objects.toString(var4.getMessage(), "공유 폴더 접근 실패");
               if (!var3.equals(lastError)) {
                  var0.player.sendSystemMessage(Component.literal("캐릭터 지도 · " + var3 + " (5초 후 다시 시도)"));
                  lastError = var3;
               }

               retry = System.currentTimeMillis() + 5000L;
            }
         }
      }
   }

   static void applyDeaths(String var0) {
      WaypointStore var1 = WaypointStore.getInstance();
      WaypointScope var2 = WaypointScope.self();
      LinkedHashMap<String,String[]> var3 = new LinkedHashMap<>();

      String[] var7;
      for (String var4 : var7 = var0.split("\n")) {
         if (!var4.isBlank()) {
            String[] var8 = var4.split(" ");
            if (var8.length == 6) {
               var3.put(UUID.fromString(var8[0]).toString(), var8);
            }
         }
      }

      for (ClientWaypointImpl var10 : List.copyOf(var1.getAll())) {
         if (WaypointGroupStore.DEATH.getGuid().equals(var10.getGroupId()) && !var3.containsKey(var10.getGuid())) {
            var1.remove(var10, true, var2);
         }
      }

      for (Entry var11 : var3.entrySet()) {
         if (var1.get((String)var11.getKey()) == null) {
            String[] var14 = (String[])var11.getValue();
            BlockPos var15 = new BlockPos(Integer.parseInt(var14[3]), Integer.parseInt(var14[4]), Integer.parseInt(var14[5]));
            String var16 = Instant.ofEpochMilli(Long.parseLong(var14[1])).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MM-dd HH:mm"));
            ClientWaypointImpl var9 = new ClientWaypointImpl(
               "사망 · " + var16,
               "1",
               "journeymap",
               (String)var11.getKey(),
               "journeymap",
               WaypointGroupStore.DEATH.getGuid(),
               new WaypointPos(var15, var14[2]),
               15095639,
               new WaypointIcon(WaypointIcon.DEFAULT_ICON_DEATH),
               new WaypointSettings(true, false, true),
               new TreeSet<>(Set.of(var14[2])),
               Optional.empty(),
               Optional.empty()
            );
            var1.save(var9, false, false, var2);
         }
      }
   }
}
