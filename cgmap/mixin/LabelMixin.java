package cgmap.mixin;

import cgmap.Bridge;
import java.lang.ref.WeakReference;
import journeymap.client.render.draw.DrawEntityStep;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DrawEntityStep.class, remap = false)
abstract class LabelMixin {
   @Shadow
   WeakReference<LivingEntity> entityRef;
   @Shadow
   Component customName;
   @Shadow
   Component playerTeamName;

   @Inject(method = "update", at = @At("RETURN"))
   private void label(CallbackInfo var1) {
      LivingEntity var3;
      if (Bridge.managed && (var3 = this.entityRef.get()) instanceof Player) {
         Player var2 = (Player)var3;
         ClientPacketListener var4 = Minecraft.getInstance().getConnection();
         PlayerInfo var5 = var4 == null ? null : var4.getPlayerInfo(var2.getUUID());
         if (var5 != null && var5.getTabListDisplayName() != null) {
            this.customName = var5.getTabListDisplayName();
            if (this.playerTeamName != null) {
               this.playerTeamName = this.customName;
            }
         }
      }
   }
}
