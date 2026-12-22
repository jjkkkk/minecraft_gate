package dev.timca.customenchants.util;

import java.lang.reflect.Method;
import org.bukkit.Bukkit;
import org.bukkit.entity.HumanEntity;

public final class Compat {
   private static final boolean COOLDOWN_KEY_API;

   private Compat() {
   }

   public static boolean cooldownKeyApi() {
      return COOLDOWN_KEY_API;
   }

   public static boolean harpoonFogSupported() {
      return COOLDOWN_KEY_API;
   }

   public static boolean hasBlockDropItemEvent() {
      String version = Bukkit.getBukkitVersion();
      String[] parts = version.split("[.\\-]");

      try {
         return Integer.parseInt(parts[0]) != 1 ? true : Integer.parseInt(parts[1]) >= 17;
      } catch (Exception var3) {
         return true;
      }
   }

   static {
      boolean cooldownKey = false;

      try {
         for (Method m : HumanEntity.class.getMethods()) {
            Class<?>[] params = m.getParameterTypes();
            if (m.getName().equals("setCooldown") && params.length == 2 && params[0].getName().equals("net.kyori.adventure.key.Key")) {
               cooldownKey = true;
               break;
            }
         }
      } catch (Throwable var6) {
      }

      COOLDOWN_KEY_API = cooldownKey;
   }
}
