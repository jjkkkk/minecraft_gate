package cgmap.mixin;
import cgmap.PackState;
import cgmap.BagLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(AbstractContainerScreen.class)
abstract class StorageMixin {
 @Shadow protected int leftPos,topPos;
 @Shadow private Slot getHoveredSlot(double x,double y){throw new AssertionError();}
 @Unique private final java.util.LinkedHashSet<Integer> cgSweep=new java.util.LinkedHashSet<>();
 @Unique private boolean cgBlocked;
 @Unique private boolean cgBag(){return (Object)this instanceof ContainerScreen s&&s.getTitle().getString().endsWith(" 배낭 · 하단 모듈");}
 @Unique private int cgBottom(){return Minecraft.getInstance().player.containerMenu.slots.size()-36-9;}
 @Unique private int cgRows(){
  if(!cgBag())return 0;
  String title=((ContainerScreen)(Object)this).getTitle().getString();
  return title.startsWith("[63] ")?2:title.startsWith("[54] ")?1:0;
 }
 @Shadow @Final @Mutable protected int imageHeight;
 @Unique private BagLayout cgLayout;
 @Unique private boolean cgEdit;
 @Inject(method="extractContents",at=@At("HEAD"))
 private void cgPlace(GuiGraphicsExtractor g,int x,int y,float tick,CallbackInfo ci){
  if(!cgBag())return;
  var screen=(ContainerScreen)(Object)this;
  var slots=screen.getMenu().slots;
  int bottom=slots.size()-45;
  cgEdit=slots.get(bottom).getItem().is(net.minecraft.world.item.Items.LEVER);
  boolean fold=!cgEdit&&cgmap.Settings.folded();
  int extra=cgEdit?0:cgRows();
  if(cgLayout==null||fold!=cgLayout.folded()||extra!=cgLayout.extra()){
   cgLayout=new BagLayout(bottom/9,extra,fold);
   imageHeight=cgLayout.height();
   for(int i=0;i<slots.size();i++)((SlotY)slots.get(i)).cgSetY(cgLayout.y(i));
  }
  topPos=(screen.height-imageHeight)/2;
 }
 @Inject(method="extractLabels",at=@At("HEAD"),cancellable=true)
 private void cgPanelLabels(GuiGraphicsExtractor g,int mx,int my,CallbackInfo ci){
  if(cgLayout==null)return;
  ci.cancel();
  var screen=(ContainerScreen)(Object)this;
  var font=Minecraft.getInstance().font;
  int h=cgLayout.header();
  g.fill(0,0,176,imageHeight,0xff493831);
  g.fill(1,1,175,imageHeight-1,0xffefcfaa);
  g.fill(3,3,173,imageHeight-3,0xffc5a889);
  String name=screen.getTitle().getString().replace(" · 하단 모듈","");
  if(name.startsWith("["))name=name.substring(name.indexOf(']')+1).strip();
  g.text(font,cgEdit?"모듈 설정":name,8,5,0xff392c28,false);
  g.text(font,"소지품",8,cgLayout.player()-12,0xff392c28,false);
  g.fill(6,h,170,h+11,0xff70564c);
  g.text(font,cgEdit?"설정 도구":"모듈",9,h+1,0xffffecd3,false);
  if(!cgEdit)g.text(font,cgLayout.folded()?"+ 펼치기":"− 접기",122,h+1,0xffffecd3,false);
  for(var slot:screen.getMenu().slots){
   int x=slot.x,y=slot.y;
   if(y<0)continue;
   g.fill(x-1,y-1,x+17,y+17,0xffead0ab);
   g.fill(x-1,y-1,x+16,y+16,0xff594336);
   g.fill(x,y,x+16,y+16,y==h+13?0xff806970:0xffa38b75);
  }
 }
 @Unique private int cgExtra(double x,double y){
  if(cgLayout==null||cgLayout.extra()==0)return -1;
  int rows=cgLayout.extra();
  var menu=Minecraft.getInstance().player.containerMenu;
  if(menu.slots.size()!=90||!PackState.model(menu.slots.get(53).getItem()).equals("wide_"+(45+9*rows)))return -1;
  return cgLayout.hit((int)Math.floor(x-leftPos),(int)Math.floor(y-topPos));
 }
 @Unique private void cgDrawExtra(GuiGraphicsExtractor g,int mx,int my){
  int rows=cgRows();if(rows==0)return;
  var mc=Minecraft.getInstance();var menu=mc.player.containerMenu;
  if(menu.slots.size()!=90)return;
  var marker=menu.slots.get(53).getItem();
  if(!PackState.model(marker).equals("wide_"+(45+9*rows)))return;
  if(cgLayout==null||cgEdit)return;
  int t=topPos+cgLayout.extension()-1;
  var list=net.minecraft.core.NonNullList.withSize(rows*9,net.minecraft.world.item.ItemStack.EMPTY);
  var contents=marker.get(net.minecraft.core.component.DataComponents.CONTAINER);
  if(contents!=null)contents.copyInto(list);
  int over=cgExtra(mx,my);
  for(int i=0;i<list.size();i++){
   int x=leftPos+8+i%9*18,y=t+1+i/9*18;
   g.fill(x-1,y-1,x+17,y+17,0xffead0ab);
   g.fill(x-1,y-1,x+16,y+16,0xff594336);
   g.fill(x,y,x+16,y+16,over==45+i?0xffdfc6ac:0xffa38b75);
   var item=list.get(i);if(item.isEmpty())continue;
   g.item(item,x,y);
   var data=item.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
   int amount=data==null?0:data.copyTag().getCompoundOrEmpty("PublicBukkitValues").getIntOr("charactergate:bulk_count",0);
   g.itemDecorations(mc.font,item,x,y,amount>0?""+amount:null);
   if(over==45+i)g.setTooltipForNextFrame(mc.font,item,mx,my);
  }
 }
 @Unique private int cgCount(){
  if(!PackState.active||cgmap.Settings.get("tools")==0)return 0;
  Object self=this;
  if(self instanceof InventoryScreen)return 1;
  return self instanceof ContainerScreen||self instanceof ShulkerBoxScreen?4:0;
 }
 @Unique private int cgX(int i){return leftPos+153-(i>=2?(i-1)*16:0);}
 @Unique private int cgY(int i){
  var menu=Minecraft.getInstance().player.containerMenu;
  return topPos+(i==1||cgBag()&&i>=2?3:menu.slots.get(menu.slots.size()-36).y-14);
 }
 @Unique private void cgSend(String action,String value){
  var con=Minecraft.getInstance().getConnection();
  if(con!=null)con.sendCommand("charactergate:backpack ui "+action+" "+value);
 }
 @Unique private void cgButton(GuiGraphicsExtractor g,int i,int x,int y,boolean over){
  g.fill(x,y,x+13,y+12,over?0xff607f80:0xff454454);
  if(i<2)PackState.icon(g,"sort",x+1,y+1,10);
  else{
   boolean up=i==2;
   int color=up?0xff9dda97:0xffff9382;
   for(int j=0;j<5;j++){
    int t=up?y+1+j:y+10-j;g.fill(x+6-j,t,x+7+j,t+1,color);
   }
   g.fill(x+5,y+(up?6:1),x+8,y+(up?11:6),color);
  }
 }
 @Inject(method="extractContents",at=@At("TAIL"))
 private void cgControls(GuiGraphicsExtractor g,int x,int y,float tick,CallbackInfo ci){
  cgDrawExtra(g,x,y);
  for(int i=0;i<cgCount();i++){
   int l=cgX(i),t=cgY(i);boolean over=x>=l&&x<l+13&&y>=t&&y<t+12;
   cgButton(g,i,l,t,over);
   if(over)g.setTooltipForNextFrame(Component.literal(switch(i){
    case 0->"소지품 정렬 · 핫바와 고정 칸 제외";
    case 1->cgBag()?"배낭 정렬":"보관함 정렬";
    case 2->"같은 종류 넣기 · Shift로 전체 넣기";
    default->"같은 종류 꺼내기 · Shift로 전체 꺼내기";
   }),x,y);
  }
 }
 @Inject(method="extractSlot",at=@At("HEAD"),cancellable=true)
 private void cgSkip(GuiGraphicsExtractor g,Slot s,int x,int y,CallbackInfo ci){
  if(cgLayout!=null&&(s.y<0||cgLayout.extra()>0&&s.index==53))ci.cancel();
 }
 @Inject(method="extractSlot",at=@At("TAIL"))
 private void cgLocks(GuiGraphicsExtractor g,Slot s,int x,int y,CallbackInfo ci){
  int k=s.getContainerSlot();
  if(s.container==Minecraft.getInstance().player.getInventory()&&PackState.selected(this,k)){
   int l=s.x-1,t=s.y-1,c=0xff85ec95;
   g.fill(l,t,l+18,t+1,c);g.fill(l,t+17,l+18,t+18,c);
   g.fill(l,t,l+1,t+18,c);g.fill(l+17,t,l+18,t+18,c);
  }
  if(PackState.active&&s.container==Minecraft.getInstance().player.getInventory()&&k>=0&&k<36&&(PackState.locks>>k&1)!=0)
   PackState.icon(g,"lock",s.x,s.y,7);
 }
 @Unique private void cgVisit(Slot s){
  if(s==null||!s.hasItem())return;
  int k=s.getContainerSlot();boolean own=s.container==Minecraft.getInstance().player.getInventory();
  if(k<0||own&&(k>=36||(PackState.locks>>k&1)!=0)||!own&&cgBag()&&k>=cgBottom())return;
  if(!cgSweep.isEmpty()&&own!=(cgSweep.iterator().next()>=0))return;
  cgSweep.add(own?k:-k-1);
 }
 @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
 private void cgClick(MouseButtonEvent e,boolean twice,CallbackInfoReturnable<Boolean> ci){
  cgSweep.clear();cgBlocked=false;
  if(cgLayout!=null&&!cgEdit&&e.button()==0&&e.x()>=leftPos+116&&e.x()<leftPos+170
     &&e.y()>=topPos+cgLayout.header()&&e.y()<topPos+cgLayout.header()+11){
   cgmap.Settings.fold(!cgLayout.folded());cgBlocked=true;ci.setReturnValue(true);return;
  }
  int extra=cgExtra(e.x(),e.y());
  if(extra>=0&&PackState.active){
   if(e.hasShiftDown()&&e.button()==0)cgSweep.add(-extra-1);
   else if(e.button()==0||e.button()==1)Minecraft.getInstance().getConnection().sendCommand("charactergate:backpack extra "+extra+" "+e.button());
   cgBlocked=true;ci.setReturnValue(true);return;
  }
  // A portable shulker must not predict a vanilla half-stack pickup during a switch.
  if(e.button()==1&&e.modifiers()==0&&PackState.selected(this,PackState.slot)
     &&(Object)this instanceof ShulkerBoxScreen box&&box.getMenu().getCarried().isEmpty()){
   Slot target=getHoveredSlot(e.x(),e.y());
   if(target!=null&&target.container==Minecraft.getInstance().player.getInventory()){
    var item=target.getItem();
    if(cgmap.BackpackKey.isBackpack(item)||item.getItem() instanceof net.minecraft.world.item.BlockItem b
       &&b.getBlock() instanceof net.minecraft.world.level.block.ShulkerBoxBlock){
     cgSend("switch",PackState.slot+","+target.getContainerSlot());
     cgBlocked=true;ci.setReturnValue(true);return;
    }
   }
  }
  if(cgCount()==0||!Minecraft.getInstance().player.containerMenu.getCarried().isEmpty())return;
  Slot s=getHoveredSlot(e.x(),e.y());
  if(e.button()==0)for(int i=0;i<cgCount();i++){
   double dx=e.x()-cgX(i),dy=e.y()-cgY(i);
   if(dx<0||dx>=13||dy<0||dy>=12)continue;
   cgSend(switch(i){case 0->"sort";case 1->"boxsort";case 2->e.hasShiftDown()?"in":"matchin";default->e.hasShiftDown()?"out":"matchout";},"0");
   cgBlocked=true;ci.setReturnValue(true);return;
  }
  if(s==null)return;
  boolean own=s.container==Minecraft.getInstance().player.getInventory();
  int k=s.getContainerSlot();
  if((e.modifiers()&4)!=0){
   if(e.button()==0&&own&&k>=0&&k<36)cgSend("lock",""+k);
   else if(e.button()==1&&!own&&cgBag()&&k>=cgBottom()&&k<cgBottom()+6)cgSend("toggle",""+(k-cgBottom()));
   else return;
  }else if(e.hasShiftDown()&&e.button()==0&&cgCount()==4){
   if(cgBag()&&Minecraft.getInstance().player.containerMenu.slots.get(cgBottom()).getItem().is(net.minecraft.world.item.Items.LEVER))return;
   if(cgBag()&&!own&&k>=cgBottom())return;
   cgVisit(s);
  }else return;
  cgBlocked=true;ci.setReturnValue(true);
 }
 @Inject(method="mouseDragged",at=@At("HEAD"),cancellable=true)
 private void cgDrag(MouseButtonEvent e,double dx,double dy,CallbackInfoReturnable<Boolean> ci){
  if(!cgBlocked)return;
  if(!cgSweep.isEmpty()){
   int steps=Math.clamp((int)Math.ceil(Math.hypot(dx,dy)/6),1,64);
   for(int i=steps-1;i>=0;i--){
    double x=e.x()-dx*i/steps,y=e.y()-dy*i/steps;
    int k=cgExtra(x,y);
    if(k>=0&&cgSweep.iterator().next()<0)cgSweep.add(-k-1);
    else cgVisit(getHoveredSlot(x,y));
   }
  }
  ci.setReturnValue(true);
 }
 @Inject(method="mouseReleased",at=@At("HEAD"),cancellable=true)
 private void cgRelease(MouseButtonEvent e,CallbackInfoReturnable<Boolean> ci){
  if(!cgBlocked)return;
  if(!cgSweep.isEmpty())cgSend("sweep",cgSweep.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")));
  cgSweep.clear();cgBlocked=false;ci.setReturnValue(true);
 }
}
