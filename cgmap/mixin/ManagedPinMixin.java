package cgmap.mixin;
import cgmap.AtlasView;
import journeymap.client.render.draw.DrawWayPointStep;
import journeymap.client.waypoint.ClientWaypointImpl;
import journeymap.client.ui.fullscreen.Fullscreen;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=DrawWayPointStep.class,remap=false)
abstract class ManagedPinMixin {
    @Shadow @Final public ClientWaypointImpl waypoint;
    @Inject(method="draw",at=@At("HEAD"),cancellable=true)
    private void cgManagedOnly(CallbackInfo ci){
        if(Minecraft.getInstance().gui.screen() instanceof Fullscreen && AtlasView.replaces(waypoint))ci.cancel();
    }
}
