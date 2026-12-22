package cgmap.mixin;
import cgmap.PackState;
import net.minecraft.client.gui.*;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GuiGraphicsExtractor.class)
abstract class HotbarMixin {
 @Inject(method="itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",at=@At("TAIL"))
 private void cgStatus(Font f,ItemStack stack,int x,int y,String label,CallbackInfo ci){
  if(!PackState.active)return;
  var extra=stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
  if(extra!=null){
   int total=extra.copyTag().getCompoundOrEmpty("PublicBukkitValues").getIntOr("charactergate:bulk_count",0);
   if(total>0){
    var g=(GuiGraphicsExtractor)(Object)this;
    String number=Integer.toString(total);
    float scale=Math.min(1f,15f/f.width(number));
    g.pose().pushMatrix();
    g.pose().translate(x+16-f.width(number)*scale,y+16-9*scale).scale(scale);
    g.text(f,number,0,0,0xffffffff,true);
    g.pose().popMatrix();
   }
  }
  if(PackState.model(stack).startsWith("module_")&&!PackState.model(stack).startsWith("module_kit_")){
   var data=stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
   if(data!=null)cgDot(x,y,data.copyTag().getCompoundOrEmpty("PublicBukkitValues").getByteOr("charactergate:disabled",(byte)0)==0);
   return;
  }
  if(!stack.isEnchanted()||cgmap.Settings.get("badge")==0)return;
  for(var ench:stack.getEnchantments().keySet()){
   int bit=switch(ench.getRegisteredName()){
    case "customenchants:drill"->1;
    case "customenchants:excavator"->2;
    case "customenchants:lumberjack"->4;
    default->0;
   };
   if(bit!=0){cgDot(x,y,(PackState.mining&bit)==0);return;}
  }
 }
 @org.spongepowered.asm.mixin.Unique private void cgDot(int x,int y,boolean on){
  var g=(GuiGraphicsExtractor)(Object)this;
  int c=on?0xff93de90:0xffed8179;
  g.fill(x+11,y,x+16,y+5,0xff332c38);
  g.fill(x+12,y+2,x+15,y+3,c);g.fill(x+13,y+1,x+14,y+4,c);
 }
}
