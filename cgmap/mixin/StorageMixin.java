package cgmap.mixin;
import cgmap.PackState;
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
 @Unique private boolean cgBag(){return (Object)this instanceof ContainerScreen s&&s.getTitle().getString().endsWith("하단 모듈");}
 @Unique private int cgBottom(){return Minecraft.getInstance().player.containerMenu.slots.size()-36-9;}
 @Unique private int cgCount(){
  if(!PackState.active)return 0;
  Object self=this;
  if(self instanceof InventoryScreen)return 1;
  return self instanceof ContainerScreen||self instanceof ShulkerBoxScreen?4:0;
 }
 @Unique private int cgX(int i){return leftPos+153-(i>=2?(i-1)*16:0);}
 @Unique private int cgY(int i){
  var menu=Minecraft.getInstance().player.containerMenu;
  return topPos+(i==1?3:menu.slots.get(menu.slots.size()-36).y-14);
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
 @Inject(method="extractSlot",at=@At("TAIL"))
 private void cgLocks(GuiGraphicsExtractor g,Slot s,int x,int y,CallbackInfo ci){
  int k=s.getContainerSlot();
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
   for(int i=steps-1;i>=0;i--)cgVisit(getHoveredSlot(e.x()-dx*i/steps,e.y()-dy*i/steps));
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
