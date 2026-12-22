package cgmap.mixin;
import cgmap.PackState;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import java.util.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(ItemStack.class)
abstract class TooltipMixin{
 @Inject(method="getTooltipImage",at=@At("HEAD"),cancellable=true)
 private void image(CallbackInfoReturnable<Optional<net.minecraft.world.inventory.tooltip.TooltipComponent>> ci){
  var grid=cgmap.Grid.of((ItemStack)(Object)this);if(grid!=null)ci.setReturnValue(Optional.of(grid));
 }
 @Inject(method="getTooltipLines",at=@At("RETURN"),cancellable=true)
 private void cgPreview(Item.TooltipContext context,Player player,TooltipFlag flags,CallbackInfoReturnable<List<Component>> cir){
  var stack=(ItemStack)(Object)this;
  var data=stack.get(DataComponents.CUSTOM_DATA);
  var container=stack.get(DataComponents.CONTAINER);
  var lines=new ArrayList<>(cir.getReturnValue());
  if(PackState.active){
   if(cgmap.Grid.shulker(stack)){lines.removeIf(t->t.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tr&&tr.getKey().startsWith("item.container."));cir.setReturnValue(lines);}
   return;
  }
  if(container!=null&&stack.getItem() instanceof BlockItem item&&item.getBlock() instanceof net.minecraft.world.level.block.ShulkerBoxBlock){
   Map<Component,Integer> sums=new LinkedHashMap<>();
   container.nonEmptyItemCopyStream().forEach(s->sums.merge(s.getHoverName(),s.getCount(),Integer::sum));
   if(sums.isEmpty())return;
   lines.removeIf(t->t.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tr&&tr.getKey().startsWith("item.container."));
   sums.forEach((k,v)->lines.add(Component.literal("§7").append(k).append(" ×"+v)));
  }else if(data!=null){
   var tag=data.copyTag().getCompoundOrEmpty("PublicBukkitValues");
   if(!tag.contains("charactergate:backpack_tier"))return;
   if(lines.stream().noneMatch(l->l.getString().contains("B ·")))lines.add(Component.literal("§eB · 가방 열기"));
   String summary=PackState.previews.get(tag.getStringOr("charactergate:backpack_id",""));
   if(summary!=null&&!summary.isBlank())for(String part:summary.split(",")){
    String[] pair=part.split("=");
    if(pair.length==2)net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.Identifier.withDefaultNamespace(pair[0])).ifPresent(it->lines.add(Component.literal("§7").append(it.getDefaultInstance().getHoverName()).append(" ×"+pair[1])));
   }
  }else return;
  cir.setReturnValue(lines);
 }
}
