package cgmap.mixin;

import cgmap.BackpackKey;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = KeyboardHandler.class, priority = 1100)
abstract class BackpackKeyMixin {
   @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
   private void charactermap$openCarriedBackpack(long var1, int var3, KeyEvent var4, CallbackInfo var5) {
      Minecraft var6 = Minecraft.getInstance();
      cgmap.InputSupport.observed(var3,var4);
      if (var3 == 1 && var6.getWindow().handle() == var1 && BackpackKey.openFromWorld(var6, var4)) {
         var5.cancel();
      }
   }
}
