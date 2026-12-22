package gate;

import java.awt.Polygon;
import java.util.ArrayList;
import java.util.List;

final class Territory {
   final List<Integer> vertices = new ArrayList<>();
   final Polygon bounds = new Polygon();

   Territory(int var1, int var2, long var3) {
      double var5 = Math.floorMod(var3, 6283) / 1000.0;
      int var7 = var1 - 1000;
      int var8 = var2 - 1000;

      for (int var9 = 0; var9 < 4; var9++) {
         for (int var10 = 0; var10 < 2000; var10 += 40) {
            double var11 = var7 + switch (var9) {
               case 0 -> var10;
               case 1 -> 2000;
               case 2 -> 2000 - var10;
               default -> 0;
            };

            double var13 = var8 + switch (var9) {
               case 0 -> 0;
               case 1 -> var10;
               case 2 -> 2000;
               default -> 2000 - var10;
            };
            var11 += 320.0 * Math.sin(var11 / 1180.0 - var5);
            var13 += 350.0 * Math.cos(var13 / 1260.0 + var5);
            var11 += 490.0 * Math.sin(var13 / 980.0 + var5) + 148.0 * Math.sin(var13 / 340.0 - var5);
            var13 += 436.0 * Math.sin(var11 / 760.0 - var5) + 130.0 * Math.cos(var11 / 320.0 + var5);
            int var15 = (int)Math.round(var11);
            int var16 = (int)Math.round(var13);
            this.bounds.addPoint(var15, var16);
            this.vertices.add(var15);
            this.vertices.add(var16);
         }
      }
   }

   static int id(int var0, int var1) {
      return 1 + (var0 + 16384 << 15) + var1 + 16384;
   }

   static int centerX(int var0) {
      return ((var0 - 1 >>> 15) - 16384) * 2000;
   }

   static int centerZ(int var0) {
      return ((var0 - 1 & 32767) - 16384) * 2000;
   }

   boolean contains(double var1, double var3) {
      return this.bounds.contains(var1, var3);
   }
}
