package cgmap.mixin;
import cgmap.Grid;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(ClientTooltipComponent.class)
interface GridMixin {
    @Inject(method="create(Lnet/minecraft/world/inventory/tooltip/TooltipComponent;)Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;",at=@At("HEAD"),cancellable=true)
    private static void grid(TooltipComponent t,CallbackInfoReturnable<ClientTooltipComponent> ci){
        if(t instanceof Grid g)ci.setReturnValue(g);
    }
}
