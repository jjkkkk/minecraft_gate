package cgmap.mixin;

import cgmap.BackpackKey;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
abstract class BackpackHoverMixin {
   @Shadow
   protected Slot hoveredSlot;

   @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
   private void charactermap$openHoveredBackpack(KeyEvent var1, CallbackInfoReturnable<Boolean> var2) {
      var mc=net.minecraft.client.Minecraft.getInstance();
      if(hoveredSlot!=null&&mc.player!=null&&hoveredSlot.container==mc.player.getInventory()
         &&mc.options.keyDrop.matches(var1)&&cgmap.PackState.locked(hoveredSlot.getContainerSlot())){
         var2.setReturnValue(true);return;
      }
      if (BackpackKey.openHovered(var1, this.hoveredSlot)) {
         var2.setReturnValue(true);
      }
   }
}
