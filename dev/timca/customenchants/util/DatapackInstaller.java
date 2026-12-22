package dev.timca.customenchants.util;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class DatapackInstaller {
   private DatapackInstaller() {
   }

   public static boolean install(Plugin plugin) {
      File jarFile = pluginFile(plugin);
      if (jarFile == null) {
         return false;
      } else {
         String worldName = Bukkit.getWorlds().isEmpty() ? "world" : ((World)Bukkit.getWorlds().get(0)).getName();
         File worldRoot = new File(Bukkit.getWorldContainer(), worldName);
         File target = new File(worldRoot, "datapacks" + File.separator + "customenchants");
         boolean changed = false;

         try (JarFile jar = new JarFile(jarFile)) {
            Enumeration<JarEntry> entries = jar.entries();

            while (entries.hasMoreElements()) {
               JarEntry entry = entries.nextElement();
               String name = entry.getName();
               if (!entry.isDirectory() && name.startsWith("data/")) {
                  File out = new File(target, name);
                  if (!out.isFile() || out.length() != entry.getSize()) {
                     out.getParentFile().mkdirs();

                     try (
                        InputStream in = jar.getInputStream(entry);
                        FileOutputStream fos = new FileOutputStream(out);
                     ) {
                        in.transferTo(fos);
                     }

                     changed = true;
                  }
               }
            }
         } catch (IOException var24) {
            plugin.getLogger().severe("Could not extract bundled datapack: " + var24.getMessage());
            return false;
         }

         File mcmeta = new File(target, "pack.mcmeta");
         if (!mcmeta.isFile()) {
            int format = detectPackFormat();
            String content = "{\"pack\":{\"pack_format\":"
               + format
               + ",\"supported_formats\":{\"min_inclusive\":26,\"max_inclusive\":9999},\"description\":\"CustomEnchants enchantments\"}}";

            try (Writer w = new OutputStreamWriter(new FileOutputStream(mcmeta), StandardCharsets.UTF_8)) {
               w.write(content);
            } catch (IOException var20) {
               plugin.getLogger().severe("Could not write pack.mcmeta: " + var20.getMessage());
               return false;
            }

            changed = true;
         }

         if (changed) {
            plugin.getLogger().info("Installed enchantment datapack into " + target.getPath());
         }

         return changed;
      }
   }

   private static int detectPackFormat() {
      try {
         Object unsafe = Bukkit.getUnsafe();

         for (Method m : unsafe.getClass().getMethods()) {
            if (m.getParameterCount() == 0
               && (m.getReturnType() == int.class || m.getReturnType() == Integer.class)
               && m.getName().toLowerCase().contains("datapack")
               && m.invoke(unsafe) instanceof Integer i
               && i > 0) {
               return i;
            }
         }
      } catch (Throwable var7) {
      }

      return 48;
   }

   private static File pluginFile(Plugin plugin) {
      try {
         Method m = JavaPlugin.class.getDeclaredMethod("getFile");
         m.setAccessible(true);
         return m.invoke(plugin) instanceof File f ? f : null;
      } catch (Throwable var4) {
         return null;
      }
   }
}
