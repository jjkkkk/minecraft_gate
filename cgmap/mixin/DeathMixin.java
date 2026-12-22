package cgmap.mixin;

import cgmap.Bridge;
import journeymap.client.event.handlers.DeathPointHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DeathPointHandler.class, remap = false)
abstract class DeathMixin {
   @Inject(method = "handlePlayerDeath", at = @At("HEAD"), cancellable = true)
   private void serverDeaths(CallbackInfo var1) {
      if (Bridge.managed) {
         var1.cancel();
      }
   }
}
