package cgmap;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record MapPacket(UUID key, String deaths) implements CustomPacketPayload {
   static final Type<MapPacket> TYPE = new Type(Identifier.fromNamespaceAndPath("charactergate", "map"));
   static final StreamCodec<RegistryFriendlyByteBuf, MapPacket> CODEC = StreamCodec.of((var0, var1) -> {
      var0.writeUUID(var1.key);
      var0.writeBytes(var1.deaths.getBytes(StandardCharsets.UTF_8));
   }, var0 -> {
      UUID var1 = var0.readUUID();
      int var2 = var0.readableBytes();
      if (var2 > 2048) {
         throw new IllegalArgumentException("Invalid map profile");
      } else {
         return new MapPacket(var1, var0.readCharSequence(var2, StandardCharsets.UTF_8).toString());
      }
   });

   public Type<MapPacket> type() {
      return TYPE;
   }
}
