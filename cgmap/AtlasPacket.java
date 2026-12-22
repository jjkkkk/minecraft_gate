package cgmap;

import java.nio.charset.StandardCharsets;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

record AtlasPacket(String row) implements CustomPacketPayload {
   static final Type<AtlasPacket> TYPE = new Type(Identifier.fromNamespaceAndPath("charactergate", "atlas"));
   static final StreamCodec<RegistryFriendlyByteBuf, AtlasPacket> CODEC = StreamCodec.of(
      (var0, var1) -> var0.writeBytes(var1.row.getBytes(StandardCharsets.UTF_8)), var0 -> {
         int var1 = var0.readableBytes();
         if (var1 > 20000) {
            throw new IllegalArgumentException("atlas size");
         } else {
            return new AtlasPacket(var0.readCharSequence(var1, StandardCharsets.UTF_8).toString());
         }
      }
   );

   public Type<AtlasPacket> type() {
      return TYPE;
   }
}
