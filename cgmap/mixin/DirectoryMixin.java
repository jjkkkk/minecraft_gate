package cgmap.mixin;

import cgmap.Bridge;
import java.io.File;
import journeymap.client.io.FileHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FileHandler.class, remap = false)
abstract class DirectoryMixin {
   @Inject(method = "getJMWorldDirForWorldId", at = @At("HEAD"), cancellable = true)
   private static void profile(Minecraft var0, String var1, CallbackInfoReturnable<File> var2) {
      File var3 = Bridge.directory;
      if (Bridge.managed && var3 != null && var0.level != null) {
         var2.setReturnValue(var3);
      }
   }
}
