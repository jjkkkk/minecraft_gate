package dev.timca.customenchants.command;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.java.JavaPlugin;
import net.kyori.adventure.text.Component;
public final class MiningGesture implements Listener {
    public static boolean skipTree(org.bukkit.event.block.BlockBreakEvent e){return e.getPlayer().getPersistentDataContainer().has(new org.bukkit.NamespacedKey("customenchants","lumberjack_disabled"));}
    public static void install(JavaPlugin plugin) {
        plugin.getServer().getPluginManager().registerEvents(new MiningGesture(),plugin);
    }
    @EventHandler(priority=EventPriority.HIGH)
    public void interact(PlayerInteractEvent event) {
        var player=event.getPlayer();
        if(event.getHand()!=EquipmentSlot.HAND || event.getAction()!=Action.RIGHT_CLICK_AIR || !player.isSneaking()) return;
        var tool=event.getItem();
        if(tool==null)return;
        boolean pick=tool.getType().name().endsWith("_PICKAXE");
        if(tool.getType().name().endsWith("_AXE")&&tool.getEnchantments().keySet().stream().anyMatch(e->e.getKey().toString().equals("customenchants:lumberjack"))){
            var key=new org.bukkit.NamespacedKey("customenchants","lumberjack_disabled");
            var data=player.getPersistentDataContainer(); boolean enabled=data.has(key);
            if(enabled)data.remove(key);else data.set(key,org.bukkit.persistence.PersistentDataType.BYTE,(byte)1);
            player.sendActionBar(Component.text("벌목 · "+(enabled?"켜짐":"꺼짐"))); event.setCancelled(true); return;
        }
        if(!pick && !tool.getType().name().endsWith("_SHOVEL"))return;
        var toggle=pick?MiningToggle.DRILL:MiningToggle.EXCAVATOR;
        String id=pick?"drill":"excavator";
        if(tool.getEnchantments().keySet().stream().noneMatch(e->e.getKey().toString().equals("customenchants:"+id))) return;
        if(player.performCommand("customenchants:"+id+" "+(toggle.enabledFor(player)?"off":"on"))){
            player.sendActionBar(Component.text((pick?"드릴":"굴착")+(toggle.enabledFor(player)?" · 켜짐":" · 꺼짐")));
            event.setCancelled(true);
        }
    }
}
