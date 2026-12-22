package dev.timca.customenchants;

import addon.Enchant;
import dev.timca.customenchants.command.GiveEnchantCommandLegacy;
import dev.timca.customenchants.command.MiningGesture;
import dev.timca.customenchants.command.PaperCommands;
import dev.timca.customenchants.enchant.CustomEnchant;
import dev.timca.customenchants.hook.CustomEnchantsExpansion;
import dev.timca.customenchants.listener.DrillListener;
import dev.timca.customenchants.listener.ExcavatorListener;
import dev.timca.customenchants.listener.FarmerListener;
import dev.timca.customenchants.listener.HarpoonListener;
import dev.timca.customenchants.listener.InsightListener;
import dev.timca.customenchants.listener.LootListener;
import dev.timca.customenchants.listener.LumberjackListener;
import dev.timca.customenchants.listener.MagnetListener;
import dev.timca.customenchants.listener.VeinMinerListener;
import dev.timca.customenchants.util.Compat;
import dev.timca.customenchants.util.DatapackInstaller;
import dev.timca.customenchants.util.SmeltUtils;
import org.bukkit.command.PluginCommand;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.plugin.java.JavaPlugin;

public final class CustomEnchantsPlugin extends JavaPlugin {
   private static CustomEnchantsPlugin instance;
   private DrillListener drillListener;
   private MagnetListener magnetListener;
   private FarmerListener farmerListener;
   private HarpoonListener harpoonListener;
   private LootListener lootListener;
   private VeinMinerListener veinMinerListener;
   private LumberjackListener lumberjackListener;
   private ExcavatorListener excavatorListener;
   private InsightListener insightListener;
   private boolean allEnchantsRegistered;

   public void onEnable() {
      MiningGesture.install(this);
      instance = this;
      this.saveDefaultConfig();
      this.getLogger().info("");
      this.getLogger().info("  CustomEnchants v" + this.getDescription().getVersion() + "  ");
      this.getLogger().info("  by TimCA  ");
      this.getLogger().info("");
      this.allEnchantsRegistered = true;

      for (CustomEnchant ce : CustomEnchant.values()) {
         Enchantment e = ce.getEnchantment();
         if (e == null) {
            this.allEnchantsRegistered = false;
            this.getLogger().warning(ce.getKey() + " is not registered yet");
         } else {
            this.getLogger().info(ce.getKey() + " registered: " + e.getKey());
         }
      }

      if (!this.allEnchantsRegistered) {
         boolean installed = DatapackInstaller.install(this);
         if (installed) {
            this.getLogger()
               .severe("Enchantment datapack was just installed into the world. RESTART the server once — the enchantments activate after the restart.");
         } else {
            this.getLogger().severe("Enchantments are not registered. If this persists, check that the world datapack 'customenchants' is enabled.");
         }
      }

      this.drillListener = new DrillListener();
      this.magnetListener = new MagnetListener();
      this.farmerListener = new FarmerListener();
      this.harpoonListener = new HarpoonListener();
      this.lootListener = new LootListener();
      this.veinMinerListener = new VeinMinerListener();
      this.lumberjackListener = new LumberjackListener();
      this.excavatorListener = new ExcavatorListener();
      this.insightListener = new InsightListener();
      this.getServer().getPluginManager().registerEvents(this.drillListener, this);
      if (Compat.hasBlockDropItemEvent()) {
         this.getServer().getPluginManager().registerEvents(this.magnetListener, this);
      }

      this.getServer().getPluginManager().registerEvents(this.farmerListener, this);
      this.getServer().getPluginManager().registerEvents(this.harpoonListener, this);
      this.getServer().getPluginManager().registerEvents(this.lootListener, this);
      this.getServer().getPluginManager().registerEvents(this.veinMinerListener, this);
      this.getServer().getPluginManager().registerEvents(this.lumberjackListener, this);
      this.getServer().getPluginManager().registerEvents(this.excavatorListener, this);
      this.getServer().getPluginManager().registerEvents(this.insightListener, this);
      this.registerCommand("cenchant");
      if (this.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
         try {
            new CustomEnchantsExpansion(this).register();
            this.getLogger().info("PlaceholderAPI hook registered");
         } catch (Throwable var6) {
            this.getLogger().warning("PlaceholderAPI found but the hook failed to load: " + var6);
         }
      }

      SmeltUtils.loadCustomRecipes(this.getConfig());
      this.getLogger().info("CustomEnchants v" + this.getDescription().getVersion() + " enabled");
      Enchant.install(this);
   }

   private void registerCommand(String name) {
      try {
         PaperCommands.register(this, name);
      } catch (Throwable var4) {
         this.getLogger().info("Paper command API unavailable — using the classic command executor");
         PluginCommand cmd = this.getCommand(name);
         if (cmd == null) {
            this.getLogger().severe("Command '" + name + "' missing from plugin.yml");
         } else {
            GiveEnchantCommandLegacy legacy = new GiveEnchantCommandLegacy();
            cmd.setExecutor(legacy);
            cmd.setTabCompleter(legacy);
         }
      }
   }

   public boolean isAllEnchantsRegistered() {
      return this.allEnchantsRegistered;
   }

   public void onDisable() {
      this.getLogger().info("CustomEnchants v" + this.getDescription().getVersion() + " disabled");
   }

   public static CustomEnchantsPlugin getInstance() {
      return instance;
   }

   public DrillListener getDrillListener() {
      return this.drillListener;
   }

   public MagnetListener getMagnetListener() {
      return this.magnetListener;
   }

   public FarmerListener getFarmerListener() {
      return this.farmerListener;
   }

   public HarpoonListener getHarpoonListener() {
      return this.harpoonListener;
   }

   public LootListener getLootListener() {
      return this.lootListener;
   }

   public VeinMinerListener getVeinMinerListener() {
      return this.veinMinerListener;
   }

   public LumberjackListener getLumberjackListener() {
      return this.lumberjackListener;
   }

   public ExcavatorListener getExcavatorListener() {
      return this.excavatorListener;
   }

   public InsightListener getInsightListener() {
      return this.insightListener;
   }
}
