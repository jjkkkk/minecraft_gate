package cgmap;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

final class SharedMap implements AutoCloseable {
   final Path directory;
   final FileChannel channel;
   final FileLock lock;

   SharedMap(Path var1, UUID var2) throws IOException {
      if (!Files.isDirectory(var1)) {
         throw new IOException("지도 공유 폴더에 연결할 수 없습니다.");
      } else {
         this.directory = Files.createDirectories(var1.resolve(var2.toString()));
         this.channel = FileChannel.open(this.directory.resolve(".character-lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);

         try {
            this.lock = this.channel.tryLock();
            if (this.lock == null) {
               throw new IOException("다른 PC에서 지도를 저장하고 있습니다.");
            }
         } catch (RuntimeException | IOException var4) {
            this.channel.close();
            throw var4;
         }
      }
   }

   @Override
   public void close() throws IOException {
      this.channel.close();
   }
}
