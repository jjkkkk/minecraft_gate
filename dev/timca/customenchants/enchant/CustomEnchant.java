package dev.timca.customenchants.enchant;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public enum CustomEnchant {
   DRILL("drill", "드릴", 3),
   MAGNET("magnet", "자석", 1),
   SMELTER("smelter", "자동 제련", 1),
   FARMER("farmer", "농부", 1),
   HARPOON("harpoon", "작살", 3),
   VEINMINER("veinminer", "광맥 채굴", 1),
   LUMBERJACK("lumberjack", "벌목", 1),
   EXCAVATOR("excavator", "굴착", 3),
   INSIGHT("insight", "통찰", 2),
   SOULBOUND("soulbound", "영혼 귀속", 1),
   EMBER("ember", "잔불", 1);
   private final String key;
   private final String displayName;
   private final int maxLevel;

   private CustomEnchant(String key, String displayName, int maxLevel) {
      this.key = key;
      this.displayName = displayName;
      this.maxLevel = maxLevel;
   }

   public String getKey() {
      return this.key;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public int getMaxLevel() {
      return this.maxLevel;
   }

   public Enchantment getEnchantment() {
      return Enchantment.getByKey(NamespacedKey.fromString("customenchants:" + this.key));
   }

   public NamespacedKey pdcKey() {
      return NamespacedKey.fromString("customenchants:" + this.key);
   }

   public static boolean hasEnchant(ItemStack item, CustomEnchant enchant) {
      return getLevel(item, enchant) > 0;
   }

   public static int getLevel(ItemStack item, CustomEnchant enchant) {
      Enchantment e = enchant.getEnchantment();
      if (e != null) {
         int level = item.getEnchantmentLevel(e);
         if (level > 0) {
            return level;
         }
      }

      ItemMeta meta = item.getItemMeta();
      return meta == null ? 0 : (Integer)meta.getPersistentDataContainer().getOrDefault(enchant.pdcKey(), PersistentDataType.INTEGER, 0);
   }

   public static CustomEnchant byKey(String key) {
      for (CustomEnchant e : values()) {
         if (e.key.equals(key)) {
            return e;
         }
      }

      return null;
   }

   public static void applyTo(ItemStack item, CustomEnchant enchant, int level) {
      Enchantment e = enchant.getEnchantment();
      if (e != null) {
         item.addUnsafeEnchantment(e, level);
      } else {
         ItemMeta meta = item.getItemMeta();
         if (meta != null) {
            meta.getPersistentDataContainer().set(enchant.pdcKey(), PersistentDataType.INTEGER, level);
            String prefix = "§5" + displayNameOf(enchant) + " ";
            List<String> lore = meta.getLore() == null ? new ArrayList<>() : new ArrayList<>(meta.getLore());
            lore.removeIf(line -> line.startsWith(prefix));
            lore.add(prefix + roman(level));
            meta.setLore(lore);
            item.setItemMeta(meta);
         }
      }
   }

   public static ItemStack createBook(CustomEnchant enchant, int level) {
      ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
      ItemMeta meta = book.getItemMeta();
      if (meta == null) {
         return book;
      } else {
         Enchantment e = enchant.getEnchantment();
         if (e != null && meta instanceof EnchantmentStorageMeta storageMeta) {
            storageMeta.addStoredEnchant(e, level, true);
            book.setItemMeta(storageMeta);
            return book;
         } else {
            meta.getPersistentDataContainer().set(enchant.pdcKey(), PersistentDataType.INTEGER, level);
            List<String> lore = new ArrayList<>();
            lore.add("§5" + displayNameOf(enchant) + " " + roman(level));
            lore.add("§8Apply with: /cenchant apply " + enchant.getKey() + " " + level);
            meta.setLore(lore);
            book.setItemMeta(meta);
            return book;
         }
      }
   }

   private static String displayNameOf(CustomEnchant enchant) {
      return enchant.displayName;
   }

   private static String roman(int level) {
      return switch (level) {
         case 1 -> "I";
         case 2 -> "II";
         case 3 -> "III";
         case 4 -> "IV";
         case 5 -> "V";
         default -> String.valueOf(level);
      };
   }
}
