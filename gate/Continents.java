package gate;

import java.io.IOException;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;

final class Continents {
   static Location spawn(Gate var0, String var1) throws IOException {
      ConfigurationSection var2 = var0.getConfig().getConfigurationSection("continents." + var1);
      if (var2 == null) {
         throw new IOException("출생 대륙 설정 누락: " + var1);
      } else {
         World var3 = var2.getString("world", "").isBlank() ? var0.spawn().getWorld() : Bukkit.getWorld(var2.getString("world"));
         if (var3 == null) {
            throw new IOException("출생 월드 없음: " + var1);
         } else {
            int var4 = var2.getInt("x");
            int var5 = var2.getInt("z");

            for (int var6 = 0; var6 <= 16; var6++) {
               for (int var7 = -var6; var7 <= var6; var7++) {
                  for (int var8 = -var6; var8 <= var6; var8++) {
                     if (Math.max(Math.abs(var7), Math.abs(var8)) == var6) {
                        int var9 = var4 + var7;
                        int var10 = var5 + var8;
                        if (var3.getWorldBorder().isInside(new Location(var3, var9 + 0.5, 64.0, var10 + 0.5))) {
                           int var11 = var2.isInt("y") ? var2.getInt("y") : var3.getHighestBlockYAt(var9, var10, HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
                           if (var11 > var3.getMinHeight() && var11 + 1 < var3.getMaxHeight()) {
                              Block var12 = var3.getBlockAt(var9, var11, var10);
                              Block var13 = var12.getRelative(0, -1, 0);
                              if (var13.getType().isSolid()
                                 && !Set.of(Material.MAGMA_BLOCK, Material.CACTUS, Material.CAMPFIRE, Material.SOUL_CAMPFIRE, Material.POWDER_SNOW)
                                    .contains(var13.getType())
                                 && var12.isEmpty()
                                 && var12.getRelative(0, 1, 0).isEmpty()) {
                                 return new Location(var3, var9 + 0.5, var11, var10 + 0.5);
                              }
                           }
                        }
                     }
                  }
               }
            }

            if (!var2.isInt("y") && var2.getBoolean("allow-landing-platform", true)) {
               int var14 = var3.getHighestBlockYAt(var4, var5, HeightMap.WORLD_SURFACE);
               Block var15 = var3.getBlockAt(var4, var14 + 1, var5);
               Location var16 = new Location(var3, var4 + 0.5, var14 + 2, var5 + 0.5);
               if (var14 + 3 < var3.getMaxHeight()
                  && var3.getWorldBorder().isInside(var16)
                  && var15.isEmpty()
                  && var15.getRelative(0, 1, 0).isEmpty()
                  && var15.getRelative(0, 2, 0).isEmpty()) {
                  var15.setType(Material.SMOOTH_STONE);
                  return var16;
               }
            }

            throw new IOException("안전한 출생 좌표 없음: " + var1);
         }
      }
   }
}
