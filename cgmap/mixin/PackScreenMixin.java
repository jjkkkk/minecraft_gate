package cgmap.mixin;

import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ContainerScreen.class)
abstract class PackScreenMixin {
   @Inject(method="extractBackground",at=@At("HEAD"),cancellable=true)
   private void cgPanel(CallbackInfo ci){
      if(((ContainerScreen)(Object)this).getTitle().getString().endsWith(" 배낭 · 하단 모듈"))ci.cancel();
   }
}
