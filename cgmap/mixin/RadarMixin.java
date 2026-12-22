package cgmap.mixin;

import cgmap.Bridge;
import java.util.List;
import journeymap.client.model.entity.EntityDTO;
import journeymap.client.model.entity.EntityHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EntityHelper.class, remap = false)
abstract class RadarMixin {
   @Inject(method = {"getMobsNearby", "getAnimalsNearby", "getVillagersNearby", "getAmbientCreaturesNearby"}, at = @At("HEAD"), cancellable = true)
   private static void hideCreatures(CallbackInfoReturnable<List<EntityDTO>> var0) {
      if (Bridge.managed) {
         var0.setReturnValue(List.of());
      }
   }
}
