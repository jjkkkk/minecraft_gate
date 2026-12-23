package cgmap;
import java.util.*;
import com.google.gson.JsonArray;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
public final class PackState{
 private static java.lang.ref.WeakReference<Object> marked=new java.lang.ref.WeakReference<>(null);
 public static int slot;
 public static void mark(int index){slot=index;marked=new java.lang.ref.WeakReference<>(net.minecraft.client.Minecraft.getInstance().gui.screen());}
 public static boolean selected(Object screen,int index){return marked.get()==screen&&index==slot;}
 public static boolean locked(int k){return active&&k>=0&&k<36&&(locks&(1L<<k))!=0;}
 public static boolean active;
 public static long locks;
 public static int mining;
 public static Map<String,String> previews=new HashMap<>(), recipes=new HashMap<>();
 public static void clear(){Settings.clear();cgmap.catalog.Synced.clear();Glow.clear();active=false;locks=mining=0;previews.clear();recipes.clear();}
 static void receive(JsonArray a){
  switch(a.get(0).getAsString()){
   case "recipes278"->{recipes.clear();a.get(1).getAsJsonObject().entrySet().forEach(e->recipes.put(e.getKey(),e.getValue().getAsString()));}
   case "state278"->{Grid.clear();active=true;locks=a.get(1).getAsLong();mining=a.get(2).getAsInt();previews.clear();}
   case "preview278"->previews.put(a.get(1).getAsString(),a.get(2).getAsString());
   default->clear();
  }
 }
 public static String model(ItemStack x){
  var key=x.get(DataComponents.ITEM_MODEL);return key!=null&&key.getNamespace().equals("charactergate")?key.getPath():"";
 }
 public static void icon(GuiGraphicsExtractor g,String name,int x,int y,int size){
  g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,Identifier.fromNamespaceAndPath("charactergate","textures/item/ui_"+name+".png"),x,y,0f,0f,size,size,size,size);
 }
}
