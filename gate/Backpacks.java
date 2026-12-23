/*
 * Decompiled with CFR 0.152.
 *
 * Could not load the following classes:
 *  io.papermc.paper.datacomponent.DataComponentTypes
 *  io.papermc.paper.datacomponent.item.FoodProperties
 *  net.kyori.adventure.text.Component
 *  org.bukkit.Bukkit
 *  org.bukkit.GameMode
 *  org.bukkit.Keyed
 *  org.bukkit.Material
 *  org.bukkit.NamespacedKey
 *  org.bukkit.block.Block
 *  org.bukkit.block.BlockState
 *  org.bukkit.block.TileState
 *  org.bukkit.configuration.file.YamlConfiguration
 *  org.bukkit.entity.Entity
 *  org.bukkit.entity.HumanEntity
 *  org.bukkit.entity.Item
 *  org.bukkit.entity.LivingEntity
 *  org.bukkit.entity.Player
 *  org.bukkit.event.Event$Result
 *  org.bukkit.event.EventHandler
 *  org.bukkit.event.EventPriority
 *  org.bukkit.event.Listener
 *  org.bukkit.event.block.Action
 *  org.bukkit.event.block.BlockBreakEvent
 *  org.bukkit.event.block.BlockDropItemEvent
 *  org.bukkit.event.block.BlockExplodeEvent
 *  org.bukkit.event.block.BlockPlaceEvent
 *  org.bukkit.event.entity.EntityExplodeEvent
 *  org.bukkit.event.entity.EntityPickupItemEvent
 *  org.bukkit.event.entity.FoodLevelChangeEvent
 *  org.bukkit.event.inventory.ClickType
 *  org.bukkit.event.inventory.InventoryAction
 *  org.bukkit.event.inventory.InventoryClickEvent
 *  org.bukkit.event.inventory.InventoryCloseEvent
 *  org.bukkit.event.inventory.InventoryDragEvent
 *  org.bukkit.event.inventory.InventoryOpenEvent
 *  org.bukkit.event.inventory.PrepareItemCraftEvent
 *  org.bukkit.event.player.PlayerAttemptPickupItemEvent
 *  org.bukkit.event.player.PlayerInteractEvent
 *  org.bukkit.event.player.PlayerPickupItemEvent
 *  org.bukkit.event.player.PlayerTeleportEvent
 *  org.bukkit.inventory.EquipmentSlot
 *  org.bukkit.inventory.Inventory
 *  org.bukkit.inventory.InventoryHolder
 *  org.bukkit.inventory.ItemStack
 *  org.bukkit.inventory.PlayerInventory
 *  org.bukkit.inventory.Recipe
 *  org.bukkit.inventory.ShapedRecipe
 *  org.bukkit.inventory.ShapelessRecipe
 *  org.bukkit.persistence.PersistentDataContainer
 *  org.bukkit.persistence.PersistentDataType
 *  org.bukkit.plugin.Plugin
 *  org.bukkit.util.Vector
 */
package gate;

import gate.Gate;
import gate.Profiles;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.FoodProperties;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.TileState;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerAttemptPickupItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

