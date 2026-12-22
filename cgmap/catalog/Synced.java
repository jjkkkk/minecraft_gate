package cgmap.catalog;
import com.google.gson.JsonArray;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import java.util.*;

public final class Synced {
    record Row(String out,int width,List<String> inputs){}
    static final String WAND="charactergate:starlight";
    static final Map<String,ItemStack> items=new LinkedHashMap<>();
    static final List<Row> recipes=new ArrayList<>();
    static boolean ready;
    static String id(ItemStack stack){
        var data=stack.get(DataComponents.CUSTOM_DATA);
        if(data==null)return "";
        var tag=data.copyTag().getCompoundOrEmpty("PublicBukkitValues");
        String key=tag.getStringOr("charactergate:item_id","");
        if(key.startsWith("charactergate:"))return key;
        if(tag.contains("charactergate:backpack_tier")||tag.contains("charactergate:backpack_module")||tag.contains("charactergate:kit")){
            var model=cgmap.PackState.model(stack);
            if(!model.isEmpty())return "charactergate:"+model;
        }
        return "";
    }
    static void stamp(ItemStack stack,String id){
        var p=new CompoundTag();p.putString("charactergate:item_id",id);
        var data=new CompoundTag();data.put("PublicBukkitValues",p);
        stack.set(DataComponents.CUSTOM_DATA,CustomData.of(data));
    }
    static ItemStack vanilla(String name){
        return BuiltInRegistries.ITEM.getOptional(Identifier.parse(name)).orElse(Items.AIR).getDefaultInstance().copy();
    }
    static void refresh(){
        if(net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("roughlyenoughitems"))ReiCatalog.refresh();
    }
    public static void clear(){
        boolean old=ready;ready=false;items.clear();recipes.clear();if(old)refresh();
    }
    public static void receive(JsonArray a){
        switch(a.get(1).getAsString()){
            case "begin"->{ready=false;items.clear();recipes.clear();}
            case "items"->{
                for(var element:a.get(2).getAsJsonArray()){
                    var r=element.getAsJsonArray();String id=r.get(0).getAsString();
                    var x=vanilla(r.get(1).getAsString());if(x.isEmpty())continue;
                    stamp(x,id);String model=r.get(2).getAsString();
                    if(!model.isEmpty())x.set(DataComponents.ITEM_MODEL,Identifier.parse(model));
                    x.set(DataComponents.CUSTOM_NAME,Component.literal(r.get(3).getAsString()));
                    List<Component> lines=new ArrayList<>();
                    for(var l:r.get(4).getAsJsonArray())lines.add(Component.literal(l.getAsString()));
                    if(id.equals(WAND)){
                        x.set(DataComponents.MAX_DAMAGE,256);x.set(DataComponents.DAMAGE,246);
                        lines.add(Component.literal("여러 칸 합산 · 남는 재료 유지 · 결과 좌클릭"));
                    }
                    x.set(DataComponents.LORE,new ItemLore(lines));items.put(id,x);
                    var grid=new ArrayList<String>();for(var v:r.get(6).getAsJsonArray())grid.add(v.getAsString());
                    recipes.add(new Row(id,r.get(5).getAsInt(),grid));
                }
            }
            case "end"->{
                if(items.containsKey(WAND)){
                    recipes.add(new Row(WAND,2,List.of(WAND,"torch")));
                    recipes.add(new Row(WAND,3,List.of(WAND,"#coal","#planks")));
                    recipes.add(new Row(WAND,3,List.of(WAND,"coal_block","#logs")));
                    recipes.add(new Row(WAND,2,List.of(WAND,"#dye")));
                }
                ready=true;
                var con=Minecraft.getInstance().getConnection();
                if(con!=null)con.sendCommand("charactergate:backpack wide");
                refresh();
            }
        }
    }
}
