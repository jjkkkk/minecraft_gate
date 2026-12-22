package gate;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Locale;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.bukkit.configuration.file.YamlConfiguration;

final class Profiles {
   final Path root;

   Profiles(Path var1) throws IOException {
      this.root = Files.createDirectories(var1);
   }

   Path file(String var1) {
      return this.root.resolve("profile-" + var1 + ".yml");
   }

   static String normalize(String var0) {
      if (var0 == null) {
         return "";
      } else {
         String var1 = var0.toLowerCase(Locale.ROOT);
         return var1.matches("[a-z0-9가-힣_]{2,24}") ? var1 : "";
      }
   }

   static byte[] salt() {
      byte[] var0 = new byte[16];
      new SecureRandom().nextBytes(var0);
      return var0;
   }

   static byte[] hash(char[] var0, byte[] var1) throws Exception {
      PBEKeySpec var2 = new PBEKeySpec(var0, var1, 600000, 256);

      byte[] var5;
      try {
         byte[] var3 = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(var2).getEncoded();
         var5 = var3;
      } finally {
         var2.clearPassword();
         Arrays.fill(var0, '\u0000');
      }

      return var5;
   }

   static boolean earns(long var0, long var2, long var4) {
      return var0 > 0L && var4 > 0L && var2 >= var0 && (var2 - var0) / 60000L >= var4;
   }

   static YamlConfiguration read(Path var0) throws Exception {
      YamlConfiguration var1 = new YamlConfiguration();
      var1.load(var0.toFile());
      return var1;
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   static void write(Path var0, YamlConfiguration var1) throws IOException {
      Files.createDirectories(var0.getParent());
      Path var2 = Files.createTempFile(var0.getParent(), ".writing-", ".tmp");

      try {
         Files.writeString(var2, var1.saveToString(), StandardCharsets.UTF_8);
         Throwable var3 = null;
         Object var4 = null;

         try {
            FileChannel var5 = FileChannel.open(var2, StandardOpenOption.WRITE);

            try {
               var5.force(true);
            } finally {
               if (var5 != null) {
                  var5.close();
               }
            }
         } catch (Throwable var17) {
            if (var3 == null) {
               var3 = var17;
            } else if (var3 != var17) {
               var3.addSuppressed(var17);
            }

            throw var17;
         }

         Files.move(var2, var0, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } finally {
         Files.deleteIfExists(var2);
      }
   }
}
