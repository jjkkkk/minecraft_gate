package gate;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;

final class CharacterState {
   static String pack(ItemStack[] var0) {
      return Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(var0));
   }

   static ItemStack[] unpack(String var0) {
      return ItemStack.deserializeItemsFromBytes(Base64.getDecoder().decode(var0));
   }

   static void capture(Player var0, YamlConfiguration var1) {
      var1.set("state.inventory", pack(var0.getInventory().getContents()));
      var1.set("state.ender", pack(var0.getEnderChest().getContents()));
      var1.set("state.slot", var0.getInventory().getHeldItemSlot());
      var1.set("state.position", var0.getLocation());
      var1.set("state.bed", var0.getRespawnLocation(false));
      var1.set("state.food", var0.getFoodLevel());
      var1.set("state.saturation", var0.getSaturation());
      var1.set("state.exhaustion", var0.getExhaustion());
      var1.set("state.health", var0.getHealth());
      var1.set("state.absorption", var0.getAbsorptionAmount());
      var1.set("state.level", var0.getLevel());
      var1.set("state.progress", var0.getExp());
      var1.set("state.total", var0.getTotalExperience());
      var1.set("state.effects", new ArrayList(var0.getActivePotionEffects()));
      var1.set("state.fire", var0.getFireTicks());
      var1.set("state.freeze", var0.getFreezeTicks());
      var1.set("state.air", var0.getRemainingAir());
      var1.set("state.fall", var0.getFallDistance());
   }

   static void apply(Player var0, YamlConfiguration var1, Location var2) {
      boolean var4 = var1.contains("state.inventory");
      ItemStack[] var5 = var4 ? unpack(var1.getString("state.inventory")) : new ItemStack[var0.getInventory().getSize()];
      ItemStack[] var6 = var4 ? unpack(var1.getString("state.ender")) : new ItemStack[var0.getEnderChest().getSize()];
      Location var3 = var4 ? var1.getLocation("state.position") : var2;
      if (var3 != null && var3.getWorld() != null) {
         if (!var0.teleport(var3)) {
            throw new IllegalStateException("캐릭터 위치 이동이 취소되었습니다.");
         } else {
            var0.setGameMode(GameMode.SURVIVAL);
            var0.setInvulnerable(false);
            var0.setGravity(true);
            var0.setFlying(false);
            var0.setAllowFlight(false);
            var0.setVelocity(new Vector());
            var0.setItemOnCursor(null);
            var0.getInventory().setContents(var5);
            var0.getEnderChest().setContents(var6);
            var0.getInventory().setHeldItemSlot(var1.getInt("state.slot", 0));
            var0.clearActivePotionEffects();

            for (Object var7 : var1.getList("state.effects", List.of())) {
               if (var7 instanceof PotionEffect var9) {
                  var0.addPotionEffect(var9);
               }
            }

            var0.setHealth(Math.clamp(var1.getDouble("state.health", 20.0), 0.1, var0.getAttribute(Attribute.MAX_HEALTH).getValue()));
            var0.setAbsorptionAmount(var1.getDouble("state.absorption", 0.0));
            var0.setFoodLevel(var1.getInt("state.food", 20));
            var0.setSaturation((float)var1.getDouble("state.saturation", 5.0));
            var0.setExhaustion((float)var1.getDouble("state.exhaustion", 0.0));
            var0.setLevel(var1.getInt("state.level"));
            var0.setExp((float)var1.getDouble("state.progress"));
            var0.setTotalExperience(var1.getInt("state.total"));
            var0.setRespawnLocation(var1.getLocation("state.bed"), false);
            var0.setFireTicks(var1.getInt("state.fire"));
            var0.setFreezeTicks(var1.getInt("state.freeze"));
            var0.setRemainingAir(var1.getInt("state.air", var0.getMaximumAir()));
            var0.setFallDistance((float)var1.getDouble("state.fall"));
         }
      } else {
         throw new IllegalStateException("저장 월드를 불러올 수 없습니다.");
      }
   }
}
