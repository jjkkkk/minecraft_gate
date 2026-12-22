package gate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;

final class LoginNotice {
   static String body(Gate var0, String var1) {
      FileConfiguration var2 = var0.getConfig();
      List var3 = var2.getStringList("login-notice.lines");
      return var2.getBoolean("login-notice.enabled", true) && !var3.isEmpty() ? "[공지사항]\n" + String.join("\n", var3) + "\n\n" + var1 : var1;
   }

   static void command(Gate var0, CommandSender var1, String[] var2) {
      if (!var1.hasPermission("charactergate.admin")) {
         var1.sendMessage("관리자 권한이 필요합니다.");
      } else {
         label73: {
            label72: {
               FileConfiguration var3 = var0.getConfig();
               ArrayList var4 = new ArrayList(var3.getStringList("login-notice.lines"));
               String var5;
               switch ((var5 = var2.length == 0 ? "목록" : var2[0]).hashCode()) {
                  case 1443436:
                     if (!var5.equals("끄기")) {
                        break label73;
                     }
                     break;
                  case 1483148:
                     if (!var5.equals("등록")) {
                        break label73;
                     }

                     String var9 = String.join(" ", Arrays.copyOfRange(var2, 1, var2.length)).strip();
                     if (var9.isEmpty()) {
                        var1.sendMessage("/로그인공지 등록 <내용>");
                        return;
                     }

                     var4.add(var9);
                     var3.set("login-notice.lines", var4);
                     break label72;
                  case 1528532:
                     if (var5.equals("목록")) {
                        var1.sendMessage("로그인 공지 · " + (var3.getBoolean("login-notice.enabled", true) ? "표시 중" : "숨김"));

                        for (int var8 = 0; var8 < var4.size(); var8++) {
                           var1.sendMessage(var8 + 1 + ". " + (String)var4.get(var8));
                        }

                        var1.sendMessage("/로그인공지 등록 <내용> · 삭제 <번호> · 켜기 · 끄기");
                        return;
                     }
                     break label73;
                  case 1580303:
                     if (!var5.equals("삭제")) {
                        break label73;
                     }

                     int var6;
                     try {
                        var6 = Integer.parseInt(var2[1]) - 1;
                     } catch (RuntimeException var7) {
                        var6 = -1;
                     }

                     if (var6 < 0 || var6 >= var4.size()) {
                        var1.sendMessage("/로그인공지 목록에서 삭제할 번호를 확인하세요.");
                        return;
                     }

                     var4.remove(var6);
                     var3.set("login-notice.lines", var4);
                     break label72;
                  case 1688212:
                     if (!var5.equals("켜기")) {
                        break label73;
                     }
                     break;
                  default:
                     break label73;
               }

               var3.set("login-notice.enabled", var2[0].equals("켜기"));
            }

            var0.saveConfig();
            var1.sendMessage("로그인 공지를 저장했습니다.");
            return;
         }

         var1.sendMessage("/로그인공지 [목록|등록 <내용>|삭제 <번호>|켜기|끄기]");
      }
   }
}
