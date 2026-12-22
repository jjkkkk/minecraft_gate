package cgmap.catalog;
import cgmap.PackState;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.client.registry.display.*;
import me.shedaniel.rei.api.common.entry.*;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.plugin.common.displays.DefaultInformationDisplay;
import me.shedaniel.rei.plugin.common.displays.crafting.DefaultCustomShapedDisplay;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
import java.util.*;
public final class ReiCatalog implements REIClientPlugin {
 public void registerEntries(EntryRegistry r){
  var first=r.getEntryStacks().findFirst().orElse(null);
  var entries=Catalog.entries().stream().map(e->EntryStacks.of(e.stack())).toList();
  r.addEntriesAfter(first,entries);
 }
 public void registerDisplays(DisplayRegistry r){
  for(var e:Catalog.entries())r.add(DefaultInformationDisplay.createFromEntry(EntryStacks.of(e.stack()),e.stack().getHoverName()).line(e.info()));
  r.registerGlobalDisplayGenerator(new Recipes());
 }
 static class Recipes implements DynamicDisplayGenerator<DefaultCustomShapedDisplay>{
  public Optional<List<DefaultCustomShapedDisplay>> getRecipeFor(EntryStack<?> s){return find(s,false);}
  public Optional<List<DefaultCustomShapedDisplay>> getUsageFor(EntryStack<?> s){return find(s,true);}
  static boolean same(ItemStack a,ItemStack b){return a.getItem()==b.getItem()&&PackState.model(a).equals(PackState.model(b));}
  Optional<List<DefaultCustomShapedDisplay>> find(EntryStack<?> s,boolean usage){
   if(!(s.getValue() instanceof ItemStack query)||PackState.recipes.isEmpty()||!usage&&PackState.model(query).isEmpty())return Optional.empty();
   var result=new ArrayList<DefaultCustomShapedDisplay>();
   var byName=new LinkedHashMap<String,ItemStack>();
   for(var e:Catalog.entries())byName.put(PackState.model(e.stack()),e.stack());
   byName.forEach((model,out)->{
    if(!usage&&!same(out,query))return;
    var grid=new ArrayList<ItemStack>();int width;
    String recipe=PackState.recipes.get(model);
    if(recipe!=null){
     String[] sides=recipe.split(":");if(sides.length!=2||!sides[0].matches("[1-3]"))return;
     width=Integer.parseInt(sides[0]);
     for(String item:sides[1].split(",")){
      var id=Identifier.tryParse(item);if(id==null)return;
      grid.add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(id).orElse(Items.AIR).getDefaultInstance());
     }
    }else{
     if(model.contains("kit_")||model.endsWith("_0"))return;
     width=2;int rank=Character.digit(model.charAt(model.length()-1),10);
     grid.add(byName.get(model.substring(0,model.length()-1)+(rank-1)));
     grid.add(byName.get((model.startsWith("bag_")?"kit_":"module_kit_")+rank));
    }
    if(grid.isEmpty()||grid.size()>9||grid.contains(null)||usage&&grid.stream().noneMatch(it->same(it,query)))return;
    var inputs=grid.stream().map(it->it.isEmpty()?EntryIngredient.empty():EntryIngredient.of(EntryStacks.of(it))).toList();
    result.add(new DefaultCustomShapedDisplay(inputs,List.of(EntryIngredient.of(EntryStacks.of(out))),Optional.of(Identifier.fromNamespaceAndPath("charactergate","catalog/"+model)),width,grid.size()/width));
   });
   return result.isEmpty()?Optional.empty():Optional.of(result);
  }
 }
}
