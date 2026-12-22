package cafe.login.mixin;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
abstract class LoginScreenMixin {
   @Unique
   private EditBox cafe$id;
   @Unique
   private EditBox cafe$pin;
   @Unique
   private Button cafe$submit;

   @Unique
   private void cafe$scan(ContainerEventHandler var1) {
      for (GuiEventListener var2 : var1.children()) {
         ComponentContents var6;
         if (var2 instanceof EditBox var4 && (var6 = var4.getMessage().getContents()) instanceof TranslatableContents) {
            TranslatableContents var5 = (TranslatableContents)var6;
            if (var5.getKey().equals("charactergate.login.secret")) {
               this.cafe$pin = var4;
            }

            if (var5.getKey().equals("charactergate.login.character")) {
               this.cafe$id = var4;
            }
         }

         if (var2 instanceof Button var7 && var7.getMessage().getString().equals("로그인")) {
            this.cafe$submit = var7;
         }

         if (var2 instanceof ContainerEventHandler var8) {
            this.cafe$scan(var8);
         }
      }
   }

   @Unique
   private boolean cafe$focus(ContainerEventHandler var1, EditBox var2) {
      for (GuiEventListener var3 : var1.children()) {
         if (var3 == var2 || var3 instanceof ContainerEventHandler var5 && this.cafe$focus(var5, var2)) {
            var1.setFocused(var3);
            return true;
         }
      }

      return false;
   }

   @Inject(method = "init(II)V", at = @At("RETURN"))
   private void cafe$setup(int var1, int var2, CallbackInfo var3) {
      this.cafe$id = null;
      this.cafe$pin = null;
      this.cafe$submit = null;
      if ((Object)this instanceof DialogScreen var4) {
         this.cafe$scan(var4);
         if (this.cafe$pin != null && this.cafe$id != null && this.cafe$submit != null) {
            this.cafe$focus(var4, this.cafe$id.getValue().isEmpty() ? this.cafe$id : this.cafe$pin);
         }
      }
   }

   @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
   private void cafe$key(KeyEvent var1, CallbackInfoReturnable<Boolean> var2) {
      if (this.cafe$id != null && this.cafe$pin != null && this.cafe$submit != null) {
         if (this.cafe$id.isFocused() && var1.key() == 258 && !var1.hasShiftDown()) {
            this.cafe$focus((Screen)(Object)this, this.cafe$pin);
            var2.setReturnValue(true);
         } else if (this.cafe$pin.isFocused() && (var1.key() == 257 || var1.key() == 335)) {
            if (this.cafe$submit.active) {
               this.cafe$submit.onPress(var1);
            }

            var2.setReturnValue(true);
         }
      }
   }
}
