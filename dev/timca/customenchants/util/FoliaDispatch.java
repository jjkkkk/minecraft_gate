package dev.timca.customenchants.util;

import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

public final class FoliaDispatch {
   private FoliaDispatch() {
   }

   public static void runGlobalFixedRate(Plugin plugin, Runnable task, long initialDelayTicks, long periodTicks) {
      Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> task.run(), initialDelayTicks, periodTicks);
   }

   public static void runAtEntityLater(Plugin plugin, Entity entity, Runnable task, long delayTicks) {
      entity.getScheduler().execute(plugin, task, null, delayTicks);
   }

   public static void runAtEntityFixedRate(Plugin plugin, Entity entity, BooleanSupplier task, long initialDelayTicks, long periodTicks) {
      entity.getScheduler().runAtFixedRate(plugin, t -> {
         if (!task.getAsBoolean()) {
            t.cancel();
         }
      }, null, initialDelayTicks, periodTicks);
   }
}
