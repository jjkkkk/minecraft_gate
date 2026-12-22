package gate;

import gate.Gate.Session;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.plugin.messaging.Messenger;
import org.bukkit.plugin.messaging.PluginMessageListener;

final class MapLink implements Listener, PluginMessageListener {
   static final String PROFILE = "charactergate:map";
   static final String PERMS = "journeymap:perm_req";
   static final UUID EMPTY = new UUID(0L, 0L);
   final Gate g;

   MapLink(Gate var1) {
      this.g = var1;
      Messenger var2 = Bukkit.getMessenger();
      var2.registerOutgoingPluginChannel(var1, "charactergate:map");
      var2.registerOutgoingPluginChannel(var1, "journeymap:perm_req");
      var2.registerIncomingPluginChannel(var1, "journeymap:perm_req", this);
   }

   @EventHandler
   public void registered(PlayerRegisterChannelEvent var1) {
      if ("charactergate:map".equals(var1.getChannel())) {
         this.snapshot(var1.getPlayer());
      }

      if ("journeymap:perm_req".equals(var1.getChannel())) {
         this.restrict(var1.getPlayer());
      }
   }

   public void onPluginMessageReceived(String var1, Player var2, byte[] var3) {
      if ("journeymap:perm_req".equals(var1)) {
         this.restrict(var2);
      }
   }

   @EventHandler
   public void world(PlayerChangedWorldEvent var1) {
      this.restrict(var1.getPlayer());
   }

   void restrict(Player var1) {
      if (var1.getListeningPluginChannels().contains("journeymap:perm_req")) {
         byte[] var2 = "{\"mobRadarEnabled\":false,\"animalRadarEnabled\":false,\"villagerRadarEnabled\":false,\"playerRadarEnabled\":true,\"playerRadarNamesEnabled\":true}"
            .getBytes(StandardCharsets.UTF_8);
         ByteArrayOutputStream var3 = new ByteArrayOutputStream();
         var3.write(42);
         var3.write(0);

         int var4;
         for (var4 = var2.length; var4 > 127; var4 >>>= 7) {
            var3.write(var4 & 127 | 128);
         }

         var3.write(var4);
         var3.writeBytes(var2);
         var3.write(0);
         var3.write(0);
         var1.sendPluginMessage(this.g, "journeymap:perm_req", var3.toByteArray());
      }
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void death(PlayerDeathEvent var1) {
      Player var2 = var1.getEntity();
      Session var3 = (Session)this.g.live.get(var2.getUniqueId());
      if (var3 != null && !var1.isCancelled()) {
         Location var4 = var2.getLocation();
         List var5 = var3.data().getStringList("map.deaths");
         var5.add(
            UUID.randomUUID()
               + " "
               + System.currentTimeMillis()
               + " "
               + var2.getWorld().getKey()
               + " "
               + var4.getBlockX()
               + " "
               + var4.getBlockY()
               + " "
               + var4.getBlockZ()
         );

         while (var5.size() > 5) {
            var5.removeFirst();
         }

         var3.data().set("map.deaths", var5);
         this.g.persist(var3);
         this.snapshot(var2);
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   void snapshot(Player var1) {
      if (var1.getListeningPluginChannels().contains("charactergate:map")) {
         Session var2 = (Session)this.g.live.get(var1.getUniqueId());
         UUID var3 = var2 == null ? EMPTY : UUID.fromString(var2.data().getString("map.key"));
         ByteArrayOutputStream var4 = new ByteArrayOutputStream();

         try {
            Throwable var5 = null;
            Object var6 = null;

            try {
               DataOutputStream var7 = new DataOutputStream(var4);

               try {
                  var7.writeLong(var3.getMostSignificantBits());
                  var7.writeLong(var3.getLeastSignificantBits());
                  List var8 = var2 == null ? List.of() : var2.data().getStringList("map.deaths");
                  var7.write(String.join("\n", var8).getBytes(StandardCharsets.UTF_8));
               } finally {
                  if (var7 != null) {
                     var7.close();
                  }
               }
            } catch (Throwable var16) {
               if (var5 == null) {
                  var5 = var16;
               } else if (var5 != var16) {
                  var5.addSuppressed(var16);
               }

               throw var16;
            }
         } catch (IOException var17) {
            throw new UncheckedIOException(var17);
         }

         var1.sendPluginMessage(this.g, "charactergate:map", var4.toByteArray());
      }
   }
}
