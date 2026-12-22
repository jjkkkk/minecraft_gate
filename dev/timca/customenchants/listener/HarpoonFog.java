package dev.timca.customenchants.listener;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.UseCooldown;
import net.kyori.adventure.key.Key;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class HarpoonFog {
   public static final Key COOLDOWN_GROUP = Key.key("customenchants", "harpoon");

   private HarpoonFog() {
   }

   public static void ensure(ItemStack item) {
      if (item != null) {
         UseCooldown existing = (UseCooldown)item.getData(DataComponentTypes.USE_COOLDOWN);
         if (existing == null || !COOLDOWN_GROUP.equals(existing.cooldownGroup()) || !(existing.seconds() > 0.0F)) {
            item.setData(DataComponentTypes.USE_COOLDOWN, UseCooldown.useCooldown(1.0E-4F).cooldownGroup(COOLDOWN_GROUP));
         }
      }
   }

   public static void apply(Player player, int ticks) {
      player.setCooldown(COOLDOWN_GROUP, ticks);
   }
}
