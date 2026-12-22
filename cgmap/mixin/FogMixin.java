package cgmap.mixin;

import cgmap.FogHint;
import java.util.List;
import journeymap.client.render.map.MapRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MapRenderer.class, remap = false)
abstract class FogMixin {
   @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphicsExtractor;DDFZLjava/util/List;DD)V", at = @At("RETURN"))
   private void hint(GuiGraphicsExtractor var1, double var2, double var4, float var6, boolean var7, List<?> var8, double var9, double var11, CallbackInfo var13) {
      FogHint.draw((MapRenderer)(Object)this, var1, var2, var4);
   }
}
