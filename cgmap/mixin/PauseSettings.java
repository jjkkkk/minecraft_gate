package cgmap.mixin;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(PauseScreen.class)
abstract class PauseSettings extends Screen {
    protected PauseSettings(Component title){super(title);}
    @Inject(method="init",at=@At("TAIL"))
    private void gateSettings(CallbackInfo ci){
        if(cgmap.PackState.active)addRenderableWidget(Button.builder(Component.literal("서버 설정"),b->minecraft.gui.setScreen(new cgmap.Settings(this))).bounds(width-84,5,79,20).build());
    }
}
