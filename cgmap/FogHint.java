package cgmap;

import cgmap.mixin.HolderLock;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.geom.Point2D.Double;
import java.util.HashMap;
import java.util.concurrent.locks.ReentrantLock;
import journeymap.api.v2.common.Context.UI;
import journeymap.client.model.map.MapState;
import journeymap.client.model.region.ImageHolder;
import journeymap.client.model.region.RegionCoord;
import journeymap.client.model.region.RegionImageCache;
import journeymap.client.model.region.RegionImageSet;
import journeymap.client.render.map.MapRenderer;
import journeymap.client.ui.fullscreen.Fullscreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;

public final class FogHint {
   static Nearby.Point point;
   static String dimension;

   static void clear() {
      point = null;
      dimension = null;
   }

   static boolean unmapped(NativeImage var0, int var1, int var2) {
      for (int var3 = 0; var3 < 16; var3++) {
         for (int var4 = 0; var4 < 16; var4++) {
            if (var0.getPixel(var1 + var4, var2 + var3) >>> 24 != 0) {
               return false;
            }
         }
      }

      return true;
   }

   public static void draw(MapRenderer var0, GuiGraphicsExtractor var1, double var2, double var4) {
      if (point != null
         && Bridge.held != null
         && var0.getUIState() != null
         && var0.getUIState().ui == UI.Fullscreen
         && var0.getUIState().dimension.identifier().toString().equals(dimension)) {
         MapState var6 = Fullscreen.state();
         if (var6.getWorldDir() != null && var6.getMapType() != null) {
            BlockPos var7 = point.pos();
            int var8 = var7.getX() >> 4;
            int var9 = var7.getZ() >> 4;
            Double var10 = var0.getBlockPixelInGridExact(var7.getX(), var7.getZ());
            Minecraft var11 = Minecraft.getInstance();
            double var12 = 60.0 * var0.getZoom() / 512.0;
            if (!(var10.x + var2 < -var12)
               && !(var10.y + var4 < -var12)
               && !(var10.x + var2 > var11.getWindow().getWidth() + var12)
               && !(var10.y + var4 > var11.getWindow().getHeight() + var12)) {
               HashMap var14 = new HashMap();

               for (int var15 = -2; var15 <= 2; var15++) {
                  for (int var16 = -2; var16 <= 2; var16++) {
                     int var17 = var16 * var16 + var15 * var15;
                     if (var17 <= 6) {
                        int var18 = var8 + var16;
                        int var19 = var9 + var15;
                        long var20 = (long)(var18 >> 5) << 32 ^ Integer.toUnsignedLong(var19 >> 5);
                        if (!var14.containsKey(var20)) {
                           RegionCoord var22 = RegionCoord.fromChunkPos(var6.getWorldDir(), var6.getMapType(), var18, var19);
                           RegionImageSet var23 = RegionImageCache.INSTANCE.getRegionImageSet(var22);
                           var14.put(var20, var23.getHolderAsyncLoad(var6.getMapType()));
                        }

                        ImageHolder var33 = (ImageHolder)var14.get(var20);
                        if (var33 != null) {
                           ReentrantLock var34 = ((HolderLock)var33).characterMapLock();
                           if (var34.tryLock()) {
                              boolean var24 = false;

                              try {
                                 if (var33.hasTexture()) {
                                    NativeImage var25 = var33.getImage();
                                    int var26 = (var18 & 31) * 16;
                                    int var27 = (var19 & 31) * 16;
                                    if (var25 != null && var25.getWidth() == 512 && var25.getHeight() == 512) {
                                       var24 = unmapped(var25, var26, var27);
                                    }
                                 }
                              } finally {
                                 var34.unlock();
                              }

                              if (var24) {
                                 Double var35 = var0.getBlockPixelInGridExact(var18 * 16, var19 * 16);
                                 Double var36 = var0.getBlockPixelInGridExact(var18 * 16 + 16, var19 * 16 + 16);
                                 int var37 = (int)Math.ceil(var35.x + var2 - 0.5);
                                 int var28 = (int)Math.ceil(var35.y + var4 - 0.5);
                                 int var29 = (int)Math.ceil(var36.x + var2 - 0.5);
                                 int var30 = (int)Math.ceil(var36.y + var4 - 0.5);
                                 if (var29 > var37 && var30 > var28) {
                                    var1.fill(var37, var28, var29, var30, 48 - var17 * 4 << 24 | 3561808);
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
