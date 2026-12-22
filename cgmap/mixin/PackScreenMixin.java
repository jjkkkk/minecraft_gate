package cgmap.mixin;

import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ContainerScreen.class)
abstract class PackScreenMixin {
   @ModifyArg(
      method = "extractBackground",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"
      ),
      index = 1
   )
   private Identifier backpackTexture(Identifier var1) {
      String var2 = ((ContainerScreen)(Object)this).getTitle().getString();
      return var2.endsWith(" 배낭 · 하단 모듈") ? Identifier.fromNamespaceAndPath("charactergate", "textures/gui/pack.png") : var1;
   }
}
