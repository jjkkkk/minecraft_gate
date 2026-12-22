package cgmap.mixin;

import cgmap.AtlasView;
import journeymap.client.ui.minimap.MiniMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MiniMap.class, remap = false)
abstract class BiomeMixin {
   @Inject(method = "getBiome", at = @At("RETURN"), cancellable = true)
   private void region(CallbackInfoReturnable<String> var1) {
      String var2 = AtlasView.regionName;
      if (!var2.isEmpty()) {
         var1.setReturnValue((String)var1.getReturnValue() + " · " + var2);
      }
   }
}
