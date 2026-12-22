package gate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;
import org.bukkit.command.CommandSender;

final class Applications {
   private final Profiles profiles;
   private final Path queue;

   Applications(Profiles var1) throws IOException {
      this.profiles = var1;
      this.queue = Files.createDirectories(var1.root.resolveSibling("applications"));
   }

   Path pending(String var1) {
      return this.queue.resolve(var1 + ".yml");
   }

   boolean taken(String var1) {
      return Files.exists(this.profiles.file(var1)) || Files.exists(this.pending(var1));
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   void review(CommandSender var1, String[] var2) throws Exception {
      if (var2.length == 0 || var2.length == 1 && var2[0].equals("목록")) {
         Throwable var17 = null;
         Object var5 = null;

         try {
            Stream<Path> var6 = Files.list(this.queue);

            try {
               List<Path> var7 = var6.filter(var0 -> var0.getFileName().toString().endsWith(".yml")).sorted().toList();
               var1.sendMessage("가입 승인 대기 " + var7.size() + "건");

               for (Path var8 : var7) {
                  String var10 = var8.getFileName().toString();
                  var1.sendMessage(var10.substring(0, var10.length() - 4) + " · " + Profiles.read(var8).getString("owner-name"));
               }
            } finally {
               if (var6 != null) {
                  var6.close();
               }
            }
         } catch (Throwable var16) {
            if (var17 == null) {
               var17 = var16;
            } else if (var17 != var16) {
               var17.addSuppressed(var16);
            }

            throw var16;
         }
      } else {
         String var3 = var2.length == 2 ? Profiles.normalize(var2[1]) : "";
         if (!var3.isEmpty() && (var2[0].equals("승인") || var2[0].equals("거절"))) {
            Path var4 = this.pending(var3);
            if (!Files.exists(var4)) {
               var1.sendMessage("대기 중인 신청이 없습니다.");
            } else if (var2[0].equals("거절")) {
               Files.delete(var4);
               var1.sendMessage(var3 + " 가입 신청을 거절했습니다.");
            } else if (Files.exists(this.profiles.file(var3))) {
               var1.sendMessage("이미 등록된 캐릭터입니다.");
            } else {
               Files.move(var4, this.profiles.file(var3), StandardCopyOption.ATOMIC_MOVE);
               var1.sendMessage(var3 + " 가입을 승인했습니다. 이제 로그인할 수 있습니다.");
            }
         } else {
            var1.sendMessage("/cgjoin 목록 | 승인 <아이디> | 거절 <아이디>");
         }
      }
   }
}
