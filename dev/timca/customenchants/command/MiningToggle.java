package dev.timca.customenchants.command;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public enum MiningToggle implements BasicCommand {
   DRILL("drill", "드릴"),
   EXCAVATOR("excavator", "굴착");

   private final String name;
   private final String label;
   private final NamespacedKey disabledKey;

   private MiningToggle(String nullxx, String nullxxx) {
      this.name = nullxx;
      this.label = nullxxx;
      this.disabledKey = new NamespacedKey("customenchants", nullxx + "_disabled");
   }

   static void register(JavaPlugin var0) {
      for (MiningToggle var4 : values()) {
         var0.registerCommand(var4.name, var4.label + " 범위 채굴 설정", List.of(var4.label), var4);
      }
   }

   public boolean enabledFor(Player var1) {
      return !var1.getPersistentDataContainer().has(this.disabledKey, PersistentDataType.BYTE);
   }

   public void execute(CommandSourceStack var1, String[] var2) {
      if (var1.getSender() instanceof Player var3) {
         String var9 = var2.length == 0 ? "toggle" : var2[0].toLowerCase(Locale.ROOT);
         boolean var5 = this.enabledFor(var3);
         if (var2.length <= 1 && List.of("toggle", "on", "off", "status", "켜기", "끄기", "상태").contains(var9)) {
            boolean var6 = switch (var9) {
               case "on", "켜기" -> true;
               case "off", "끄기" -> false;
               case "toggle" -> !var5;
               default -> var5;
            };
            if (var6 != var5) {
               PersistentDataContainer var7 = var3.getPersistentDataContainer();
               if (var6) {
                  var7.remove(this.disabledKey);
               } else {
                  var7.set(this.disabledKey, PersistentDataType.BYTE, (byte)1);
               }
            }

            var3.sendMessage(this.label + " 범위 채굴: " + (var6 ? "켜짐" : "꺼짐"));
            if (var6 && !JavaPlugin.getProvidingPlugin(MiningToggle.class).getConfig().getBoolean(this.name + ".enabled", true)) {
               var3.sendMessage("현재 서버 설정에서 " + this.label + " 기능이 비활성화되어 있습니다.");
            }
         } else {
            var3.sendMessage("/" + this.label + " [켜기|끄기|상태]");
         }
      } else {
         var1.getSender().sendMessage("게임 안에서 사용할 수 있습니다.");
      }
   }

   public Collection<String> suggest(CommandSourceStack var1, String[] var2) {
      if (var2.length != 1) {
         return List.of();
      } else {
         String var3 = var2[0].toLowerCase(Locale.ROOT);
         return List.of("on", "off", "status", "켜기", "끄기", "상태").stream().filter(var1x -> var1x.startsWith(var3)).toList();
      }
   }
}
