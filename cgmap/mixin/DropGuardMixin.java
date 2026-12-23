package cgmap.mixin;

import cgmap.PackState;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
abstract class DropGuardMixin {
    @Inject(method="drop(Z)Z",at=@At("HEAD"),cancellable=true)
    private void cgPreventDrop(boolean stack,CallbackInfoReturnable<Boolean> ci){
        if(PackState.locked(((LocalPlayer)(Object)this).getInventory().getSelectedSlot()))ci.setReturnValue(false);
    }
}
