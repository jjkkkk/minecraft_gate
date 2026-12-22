package cafe.login;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public final class Keyboard implements ClientModInitializer {
   public void onInitializeClient() {
      PayloadTypeRegistry.clientboundPlay().register(Keyboard.Capability.TYPE, StreamCodec.unit(new Keyboard.Capability()));
      ClientPlayNetworking.registerGlobalReceiver(Keyboard.Capability.TYPE, (var0, var1) -> {});
   }

   public record Capability() implements CustomPacketPayload {
      static final Type<Keyboard.Capability> TYPE = new Type(Identifier.fromNamespaceAndPath("charactergate", "keyboard"));

      public Type<Keyboard.Capability> type() {
         return TYPE;
      }
   }
}
