package cgmap.mixin;

import cgmap.TravelView;
import journeymap.client.render.map.MapRenderer;
import journeymap.client.ui.fullscreen.Fullscreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Fullscreen.class, remap = false)
abstract class TravelScreenMixin {
   @Shadow
   @Final
   private static MapRenderer mapRenderer;

   @Inject(method = "drawMap", at = @At("RETURN"))
   private void destinations(GuiGraphicsExtractor var1, int var2, int var3, CallbackInfo var4) {
      TravelView.draw((Fullscreen)(Object)this, mapRenderer, var1, var2, var3);
   }

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void pick(MouseButtonEvent var1, boolean var2, CallbackInfoReturnable<Boolean> var3) {
      if (var1.button() == 0 && TravelView.pick((Fullscreen)(Object)this, mapRenderer, var1.x(), var1.y())) {
         var3.setReturnValue(true);
      }
   }
}
