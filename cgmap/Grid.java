package cgmap;

import com.google.gson.JsonArray;
import java.util.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.ShulkerBoxBlock;

public final class Grid implements TooltipComponent,ClientTooltipComponent {
    record Cell(ItemStack item,int count,int group){}
    record Contents(int slots,List<Cell> cells){}
    private static final Map<String,Contents> bags=new HashMap<>();
    private static final Set<String> pressed=new HashSet<>(),enabled=new HashSet<>();
    static void clear(){bags.clear();pressed.clear();enabled.clear();}
    static void receive(JsonArray data){
        int n=data.get(2).getAsInt();if(n<1||n>63||bags.size()>42)return;
        List<Cell> cells=new ArrayList<>(Collections.nCopies(n+6,null));
        for(var part:data.get(3).getAsJsonArray()){
            var a=part.getAsJsonArray();int index=a.get(0).getAsInt();
            if(index<0||index>=cells.size())continue;
            var x=BuiltInRegistries.ITEM.getOptional(Identifier.parse(a.get(1).getAsString())).orElse(Items.AIR).getDefaultInstance().copy();
            if(x.isEmpty())continue;
            String model=a.get(3).getAsString();
            if(!model.isBlank())x.set(DataComponents.ITEM_MODEL,Identifier.parse(model));
            if(a.get(5).getAsInt()!=0)x.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE,true);
            cells.set(index,new Cell(x,a.get(2).getAsInt(),a.get(4).getAsInt()));
        }
        bags.put(data.get(1).getAsString(),new Contents(n,cells));
    }
    private static boolean key(String prefix,String name){
        var k=prefix+name;int code=Settings.get(k);
        if(code==0)return true;
        boolean held=Settings.held(code);
        if(Settings.get(prefix+"toggle")==0)return held;
        if(!held)pressed.remove(k);
        else if(pressed.add(k)&&!enabled.add(k))enabled.remove(k);
        return enabled.contains(k);
    }
    public static boolean shulker(ItemStack x){return x.getItem() instanceof BlockItem b&&b.getBlock() instanceof ShulkerBoxBlock;}
    public static Grid of(ItemStack x){
        if(!PackState.active)return null;
        boolean box=shulker(x);
        if(Settings.get(box?"box":"bag")==0)return null;
        String p=box&&Settings.get("split")==1?"box_":"";
        Contents c;
        if(box){
            var container=x.get(DataComponents.CONTAINER);
            var list=net.minecraft.core.NonNullList.withSize(27,ItemStack.EMPTY);
            if(container!=null)container.copyInto(list);
            c=new Contents(27,list.stream().map(i->i.isEmpty()?null:new Cell(i,i.getCount(),0)).toList());
        }else{
            var d=x.get(DataComponents.CUSTOM_DATA);if(d==null)return null;
            c=bags.get(d.copyTag().getCompoundOrEmpty("PublicBukkitValues").getStringOr("charactergate:backpack_id",""));
        }
        if(c==null)return null;
        int mode=key(p,"moreKey")&&Settings.get(p+"detail")>0?Settings.get(p+"detail"):key(p,"baseKey")?Settings.get(p+"view"):0;
        return mode==0?null:new Grid(c,p,mode);
    }
    final List<Cell> list=new ArrayList<>();
    final int size,rows,bg;final boolean empty;final String caption;
    Grid(Contents c,String p,int mode){
        size=14+4*Settings.get(p+"size");bg=(Settings.get(p+"opacity")*255/100<<24)|0x292435;
        empty=Settings.get(p+"empty")==1;
        int used=0;
        for(int i=0;i<c.slots;i++){
            Cell a=c.cells.get(i);if(a!=null)used++;
            if(mode==2){list.add(a);continue;}
            if(a==null)continue;
            int j=0;
            for(;j<list.size();j++){
                var b=list.get(j);
                if(a.group==b.group&&ItemStack.isSameItemSameComponents(a.item,b.item)){
                    list.set(j,new Cell(b.item,b.count+a.count,b.group));break;
                }
            }
            if(j==list.size())list.add(a);
        }
        if(mode==1)switch(Settings.get(p+"order")){
            case 0->list.sort(Comparator.comparingInt(Cell::count).reversed());
            case 1->list.sort(Comparator.comparing(a->a.item.getHoverName().getString()));
        }
        if(Settings.get("modules")==1&&c.cells.size()>c.slots){
            var mods=c.cells.subList(c.slots,c.cells.size());
            if(mods.stream().anyMatch(Objects::nonNull)){
                while(list.size()%9!=0)list.add(null);
                list.addAll(mods);
            }
        }
        rows=(list.size()+8)/9;
        caption=Settings.get(p+"cap")==0?"":(mode==1?"합산":"슬롯")+"  "+used+" / "+c.slots+"칸";
    }
    public int getHeight(Font f){return rows*size+(caption.isEmpty()?0:12)+2;}
    public int getWidth(Font f){return 9*size;}
    public void extractImage(Font f,int x,int y,int w,int h,GuiGraphicsExtractor g){
        g.fill(x,y,x+9*size,y+getHeight(f)-1,bg);
        if(!caption.isEmpty()){g.text(f,caption,x+2,y+1,0xffffdda8,true);y+=12;}
        for(int i=0;i<list.size();i++){
            int l=x+i%9*size,t=y+i/9*size;Cell a=list.get(i);
            if(empty||a!=null)g.fill(l,t,l+size-1,t+size-1,0x336d88a1);
            if(a==null)continue;
            var pose=g.pose();pose.pushMatrix();pose.translate(l+1,t+1);pose.scale((size-2)/16f);
            g.item(a.item,0,0);
            if(a.count>1){
                String n=""+a.count;float scale=Math.min(1f,17f/f.width(n));
                pose.scale(scale);g.text(f,n,(int)(16/scale)-f.width(n),(int)(16/scale)-8,-1,true);
            }
            pose.popMatrix();
        }
    }
}
