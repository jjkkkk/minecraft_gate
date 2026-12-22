package dev.timca.customenchants.command;

import org.bukkit.plugin.java.JavaPlugin;

public final class PaperCommands {
   private PaperCommands() {
   }

   public static void register(JavaPlugin var0, String var1) {
      var0.registerCommand(var1, new GiveEnchantCommand());
      MiningToggle.register(var0);
   }
}
