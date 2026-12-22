package dev.timca.customenchants.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

public final class MiningUtils {
   private static final Map<Material, int[]> BLOCK_XP = new HashMap<>();
   private static final Enchantment UNBREAKING = resolveEnchantment("UNBREAKING", "DURABILITY");
   private static final ThreadLocal<Boolean> SYNTHETIC = ThreadLocal.withInitial(() -> false);

   private MiningUtils() {
   }

   private static Enchantment resolveEnchantment(String... var0) {
      for (String var4 : var0) {
         Enchantment var5 = Enchantment.getByName(var4);
         if (var5 != null) {
            return var5;
         }
      }

      return null;
   }

   public static boolean isMiningTool(Material var0) {
      String var1 = var0.name();
      return var1.endsWith("_PICKAXE") || var1.endsWith("_AXE") || var1.endsWith("_SHOVEL") || var1.endsWith("_HOE") || var0 == Material.SHEARS;
   }

   public static List<Block> getAreaBlocks(Block var0, BlockFace var1, int var2) {
      ArrayList var3 = new ArrayList();

      for (int var4 = 0; var4 < var2; var4++) {
         Block var5 = var0.getRelative(var1, var4);

         for (int var6 = -1; var6 <= 1; var6++) {
            for (int var7 = -1; var7 <= 1; var7++) {
               Block var8 = var1 != BlockFace.UP && var1 != BlockFace.DOWN
                  ? (var1 != BlockFace.NORTH && var1 != BlockFace.SOUTH ? var5.getRelative(0, var7, var6) : var5.getRelative(var6, var7, 0))
                  : var5.getRelative(var6, 0, var7);
               if (!var3.contains(var8)) {
                  var3.add(var8);
               }
            }
         }
      }

      return var3;
   }

   public static BlockFace getFacing(Player var0) {
      float var1 = var0.getLocation().getPitch();
      if (var1 > 45.0F) {
         return BlockFace.DOWN;
      } else {
         return var1 < -45.0F ? BlockFace.UP : var0.getFacing();
      }
   }

   public static boolean isMineableWith(Material var0, String var1) {
      Tag var2 = Bukkit.getTag("blocks", NamespacedKey.minecraft(var1), Material.class);
      return var2 != null && var2.isTagged(var0);
   }

   public static boolean isSyntheticBreak() {
      return SYNTHETIC.get();
   }

   public static boolean canBreakExtra(Block var0, Player var1) {
      BlockBreakEvent var2 = new BlockBreakEvent(var0, var1);
      SYNTHETIC.set(true);

      try {
         Bukkit.getPluginManager().callEvent(var2);
      } finally {
         SYNTHETIC.set(false);
      }

      return !var2.isCancelled();
   }

   public static void damageTool(ItemStack var0, int var1, Player var2) {
      int var3 = UNBREAKING == null ? 0 : var0.getEnchantmentLevel(UNBREAKING);
      int var4 = 0;

      for (int var5 = 0; var5 < var1; var5++) {
         if (ThreadLocalRandom.current().nextInt(var3 + 1) == 0) {
            var4++;
         }
      }

      if (var4 > 0) {
         var0.damage(var4, var2);
      }
   }

   public static int breakExtraBlocks(Player var0, ItemStack var1, List<Block> var2, Set<Material> var3, Predicate<Material> var4, boolean var5, boolean var6) {
      int var7 = breakAreaBlocks(var0, var1, var2, var3, var4, var5, var6);
      if (var7 > 0) {
         damageTool(var1, var7, var0);
      }

      return var7;
   }

   public static int breakAreaBlocks(Player var0, ItemStack var1, List<Block> var2, Set<Material> var3, Predicate<Material> var4, boolean var5, boolean var6) {
      int var7 = 0;

      for (Block var9 : var2) {
         Material var10 = var9.getType();
         if (!var10.isAir() && !var3.contains(var10) && var4.test(var10) && canBreakExtra(var9, var0)) {
            ItemStack var11 = var1.clone();
            if (var5) {
               var11.removeEnchantment(Enchantment.SILK_TOUCH);
            }

            Collection<ItemStack> var12 = var9.getDrops(var11);
            if (var5) {
               var12 = smelt(var12);
            }

            dropExperience(var9, var0, var5);
            var9.setType(Material.AIR);
            var7++;

            for (ItemStack var14 : var12) {
               if (var6) {
                  addToInventory(var0, var14);
               } else {
                  var0.getWorld().dropItemNaturally(var9.getLocation().add(0.5, 0.5, 0.5), var14);
               }
            }
         }
      }

      return var7;
   }

   public static Collection<ItemStack> smelt(Collection<ItemStack> var0) {
      ArrayList var1 = new ArrayList();

      for (ItemStack var3 : var0) {
         Material var4 = SmeltUtils.getSmelted(var3.getType());
         if (var4 != null) {
            var1.add(new ItemStack(var4, var3.getAmount()));
         } else {
            var1.add(var3);
         }
      }

      return var1;
   }

   public static void addToInventory(Player var0, ItemStack var1) {
      var0.getInventory().addItem(new ItemStack[]{var1}).values().forEach(var1x -> var0.getWorld().dropItemNaturally(var0.getLocation(), var1x));
   }

   public static void dropExperience(Block var0, Player var1, boolean var2) {
      if (!var2) {
         int[] var4 = BLOCK_XP.get(var0.getType());
         if (var4 != null) {
            ItemStack var5 = var1.getInventory().getItemInMainHand();
            if (!var5.containsEnchantment(Enchantment.SILK_TOUCH)) {
               int var3 = var4[0] == var4[1] ? var4[0] : var4[0] + ThreadLocalRandom.current().nextInt(var4[1] - var4[0] + 1);
               if (var3 > 0) {
                  var0.getWorld().spawn(var0.getLocation().add(0.5, 0.5, 0.5), ExperienceOrb.class, var1x -> var1x.setExperience(var3));
               }
            }
         }
      }
   }

   static {
      BLOCK_XP.put(Material.COAL_ORE, new int[]{0, 2});
      BLOCK_XP.put(Material.DEEPSLATE_COAL_ORE, new int[]{0, 2});
      BLOCK_XP.put(Material.DIAMOND_ORE, new int[]{3, 7});
      BLOCK_XP.put(Material.DEEPSLATE_DIAMOND_ORE, new int[]{3, 7});
      BLOCK_XP.put(Material.EMERALD_ORE, new int[]{3, 7});
      BLOCK_XP.put(Material.DEEPSLATE_EMERALD_ORE, new int[]{3, 7});
      BLOCK_XP.put(Material.LAPIS_ORE, new int[]{2, 5});
      BLOCK_XP.put(Material.DEEPSLATE_LAPIS_ORE, new int[]{2, 5});
      BLOCK_XP.put(Material.REDSTONE_ORE, new int[]{1, 5});
      BLOCK_XP.put(Material.DEEPSLATE_REDSTONE_ORE, new int[]{1, 5});
      BLOCK_XP.put(Material.NETHER_QUARTZ_ORE, new int[]{2, 5});
      BLOCK_XP.put(Material.NETHER_GOLD_ORE, new int[]{0, 1});
      BLOCK_XP.put(Material.SPAWNER, new int[]{15, 43});
   }
}
