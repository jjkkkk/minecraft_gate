package cafe.login.mixin;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EditBox.class)
abstract class PinMixin {
   @Unique
   private boolean cafe$secret() {
      ComponentContents var2;
      if ((var2 = ((EditBox)(Object)this).getMessage().getContents()) instanceof TranslatableContents) {
         TranslatableContents var1 = (TranslatableContents)var2;
         if (var1.getKey().equals("charactergate.login.secret")) {
            return true;
         }
      }

      return false;
   }

   @Inject(method = "applyFormat", at = @At("HEAD"), cancellable = true)
   private void cafe$mask(String var1, int var2, CallbackInfoReturnable<FormattedCharSequence> var3) {
      if (this.cafe$secret()) {
         var3.setReturnValue(FormattedCharSequence.forward("●".repeat(var1.length()), Style.EMPTY));
      }
   }

   @Inject(method = "insertText", at = @At("HEAD"), cancellable = true)
   private void cafe$digits(String var1, CallbackInfo var2) {
      if (this.cafe$secret() && !var1.matches("[0-9]*")) {
         var2.cancel();
      }
   }

   @Inject(method = "createNarrationMessage", at = @At("HEAD"), cancellable = true)
   private void cafe$narrate(CallbackInfoReturnable<MutableComponent> var1) {
      if (this.cafe$secret()) {
         var1.setReturnValue(Component.literal("비밀번호"));
      }
   }
}
