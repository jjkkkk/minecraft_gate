package gate;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

final class WaypointAccess {
   static boolean command(Gate var0, CommandSender var1, Command var2, String var3, String[] var4) {
      if (!var2.getName().equalsIgnoreCase("waypoint")) {
         return ManualRuins.command(var0, var1, var2, var3, var4);
      } else if (var1 instanceof Player var5) {
         Location var6 = var5.getLocation();
         int var7 = var0.frontier.region(var6);
         if (var0.frontier.built(var7) && var0.frontier.inside(var6, var7, 5.0)) {
            Block var8 = var0.waystones.core(var7);
            if (var8.getType() != Material.CHISELED_STONE_BRICKS) {
               var5.sendMessage("유적 중앙 이동석을 찾을 수 없습니다.");
               return true;
            } else {
               var0.waystones.click(new PlayerInteractEvent(var5, Action.RIGHT_CLICK_BLOCK, null, var8, BlockFace.UP, EquipmentSlot.HAND));
               return true;
            }
         } else {
            var5.sendMessage("유적 중앙 이동석 옆에서 /이동석을 입력하세요.");
            return true;
         }
      } else {
         var1.sendMessage("게임 안에서 이동석 옆에 서서 사용하세요.");
         return true;
      }
   }
}
