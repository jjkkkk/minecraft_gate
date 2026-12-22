package gate;

import gate.Gate.Session;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerRespawnEvent.RespawnReason;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.RecipeChoice.MaterialChoice;
import org.bukkit.persistence.PersistentDataType;

final class Homes implements Listener {
   final Gate g;
   final NamespacedKey key;
   final Path file;
   final YamlConfiguration db;

   Homes(Gate var1) throws Exception {
      this.g = var1;
      this.key = new NamespacedKey(var1, "return_stone");
      this.file = var1.getDataFolder().toPath().resolve("stones.yml");
      this.db = Files.exists(this.file) ? Profiles.read(this.file) : new YamlConfiguration();
      ShapedRecipe var2 = new ShapedRecipe(this.key, this.item());
      var2.shape(new String[]{"BBB", "BBB", "BBB"}).setIngredient('B', new MaterialChoice(Tag.BEDS));
      Bukkit.addRecipe(var2);
   }

   ItemStack item() {
      ItemStack var1 = new ItemStack(Material.LODESTONE);
      var1.editMeta(var1x -> {
         var1x.displayName(Component.text("귀환석"));
         var1x.getPersistentDataContainer().set(Starlight.ID,PersistentDataType.STRING,"charactergate:return_stone");
         var1x.getPersistentDataContainer().set(this.key, PersistentDataType.BYTE, (byte)1);
      });
      return var1;
   }

   String id(Player var1) {
      Session var2 = (Session)this.g.live.get(var1.getUniqueId());
      return var2 == null ? "" : var2.id();
   }

   String pos(Block var1) {
      return var1.getWorld().getUID() + "_" + var1.getX() + "_" + var1.getY() + "_" + var1.getZ();
   }

   Block at(String var1) {
      String[] var2 = var1.split("_");
      World var3 = Bukkit.getWorld(UUID.fromString(var2[0]));
      return var3 == null ? null : var3.getBlockAt(Integer.parseInt(var2[1]), Integer.parseInt(var2[2]), Integer.parseInt(var2[3]));
   }