public final class Backpacks
implements Listener {
    private static final int OFF_HAND_SLOT = 40;
    private static final int[] MULT = {1,2,3,4,6,8};
    private static final int PAGE_SIZE = 45;
    private static final int MODULE_START = 45;
    private static final int PREVIOUS = 52;
    private static final int NEXT = 53;
    private static final Set<Material> SAFE_FOOD = Set.of(Material.BREAD, Material.COOKED_BEEF, Material.COOKED_PORKCHOP, Material.COOKED_CHICKEN, Material.COOKED_MUTTON, Material.COOKED_RABBIT, Material.COOKED_COD, Material.COOKED_SALMON, Material.BAKED_POTATO, Material.CARROT, Material.APPLE, Material.BEETROOT);
    private final Gate gate;
    private final NamespacedKey tierKey;
    private final NamespacedKey idKey;
    private final NamespacedKey pickupKey;
    private final NamespacedKey pausedKey;
    private final NamespacedKey ownerKey;
    private final NamespacedKey moduleKey;
    private final Path directory;
    private final Set<UUID> open = new HashSet<UUID>();

    private Backpacks(Gate gate) {
        this.gate = gate;
        this.tierKey = new NamespacedKey((Plugin)gate, "backpack_tier");
        this.idKey = new NamespacedKey((Plugin)gate, "backpack_id");
        this.pickupKey = new NamespacedKey((Plugin)gate, "backpack_pickup");
        this.pausedKey = new NamespacedKey((Plugin)gate, "backpack_pickup_paused");
        this.ownerKey = new NamespacedKey((Plugin)gate, "backpack_placed_by");
        this.moduleKey = new NamespacedKey((Plugin)gate, "backpack_module");
        this.directory = gate.getDataFolder().toPath().resolve("backpacks");
    }

    public static void install(Gate gate) {
        Backpacks backpacks = new Backpacks(gate);
        Bukkit.getPluginManager().registerEvents((Listener)backpacks, (Plugin)gate);
        backpacks.portable=new Portable(gate,backpacks);
        backpacks.recipes();
        backpacks.wand=new Starlight(gate);
        Diagnostics.install(gate);
        gate.getCommand("자석반경").setExecutor((sender,c,l,args)->{
            if(sender instanceof Player p&&p.isOp()&&args.length==1)backpacks.command(p,new String[]{"자석반경",args[0]});return true;
        });
        gate.getCommand("제작목록").setExecutor((sender,cmd,label,args)->{
            if(sender instanceof Player player) backpacks.guide(player);
            return true;
        });
        gate.getCommand("backpack").setExecutor((commandSender, command, string, stringArray) -> {
            Player player;
            if (commandSender instanceof Player && backpacks.loggedIn(player = (Player)commandSender)) {
                backpacks.command(player, stringArray);
            } else {
                commandSender.sendMessage("\uce90\ub9ad\ud130\ub85c \ub85c\uadf8\uc778\ud55c \ub4a4 \uc0ac\uc6a9\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.");
            }
            return true;
        });
        Bukkit.getScheduler().runTaskTimer((Plugin)gate, backpacks::tickModules, 10L, 10L);
    }

    private final java.util.Map<UUID,String> states=new java.util.HashMap<>();
    private final java.util.Map<UUID,String> previews=new java.util.LinkedHashMap<>(128,.75f,true){
        protected boolean removeEldestEntry(java.util.Map.Entry<UUID,String> e){return size()>512;}
    };
    private long revision;
    private final java.util.Map<UUID,Long> changed=new java.util.LinkedHashMap<>(128,.75f,true){
        protected boolean removeEldestEntry(java.util.Map.Entry<UUID,Long> e){return size()>512;}
    };
    private void previewRows(Player p,UUID id,Bag bag){
        var rows=new java.util.ArrayList<Object>();
        int total=bag.storage.length;var kinds=new java.util.HashMap<ItemStack,Integer>();
        for(int i=0;i<total+bag.modules.length;i++){
            var x=i<total?bag.storage[i]:bag.modules[i-total];
            if(x==null||x.isEmpty())continue;
            var meta=x.getItemMeta();
            rows.add(new Object[]{i,x.getType().getKey().toString(),x.getAmount(),
                meta.hasItemModel()?meta.getItemModel().toString():"",kinds.computeIfAbsent(x.asOne(),unused->kinds.size()),x.getEnchantments().isEmpty()?0:1});
        }
        send(p,"grid211",id.toString(),total,rows);
    }
    private String summary(Bag b){
        var sums=new java.util.LinkedHashMap<String,Integer>();
        for(var s:b.storage)if(s!=null&&!s.isEmpty())sums.merge(s.getType().getKey().getKey(),s.getAmount(),Integer::sum);
        return sums.entrySet().stream().map(e->e.getKey()+"="+e.getValue()).collect(java.util.stream.Collectors.joining(","));
    }
    private void send(Player p,Object... fields){
        p.sendPluginMessage(gate,"charactergate:travel",gate.atlas.json.toJson(fields).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    @EventHandler public void forget(org.bukkit.event.player.PlayerQuitEvent e){wide.remove(e.getPlayer().getUniqueId());states.remove(e.getPlayer().getUniqueId());}
    private final java.util.Set<UUID> wide=new java.util.HashSet<>();
    private String ingredientId(ItemStack x){
        if(x==null||x.isEmpty())return "air";
        var id=Starlight.id(x);return id.isEmpty()?x.getType().getKey().getKey():id;
    }
    private void catalog(Player player){
        send(player,"catalog210","begin");
        var plain=net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText();
        var batch=new java.util.ArrayList<Object>();
        Bukkit.recipeIterator().forEachRemaining(r->{
            if(!(r instanceof Keyed k)||!k.getKey().getNamespace().equals("charactergate"))return;
            var name=k.getKey().getKey();
            if(name.startsWith("bag_upgrade_")||name.startsWith("module_upgrade_"))return;
            var out=r.getResult();var id=Starlight.id(out);if(id.isEmpty())return;
            var grid=new java.util.ArrayList<String>();int width;
            if(r instanceof ShapedRecipe sr){
                var map=sr.getIngredientMap();width=sr.getShape()[0].length();
                for(var row:sr.getShape())for(char c:row.toCharArray())
                    grid.add(id.equals(Starlight.NAME)&&c=='L'?"#logs":name.equals("return_stone")?"#beds":ingredientId(map.get(c)));
            }else if(r instanceof ShapelessRecipe sr){
                for(var x:sr.getIngredientList())grid.add(ingredientId(x));
                width=Math.min(3,grid.size());
            }else return;
            var meta=out.getItemMeta();
            batch.add(new Object[]{id,out.getType().getKey().getKey(),meta.hasItemModel()?meta.getItemModel().toString():"",
                meta.hasDisplayName()?plain.serialize(meta.displayName()):id,meta.hasLore()?meta.lore().stream().map(plain::serialize).toList():List.of(),width,grid});
            if(batch.size()==12){send(player,"catalog210","items",batch);batch.clear();}
        });
        batch.add(new Object[]{"charactergate:iron_box","yellow_shulker_box","","점령 선물 상자",List.of("점령 보상"),0,List.of()});
        batch.add(new Object[]{"charactergate:rest_coupon","paper","","휴식 추첨 쿠폰",List.of("휴식 보상"),0,List.of()});
        batch.add(new Object[]{"charactergate:iron_credit","paper","","유적 보관증",List.of("철 블록 보관증"),0,List.of()});
        send(player,"catalog210","items",batch);
        send(player,"catalog210","end");
    }
    private void sync(Player p){
        var id=p.getUniqueId();var session=gate.live.get(id);
        if(!p.getListeningPluginChannels().contains("charactergate:travel"))return;
        if(session==null){if(states.remove(id)!=null)send(p,"reset278");return;}
        long locks=session.data().getLong("inventory-locks");
        int mining=0;
        for(String k:List.of("lumberjack","excavator","drill"))mining=mining*2+(p.getPersistentDataContainer().has(new NamespacedKey("customenchants",k+"_disabled"))?1:0);
        var ids=new java.util.LinkedHashMap<UUID,Pack>();
        for(var s:p.getInventory().getContents())if(s!=null&&s.getType()==Material.BARREL){
            var b=pack(s);if(b!=null&&b.id!=null)ids.put(b.id,b);
        }
        String sig=session.id()+":"+locks+":"+mining+":"+ids+":"+ids.keySet().stream().map(changed::get).toList()+":"+p.isOp();
        if(sig.equals(states.get(id)))return;
        if(!states.containsKey(id)){
            var recipes=new java.util.TreeMap<String,String>();
            Bukkit.recipeIterator().forEachRemaining(r->{
                if(r instanceof ShapedRecipe sr&&sr.getKey().getNamespace().equals(tierKey.getNamespace())&&sr.getResult().getItemMeta().hasItemModel()){
                    var list=new java.util.ArrayList<String>();var ingredients=sr.getIngredientMap();
                    for(String row:sr.getShape())for(char c:row.toCharArray())list.add(ingredients.get(c)==null?"air":ingredients.get(c).getType().getKey().getKey());
                    recipes.put(sr.getResult().getItemMeta().getItemModel().getKey(),sr.getShape()[0].length()+":"+String.join(",",list));
                }
            });
            send(p,"recipes278",recipes);catalog(p);
        }
        if(!states.containsKey(id)||!states.get(id).endsWith(":"+p.isOp()))gate.travelMap.policies.send(p);
        states.put(id,sig);
        send(p,"state278",locks,mining);
        for(var b:ids.values())try{
            var snapshot=automatic(b);String text=previews.get(b.id);
            if(text==null){text=summary(snapshot);previews.put(b.id,text);}
            send(p,"preview278",b.id.toString(),text);
            previewRows(p,b.id,snapshot);
        }catch(Exception ex){fail(p,ex);}
    }
    // Native carrier and logical item identity stay separate on Paper.
    private void identity(org.bukkit.inventory.meta.ItemMeta meta,NamespacedKey id){
        meta.setItemModel(id);
        meta.getPersistentDataContainer().set(key("item_id"),PersistentDataType.STRING,id.toString());
    }
    private ItemStack oldKit(ItemStack kit){
        var copy=kit.clone();
        copy.editMeta(m->m.getPersistentDataContainer().remove(key("item_id")));
        return copy;
    }
    private void migrate(Player player){
        var inv=player.getInventory();
        for(int i:ORDER){
            var stack=inv.getItem(i);
            if(stack==null||!stack.hasItemMeta()||stack.getPersistentDataContainer().has(key("item_id")))continue;
            Pack pack=pack(stack);
            Module mod=module(stack);
            if(pack!=null){
                identify(inv,i,pack);continue;
            }
            if(mod!=null){
                setLevel(stack,Tier.values()[moduleLevel(stack)]);inv.setItem(i,stack);continue;
            }
            int tier=stack.getPersistentDataContainer().getOrDefault(key("kit"),PersistentDataType.INTEGER,0);
            if(stack.getType()==Material.PAPER&&tier>0&&tier<Tier.values().length){
                boolean module=key("module_kit_"+tier).equals(stack.getItemMeta().getItemModel());
                stack.editMeta(m->identity(m,key((module?"module_kit_":"kit_")+tier)));
                inv.setItem(i,stack);
            }
        }
    }
    private String sortKey(ItemStack x){
        if(x.hasItemMeta()){
            var model=x.getItemMeta().getItemModel();
            if(model!=null&&model.getNamespace().equals(tierKey.getNamespace()))return model.toString();
        }
        return x.getType().getKey().toString();
    }
    private void organize(Player p,String[] args){
        if(args.length!=3||p.getGameMode()==GameMode.SPECTATOR||!p.getItemOnCursor().isEmpty())return;
        int slot;
        var selected=new java.util.HashSet<Integer>();
        try{
            if(args[1].equals("sweep")){
                for(String raw:args[2].split(",")){
                    int k=Integer.parseInt(raw);
                    if(k < -63 || k>35)return;
                    selected.add(k);
                }
                slot=Integer.parseInt(args[2].split(",")[0]);
                for(int k:selected)if((k<0)!=(slot<0))return;
            }else slot=Integer.parseInt(args[2]);
        }catch(Exception e){return;}
        var data=gate.live.get(p.getUniqueId()).data();
        long locks=data.getLong("inventory-locks");
        if(args[1].equals("lock")){
            if(slot<0||slot>=36)return;
            data.set("inventory-locks",locks^(1L<<slot));gate.persist(gate.live.get(p.getUniqueId()));sync(p);return;
        }
        var inv=p.getInventory();var a=inv.getStorageContents();
        var held=p.getOpenInventory().getTopInventory().getHolder() instanceof Portable.View v?v:null;
        if(held!=null){
            if(held.preview||!held.valid(p)||p.getGameMode()!=GameMode.SURVIVAL)return;
            if(held.slot<36)locks|=1L<<held.slot;
        }
        if(args[1].equals("sort")){
            var items=new java.util.ArrayList<ItemStack>();
            for(int i=9;i<36;i++)if((locks>>i&1)==0&&a[i]!=null)items.add(a[i]);
            items.sort(java.util.Comparator.comparing(this::sortKey));
            for(int i=9,j=0;i<36;i++)if((locks>>i&1)==0)a[i]=j<items.size()?items.get(j++):null;
            inv.setStorageContents(a);return;
        }
        var box=p.getOpenInventory().getTopInventory();
        Bag bag=box.getHolder() instanceof Bag current?current:null;
        if(bag!=null){
            if(bag.editing>=0||bag.inventory!=box||p.getGameMode()!=GameMode.SURVIVAL)return;
            bag.capture();
            if(args[1].equals("toggle")){
                if(slot<0||slot>=bag.modules.length)return;
                ItemStack mod=bag.modules[slot];
                if(module(mod)==null)return;
                boolean disabled=flag(mod,key("disabled"));
                if(!disabled&&module(mod)==Module.BULK&&!bag.unpack(p))return;
                mod.editMeta(m->m.getPersistentDataContainer().set(key("disabled"),PersistentDataType.BYTE,(byte)(disabled?0:1)));
                bag.showPage(bag.page);
                return;
            }
        }
        if(held==null&&bag==null&&!(box.getHolder() instanceof org.bukkit.block.Chest||box.getHolder() instanceof org.bukkit.block.DoubleChest||
             box.getHolder() instanceof org.bukkit.block.Barrel||box.getHolder() instanceof org.bukkit.block.ShulkerBox||box.getType()==org.bukkit.event.inventory.InventoryType.ENDER_CHEST))return;
        if(bag==null&&box.getLocation()!=null&&placed(box.getLocation().getBlock())!=null)return;
        var b=bag==null?box.getStorageContents():bag.storage.clone();
        if(args[1].equals("boxsort")){
            Arrays.sort(b,java.util.Comparator.nullsLast(java.util.Comparator.comparing(this::sortKey)));
            if(bag==null)box.setStorageContents(b);
            else{System.arraycopy(b,0,bag.storage,0,b.length);bag.showPage(bag.page);}
            if(held!=null)held.commit(p);
            return;
        }
        if(!List.of("in","out","matchin","matchout","move","sweep").contains(args[1]))return;
        if(args[1].equals("move"))selected.add(slot);
        boolean put=args[1].endsWith("in")||!selected.isEmpty()&&slot>=0;
        var src=put?a:b;var dst=put?b:a;
        for(int i=0;i<src.length;i++){
            if(put&&(locks>>i&1)!=0)continue;
            if(!selected.isEmpty()){
                int visible=put||bag==null?i:i-bag.page*45;
                if(!put&&bag!=null&&(visible<0||!bag.wide&&visible>=bag.pageSlots()))continue;
                if(!selected.contains(put?i:-visible-1))continue;
            }
            if(put&&bag!=null&&blocked(src[i]))continue;
            if(put&&(held!=null||box.getHolder() instanceof org.bukkit.block.ShulkerBox)&&portable.banned(src[i]))continue;
            var x=src[i];if(x==null||x.isEmpty()||put&&box.getHolder() instanceof org.bukkit.block.ShulkerBox&&x.getType().name().endsWith("SHULKER_BOX"))continue;
            if(args[1].startsWith("match")&&Arrays.stream(dst).noneMatch(x::isSimilar))continue;
            int left=x.getAmount();
            for(int pass=0;pass<2;pass++)for(int j=0;j<dst.length&&left>0;j++){
                if(!put&&(locks>>j&1)!=0)continue;
                var y=dst[j];if(pass==0?(y==null||!x.isSimilar(y)):y!=null)continue;
                int before=y==null?0:y.getAmount(),count=Math.min(left,(put&&bag!=null?bag.capacity(x):Math.min(x.getMaxStackSize(),put?box.getMaxStackSize():64))-before);
                if(count<=0)continue;
                dst[j]=x.asQuantity(before+count);left-=count;
            }
            src[i]=left==0?null:x.asQuantity(left);
        }
        if(bag==null)box.setStorageContents(b);
        else{System.arraycopy(b,0,bag.storage,0,b.length);bag.showPage(bag.page);}
        inv.setStorageContents(a);
        if(held!=null)held.commit(p);
    }
    private Starlight wand;
    private void recipes() {
        ShapedRecipe shapedRecipe = new ShapedRecipe(new NamespacedKey((Plugin)this.gate, "backpack"), this.item(new Pack(Tier.LEATHER, null, false, false)));
        shapedRecipe.shape(new String[]{"LSL", "LCL", "LLL"});
        shapedRecipe.setIngredient('L', Material.LEATHER);
        shapedRecipe.setIngredient('S', Material.STRING);
        shapedRecipe.setIngredient('C', Material.CHEST);
        Bukkit.addRecipe((Recipe)shapedRecipe);
        for (Module module : Module.values()) {
            ShapedRecipe recipe = new ShapedRecipe(key("backpack_module_" + module.name().toLowerCase(Locale.ROOT)),moduleItem(module));
            if (module == Module.RECOVERY) {
                recipe.shape("DDD","DRD","DID").setIngredient('D',recoveryMaterial("filler",Material.DIAMOND))
                    .setIngredient('R',recoveryMaterial("dust",Material.REDSTONE)).setIngredient('I',recoveryMaterial("ingot",Material.IRON_INGOT));
            } else {
                recipe.shape("BUB"," R "," I ").setIngredient('B',ingredient("book",Material.BOOK))
                    .setIngredient('U',ingredient("unique."+module.name().toLowerCase(Locale.ROOT),module.material))
                    .setIngredient('R',ingredient("dust",Material.REDSTONE)).setIngredient('I',ingredient("ingot",Material.IRON_INGOT));
            }
            Bukkit.addRecipe(recipe);
        }
        for (int level = 1; level < Tier.values().length; level++) {
            Tier tier = Tier.values()[level];
            Tier previous = Tier.values()[level - 1];
            ShapedRecipe kit = new ShapedRecipe(key("kit_" + level), kit(tier));
            (tier == Tier.NETHERITE ? kit.shape("M","P") : kit.shape(" M ", "MPM", " M ")).setIngredient('M', tier.material).setIngredient('P', ingredient("kit-core",Material.BOOK));
            Bukkit.addRecipe(kit);
            ShapedRecipe mk=new ShapedRecipe(key("module_kit_"+level),moduleKit(tier));
            (tier==Tier.NETHERITE?mk.shape("M","R"):mk.shape(" M ","MRM"," M ")).setIngredient('M',tier.material).setIngredient('R',Material.REDSTONE);
            Bukkit.addRecipe(mk);
            upgradeRecipe("bag_upgrade_" + level, item(new Pack(tier,null,false,false)), Material.BARREL, tier);
            for (Module module : Module.values()) {
                ItemStack result = moduleItem(module);
                setLevel(result, tier);
                upgradeRecipe("module_upgrade_" + module.name().toLowerCase(Locale.ROOT) + "_" + level, result, module.material, tier);
            }
        }
    }

    private Material recoveryMaterial(String slot, Material fallback) {
        return configured("backpack.recovery-recipe."+slot,fallback);
    }
    private Material ingredient(String slot, Material fallback) {
        return configured("backpack.recipe."+slot,fallback);
    }
    private Material configured(String path, Material fallback) {
        Material material = Material.matchMaterial(gate.getConfig().getString(path, fallback.name()));
        if (material != null && material.isItem() && !material.isAir()) return material;
        gate.getLogger().warning(path + " 설정이 올바르지 않아 " + fallback.name() + " 사용");
        return fallback;
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void recoverOnDeath(org.bukkit.event.entity.PlayerDeathEvent event) {
        if (event.getKeepInventory()) return;
        Player player = event.getEntity();
        Gate.Session session = gate.live.get(player.getUniqueId());
        if (session == null) return;
        if (player.getOpenInventory().getTopInventory().getHolder() instanceof Bag) player.closeInventory();
        var drops = event.getDrops().iterator();
        while (drops.hasNext()) {
            ItemStack stack = drops.next();
            Pack pack = pack(stack);
            if (pack == null || pack.id == null || event.getItemsToKeep().contains(stack)) continue;
            try {
                int rank=load(pack).level(Module.RECOVERY); if(rank<0)continue;
                Block site = open.contains(pack.id) ? null : recoverySite(player,3+rank);
                if (site != null && placeRecovery(player, session.id(), pack, site)) {
                    drops.remove();
                    player.sendMessage("배낭 설치 · " + site.getWorld().getName() + " " + site.getX() + " " + site.getY() + " " + site.getZ());
                } else if (site == null && pureVoid(player,3+rank)) {
                    drops.remove();
                    player.sendMessage("받쳐 줄 지면이 없어 배낭을 잃었습니다.");
                } else {
                    event.getItemsToKeep().add(stack);
                    drops.remove();
                    player.sendMessage("설치할 수 없어 부활 시 배낭을 돌려받습니다.");
                }
            } catch (Exception error) {
                fail(player, error);
            }
        }
    }

    private boolean pureVoid(Player player){return pureVoid(player,3);}
    private boolean pureVoid(Player player,int limit) {
        var loc = player.getLocation();
        var world = player.getWorld();
        for (int dx=-limit; dx<=limit; dx++) for (int dz=-limit; dz<=limit; dz++) {
            int x=loc.getBlockX()+dx, z=loc.getBlockZ()+dz;
            if (!world.isChunkLoaded(x>>4,z>>4)) return false;
            int highest=world.getHighestBlockYAt(x,z);
            if (highest>=world.getMinHeight() && !world.getBlockAt(x,highest,z).getType().isAir()) return false;
        }
        return true;
    }

    private Block recoverySite(Player player){return recoverySite(player,3);}
    private Block recoverySite(Player player,int limit) {
        var loc = player.getLocation();
        var world = player.getWorld();
        int y = Math.min(loc.getBlockY(),world.getMaxHeight()-2);
        if (y < world.getMinHeight() || y >= world.getMaxHeight()) return null;
        for (int radius = 0; radius <= limit; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx),Math.abs(dz)) != radius) continue;
                    int x = loc.getBlockX()+dx, z = loc.getBlockZ()+dz;
                    if (!world.isChunkLoaded(x >> 4,z >> 4)) continue;
                    for (int dy = 1; y+dy > world.getMinHeight(); dy--) {
                        if (y+dy <= world.getMinHeight() || y+dy+1 >= world.getMaxHeight()) continue;
                        Block block = world.getBlockAt(x,y+dy,z);
                        Block floor = block.getRelative(0,-1,0);
                        if (!block.getType().isAir() || !block.getRelative(0,1,0).getType().isAir() ||
                            !floor.getType().isOccluding() || floor.getType() == Material.MAGMA_BLOCK ||
                            floor.getType() == Material.BARREL || !world.getWorldBorder().isInside(block.getLocation())) continue;
                        if (world.getEnvironment() == org.bukkit.World.Environment.NORMAL && !player.isOp() &&
                            Bukkit.getSpawnRadius() > 0 && !Bukkit.getOperators().isEmpty()) {
                            var spawn = world.getSpawnLocation();
                            if (Math.max(Math.abs(x-spawn.getBlockX()),Math.abs(z-spawn.getBlockZ())) <= Bukkit.getSpawnRadius()) continue;
                        }
                        return block;
                    }
                }
            }
        }
        return null;
    }

    private boolean placeRecovery(Player player, String owner, Pack pack, Block site) {
        BlockState original = site.getState();
        boolean committed = false;
        try {
            site.setType(Material.BARREL,false);
            var check = new BlockPlaceEvent(site,original,site.getRelative(0,-1,0),ItemStack.of(Material.BARREL),player,true,EquipmentSlot.HAND);
            if (!check.callEvent() || !check.canBuild() || !(site.getState() instanceof org.bukkit.block.Barrel barrel)) return false;
            writePack(barrel.getPersistentDataContainer(),pack);
            barrel.getPersistentDataContainer().set(ownerKey,PersistentDataType.STRING,owner);
            committed = barrel.update(false,false);
            return committed;
        } finally {
            if (!committed && site.getType() == Material.BARREL) original.update(true,false);
        }
    }

    private NamespacedKey key(String name) { return new NamespacedKey(gate, name); }

    private void describe(org.bukkit.inventory.meta.ItemMeta meta, Module mod,int rank){
        String ability=switch(mod){
            case PICKUP->"주운 아이템을 필터에 따라 보관";
            case MAGNET->"주변 아이템을 필터에 따라 끌어당김";
            case FEED->"배고플 때 배낭 속 음식으로 자동 급식";
            case NIGHT->"어두운 곳에서 야간 투시 부여";
            case WATER->"물속에서 호흡 효과 부여";
            case SPEED->"이동 속도 증가";
            case COMPRESS->"지원 재료 9개를 블록으로 압축";
            case REFILL->"주 손의 같은 아이템을 배낭에서 보충";
            case BULK->"중첩 가능 아이템 보관량 ×"+MULT[rank]+" · 해제 시 자동 분배";
            case SMELT->"석탄 또는 숯으로 원광 제련";
            case RECOVERY->"사망 시 주변에 설치 · 공허에서는 소실";
        };
        meta.customName(Component.text(mod.label+" 모듈 ("+(rank==0?"기본":Tier.values()[rank].label)+")"));
        meta.lore(List.of(Component.text(ability),Component.text(mod==Module.RECOVERY?"배낭 장착 시 작동":"소지품에 넣고 배낭을 닫으면 작동"),Component.text("장착 후 Alt+우클릭 전환 · 우클릭 설정")));
    }
    private void setLevel(ItemStack stack, Tier tier) {
        Module mod=module(stack);
        stack.editMeta(meta -> {
            identity(meta,key("module_"+mod.name().toLowerCase(Locale.ROOT)+"_"+tier.ordinal()));
            meta.getPersistentDataContainer().set(key("module_level"), PersistentDataType.INTEGER, tier.ordinal());
            describe(meta,mod,tier.ordinal());
        });
    }

    private ItemStack kit(Tier tier) {
        ItemStack stack = ItemStack.of(Material.PAPER);
        stack.editMeta(meta -> {
            identity(meta,key("kit_"+tier.ordinal()));
            meta.customName(Component.text(tier.label + " 강화 키트"));
            meta.getPersistentDataContainer().set(key("kit"), PersistentDataType.INTEGER, tier.ordinal());
        });
        return stack;
    }

    private ItemStack moduleKit(Tier tier){
        var s=kit(tier);s.editMeta(m->{identity(m,key("module_kit_"+tier.ordinal()));m.customName(Component.text(tier.label+" 모듈 강화 키트"));});return s;
    }
    private void upgradeRecipe(String name, ItemStack result, Material base, Tier tier) {
        ShapelessRecipe recipe = new ShapelessRecipe(key(name), result);
        boolean bag=name.startsWith("bag_");
        int level=tier.ordinal();
        ItemStack before=bag?item(new Pack(Tier.values()[level-1],null,false,false)):moduleItem(module(result));
        if(!bag&&level>1)setLevel(before,Tier.values()[level-1]);
        var guide=new ShapelessRecipe(key("show_"+name),result);
        guide.addIngredient(new org.bukkit.inventory.RecipeChoice.ExactChoice(before));
        guide.addIngredient(new org.bukkit.inventory.RecipeChoice.ExactChoice(bag?kit(tier):moduleKit(tier)));
        Bukkit.addRecipe(guide);
        recipe.addIngredient(base);
        ItemStack legacy=oldKit(kit(tier)); legacy.editMeta(meta->meta.setItemModel(null));
        recipe.addIngredient(new org.bukkit.inventory.RecipeChoice.ExactChoice(bag?List.of(kit(tier),oldKit(kit(tier)),legacy):List.of(moduleKit(tier),oldKit(moduleKit(tier)),kit(tier),oldKit(kit(tier)),legacy)));
        Bukkit.addRecipe(recipe);
    }

    @EventHandler
    public void discover(org.bukkit.event.player.PlayerJoinEvent event) {
        Bukkit.recipeIterator().forEachRemaining(recipe -> {
            if (recipe instanceof Keyed k && k.getKey().getNamespace().equals(tierKey.getNamespace()))
                {String n=k.getKey().getKey();
                if(n.startsWith("bag_upgrade_")||n.startsWith("module_upgrade_")) event.getPlayer().undiscoverRecipe(k.getKey());
                else event.getPlayer().discoverRecipe(k.getKey());}
        });
    }
    private String materialName(Material m) {return m.translationKey();}
    private void guide(Player player) {
        var pages=new java.util.ArrayList<Component>();
        pages.add(Component.text("배낭 제작\n가죽 실 가죽\n가죽 상자 가죽\n가죽 가죽 가죽\n\n배낭 키트 중앙 책, 모듈 키트 중앙 가루. 이전 등급과 조합. 회수 탐색 3~8칸"));
        for(Tier tier:Tier.values()) {
            int n=tier.ordinal();
            Component page=Component.text(tier.label+" 등급\n보관 "+tier.slots+"칸 · 모듈 "+tier.modules()+"칸\n필터 "+FILTER_SLOTS[n]+"칸\n압축·보충·제련 처리량 "+(n+1)+"\n급식 허기 기준 "+(14+n)+"\n상태 효과 "+(11+2*n)+"초");
            page=page.append(Component.text("\n대용량 ×"+MULT[n]+" · 회수 반경 "+(3+n)+"칸")); if(n>0) page=page.append(Component.text("\n배낭 키트: ")).append(Component.translatable(materialName(ingredient("kit-core",Material.BOOK)))).append(Component.text(" + ")).append(Component.translatable(materialName(tier.material))).append(Component.text(" ×"+(n==5?1:4)));
            pages.add(page);
        }
        for(Module m:Module.values()) {
            boolean recovery=m==Module.RECOVERY;
            Component page=Component.text(m.label+" 모듈\n");
            if(recovery) page=page.append(Component.text("나머지 7칸: ")).append(Component.translatable(materialName(recoveryMaterial("filler",Material.DIAMOND))));
            else page=page.append(Component.text("위 양끝: ")).append(Component.translatable(materialName(ingredient("book",Material.BOOK)))).append(Component.text("\n위 중앙: ")).append(Component.translatable(materialName(ingredient("unique."+m.name().toLowerCase(Locale.ROOT),m.material))));
            pages.add(page.append(Component.text("\n중앙: ")).append(Component.translatable(materialName(recovery?recoveryMaterial("dust",Material.REDSTONE):ingredient("dust",Material.REDSTONE)))).append(Component.text("\n아래 중앙: ")).append(Component.translatable(materialName(recovery?recoveryMaterial("ingot",Material.IRON_INGOT):ingredient("ingot",Material.IRON_INGOT)))));
        }
        player.openBook(net.kyori.adventure.inventory.Book.book(Component.text("제작목록"),Component.text("휴카페"),pages));
    }
    private boolean loggedIn(Player player) {
        return !player.isDead() && this.gate.live.containsKey(player.getUniqueId());
    }

    private ItemStack item(Pack pack) {
        ItemStack itemStack = ItemStack.of((Material)Material.BARREL);
        itemStack.editMeta(itemMeta -> {
            itemMeta.customName((Component)Component.text((String)(pack.tier.label + " \ubc30\ub0ad")));
            itemMeta.lore(List.of(Component.text("B · 열기 / 가방 위에서 B · 선택 열기"),Component.text((String)("\ubcf4\uad00 " + pack.tier.slots + "\uce78 \u00b7 \ubaa8\ub4c8 " + pack.tier.modules() + "\uce78")), Component.text((String)"\uc6b0\ud074\ub9ad \uc5f4\uae30 \u00b7 \uc6c5\ud06c\ub9ac\uace0 \uc6b0\ud074\ub9ad \uc124\uce58")));
            identity(itemMeta,key("bag_"+pack.tier.ordinal()));
            itemMeta.setMaxStackSize(Integer.valueOf(1));
            this.writePack(itemMeta.getPersistentDataContainer(), pack);
        });
        return itemStack;
    }

    private ItemStack moduleItem(Module module) {
        ItemStack itemStack = ItemStack.of((Material)module.material);
        itemStack.editMeta(itemMeta -> {
            describe(itemMeta,module,0);
            itemMeta.setMaxStackSize(Integer.valueOf(1));
            identity(itemMeta,key("module_"+module.name().toLowerCase(Locale.ROOT)+"_0"));
            itemMeta.getPersistentDataContainer().set(this.moduleKey, PersistentDataType.STRING, module.name());
        });
        return itemStack;
    }

    private static final int[] FILTER_SLOTS = {9,12,15,18,21,27};
    private boolean filterable(ItemStack mod) { return module(mod) == Module.PICKUP || module(mod) == Module.MAGNET; }
    private int filterSlots(ItemStack mod) { return Math.min(27,Math.max(filters(mod).size(),FILTER_SLOTS[moduleLevel(mod)])); }
    private boolean flag(ItemStack mod, NamespacedKey setting) {
        return mod.getItemMeta().getPersistentDataContainer().getOrDefault(setting,PersistentDataType.BYTE,(byte)0) != 0;
    }
    private java.util.ArrayList<String> filters(ItemStack mod) {
        String value = mod.getItemMeta().getPersistentDataContainer().getOrDefault(key("filter"),PersistentDataType.STRING,"");
        return new java.util.ArrayList<>(value.isEmpty() ? List.of() : List.of(value.split(",")));
    }

    private int moduleLevel(ItemStack stack) {
        return Math.clamp(stack.getItemMeta().getPersistentDataContainer().getOrDefault(key("module_level"), PersistentDataType.INTEGER, 0),0,5);
    }

    private Module module(ItemStack itemStack) {
        if (itemStack == null || !itemStack.hasItemMeta()) {
            return null;
        }
        String string = (String)itemStack.getItemMeta().getPersistentDataContainer().get(this.moduleKey, PersistentDataType.STRING);
        if (string == null) {
            return null;
        }
        for (Module module : Module.values()) {
            if (!module.name().equals(string) || module.material != itemStack.getType()) continue;
            var id=itemStack.getPersistentDataContainer().get(Starlight.ID,PersistentDataType.STRING);
            if(id!=null&&!id.equals("charactergate:module_"+string.toLowerCase(Locale.ROOT)+"_"+moduleLevel(itemStack)))return null;
            return module;
        }
        return null;
    }

    private Pack pack(ItemStack itemStack) {
        if (itemStack == null || itemStack.getAmount() != 1 || !itemStack.hasItemMeta() || itemStack.getType() != Material.BARREL && itemStack.getType() != Material.RABBIT_HIDE) {
            return null;
        }
        var p=itemStack.getPersistentDataContainer();
        var id=p.get(Starlight.ID,PersistentDataType.STRING);
        if(id!=null&&!id.equals("charactergate:bag_"+p.get(tierKey,PersistentDataType.INTEGER)))return null;
        return this.readPack(itemStack.getItemMeta().getPersistentDataContainer(), itemStack.getType() == Material.RABBIT_HIDE);
    }

    private Pack readPack(PersistentDataContainer persistentDataContainer, boolean bl) {
        UUID uUID;
        int n = (Integer)persistentDataContainer.getOrDefault(this.tierKey, PersistentDataType.INTEGER, -1);
        if (n < 0 || n >= (bl ? 3 : Tier.values().length)) {
            return null;
        }
        if (bl) {
            n *= 2;
        }
        String string = (String)persistentDataContainer.get(this.idKey, PersistentDataType.STRING);
        try {
            uUID = string == null ? null : UUID.fromString(string);
        }
        catch (IllegalArgumentException illegalArgumentException) {
            return null;
        }
        return new Pack(Tier.values()[n], uUID, (Byte)persistentDataContainer.getOrDefault(this.pickupKey, PersistentDataType.BYTE, (byte)0) == 1, (Byte)persistentDataContainer.getOrDefault(this.pausedKey, PersistentDataType.BYTE, (byte)0) == 1);
    }

    private void writePack(PersistentDataContainer persistentDataContainer, Pack pack) {
        persistentDataContainer.set(this.tierKey, PersistentDataType.INTEGER, pack.tier.ordinal());
        if (pack.id != null) {
            persistentDataContainer.set(this.idKey, PersistentDataType.STRING, pack.id.toString());
        }
        persistentDataContainer.set(this.pickupKey, PersistentDataType.BYTE, ((byte)(pack.legacyPickup ? 1 : 0)));
        persistentDataContainer.set(this.pausedKey, PersistentDataType.BYTE, ((byte)(pack.pickupPaused ? 1 : 0)));
    }

    private Pack identify(PlayerInventory playerInventory, int n, Pack pack) {
        Pack pack2 = this.withId(pack);
        if (pack.id == null || playerInventory.getItem(n).getType() == Material.RABBIT_HIDE) {
            playerInventory.setItem(n, this.item(pack2));
        }
        ItemStack current=playerInventory.getItem(n);
        if(!current.getPersistentDataContainer().has(key("item_id"))||!key("bag_"+pack2.tier.ordinal()).equals(current.getItemMeta().getItemModel())) {current.editMeta(meta->identity(meta,key("bag_"+pack2.tier.ordinal())));playerInventory.setItem(n,current);}
        return pack2;
    }

    private Pack withId(Pack pack) {
        return pack.id != null ? pack : new Pack(pack.tier, UUID.randomUUID(), pack.legacyPickup, pack.pickupPaused);
    }

    private static final int[] ORDER=java.util.stream.IntStream.range(0,37).map(i->i==36?40:(i+9)%36).toArray();
    private static boolean large(ItemStack x){return x!=null&&x.getAmount()>x.getMaxStackSize();}
    private final java.util.Map<String,ItemStack> clipboard=new java.util.HashMap<>();
    private void command(Player player, String[] stringArray) {
        if(stringArray.length==1&&stringArray[0].equals("wide")){wide.add(player.getUniqueId());return;}
        if(stringArray.length==3&&stringArray[0].equals("extra")){
            if(player.getOpenInventory().getTopInventory().getHolder() instanceof Bag bag&&bag.wide&&bag.editing<0
                &&bag.inventory==player.getOpenInventory().getTopInventory()&&player.getGameMode()==GameMode.SURVIVAL&&loggedIn(player)){
                try{bag.extra(player,Integer.parseInt(stringArray[1]),stringArray[2].equals("1"));}catch(NumberFormatException ignored){}
            }
            return;
        }
        if(stringArray.length==3&&stringArray[0].equals("ui")&&stringArray[1].equals("switch")){
            var top=player.getOpenInventory().getTopInventory();
            if(!(top.getHolder() instanceof Portable.View current)||!loggedIn(player))return;
            var pair=stringArray[2].split(",",-1);
            if(pair.length!=2||!pair[0].equals(Integer.toString(current.slot)))return;
            try{
                int dest=Integer.parseInt(pair[1]);
                if(dest<0||dest>=36||dest==current.slot)return;
                var item=player.getInventory().getItem(dest);
                if(Portable.box(item)||isPack(item))portable.switchTo(player,top,dest,item.clone(),false);
            }catch(NumberFormatException ignored){}
            return;
        }
        if(stringArray.length>0&&stringArray[0].equals("ui")){organize(player,stringArray);return;}
        PlayerInventory playerInventory = player.getInventory();
        if (stringArray.length == 2 && stringArray[0].equals("container")) {
            var view = player.getOpenInventory();
            var top = view.getTopInventory();
            var holder = top.getHolder();
            if (player.getGameMode() == GameMode.SPECTATOR || !(holder instanceof org.bukkit.block.Chest ||
                holder instanceof org.bukkit.block.Barrel || holder instanceof org.bukkit.block.DoubleChest)) return;
            int raw;
            try { raw = Integer.parseInt(stringArray[1]); } catch (NumberFormatException ignored) { return; }
            if (raw < 0 || raw >= top.getSize() || !player.getItemOnCursor().isEmpty()) return;
            ItemStack original = top.getItem(raw);
            Pack pack = pack(original);
            if (pack == null) return;
            var click = new InventoryClickEvent(view,org.bukkit.event.inventory.InventoryType.SlotType.CONTAINER,raw,ClickType.LEFT,InventoryAction.PICKUP_ALL);
            if (!click.callEvent() || player.getOpenInventory().getTopInventory() != top || !original.equals(top.getItem(raw))) return;
            Pack identified = withId(pack);
            if (pack.id == null || original.getType() == Material.RABBIT_HIDE) top.setItem(raw,item(identified));
            show(player,identified,null);
            return;
        }
        if (stringArray.length == 2 && stringArray[0].equals("slot")) {
            try {
                int n = Integer.parseInt(stringArray[1]);
                if (n >= 0 && n < playerInventory.getStorageContents().length || n == 40) {
                    this.openItem(player, n);
                }
            }
            catch (NumberFormatException numberFormatException) {
                // empty catch block
            }
            return;
        }
        if (stringArray.length == 2 && stringArray[0].equals("자석반경") && player.isOp()) {
            try {
                int radius = Integer.parseInt(stringArray[1]);
                if (radius < 1 || radius > 32) throw new NumberFormatException();
                gate.getConfig().set("backpack.magnet-radius", radius);
                gate.saveConfig();
                player.sendMessage("자석 반경: " + radius + "블록");
            } catch (NumberFormatException error) {
                player.sendMessage("/배낭 자석반경 <1~32>");
            }
            return;
        }
        if (stringArray.length != 0) {
            player.sendMessage("강화는 제작대에서, 모듈 설정은 배낭 안에서 변경하세요.");
            return;
        }
        String favorite=gate.live.get(player.getUniqueId()).data().getString("favorite-pack","");
        for(int i:ORDER){
            Pack candidate=pack(playerInventory.getItem(i));
            if(candidate!=null&&candidate.id!=null&&candidate.id.toString().equals(favorite)){openItem(player,i);return;}
        }
        int slot = backpackSlot(playerInventory, true);
        if (slot >= 0) openItem(player, slot);
        else player.sendMessage("소지품에 배낭이 없습니다.");
    }

    private int backpackSlot(PlayerInventory playerInventory, boolean bl) {
        if (this.pack(playerInventory.getItemInMainHand()) != null) {
            return playerInventory.getHeldItemSlot();
        }
        if (this.pack(playerInventory.getItemInOffHand()) != null) {
            return 40;
        }
        if (bl) {
            ItemStack[] itemStackArray = playerInventory.getStorageContents();
            for (int i = 0; i < itemStackArray.length; ++i) {
                if (this.pack(itemStackArray[i]) == null) continue;
                return i;
            }
        }
        return -1;
    }

    private boolean owner(Player player, Placed placed) {
        return this.gate.live.get(player.getUniqueId()).id().equals(placed.owner);
    }

    private Placed placed(Block block) {
        return block.getType() == Material.BARREL ? this.placed(block.getState(false)) : null;
    }

    private Placed placed(BlockState blockState) {
        TileState tileState;
        block3: {
            block2: {
                if (!(blockState instanceof TileState)) break block2;
                tileState = (TileState)blockState;
                if (blockState.getType() == Material.BARREL) break block3;
            }
            return null;
        }
        PersistentDataContainer persistentDataContainer = tileState.getPersistentDataContainer();
        Pack pack = this.readPack(persistentDataContainer, false);
        String string = (String)persistentDataContainer.get(this.ownerKey, PersistentDataType.STRING);
        return pack == null || pack.id == null || string == null ? null : new Placed(blockState.getBlock(), pack, string);
    }

    @EventHandler(priority=EventPriority.HIGH)
    public void interact(PlayerInteractEvent playerInteractEvent) {
        ItemStack held=playerInteractEvent.getItem();
        if(Portable.box(held))return;
        if(pack(held)!=null&&playerInteractEvent.getHand()==EquipmentSlot.HAND&&playerInteractEvent.getAction().isRightClick()
             &&loggedIn(playerInteractEvent.getPlayer())&&playerInteractEvent.useItemInHand()!=Event.Result.DENY){
            var p=playerInteractEvent.getPlayer();
            if(!p.isSneaking()||playerInteractEvent.getClickedBlock()==null){
                playerInteractEvent.setCancelled(true);openItem(p,p.getInventory().getHeldItemSlot());
            }
            return;
        }
        if(module(held)!=null||held!=null&&held.getPersistentDataContainer().has(key("kit"))){
            playerInteractEvent.setUseItemInHand(Event.Result.DENY);return;
        }
        Placed placed;
        if (playerInteractEvent.getHand() != EquipmentSlot.HAND || !this.loggedIn(playerInteractEvent.getPlayer()) || playerInteractEvent.getAction() != Action.RIGHT_CLICK_AIR && playerInteractEvent.getAction() != Action.RIGHT_CLICK_BLOCK || playerInteractEvent.getAction() == Action.RIGHT_CLICK_BLOCK && playerInteractEvent.useInteractedBlock() == Event.Result.DENY && playerInteractEvent.useItemInHand() == Event.Result.DENY) {
            return;
        }
        Player player = playerInteractEvent.getPlayer();
        Block block = playerInteractEvent.getClickedBlock();
        Placed placed2 = placed = block == null ? null : this.placed(block);
        if (placed != null) {
            if (playerInteractEvent.useInteractedBlock() == Event.Result.DENY) {
                playerInteractEvent.setCancelled(true);
                return;
            }
            playerInteractEvent.setCancelled(true);
            if (!this.owner(player, placed)) {
                player.sendMessage("\uc774 \ubc30\ub0ad\uc744 \uc124\uce58\ud55c \uce90\ub9ad\ud130\ub9cc \uc0ac\uc6a9\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.");
            } else if (player.isSneaking() && player.getInventory().getItemInMainHand().isEmpty()) {
                if (player.getGameMode() != GameMode.SURVIVAL) {
                    player.sendMessage("\ubc30\ub0ad\uc744 \ud68c\uc218\ud558\ub824\uba74 \uc0dd\uc874 \ubaa8\ub4dc\ub97c \uc0ac\uc6a9\ud558\uc138\uc694.");
                } else {
                    player.breakBlock(block);
                }
            } else {
                this.show(player, placed.pack, block);
            }
            return;
        }
        ItemStack itemStack = playerInteractEvent.getItem();
        if (this.pack(itemStack) == null) {
            return;
        }
        if (block != null && player.isSneaking() && itemStack.getType() == Material.BARREL) {
            return;
        }
        playerInteractEvent.setCancelled(true);
        this.openItem(player, player.getInventory().getHeldItemSlot());
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void validatePlace(BlockPlaceEvent blockPlaceEvent) {
        Pack pack = this.pack(blockPlaceEvent.getItemInHand());
        if(module(blockPlaceEvent.getItemInHand())!=null){blockPlaceEvent.setCancelled(true);return;}
        if (pack != null && (!this.loggedIn(blockPlaceEvent.getPlayer()) || !blockPlaceEvent.getPlayer().isSneaking() || blockPlaceEvent.getHand() != EquipmentSlot.HAND || blockPlaceEvent.getPlayer().getGameMode() != GameMode.SURVIVAL || pack.id != null && this.open.contains(pack.id))) {
            blockPlaceEvent.setCancelled(true);
        }
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void place(BlockPlaceEvent blockPlaceEvent) {
        BlockState blockState;
        Pack pack = this.pack(blockPlaceEvent.getItemInHand());
        if (blockPlaceEvent.canBuild() && pack != null && (blockState = blockPlaceEvent.getBlockPlaced().getState(false)) instanceof TileState) {
            TileState tileState = (TileState)blockState;
            this.writePack(tileState.getPersistentDataContainer(), this.withId(pack));
            tileState.getPersistentDataContainer().set(this.ownerKey, PersistentDataType.STRING, this.gate.live.get(blockPlaceEvent.getPlayer().getUniqueId()).id());
            tileState.update(false, false);
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void breakPlaced(BlockBreakEvent blockBreakEvent) {
        Placed placed = this.placed(blockBreakEvent.getBlock());
        if (!(placed == null || this.loggedIn(blockBreakEvent.getPlayer()) && this.owner(blockBreakEvent.getPlayer(), placed) && blockBreakEvent.getPlayer().getGameMode() == GameMode.SURVIVAL && !this.open.contains(placed.pack.id))) {
            blockBreakEvent.setCancelled(true);
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void dropPlaced(BlockDropItemEvent blockDropItemEvent) {
        Placed placed = this.placed(blockDropItemEvent.getBlockState());
        if (placed == null || blockDropItemEvent.getItems().isEmpty()) {
            return;
        }
        Item item = (Item)blockDropItemEvent.getItems().getFirst();
        item.setItemStack(this.item(placed.pack));
        item.setOwner(blockDropItemEvent.getPlayer().getUniqueId());
        blockDropItemEvent.getItems().subList(1, blockDropItemEvent.getItems().size()).clear();
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void blockExplosion(BlockExplodeEvent blockExplodeEvent) {
        blockExplodeEvent.blockList().removeIf(block -> this.placed((Block)block) != null);
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void entityExplosion(EntityExplodeEvent entityExplodeEvent) {
        entityExplodeEvent.blockList().removeIf(block -> this.placed((Block)block) != null);
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void nativeBarrel(InventoryOpenEvent inventoryOpenEvent) {
        TileState tileState;
        InventoryHolder inventoryHolder = inventoryOpenEvent.getInventory().getHolder();
        if (inventoryHolder instanceof TileState && this.placed((BlockState)(tileState = (TileState)inventoryHolder)) != null) {
            inventoryOpenEvent.setCancelled(true);
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void craft(PrepareItemCraftEvent prepareItemCraftEvent) {
        if (!(prepareItemCraftEvent.getRecipe() instanceof Keyed recipe)) return;
        String name = recipe.getKey().getKey().replaceFirst("^show_","");
        if (recipe.getKey().getNamespace().equals(tierKey.getNamespace()) &&
            (name.startsWith("bag_upgrade_") || name.startsWith("module_upgrade_"))) {
            var inventory = prepareItemCraftEvent.getInventory();
            inventory.setResult(null);
            int level = Integer.parseInt(name.substring(name.lastIndexOf('_') + 1));
            Tier tier = Tier.values()[level];
            for (ItemStack input : inventory.getMatrix()) {
                if (input == null || input.getType() == Material.PAPER) continue;
                Pack pack = pack(input);
                if (name.startsWith("bag_upgrade_") && pack != null && pack.tier.ordinal() + 1 == level &&
                    (pack.id == null || !open.contains(pack.id))) {
                    ItemStack result = input.clone();
                    result.editMeta(meta -> {
                        meta.getPersistentDataContainer().set(tierKey, PersistentDataType.INTEGER, level);
                        identity(meta,key("bag_"+level));
                        meta.customName(Component.text(tier.label + " 배낭"));
                        meta.lore(item(new Pack(tier, null, false, false)).getItemMeta().lore());
                    });
                    inventory.setResult(result);
                }
                Module mod = module(input);
                if (mod != null && name.equals("module_upgrade_" + mod.name().toLowerCase(Locale.ROOT) + "_" + level)
                    && moduleLevel(input) + 1 == level) {
                    ItemStack result = input.clone();
                    setLevel(result, tier);
                    inventory.setResult(result);
                }
            }
            return;
        }
        for (ItemStack itemStack : prepareItemCraftEvent.getInventory().getMatrix()) {
            if (this.pack(itemStack) == null && this.module(itemStack) == null && (itemStack==null||!itemStack.getPersistentDataContainer().has(key("kit")))) continue;
            prepareItemCraftEvent.getInventory().setResult(null);
            return;
        }
    }

    @EventHandler
    public void crafter(org.bukkit.event.block.CrafterCraftEvent event) {
        if (event.getRecipe() instanceof Keyed k && k.getKey().getNamespace().equals(tierKey.getNamespace()) &&
            k.getKey().getKey().contains("_upgrade_")) event.setCancelled(true);
        if (event.getBlock().getState() instanceof org.bukkit.block.Crafter crafter) {
            for (ItemStack ingredient : crafter.getInventory().getContents())
                if (pack(ingredient) != null || module(ingredient) != null || ingredient!=null&&ingredient.getPersistentDataContainer().has(key("kit"))) event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled=true)
    public void travel(PlayerTeleportEvent playerTeleportEvent) {
        InventoryHolder inventoryHolder = playerTeleportEvent.getPlayer().getOpenInventory().getTopInventory().getHolder();
        if (inventoryHolder instanceof Bag) {
            Bag bag = (Bag)inventoryHolder;
            if (bag.block != null) {
                playerTeleportEvent.getPlayer().closeInventory();
            }
        }
    }

    void markSlot(Player p,int slot){
        if(wide.contains(p.getUniqueId()))send(p,"slot212",slot);
    }
    boolean closeForSwitch(Player p,Inventory top,ItemStack target){
        if(!(top.getHolder() instanceof Bag b))return true;
        var to=pack(target);
        if(b.inventory!=top||b.editing>=0||to!=null&&b.pack.id.equals(to.id))return false;
        p.closeInventory(); // close handler only releases the id after a successful write
        return !open.contains(b.pack.id)&&p.getOpenInventory().getTopInventory().getType()==org.bukkit.event.inventory.InventoryType.CRAFTING;
    }

    void openItem(Player player, int n) {
        if(Portable.box(player.getInventory().getItem(n))){portable.open(player,n,false);return;}
        PlayerInventory playerInventory = player.getInventory();
        Pack pack = this.pack(playerInventory.getItem(n));
        if (pack == null) {
            return;
        }
        var identified=this.identify(playerInventory,n,pack);
        this.show(player, identified, null);
        if(player.getOpenInventory().getTopInventory().getHolder() instanceof Bag b && b.pack.id.equals(identified.id)) markSlot(player,n);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void show(Player player, Pack pack, Block block) {
        if (!this.open.add(pack.id)) {
            player.sendMessage("\uc774\ubbf8 \uc5f4\ub824 \uc788\ub294 \ubc30\ub0ad\uc785\ub2c8\ub2e4.");
            return;
        }
        boolean bl = false;
        try {
            Bag bag = this.load(pack);
            bag.block = block;
            bag.wide=bag.storage.length>45&&wide.contains(player.getUniqueId());
            bag.showPage(0);
            player.openInventory(bag.inventory);
            bl = player.getOpenInventory().getTopInventory() == bag.inventory;
        }
        catch (Exception exception) {
            this.fail(player, exception);
        }
        finally {
            if (!bl) {
                this.open.remove(pack.id);
            }
        }
    }

    private Bag load(Pack pack) throws Exception {
        int n;
        YamlConfiguration yamlConfiguration;
        Path path = this.directory.resolve(String.valueOf(pack.id) + ".yml");
        YamlConfiguration yamlConfiguration2 = yamlConfiguration = Files.exists(path, new LinkOption[0]) ? Profiles.read(path) : new YamlConfiguration();
        if (yamlConfiguration.getInt("size") > pack.tier.slots || yamlConfiguration.getInt("module-slots") > pack.tier.modules()) {
            throw new IllegalStateException("Backpack item tier is smaller than its saved tier");
        }
        Bag bag = new Bag(pack);
        for (n = 0; n < bag.storage.length; ++n) {
            bag.storage[n] = yamlConfiguration.getItemStack("items." + n);
            if(yamlConfiguration.contains("counts."+n)){
                int count=yamlConfiguration.getInt("counts."+n);
                var x=bag.storage[n];
                if(x==null||count<=0||x.getMaxStackSize()<=1||count>x.getMaxStackSize()*8)
                    throw new IllegalStateException("대용량 수량 오류 "+n);
                x.setAmount(count);
            }
        }
        for (n = 0; n < bag.modules.length; ++n) {
            bag.modules[n] = yamlConfiguration.getItemStack("modules." + n);
            ItemStack savedModule = bag.modules[n];
            Module type=module(savedModule);
            if(type!=null) {
                var model=key("module_"+type.name().toLowerCase(Locale.ROOT)+"_"+moduleLevel(savedModule));
                int rank=moduleLevel(savedModule); savedModule.editMeta(meta->{identity(meta,model);describe(meta,type,rank);});
            }
            if (pack.pickupPaused && module(savedModule) == Module.PICKUP &&
                !savedModule.getItemMeta().getPersistentDataContainer().has(key("disabled"), PersistentDataType.BYTE)) {
                savedModule.editMeta(meta -> meta.getPersistentDataContainer().set(key("disabled"),PersistentDataType.BYTE,(byte)1));
            }
        }
        return bag;
    }

    private void save(Bag bag) throws Exception {
        int n;
        YamlConfiguration yamlConfiguration = new YamlConfiguration();
        yamlConfiguration.set("size", bag.storage.length);
        yamlConfiguration.set("module-slots", bag.modules.length);
        for (n = 0; n < bag.storage.length; ++n) {
            var x=bag.storage[n];
            if(large(x)){
                yamlConfiguration.set("items."+n,x.asOne());
                yamlConfiguration.set("counts."+n,x.getAmount());
            }else yamlConfiguration.set("items." + n,x);
        }
        for (n = 0; n < bag.modules.length; ++n) {
            yamlConfiguration.set("modules." + n, bag.modules[n]);
        }
        Profiles.write(this.directory.resolve(String.valueOf(bag.pack.id) + ".yml"), yamlConfiguration);
        snapshots.remove(bag.pack.id);previews.put(bag.pack.id,summary(bag));changed.put(bag.pack.id,++revision);
    }

    @EventHandler
    public void close(InventoryCloseEvent inventoryCloseEvent) {
        InventoryHolder inventoryHolder = inventoryCloseEvent.getInventory().getHolder();
        if (inventoryHolder instanceof Bag) {
            Bag bag = (Bag)inventoryHolder;
            if(inventoryCloseEvent.getInventory()!=bag.inventory)return;
            bag.capture();
            this.persistClosed(bag, (Player)inventoryCloseEvent.getPlayer());
        }
    }

    private void persistClosed(Bag bag, Player player) {
        block2: {
            try {
                this.save(bag);
                this.open.remove(bag.pack.id);
            }
            catch (Exception exception) {
                this.fail(player, exception);
                if (!this.gate.isEnabled()) break block2;
                Bukkit.getScheduler().runTaskLater((Plugin)this.gate, () -> this.persistClosed(bag, player), 200L);
            }
        }
    }

    private Portable portable;
    boolean isPack(ItemStack x){return pack(x)!=null;}
    boolean blocked(ItemStack itemStack) {
        return itemStack != null && !itemStack.isEmpty() && (this.pack(itemStack) != null || itemStack.getType().name().endsWith("SHULKER_BOX") || itemStack.getType().name().endsWith("BUNDLE"));
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void click(InventoryClickEvent inventoryClickEvent) {
        InventoryHolder inventoryHolder = inventoryClickEvent.getView().getTopInventory().getHolder();
        if (!(inventoryHolder instanceof Bag)) {
            return;
        }
        Bag bag = (Bag)inventoryHolder;
        inventoryHolder = (Player)inventoryClickEvent.getWhoClicked();
        if (!this.loggedIn((Player)inventoryHolder) || inventoryClickEvent.getClick().isCreativeAction() || inventoryClickEvent.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
            inventoryClickEvent.setCancelled(true);
            return;
        }
        Player viewer=(Player)inventoryHolder;
        int bottom=bag.pageSlots();
        if(bag.inventory!=inventoryClickEvent.getView().getTopInventory()){inventoryClickEvent.setCancelled(true);return;}
        if (bag.editing >= 0) {
            inventoryClickEvent.setCancelled(true);
            if (inventoryClickEvent.getClick() != ClickType.LEFT && inventoryClickEvent.getClick() != ClickType.RIGHT) return;
            int slot = inventoryClickEvent.getRawSlot();
            ItemStack mod = bag.modules[bag.editing];
            if (slot == bottom+8) bag.showPage(bag.page);
            else if(slot==bottom+2||slot==bottom+3){
                bag.copySettings(viewer,slot==bottom+3);
                bag.settings();
            }else if(slot==bottom+7&&filterable(mod)){
                bag.offset=bag.offset==0&&filterSlots(mod)>bottom?bottom:0;bag.settings();
            }
            else if (slot == bottom || (slot == bottom+1 && filterable(mod))) {
                NamespacedKey setting = key(slot == bottom ? "disabled" : "allowlist");
                boolean active = flag(mod,setting);
                if(!active&&module(mod)==Module.BULK&&!bag.unpack(viewer))return;
                mod.editMeta(meta -> meta.getPersistentDataContainer().set(setting,PersistentDataType.BYTE,(byte)(active ? 0 : 1)));
                bag.settings();
            } else if (filterable(mod)) {
                var filters = filters(mod);
                if (slot >= 0 && slot < bottom && slot+bag.offset < filters.size()) filters.remove(slot+bag.offset);
                else if (inventoryClickEvent.getClickedInventory() == ((Player)inventoryHolder).getInventory()) {
                    ItemStack sample = inventoryClickEvent.getCurrentItem();
                    if (sample == null || filters.size() >= filterSlots(mod) || filters.contains(sample.getType().name())) return;
                    filters.add(sample.getType().name());
                } else return;
                mod.editMeta(meta -> meta.getPersistentDataContainer().set(key("filter"),PersistentDataType.STRING,String.join(",",filters)));
                bag.settings();
            }
            return;
        }
        if (inventoryClickEvent.getClickedInventory() != bag.inventory) {
            if (inventoryClickEvent.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
                inventoryClickEvent.setCancelled(true);
                ItemStack itemStack = inventoryClickEvent.getCurrentItem();
                if (itemStack != null && !this.blocked(itemStack)) {
                    bag.capture();
                    ItemStack itemStack2 = bag.insert(itemStack);
                    inventoryClickEvent.setCurrentItem(itemStack2);
                    bag.showPage(bag.page);
                }
            }
            return;
        }
        int n = inventoryClickEvent.getRawSlot();
        if(n==bottom+6){
            inventoryClickEvent.setCancelled(true);
            if(!inventoryClickEvent.getCursor().isEmpty())return;
            var session=gate.live.get(viewer.getUniqueId());
            var data=session.data();
            String id=bag.pack.id.toString();
            boolean was=id.equals(data.getString("favorite-pack"));
            data.set("favorite-pack",was?null:id);gate.persist(session);
            viewer.sendMessage(was?"기본 배낭 해제":"B 기본 배낭 지정 · 소지 중에 적용");
            return;
        }
        if(n==bottom+7||n==bottom+8){
            inventoryClickEvent.setCancelled(true);
            if(bag.wide)return;
            int next=bag.page+(n==bottom+8?1:-1);
            if(bag.hasPage(next)&&inventoryClickEvent.getCursor().isEmpty()){
                Inventory previous=bag.inventory;
                Bukkit.getScheduler().runTask(gate,()->{
                    if(viewer.getOpenInventory().getTopInventory()!=previous||bag.editing>=0||!viewer.getItemOnCursor().isEmpty())return;
                    bag.capture();bag.showPage(next);
                    if(previous!=bag.inventory){
                        viewer.openInventory(bag.inventory);
                        if(viewer.getOpenInventory().getTopInventory()!=bag.inventory)persistClosed(bag,viewer);
                    }
                });
            }
            return;
        }
        if(n>=bottom&&n<bottom+bag.modules.length){
            if (inventoryClickEvent.getClick() == ClickType.RIGHT && inventoryClickEvent.getCursor().isEmpty() && module(inventoryClickEvent.getCurrentItem()) != null) {
                inventoryClickEvent.setCancelled(true);
                bag.capture();
                bag.editing = n - bottom;bag.offset=0;
                bag.settings();
                return;
            }
            if(inventoryClickEvent.getClick()==ClickType.LEFT||inventoryClickEvent.getClick()==ClickType.RIGHT){
                var incoming=inventoryClickEvent.getCursor();
                if(!incoming.isEmpty()&&(module(incoming)==null||incoming.getAmount()!=1)){inventoryClickEvent.setCancelled(true);return;}
                bag.capture();
                if(module(incoming)==Module.BULK){
                    for(int i=0;i<bag.modules.length;i++)if(i!=n-bottom&&module(bag.modules[i])==Module.BULK){
                        inventoryClickEvent.setCancelled(true);viewer.sendMessage("대용량 모듈은 한 개만 장착할 수 있어요.");return;
                    }
                }
                if(module(bag.modules[n-bottom])==Module.BULK){
                    inventoryClickEvent.setCancelled(true);
                    if(!bag.unpack(viewer))return;
                    var old=bag.modules[n-bottom];
                    bag.modules[n-bottom]=incoming.isEmpty()?null:incoming.clone();
                    viewer.setItemOnCursor(old);bag.showPage(bag.page);return;
                }
            }
            if (inventoryClickEvent.getClick() != ClickType.LEFT && inventoryClickEvent.getClick() != ClickType.RIGHT || !inventoryClickEvent.getCursor().isEmpty() && this.module(inventoryClickEvent.getCursor()) == null) {
                inventoryClickEvent.setCancelled(true);
            }
            return;
        }
        if(n>=0&&n<bottom){
            int index=bag.page*45+n;
            var cursor=inventoryClickEvent.getCursor();
            bag.capture();
            ItemStack old=bag.storage[index];
            if(large(old)||old!=null&&old.isSimilar(cursor)&&bag.capacity(old)>old.getMaxStackSize()){
                inventoryClickEvent.setCancelled(true);
                if(inventoryClickEvent.isShiftClick()){
                    organize(viewer,new String[]{"ui","move",""+(-n-1)});return;
                }
                if(inventoryClickEvent.getClick()!=ClickType.LEFT&&inventoryClickEvent.getClick()!=ClickType.RIGHT)return;
                if(cursor.isEmpty()){
                    int take=Math.min(old.getMaxStackSize(),inventoryClickEvent.isRightClick()?(old.getAmount()+1)/2:old.getAmount());
                    viewer.setItemOnCursor(old.asQuantity(take));consume(bag.storage,index,take);
                }else if(old.isSimilar(cursor)){
                    int add=Math.min(bag.capacity(old)-old.getAmount(),inventoryClickEvent.isRightClick()?1:cursor.getAmount());
                    if(add<=0)return;
                    old.setAmount(old.getAmount()+add);
                    viewer.setItemOnCursor(add==cursor.getAmount()?null:cursor.asQuantity(cursor.getAmount()-add));
                }
                bag.showPage(bag.page);return;
            }
        }
        if (n >= bag.pageSlots() || this.blocked(inventoryClickEvent.getCursor()) || inventoryClickEvent.getHotbarButton() >= 0 && this.blocked(inventoryHolder.getInventory().getItem(inventoryClickEvent.getHotbarButton())) || inventoryClickEvent.getClick() == ClickType.SWAP_OFFHAND && this.blocked(((Player)inventoryHolder).getInventory().getItemInOffHand())) {
            inventoryClickEvent.setCancelled(true);
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void drag(InventoryDragEvent inventoryDragEvent) {
        InventoryHolder inventoryHolder = inventoryDragEvent.getView().getTopInventory().getHolder();
        if (inventoryHolder instanceof Bag) {
            Bag bag = (Bag)inventoryHolder;
            if (bag.editing >= 0 || !this.loggedIn((Player)inventoryDragEvent.getWhoClicked()) || inventoryDragEvent.getRawSlots().stream().anyMatch(n -> n < bag.inventory.getSize() && (n >= bag.pageSlots() || large(bag.storage[bag.page*45+n]) || this.blocked(inventoryDragEvent.getOldCursor())))) {
                inventoryDragEvent.setCancelled(true);
            }
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void collect(PlayerAttemptPickupItemEvent playerAttemptPickupItemEvent) {
        Player player = playerAttemptPickupItemEvent.getPlayer();
        Item item = playerAttemptPickupItemEvent.getItem();
        UUID uUID = item.getOwner();
        if (!this.loggedIn(player) || !player.getCanPickupItems() || uUID != null && !uUID.equals(player.getUniqueId()) || this.blocked(item.getItemStack())) {
            return;
        }
        if(player.getGameMode()!=GameMode.SURVIVAL)return;
        for(var pack:carried(player)){
            try{
                Bag bag=automatic(pack);
                var original=item.getItemStack().clone();
                if(!bag.accepts(Module.PICKUP,original.getType())&&!(pack.legacyPickup&&!pack.pickupPaused&&Arrays.stream(bag.modules).noneMatch(m->module(m)==Module.PICKUP)))continue;
                var rest=bag.insert(original);
                int left=rest==null?0:rest.getAmount();
                if(left==original.getAmount())continue;
                playerAttemptPickupItemEvent.setCancelled(true);
                playerAttemptPickupItemEvent.setFlyAtPlayer(false);
                long rev=revision;
                if(!new PlayerPickupItemEvent(player,item,left).callEvent()||!new EntityPickupItemEvent(player,item,left).callEvent()
                    ||!item.isValid()||!original.equals(item.getItemStack())||revision!=rev||!carried(player).contains(pack))return;
                save(bag);
                if(rest==null){item.remove();return;}
                item.setItemStack(rest);
            }catch(Exception e){fail(player,e);return;}
        }
    }

    // Only automatic reads share snapshots. A click or a disk read gets its own stacks.
    private final java.util.Map<UUID,Bag> snapshots=new java.util.LinkedHashMap<>(64,.75f,true){
        protected boolean removeEldestEntry(java.util.Map.Entry<UUID,Bag> e){return size()>128;}
    };
    private Bag automatic(Pack pack)throws Exception{
        var source=snapshots.get(pack.id);
        if(source==null||!source.pack.equals(pack)){
            source=load(pack);
            snapshots.put(pack.id,source);
        }
        var work=new Bag(pack);
        for(int i=0;i<work.modules.length;i++)if(source.modules[i]!=null)work.modules[i]=source.modules[i].clone();
        for(int i=0;i<work.storage.length;i++)if(source.storage[i]!=null)work.storage[i]=source.storage[i].clone();
        return work;
    }
    private List<Pack> carried(Player player){
        var result=new java.util.ArrayList<Pack>();
        var seen=new HashSet<UUID>();
        for(int i:ORDER){
            var b=pack(player.getInventory().getItem(i));
            if(b!=null&&b.id!=null&&!open.contains(b.id)&&seen.add(b.id))result.add(b);
        }
        return result;
    }
    @EventHandler
    public void leave(org.bukkit.event.player.PlayerQuitEvent e){
        UUID id=e.getPlayer().getUniqueId();states.remove(id);
        clipboard.keySet().removeIf(k->k.startsWith(id+"/"));
    }
    private void tickModules() {
        for(Player player:Bukkit.getOnlinePlayers()){
            try{sync(player);}catch(RuntimeException e){fail(player,e);}
            if(!loggedIn(player)||player.getGameMode()!=GameMode.SURVIVAL)continue;
            if(player.getOpenInventory().getTopInventory().getType()==org.bukkit.event.inventory.InventoryType.CRAFTING)migrate(player);
            var magnets=new java.util.ArrayList<Bag>();
            boolean fed=false;
            for(Pack pack:carried(player))try{
                Bag bag=automatic(pack);
                processModules(player,bag);
                if(bag.installed(Module.MAGNET))magnets.add(bag);
                bag.apply(player,Module.NIGHT,org.bukkit.potion.PotionEffectType.NIGHT_VISION);
                bag.apply(player,Module.WATER,org.bukkit.potion.PotionEffectType.WATER_BREATHING);
                bag.apply(player,Module.SPEED,org.bukkit.potion.PotionEffectType.SPEED);
                if(!fed&&bag.installed(Module.FEED)&&player.getFoodLevel()<=14+bag.level(Module.FEED)){
                    int before=player.getFoodLevel();feed(player,bag);fed=player.getFoodLevel()>before;
                }
            }catch(Exception e){fail(player,e);}
            if(!magnets.isEmpty())magnet(player,magnets);
        }
    }

    private static final java.util.Map<Material, Material> BLOCKS = java.util.Map.of(
        Material.IRON_INGOT,Material.IRON_BLOCK, Material.GOLD_INGOT,Material.GOLD_BLOCK,
        Material.COPPER_INGOT,Material.COPPER_BLOCK, Material.DIAMOND,Material.DIAMOND_BLOCK,
        Material.EMERALD,Material.EMERALD_BLOCK, Material.REDSTONE,Material.REDSTONE_BLOCK,
        Material.LAPIS_LAZULI,Material.LAPIS_BLOCK, Material.COAL,Material.COAL_BLOCK);
    private static final java.util.Map<Material, Material> METALS = java.util.Map.of(
        Material.RAW_IRON,Material.IRON_INGOT,Material.RAW_GOLD,Material.GOLD_INGOT,Material.RAW_COPPER,Material.COPPER_INGOT);

    private boolean convert(Bag bag, int slot, int required, Material output, int count, int fuel) {
        ItemStack[] before = Arrays.stream(bag.storage).map(stack -> stack==null ? null : stack.clone()).toArray(ItemStack[]::new);
        consume(bag.storage,slot,required);
        if (fuel >= 0) consume(bag.storage,fuel,1);
        if (bag.insert(ItemStack.of(output,count)) == null) return true;
        System.arraycopy(before,0,bag.storage,0,before.length);
        return false;
    }
    private void consume(ItemStack[] slots,int slot,int amount) {
        if (slots[slot].getAmount()==amount) slots[slot]=null;
        else slots[slot].subtract(amount);
    }
    private void processModules(Player player,Bag bag) throws Exception {
        boolean changed=false;
        int compress=bag.level(Module.COMPRESS), smelt=bag.level(Module.SMELT), refill=bag.level(Module.REFILL);
        for(int i=0;i<bag.storage.length && smelt>=0;i++) {
            ItemStack stack=bag.storage[i];
            if(stack==null || stack.hasItemMeta() || !METALS.containsKey(stack.getType())) continue;
            for(int j=0;j<bag.storage.length;j++) {
                ItemStack fuel=bag.storage[j];
                if(fuel==null || fuel.hasItemMeta() || (fuel.getType()!=Material.COAL && fuel.getType()!=Material.CHARCOAL)) continue;
                int n=Math.min(stack.getAmount(),1+smelt);
                changed=convert(bag,i,n,METALS.get(stack.getType()),n,j); break;
            }
            break;
        }
        for(int i=0;i<bag.storage.length && compress>=0;i++) {
            ItemStack stack=bag.storage[i];
            if(stack==null || stack.hasItemMeta() || !BLOCKS.containsKey(stack.getType())) continue;
            int n=Math.min(stack.getAmount()/9,1+compress);
            if(n>0 && convert(bag,i,9*n,BLOCKS.get(stack.getType()),n,-1)){changed=true;break;}
        }
        ItemStack hand=player.getInventory().getItemInMainHand();
        int moved=0;
        if(refill>=0 && !hand.isEmpty() && hand.getAmount()<hand.getMaxStackSize()) {
            for(int i=0;i<bag.storage.length;i++) {
                ItemStack stack=bag.storage[i];
                if(stack==null || !stack.isSimilar(hand)) continue;
                moved=Math.min(Math.min(1+refill,stack.getAmount()),hand.getMaxStackSize()-hand.getAmount());
                consume(bag.storage,i,moved);changed=true;break;
            }
        }
        if(changed) save(bag);
        if(moved>0) player.getInventory().setItemInMainHand(hand.asQuantity(hand.getAmount()+moved));
    }

    private void magnet(Player player, List<Bag> bags) {
        double radius = Math.clamp(gate.getConfig().getInt("backpack.magnet-radius", 4), 1, 32);
        for (Entity entity : player.getNearbyEntities(radius, radius, radius)) {
            Vector vector;
            Item item;
            if (!(entity instanceof Item) || (item = (Item)entity).getPickupDelay() > 0 || item.getOwner() != null && !item.getOwner().equals(player.getUniqueId()) || !((vector = player.getLocation().add(0.0, 0.6, 0.0).toVector().subtract(item.getLocation().toVector())).lengthSquared() > 0.1) || !(vector.lengthSquared() <= radius * radius)) continue;
            Material kind=item.getItemStack().getType();
            if(bags.stream().noneMatch(b->b.accepts(Module.MAGNET,kind)))continue;
            item.setVelocity(vector.normalize().multiply(0.4));
        }
    }

    private void feed(Player player, Bag bag) throws Exception {
        for (int i = 0; i < bag.storage.length; ++i) {
            FoodProperties foodProperties;
            ItemStack itemStack = bag.storage[i];
            if (itemStack == null || !SAFE_FOOD.contains(itemStack.getType()) || (foodProperties = (FoodProperties)itemStack.getData(DataComponentTypes.FOOD)) == null) continue;
            int n = Math.min(20, player.getFoodLevel() + foodProperties.nutrition());
            FoodLevelChangeEvent foodLevelChangeEvent = new FoodLevelChangeEvent((HumanEntity)player, n, itemStack.asOne());
            if (!foodLevelChangeEvent.callEvent() || foodLevelChangeEvent.getFoodLevel() <= player.getFoodLevel()) {
                return;
            }
            if (itemStack.getAmount() == 1) {
                bag.storage[i] = null;
            } else {
                itemStack.subtract();
            }
            this.save(bag);
            player.setFoodLevel(foodLevelChangeEvent.getFoodLevel());
            player.setSaturation(Math.min((float)player.getFoodLevel(), player.getSaturation() + foodProperties.saturation()));
            return;
        }
    }

    private void fail(Player player, Exception exception) {
        Diagnostics.record("배낭 처리",exception);
        player.sendMessage("\ubc30\ub0ad \ub370\uc774\ud130\ub97c \ucc98\ub9ac\ud558\uc9c0 \ubabb\ud588\uc2b5\ub2c8\ub2e4. \uad00\ub9ac\uc790\uc5d0\uac8c \uc54c\ub824 \uc8fc\uc138\uc694.");
        this.gate.getLogger().log(Level.SEVERE, "\ubc30\ub0ad \ub370\uc774\ud130 \ucc98\ub9ac \uc2e4\ud328", exception);
    }

    private static ItemStack button(Material material, String string) {
        ItemStack itemStack = ItemStack.of((Material)material);
        itemStack.editMeta(itemMeta -> itemMeta.customName((Component)Component.text((String)string)));
        String model=switch(material){
            case WRITABLE_BOOK->"settings";case LEVER->string.endsWith("꺼짐")?"off":"on";
            case HOPPER->string.endsWith("허용")?"allow":string.endsWith("차단")?"deny":null;
            case ARROW->string.startsWith("이전")?"prev":string.startsWith("다음")?"next":string.contains("돌아가기")?"back":null;
            default->null;};
        if(model!=null&&!string.startsWith("클릭"))itemStack.editMeta(m->m.setItemModel(new NamespacedKey("charactergate","ui_"+model)));
        return itemStack;
    }

    private record Pack(Tier tier, UUID id, boolean legacyPickup, boolean pickupPaused) {
    }

    private static enum Tier {
        LEATHER("\uac00\uc8fd", Material.LEATHER, 18),
        COPPER("\uad6c\ub9ac", Material.COPPER_INGOT, 27),
        IRON("\ucca0", Material.IRON_INGOT, 36),
        GOLD("\uae08", Material.GOLD_INGOT, 45),
        DIAMOND("\ub2e4\uc774\uc544\ubaac\ub4dc", Material.DIAMOND, 54),
        NETHERITE("\ub124\ub354\ub77c\uc774\ud2b8", Material.NETHERITE_INGOT, 63);

        final String label;
        final Material material;
        final int slots;

        private Tier(String string2, Material material, int n2) {
            this.label = string2;
            this.material = material;
            this.slots = n2;
        }

        int modules() {
            return this.ordinal() + 1;
        }
    }

    private static enum Module {
        PICKUP("\uc790\ub3d9 \uc90d\uae30", Material.HOPPER),
        MAGNET("\uc790\uc11d", Material.COMPASS),
        FEED("\uc790\ub3d9 \uae09\uc2dd", Material.HAY_BLOCK),
        NIGHT("야간 투시", Material.GOLDEN_CARROT),
        WATER("수중 호흡", Material.NAUTILUS_SHELL),
        SPEED("신속", Material.SUGAR),
        RECOVERY("사망 회수", Material.RECOVERY_COMPASS),
        COMPRESS("자동 압축",Material.PISTON), REFILL("아이템 보충",Material.DROPPER), SMELT("자동 제련",Material.FURNACE), BULK("대용량",Material.CHEST);

        final String label;
        final Material material;

        private Module(String string2, Material material) {
            this.label = string2;
            this.material = material;
        }
    }

    private record Placed(Block block, Pack pack, String owner) {
    }

    private final class Bag
    implements InventoryHolder {
        private final Pack pack;
        private final ItemStack[] storage;
        private final ItemStack[] modules;
        private Inventory inventory;
        private Block block;
        private int page;
        private int editing = -1;

        private Bag(Pack pack) {
            this.pack = pack;
            this.storage = new ItemStack[pack.tier.slots];
            this.modules = new ItemStack[pack.tier.modules()];
        }

        private int pageSlots() {
            return Math.min(45, this.storage.length - this.page * 45);
        }

        private boolean hasPage(int n) {
            return n >= 0 && n * 45 < this.storage.length;
        }

        private int offset;
        private int capacity(ItemStack x){
            int normal=x.getMaxStackSize();
            return normal<=1?normal:normal*MULT[Math.max(0,level(Module.BULK))];
        }
        // Plan every split first. If any stack cannot fit, leave the entire bag untouched.
        private boolean unpack(Player player){
            ItemStack[] work=Arrays.stream(storage).map(x->x==null?null:x.clone()).toArray(ItemStack[]::new);
            for(int i=0;i<work.length;i++){
                var x=work[i];if(!large(x))continue;
                int max=x.getMaxStackSize(),left=x.getAmount()-max;
                x.setAmount(max);
                for(int pass=0;pass<2;pass++)for(int j=0;j<work.length&&left>0;j++){
                    var y=work[j];
                    if(pass==0?(y==null||!y.isSimilar(x)):y!=null)continue;
                    int have=y==null?0:y.getAmount(),add=Math.min(max-have,left);
                    if(add<=0)continue;
                    work[j]=x.asQuantity(have+add);left-=add;
                }
                if(left>0){player.sendMessage("분배할 공간이 부족해요. 보관 칸을 비워 주세요.");return false;}
            }
            System.arraycopy(work,0,storage,0,work.length);return true;
        }
        private void copySettings(Player player,boolean paste){
            var target=modules[editing];
            String owner=player.getUniqueId()+"/"+gate.live.get(player.getUniqueId()).id();
            if(!paste){clipboard.put(owner,target.clone());player.sendMessage("설정 복사 완료 · 같은 종류 모듈에 붙여넣기");return;}
            var source=clipboard.get(owner);
            if(source==null||module(source)!=module(target)){player.sendMessage("같은 종류의 모듈 설정을 먼저 복사하세요.");return;}
            if(filters(source).size()>FILTER_SLOTS[moduleLevel(target)]){player.sendMessage("필터 칸 부족 · 설정 유지");return;}
            if(module(target)==Module.BULK&&flag(source,key("disabled"))&&!unpack(player))return;
            target.editMeta(meta->{
                var data=meta.getPersistentDataContainer();
                for(String name:List.of("disabled","allowlist"))data.set(key(name),PersistentDataType.BYTE,(byte)(flag(source,key(name))?1:0));
                data.set(key("filter"),PersistentDataType.STRING,String.join(",",filters(source)));
            });
            player.sendMessage("설정 적용 완료 · 등급과 내용물 유지");
        }
        private String reason(ItemStack mod){
            Module type=module(mod);
            if(flag(mod,key("disabled")))return "꺼짐";
            if(filterable(mod)&&flag(mod,key("allowlist"))&&filters(mod).isEmpty())return "허용 목록이 비어 있음";
            if(type==Module.SMELT&&Arrays.stream(storage).noneMatch(x->x!=null&&!x.hasItemMeta()&&(x.getType()==Material.COAL||x.getType()==Material.CHARCOAL)))return "연료 부족";
            if(type==Module.FEED&&Arrays.stream(storage).noneMatch(x->x!=null&&SAFE_FOOD.contains(x.getType())))return "음식 부족";
            if(type==Module.BULK)return "보관량 ×"+MULT[moduleLevel(mod)];
            if(filterable(mod)&&inventory!=null&&!inventory.getViewers().isEmpty()){
                var viewer=inventory.getViewers().getFirst();
                var sample=viewer.getInventory().getItemInMainHand();
                if(!sample.isEmpty()&&filters(mod).contains(sample.getType().name())!=flag(mod,key("allowlist")))return "주 손 아이템 필터 불일치";
            }
            if(type==Module.PICKUP&&Arrays.stream(storage).allMatch(x->x!=null&&x.getAmount()>=capacity(x)))return "공간 부족";
            if(filterable(mod))return (flag(mod,key("allowlist"))?"허용 ":"차단 ")+filters(mod).size()+"종 · 닫으면 작동";
            return "켜짐 · 닫으면 작동";
        }
        private boolean wide;
        private void extra(Player p,int i,boolean right){
            if(i<45||i>=storage.length)return;
            capture();
            var x=storage[i];var y=p.getItemOnCursor();
            if(blocked(y))return;
            if(y.isEmpty()){
                if(x==null||x.isEmpty())return;
                int take=Math.min(x.getMaxStackSize(),right?(x.getAmount()+1)/2:x.getAmount());
                p.setItemOnCursor(x.asQuantity(take));consume(storage,i,take);
            }else if(x==null||x.isEmpty()||x.isSimilar(y)){
                int old=x==null?0:x.getAmount();
                int add=Math.min(capacity(y)-old,right?1:y.getAmount());
                if(add<=0)return;
                storage[i]=y.asQuantity(old+add);
                p.setItemOnCursor(add==y.getAmount()?null:y.asQuantity(y.getAmount()-add));
            }else if(!right&&!large(x)){
                storage[i]=y.clone();p.setItemOnCursor(x);
            }
            showPage(0);p.updateInventory();
        }
        private void showPage(int n) {
            if(!hasPage(n))throw new IllegalArgumentException();
            editing=-1;page=n;
            int bottom=pageSlots();
            if(inventory==null||inventory.getSize()!=bottom+9)
                inventory=Bukkit.createInventory(this,bottom+9,Component.text((wide?"["+storage.length+"] ":"")+pack.tier.label+" 배낭 · 하단 모듈"));
            inventory.clear();
            for(int i=0;i<bottom;i++){
                ItemStack x=storage[n*45+i];
                if(large(x)){
                    var icon=x.asOne();
                    icon.editMeta(meta->{
                        meta.getPersistentDataContainer().set(key("bulk_count"),PersistentDataType.INTEGER,x.getAmount());
                        var lore=meta.hasLore()?new java.util.ArrayList<Component>(meta.lore()):new java.util.ArrayList<Component>();
                        lore.add(Component.text("보관 "+x.getAmount()+"개 · 클릭 시 최대 "+x.getMaxStackSize()+"개"));meta.lore(lore);
                    });
                    inventory.setItem(i,icon);
                }else inventory.setItem(i,x);
            }
            for(int i=0;i<modules.length;i++)inventory.setItem(bottom+i,modules[i]);
            var status=button(Material.NETHER_STAR,wide?"★ 기본 배낭 지정 / 해제":"★ 기본 배낭 지정 / 해제 · "+(n+1)+"/"+((storage.length+44)/45));
            var lines=new java.util.ArrayList<Component>();
            for(ItemStack mod:modules)if(module(mod)!=null)lines.add(Component.text(module(mod).label+" · "+reason(mod)));
            lines.add(Component.text("장착 모듈 우클릭 · 설정 복사와 붙여넣기"));
            status.editMeta(meta->meta.lore(lines));inventory.setItem(bottom+6,status);
            if(n>0)inventory.setItem(bottom+7,button(Material.ARROW,"이전 페이지"));
            if(wide){
                var marker=button(Material.PAPER,"확장 보관칸");
                marker.editMeta(m->m.setItemModel(key("wide_"+storage.length)));
                var list=new java.util.ArrayList<ItemStack>();
                for(int i=45;i<storage.length;i++){
                    var x=storage[i];
                    if(large(x)){
                        var icon=x.asOne();icon.editMeta(m->m.getPersistentDataContainer().set(key("bulk_count"),PersistentDataType.INTEGER,x.getAmount()));
                        list.add(icon);
                    }else list.add(x==null?ItemStack.empty():x);
                }
                marker.setData(io.papermc.paper.datacomponent.DataComponentTypes.CONTAINER,io.papermc.paper.datacomponent.item.ItemContainerContents.containerContents(list));
                inventory.setItem(bottom+8,marker);
            }else if(hasPage(n+1))inventory.setItem(bottom+8,button(Material.ARROW,"다음 페이지"));
        }
        private void capture(){
            if(editing>=0)return;
            for(int n=0;n<pageSlots();n++){
                int i=page*45+n;
                if(!large(storage[i]))storage[i]=inventory.getItem(n);
            }
            for(int n=0;n<modules.length;n++)modules[n]=inventory.getItem(pageSlots()+n);
        }

        private int level(Module type) {
            return Arrays.stream(modules).filter(m -> module(m) == type && !flag(m,key("disabled"))).mapToInt(Backpacks.this::moduleLevel).max().orElse(-1);
        }
        private void apply(Player player, Module mod, org.bukkit.potion.PotionEffectType effect) {
            int level = level(mod);
            if (level >= 0) player.addPotionEffect(new org.bukkit.potion.PotionEffect(effect,220+40*level,0,true,false));
        }
        private void settings() {
            ItemStack mod = modules[editing];
            inventory.clear();
            int bottom=pageSlots();
            inventory.setItem(bottom+2,button(Material.BOOK,"설정 복사"));
            inventory.setItem(bottom+3,button(Material.WRITABLE_BOOK,"설정 붙여넣기 · 같은 모듈만"));
            inventory.setItem(bottom+4,button(Material.COMPARATOR,reason(mod)));
            inventory.setItem(bottom,button(Material.LEVER,module(mod).label + (flag(mod,key("disabled")) ? " · 꺼짐" : " · 켜짐")));
            if (filterable(mod)) {
                inventory.setItem(bottom+1,button(Material.HOPPER,flag(mod,key("allowlist")) ? "목록 허용" : "목록 차단"));
                var entries = filters(mod);
                if(filterSlots(mod)>bottom)inventory.setItem(bottom+7,button(Material.ARROW,"필터 페이지 전환"));
                for (int i = offset; i < Math.min(offset+bottom,filterSlots(mod)); i++) {
                    Material type = i < entries.size() ? Material.matchMaterial(entries.get(i)) : null;
                    inventory.setItem(i-offset,type == null ? button(Material.GRAY_STAINED_GLASS_PANE,"소지품 클릭으로 등록") : button(type,"클릭하여 필터에서 제거"));
                }
            }
            inventory.setItem(bottom+8,button(Material.ARROW,"배낭으로 돌아가기"));
        }

        private boolean accepts(Module type, Material material) {
            for (ItemStack mod : modules) {
                if (module(mod) == type && !flag(mod,key("disabled")) && filters(mod).contains(material.name()) == flag(mod,key("allowlist"))) return true;
            }
            return false;
        }
        private boolean installed(Module module) {
            return Arrays.stream(this.modules).anyMatch(itemStack -> Backpacks.this.module((ItemStack)itemStack) == module && !flag(itemStack,key("disabled")));
        }

        private ItemStack insert(ItemStack itemStack) {
            int n = itemStack.getAmount();
            int n2 = capacity(itemStack);
            for (ItemStack itemStack2 : this.storage) {
                if (n == 0) break;
                if (itemStack2 == null || !itemStack2.isSimilar(itemStack)) continue;
                int n3 = Math.min(n, Math.max(0, n2 - itemStack2.getAmount()));
                itemStack2.setAmount(itemStack2.getAmount() + n3);
                n -= n3;
            }
            for (int i = 0; i < this.storage.length && n > 0; ++i) {
                if (this.storage[i] != null && !this.storage[i].isEmpty()) continue;
                int n4 = Math.min(n2, n);
                this.storage[i] = itemStack.asQuantity(n4);
                n -= n4;
            }
            return n == 0 ? null : itemStack.asQuantity(n);
        }

        public Inventory getInventory() {
            return this.inventory;
        }
    }
}
