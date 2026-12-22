package dev.timca.customenchants.command;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import org.bukkit.command.CommandSender;

public final class GiveEnchantCommand implements BasicCommand {
   public void execute(CommandSourceStack source, String[] args) {
      GiveEnchantLogic.execute(source.getSender(), args);
   }

   public boolean canUse(CommandSender sender) {
      return sender.hasPermission("customenchants.admin");
   }

   public List<String> suggest(CommandSourceStack source, String[] args) {
      return GiveEnchantLogic.suggest(args);
   }
}
