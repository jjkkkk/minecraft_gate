package cgmap.mixin;

import cgmap.Bridge;
import journeymap.client.model.entity.EntityDTO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EntityDTO.class, remap = false)
abstract class NameMixin {
   @Shadow
   public String username;

   @Inject(method = "update", at = @At("RETURN"))
   private void characterName(LivingEntity var1, boolean var2, CallbackInfo var3) {
      if (Bridge.managed && var1 instanceof Player) {
         ClientPacketListener var4 = Minecraft.getInstance().getConnection();
         PlayerInfo var5 = var4 == null ? null : var4.getPlayerInfo(var1.getUUID());
         if (var5 != null && var5.getTabListDisplayName() != null) {
            this.username = var5.getTabListDisplayName().getString();
         }
      }
   }
}
