package cgmap;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class BackpackKey implements ClientModInitializer {
   private static final String COMMAND = "charactergate:backpack";
   private static KeyMapping open;

   private boolean reduced;
   private void fit(Minecraft mc){
      var screen=mc.gui.screen();var window=mc.getWindow();
      if(screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen){
         String title=screen.getTitle().getString();
         if(title.endsWith("배낭 · 하단 모듈")){
            int rows=((net.minecraft.client.gui.screens.inventory.ContainerScreen)screen).getMenu().slots.size()/9-5;
            int need=new BagLayout(rows,title.startsWith("[63]")?2:title.startsWith("[54]")?1:0,false).height()+4;
            if(window.getGuiScaledHeight()<need&&window.getGuiScale()>1){
               reduced=true;
               window.setGuiScale(Math.max(1,window.getHeight()/need));
               screen.resize(window.getGuiScaledWidth(),window.getGuiScaledHeight());
            }
            return;
         }
      }
      if(reduced){reduced=false;mc.resizeGui();}
   }
   public void onInitializeClient() {
      ClientTickEvents.END_CLIENT_TICK.register(this::fit);
      Glow.init();
      External.init();ClientTickEvents.END_CLIENT_TICK.register(mc->External.tick());
      open = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.charactermap.open_backpack", 66, Category.INVENTORY));
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)var0 -> {
         InputSupport.tick(var0);
         if (open.consumeClick()) {
            while (open.consumeClick()) {
            }

            if (var0.gui.screen() == null) {
               send(var0, "");
            }
         }
      });
   }

   public static boolean openHovered(KeyEvent var0, Slot var1) {
      if (InputSupport.chest(open, var0, var1)) {
         return true;
      } else {
         Minecraft var2 = Minecraft.getInstance();
         if (open != null && open.matches(var0) && var2.player != null && var1 != null && var1.container == var2.player.getInventory() && var1.hasItem()) {
            int var3 = var1.getContainerSlot();
            return (var3 < 0 || var3 >= 36) && var3 != 40 ? false : (isBackpack(var1.getItem()) || var1.getItem().getItem() instanceof net.minecraft.world.item.BlockItem block && block.getBlock() instanceof net.minecraft.world.level.block.ShulkerBoxBlock) && send(var2, " slot " + var3);
         } else {
            return false;
         }
      }
   }

   public static boolean openFromWorld(Minecraft var0, KeyEvent var1) {
      if (open != null && open.matches(var1) && var0.gui.screen() == null && var0.player != null) {
         Inventory var2 = var0.player.getInventory();
         if (isBackpack(var0.player.getOffhandItem())) {
            return send(var0, "");
         } else {
            for (int var3 = 0; var3 < 36; var3++) {
               if (isBackpack(var2.getItem(var3))) {
                  return send(var0, "");
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean isBackpack(ItemStack var0) {
      CustomData var1 = (CustomData)var0.get(DataComponents.CUSTOM_DATA);
      return var1 != null && var1.copyTag().getCompoundOrEmpty("PublicBukkitValues").contains("charactergate:backpack_tier");
   }

   private static boolean send(Minecraft var0, String var1) {
      ClientPacketListener var2 = var0.getConnection();
      if (var0.player != null && var2 != null && var2.getCommands().getRoot().getChild("charactergate:backpack") != null) {
         var2.sendCommand("charactergate:backpack" + var1);
         return true;
      } else {
         return false;
      }
   }
}