   void save() {
      try {
         Profiles.write(this.file, this.db);
      } catch (Exception var2) {
         throw new IllegalStateException(var2);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void place(BlockPlaceEvent var1) {
      if (var1.getItemInHand().getType()==Material.LODESTONE && Starlight.id(var1.getItemInHand()).equals("charactergate:return_stone") && var1.getItemInHand().getPersistentDataContainer().has(this.key)) {
         String var2 = this.id(var1.getPlayer());
         if (var2.isEmpty()) {
            var1.setCancelled(true);
         } else {
            String var3 = this.pos(var1.getBlock());
            this.db.set(var3, var2 + ":new");

            try {
               this.save();
            } catch (Exception var4) {
               this.db.set(var3, null);
               var1.setCancelled(true);
               return;
            }

            var1.getPlayer().sendMessage("귀환석을 우클릭해 지점을 등록하세요.");
         }
      }
   }

   @EventHandler
   public void click(PlayerInteractEvent var1) {
      if (var1.getAction() == Action.RIGHT_CLICK_BLOCK && var1.getHand() == EquipmentSlot.HAND) {
         Block var2 = var1.getClickedBlock();
         String var3 = this.pos(var2);
         String var4 = this.db.getString(var3, "");
         if (var4.endsWith(":new") || var4.endsWith(":home")) {
            var1.setCancelled(true);
            Player var5 = var1.getPlayer();
            String var6 = this.id(var5);
            if (!var4.startsWith(var6 + ":")) {
               var5.sendMessage("다른 캐릭터의 귀환석입니다.");
            } else if (var4.endsWith(":home")) {
               var5.sendMessage("현재 등록된 귀환석입니다.");
            } else {
               UI.ask(
                  var5,
                  "귀환석 등록",
                  var2.getWorld().getName() + " (" + var2.getX() + ", " + var2.getY() + ", " + var2.getZ() + ")에 색유리 이글루를 만들고 등록합니다. 네 번째부터 가장 오래된 집이 폐허가 됩니다.",
                  List.of(),
                  var6x -> {
                     if (var6.equals(this.id(var5))
                        && var4.equals(this.db.getString(var3))
                        && var2.getType() == Material.LODESTONE
                        && var5.getWorld() == var2.getWorld()
                        && var5.getLocation().distanceSquared(var2.getLocation()) < 64.0) {
                        this.build(var5, var2, var6);
                     }
                  }
               );
            }
         }
      }
   }

   void build(Player var1, Block var2, String var3) {
      ArrayList<Block> var4 = new ArrayList();

      for (int var5 = 0; var5 <= 3; var5++) {
         for (int var6 = -2; var6 <= 2; var6++) {
            for (int var7 = -2; var7 <= 2; var7++) {
               int var8 = Math.max(Math.abs(var6), Math.abs(var7));
               if ((var6 != 0 || var5 != 0 || var7 != 0) && Math.abs(var6) + Math.abs(var7) != 4 && (var5 != 3 || var8 != 2)) {
                  Block var9 = var2.getRelative(var6, var5, var7);
                  if (var9.getY() >= var9.getWorld().getMaxHeight()
                     || !var9.getWorld().getWorldBorder().isInside(var9.getLocation())
                     || !var9.getType().isAir()
                     || this.db.contains(this.pos(var9))) {
                     var1.sendMessage("귀환석 높이부터 가로·세로 5칸, 높이 4칸을 비워 주세요.");
                     return;
                  }

                  if ((var6 != 0 || var7 != 2 || var5 != 1 && var5 != 2)
                     && (var5 == 0 || var8 == 2 || var5 == 3 || var5 == 2 && Math.abs(var6) + Math.abs(var7) == 3)) {
                     var4.add(var9);
                  }
               }
            }
         }
      }

      String var18 = this.pos(var2);
      String var19 = this.db.saveToString();
      List var20 = this.cores(var3);
      ArrayList<Block> var21 = new ArrayList();
      if (var20.size() >= 3) {
         String var22 = (String)var20.get(0);
         Block var10 = this.at(var22);
         if (var10 == null) {
            var1.sendMessage("오래된 집의 월드를 먼저 불러와 주세요.");
            return;
         }

         for (int var11 = -2; var11 <= 2; var11++) {
            for (int var12 = 0; var12 <= 3; var12++) {
               for (int var13 = -2; var13 <= 2; var13++) {
                  Block var14 = var10.getRelative(var11, var12, var13);
                  String var15 = this.pos(var14);
                  if (var15.equals(var22) || (var3 + ":glass").equals(this.db.getString(var15)) && var22.equals(this.db.getString("parts." + var15, var22))) {
                     var21.add(var14);
                     this.db.set(var15, null);
                     this.db.set("parts." + var15, null);
                  }
               }
            }
         }

         this.db.set("created." + var22, null);
      }

      this.db.set(var18, var3 + ":home");
      this.db.set("created." + var18, System.currentTimeMillis());
      var4.forEach(var3x -> {
         this.db.set(this.pos(var3x), var3 + ":glass");
         this.db.set("parts." + this.pos(var3x), var18);
      });

      try {
         this.save();
      } catch (Exception var17) {
         try {
            this.db.loadFromString(var19);
         } catch (Exception var16) {
         }

         var1.sendMessage("저장에 실패했습니다.");
         return;
      }

      var4.forEach(var0 -> var0.setType(Material.LIGHT_BLUE_STAINED_GLASS, false));

      for (Block var23 : var21) {
         if (var23.getType() == Material.LODESTONE) {
            var23.setType(Material.CRACKED_STONE_BRICKS, false);
         } else if (var23.getType() == Material.LIGHT_BLUE_STAINED_GLASS) {
            var23.setType(
               var23.getY() == var21.stream().mapToInt(Block::getY).min().orElse(0) && Math.floorMod(var23.getX() + var23.getZ(), 3) == 0
                  ? Material.MOSSY_COBBLESTONE
                  : Material.AIR,
               false
            );
         }
      }

      var1.sendMessage("귀환석을 등록했습니다. 보유 " + this.cores(var3).size() + "/3");
      this.g.atlas.send(var1);
   }

   List<String> cores(String var1) {
      return this.db
         .getKeys(false)
         .stream()
         .filter(var2 -> (var1 + ":home").equals(this.db.getString(var2)))
         .sorted(Comparator.comparingLong(var1x -> this.db.getLong("created." + var1x, 0L)))
         .toList();
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void destroy(BlockBreakEvent var1) {
      if (this.db.contains(this.pos(var1.getBlock()))) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void entityBlock(EntityChangeBlockEvent var1) {
      if (this.db.contains(this.pos(var1.getBlock()))) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void blast(EntityExplodeEvent var1) {
      var1.blockList().removeIf(var1x -> this.db.contains(this.pos(var1x)));
   }

   @EventHandler
   public void blast(BlockExplodeEvent var1) {
      var1.blockList().removeIf(var1x -> this.db.contains(this.pos(var1x)));
   }

   @EventHandler
   public void push(BlockPistonExtendEvent var1) {
      if (var1.getBlocks().stream().anyMatch(var1x -> this.db.contains(this.pos(var1x)))) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void pull(BlockPistonRetractEvent var1) {
      if (var1.getBlocks().stream().anyMatch(var1x -> this.db.contains(this.pos(var1x)))) {
         var1.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGH)
   public void respawn(PlayerRespawnEvent var1) {
      if (var1.getRespawnReason() == RespawnReason.DEATH && !var1.isBedSpawn() && !var1.isAnchorSpawn()) {
         String var2 = this.id(var1.getPlayer());

         for (String var3 : this.cores(var2).reversed()) {
            Block var5 = this.at(var3);
            if (var5 != null
               && var5.getType() == Material.LODESTONE
               && var5.getRelative(0, 1, 0).getType().isAir()
               && var5.getRelative(0, 2, 0).getType().isAir()) {
               var1.setRespawnLocation(var5.getLocation().add(0.5, 1.0, 0.5));
               return;
            }
         }
      }
   }
}
