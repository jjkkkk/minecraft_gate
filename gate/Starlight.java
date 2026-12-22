package gate;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Light;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.*;
import org.bukkit.persistence.*;
import net.kyori.adventure.text.Component;

final class Starlight implements Listener {
    static final Material BASE=Material.WARPED_FUNGUS_ON_A_STICK;
    static NamespacedKey key(String s){return new NamespacedKey("charactergate",s);}
    static final NamespacedKey ID=key("item_id"),RGB=key("light_rgb"),MODE=key("light_mode"),DATA=key("lights210");
    static final String NAME="charactergate:starlight";
    static final int MAX=256;
    final Gate gate;
    final Map<Chunk,Map<Integer,Integer>> loaded=new HashMap<>();
    final Map<UUID,String> last=new HashMap<>();
    Starlight(Gate g){
        gate=g;
        Bukkit.getPluginManager().registerEvents(this,g);
        var r=new ShapedRecipe(key("starlight"),make(10,0xffe5af,0));
        r.shape("CCC","LDL","LLL").setIngredient('C',Material.COAL_BLOCK)
            .setIngredient('D',Material.DIAMOND).setIngredient('L',new RecipeChoice.MaterialChoice(Tag.LOGS));
        Bukkit.addRecipe(r);
        for(var w:Bukkit.getWorlds())for(var c:w.getLoadedChunks())read(c);
        Bukkit.getScheduler().runTaskTimer(g,this::tick,10,20);
    }
    static String id(ItemStack x){
        if(x==null||x.isEmpty()||!x.hasItemMeta())return "";
        var p=x.getPersistentDataContainer();
        if(p.has(ID,PersistentDataType.STRING))return p.get(ID,PersistentDataType.STRING);
        for(String k:List.of("return_stone","iron_credit","rest_coupon","backpack_tier","backpack_module","kit"))
            if(p.has(key(k)))return "charactergate:"+k;
        return "";
    }
    static boolean wand(ItemStack x){return x!=null&&x.getType()==BASE&&NAME.equals(id(x))&&x.getAmount()==1;}
    static int charge(ItemStack x){return Math.clamp(MAX-((Damageable)x.getItemMeta()).getDamage(),0,MAX);}
    static int value(ItemStack x,NamespacedKey k){return x.getPersistentDataContainer().getOrDefault(k,PersistentDataType.INTEGER,0);}
    static ItemStack make(int n,int rgb,int mode){
        var x=new ItemStack(BASE);
        x.editMeta(m->{
            m.getPersistentDataContainer().set(ID,PersistentDataType.STRING,NAME);
            m.setItemModel(key("starlight"));
            m.customName(Component.text("별빛 지팡이"));
        });
        return update(x,n,rgb,mode);
    }
    static ItemStack update(ItemStack x,int n,int rgb,int mode){
        x.editMeta(m->{
            var d=(Damageable)m;d.setMaxDamage(MAX);d.setDamage(MAX-n);
            m.removeEnchant(org.bukkit.enchantments.Enchantment.MENDING);
            m.getPersistentDataContainer().set(RGB,PersistentDataType.INTEGER,rgb);
            m.getPersistentDataContainer().set(MODE,PersistentDataType.INTEGER,mode);
            m.lore(List.of(Component.text("내구도 "+n+"/256 · 밝기 14 · "+List.of("기본","숨쉬기","투명").get(mode)),
                Component.text(String.format("색상 #%06X · 우클릭 설치 · 좌클릭 제거",rgb)),
                Component.text("웅크려 좌클릭 설정 · 우클릭 색상과 모드 적용"),
                Component.text("횃불 +1 · 석탄/목탄과 판자 +4 · 석탄 블록과 원목 +36"),
                Component.text("염료 혼색 가능 · 수선 불가")));
        });
        return x;
    }
    static int kind(Material m){
        if(m==Material.TORCH)return 1;
        if(m==Material.COAL||m==Material.CHARCOAL)return 2;
        if(Tag.PLANKS.isTagged(m))return 3;
        if(m==Material.COAL_BLOCK)return 4;
        if(Tag.LOGS.isTagged(m))return 5;
        return m.name().endsWith("_DYE")?6:0;
    }
    // Simulate on copies. Only an ordinary result click commits the remainder.
    record Plan(ItemStack result,ItemStack[] rest){}
    static Plan plan(ItemStack[] in){
        int[] counts=new int[7];ItemStack w=null;
        var rest=new ItemStack[in.length];List<Color> dyes=new ArrayList<>();
        for(int i=0;i<in.length;i++){
            var x=in[i];if(x==null||x.isEmpty())continue;
            if(wand(x)&&w==null){w=x.clone();continue;}
            int k=kind(x.getType());
            if(k==0||!id(x).isEmpty())return null;
            rest[i]=x.clone();counts[k]+=x.getAmount();
            if(k==6)dyes.add(DyeColor.valueOf(x.getType().name().replace("_DYE","")).getColor());
        }
        if(w==null)return null;
        int n=charge(w),rgb=value(w,RGB),mode=value(w,MODE);
        int start=counts[1]>0?1:counts[2]>0?2:counts[4]>0?4:6;
        int end=start==2||start==4?start+1:start;
        for(int k=1;k<=6;k++)if((k<start||k>end)&&counts[k]!=0)return null;
        if(start==6){
            if(dyes.isEmpty())return null;
            Color c=dyes.removeFirst();rgb=dyes.isEmpty()?c.asRGB():c.mixColors(dyes.toArray(Color[]::new)).asRGB();
            for(var x:rest)if(x!=null)x.subtract();
        }else{
            int unit=start==1?1:start==2?4:36;
            int sets=Math.min((MAX-n)/unit,Math.min(counts[start],counts[end]));
            if(sets<=0)return null;
            n+=sets*unit;counts[start]=counts[end]=sets;
            for(var x:rest)if(x!=null){
                int k=kind(x.getType()),take=Math.min(x.getAmount(),counts[k]);counts[k]-=take;x.subtract(take);
            }
        }
        return new Plan(update(w,n,rgb,mode),rest);
    }
    @EventHandler(priority=EventPriority.HIGHEST)
    public void preview(PrepareItemCraftEvent e){
        var inv=e.getInventory();var a=inv.getMatrix();
        if(Arrays.stream(a).anyMatch(Starlight::wand)){
            var p=plan(a);inv.setResult(p==null?null:p.result());
        }else if(Arrays.stream(a).anyMatch(x->!id(x).isEmpty())){
            if(e.getRecipe() instanceof Keyed r&&r.getKey().getNamespace().equals("charactergate")&&r.getKey().getKey().contains("_upgrade_"))return;
            inv.setResult(null);
        }
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void take(InventoryClickEvent e){
        if(e.getRawSlot()!=0||!(e.getInventory() instanceof CraftingInventory inv)||!Arrays.stream(inv.getMatrix()).anyMatch(Starlight::wand))return;
        e.setCancelled(true);
        if(!e.getCursor().isEmpty()||e.getClick()!=ClickType.LEFT||!(e.getWhoClicked() instanceof Player p)||!gate.live.containsKey(p.getUniqueId()))return;
        var plan=plan(inv.getMatrix());if(plan==null||!plan.result().equals(inv.getResult()))return;
        inv.setResult(null);inv.setMatrix(plan.rest());p.setItemOnCursor(plan.result());p.updateInventory();
    }
    @EventHandler public void anvil(PrepareAnvilEvent e){if(Arrays.stream(e.getInventory().getContents()).anyMatch(Starlight::wand))e.setResult(null);}
    @EventHandler public void grind(PrepareGrindstoneEvent e){if(wand(e.getInventory().getItem(0))||wand(e.getInventory().getItem(1)))e.setResult(null);}
    @EventHandler public void mend(PlayerItemMendEvent e){if(wand(e.getItem()))e.setCancelled(true);}
    @EventHandler public void damage(PlayerItemDamageEvent e){if(wand(e.getItem()))e.setCancelled(true);}
    @EventHandler public void enchant(org.bukkit.event.enchantment.EnchantItemEvent e){if(wand(e.getItem()))e.setCancelled(true);}
    @EventHandler public void auto(org.bukkit.event.block.CrafterCraftEvent e){
        if(e.getBlock().getState() instanceof org.bukkit.block.Crafter c&&Arrays.stream(c.getInventory().getContents()).anyMatch(x->!id(x).isEmpty()))e.setCancelled(true);
    }
    static final class Menu implements InventoryHolder{
        final Inventory inv=Bukkit.createInventory(this,9,Component.text("별빛 지팡이 설정"));
        public Inventory getInventory(){return inv;}
        Menu(){
            int i=0;
            for(var mat:List.of(Material.GLOWSTONE_DUST,Material.AMETHYST_SHARD,Material.GLASS)){
                var icon=new ItemStack(mat);var name=List.of("기본","숨쉬기","완전 투명").get(i);
                icon.editMeta(m->m.customName(Component.text(name)));inv.setItem(2+i++*2,icon);
            }
        }
    }
    @EventHandler public void drag(InventoryDragEvent e){if(e.getInventory().getHolder() instanceof Menu)e.setCancelled(true);}
    @EventHandler public void mode(InventoryClickEvent e){
        if(!(e.getInventory().getHolder() instanceof Menu))return;
        e.setCancelled(true);var p=(Player)e.getWhoClicked();var x=p.getInventory().getItemInMainHand();
        if(wand(x)&&Set.of(2,4,6).contains(e.getRawSlot())){
            p.getInventory().setItemInMainHand(update(x,charge(x),value(x,RGB),e.getRawSlot()/2-1));
            Bukkit.getScheduler().runTask(gate,()->{if(p.getOpenInventory().getTopInventory()==e.getInventory())p.closeInventory();});
        }
    }
    static int pos(Block b){return b.getY()<<8|(b.getX()&15)<<4|b.getZ()&15;}
    void save(Chunk c,Map<Integer,Integer> map){
        var p=c.getPersistentDataContainer();
        if(map.isEmpty()){p.remove(DATA);loaded.remove(c);return;}
        int[] a=new int[map.size()*2];int i=0;
        for(var e:map.entrySet()){a[i++]=e.getKey();a[i++]=e.getValue();}
        p.set(DATA,PersistentDataType.INTEGER_ARRAY,a);loaded.put(c,map);
    }
    void read(Chunk c){
        int[] a=c.getPersistentDataContainer().get(DATA,PersistentDataType.INTEGER_ARRAY);
        if(a==null)return;
        var map=new HashMap<Integer,Integer>();
        for(int i=0;i+1<a.length;i+=2)map.put(a[i],a[i+1]);
        loaded.put(c,map);
    }
    @EventHandler public void load(org.bukkit.event.world.ChunkLoadEvent e){read(e.getChunk());}
    @EventHandler public void unload(org.bukkit.event.world.ChunkUnloadEvent e){loaded.remove(e.getChunk());}
    @EventHandler public void quit(PlayerQuitEvent e){last.remove(e.getPlayer().getUniqueId());}
    static boolean light(Block b){return b.getBlockData() instanceof Light l&&l.getLevel()==14&&!l.isWaterlogged();}
    static double distance(Location loc,int x,int y,int z){
        double dx=x-loc.getX(),dy=y-loc.getY(),dz=z-loc.getZ();
        return dx*dx+dy*dy+dz*dz;
    }
    void tick(){
        for(var c:List.copyOf(loaded.keySet())){
            if(!c.isLoaded()){loaded.remove(c);continue;}
            var map=loaded.get(c);
            if(map.keySet().removeIf(k->{
                Block b=c.getBlock(k>>4&15,k>>8,k&15);
                if(!light(b))return true;
                if(b.getRelative(0,-1,0).getType().isSolid())return false;
                b.setType(Material.AIR);return true;
            }))save(c,map);
        }
        for(var p:Bukkit.getOnlinePlayers()){
            if(!p.getListeningPluginChannels().contains("charactergate:travel"))continue;
            if(loaded.isEmpty()&&!last.containsKey(p.getUniqueId()))continue;
            var loc=p.getLocation();var rows=new ArrayList<int[]>();
            int cx=loc.getBlockX()>>4,cz=loc.getBlockZ()>>4;
            for(int x=cx-2;x<=cx+2;x++)for(int z=cz-2;z<=cz+2;z++){
                if(!p.getWorld().isChunkLoaded(x,z))continue;
                var m=loaded.get(p.getWorld().getChunkAt(x,z));if(m==null)continue;
                for(var e:m.entrySet()){
                    int k=e.getKey(),a=x*16+(k>>4&15),b=k>>8,d=z*16+(k&15);
                    if(distance(loc,a,b,d)<1024)rows.add(new int[]{a,b,d,e.getValue()});
                }
            }
            if(rows.size()>400)rows.sort(Comparator.comparingDouble(r->distance(loc,r[0],r[1],r[2])));
            String json=gate.atlas.json.toJson(new Object[]{"lights210",p.getWorld().getKey().toString(),rows.subList(0,Math.min(400,rows.size()))});
            if(!json.equals(last.put(p.getUniqueId(),json)))p.sendPluginMessage(gate,"charactergate:travel",json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
    }
    @EventHandler(priority=EventPriority.HIGHEST)
    public void use(PlayerInteractEvent e){
        if(e.getHand()!=EquipmentSlot.HAND||!wand(e.getItem())||e.useItemInHand()==Event.Result.DENY)return;
        Player p=e.getPlayer();var x=p.getInventory().getItemInMainHand();
        if(!wand(x)||!gate.live.containsKey(p.getUniqueId())||p.getGameMode()==GameMode.SPECTATOR)return;
        boolean denied=e.useInteractedBlock()==Event.Result.DENY;
        e.setCancelled(true);
        if(e.getAction().isLeftClick()&&p.isSneaking()){p.openInventory(new Menu().inv);return;}
        Block floor=e.getClickedBlock();
        if(denied||floor==null||floor.getY()+1>=floor.getWorld().getMaxHeight()||!floor.getType().isSolid())return;
        var b=floor.getRelative(0,1,0);var c=b.getChunk();var map=loaded.getOrDefault(c,new HashMap<>());
        int k=pos(b),data=value(x,MODE)<<24|value(x,RGB);
        if(map.containsKey(k)&&light(b)){
            if(e.getAction().isLeftClick()){
                if(!new org.bukkit.event.block.BlockBreakEvent(b,p).callEvent())return;
                b.setType(Material.AIR);map.remove(k);
            }else if(p.isSneaking()){
                var change=new org.bukkit.event.block.BlockPlaceEvent(b,b.getState(),floor,x.clone(),p,true,EquipmentSlot.HAND);
                if(!change.callEvent()||!change.canBuild())return;
                map.put(k,data);
            }else return;
        }else{
            if(!e.getAction().isRightClick()||!b.isEmpty()||p.isSneaking())return;
            if(charge(x)==0){p.sendActionBar(Component.text("지팡이를 충전하세요"));return;}
            if(map.size()>=gate.getConfig().getInt("starlight-per-chunk",64)){p.sendActionBar(Component.text("청크 광원 한도 도달"));return;}
            var before=b.getState();Light l=(Light)Material.LIGHT.createBlockData();l.setLevel(14);b.setBlockData(l,false);
            var place=new org.bukkit.event.block.BlockPlaceEvent(b,before,floor,x.clone(),p,true,EquipmentSlot.HAND);
            if(!place.callEvent()||!place.canBuild()||!light(b)||!x.equals(p.getInventory().getItemInMainHand())){
                if(light(b))before.update(true,false);return;
            }
            map.put(k,data);p.getInventory().setItemInMainHand(update(x,charge(x)-1,data&0xffffff,data>>>24));
        }
        save(c,map);
    }
}
