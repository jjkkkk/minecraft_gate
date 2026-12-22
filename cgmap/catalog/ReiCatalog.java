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
 private static EntryRegistry registry;
 public void registerEntries(EntryRegistry r){
  registry=r;
  if(Synced.ready)add(r);
 }
 static void add(EntryRegistry r){
  var first=r.getEntryStacks().findFirst().orElse(null);
  r.addEntriesAfter(first,Synced.items.values().stream().map(EntryStacks::of).toList());
 }
 static void refresh(){
  if(registry==null)return;
  registry.removeEntryIf(s->s.getValue() instanceof ItemStack x&&!Synced.id(x).isEmpty());
  if(Synced.ready)add(registry);
  registry.refilter();
 }
 public void registerDisplays(DisplayRegistry r){
  for(var e:Catalog.entries())r.add(DefaultInformationDisplay.createFromEntry(EntryStacks.of(e.stack()),e.stack().getHoverName()).line(e.info()));
  r.registerVisibilityPredicate((category,display)->Synced.ready&&display.getDisplayLocation().filter(k->k.getNamespace().equals("charactergate")&&!k.getPath().startsWith("catalog/")).isPresent()
      ?dev.architectury.event.EventResult.interruptFalse():dev.architectury.event.EventResult.pass());
  r.registerGlobalDisplayGenerator(new Recipes());
 }
 static List<ItemStack> options(String key){
  if(key.startsWith("charactergate:"))return Synced.items.containsKey(key)?List.of(Synced.items.get(key)):List.of();
  if(!key.startsWith("#"))return List.of(Synced.vanilla(key));
  return net.minecraft.core.registries.BuiltInRegistries.ITEM.stream().map(Item::getDefaultInstance).filter(x->switch(key){
   case "#beds"->x.is(net.minecraft.tags.ItemTags.BEDS);
   case "#logs"->x.is(net.minecraft.tags.ItemTags.LOGS);
   case "#planks"->x.is(net.minecraft.tags.ItemTags.PLANKS);
   case "#coal"->x.is(Items.COAL)||x.is(Items.CHARCOAL);
   default->x.getItem() instanceof DyeItem;
  }).toList();
 }
 static class Recipes implements DynamicDisplayGenerator<DefaultCustomShapedDisplay>{
  public Optional<List<DefaultCustomShapedDisplay>> getRecipeFor(EntryStack<?> s){return find(s,false);}
  public Optional<List<DefaultCustomShapedDisplay>> getUsageFor(EntryStack<?> s){return find(s,true);}
  static boolean same(ItemStack a,ItemStack b){return a.getItem()==b.getItem()&&Synced.id(a).equals(Synced.id(b));}
  Optional<List<DefaultCustomShapedDisplay>> find(EntryStack<?> s,boolean usage){
   if(!(s.getValue() instanceof ItemStack query)||!Synced.ready)return Optional.empty();
   var result=new ArrayList<DefaultCustomShapedDisplay>();int i=0;
   var cache=new HashMap<String,List<ItemStack>>();
   for(var row:Synced.recipes){
    i++;var out=Synced.items.get(row.out());int width=row.width();
    if(out==null||width<1||width>3||!usage&&(!same(out,query)||row.inputs().contains(row.out())))continue;
    var grid=row.inputs().stream().map(key->cache.computeIfAbsent(key,ReiCatalog::options)).toList();
    if(grid.isEmpty()||grid.size()>9||grid.stream().anyMatch(List::isEmpty)||usage&&grid.stream().flatMap(List::stream).noneMatch(x->same(x,query)))continue;
    var inputs=new ArrayList<EntryIngredient>();
    for(var cell:grid)inputs.add(cell.getFirst().isEmpty()?EntryIngredient.empty():EntryIngredient.of(cell.stream().map(EntryStacks::of).toList()));
    while(inputs.size()%width!=0)inputs.add(EntryIngredient.empty());
    result.add(new DefaultCustomShapedDisplay(inputs,List.of(EntryIngredient.of(EntryStacks.of(out))),Optional.of(Identifier.fromNamespaceAndPath("charactergate","catalog/"+i)),width,inputs.size()/width));
   }
   return result.isEmpty()?Optional.empty():Optional.of(result);
  }
 }
}
