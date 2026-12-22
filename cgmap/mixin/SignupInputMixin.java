package cgmap.mixin;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EditBox.class)
abstract class SignupInputMixin {
   @Inject(method = "insertText", at = @At("HEAD"), cancellable = true)
   private void validate(String var1, CallbackInfo var2) {
      Component var3 = ((EditBox)(Object)this).getMessage();
      ComponentContents var5;
      if (var3 != null && (var5 = var3.getContents()) instanceof TranslatableContents) {
         TranslatableContents var4 = (TranslatableContents)var5;
         if (var4.getKey().equals("charactergate.signup.id") && !var1.matches("[A-Za-z]*")) {
            var2.cancel();
         }

         if (var4.getKey().equals("charactergate.signup.name") && !var1.matches("[가-힣A-Za-z0-9]*")) {
            var2.cancel();
         }
      }
   }
}
