package gate;
import java.util.*;
import java.nio.file.*;
import java.io.*;
import org.bukkit.*;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.event.block.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.persistence.PersistentDataType;
import net.kyori.adventure.text.Component;

/** Ax is consulted only for a legacy UUID. After conversion the item holds the live contents. */
final class Portable implements Listener {
    private final Gate gate;
    private final Backpacks bags;
    private final Path root;
    private final NamespacedKey source=Starlight.key("ax_source");
    private final org.bukkit.plugin.Plugin ax;
    private final Set<UUID> active=new HashSet<>();
    private final Set<UUID> pending=new HashSet<>();
    private boolean compatible;
    private java.lang.reflect.Method blacklist;
    private static final String AX="com.artillexstudios.axshulkers.";
    Portable(Gate g,Backpacks b){
        gate=g;bags=b;root=g.getDataFolder().toPath().resolve("shulker-backup");
        ax=Bukkit.getPluginManager().getPlugin("AxShulkers");
        if(ax!=null&&ax.isEnabled()){
            try{
                type("utils.ShulkerUtils").getMethod("getShulkerUUID",ItemStack.class);
                type("utils.ShulkerUtils").getMethod("removeShulkerUUID",ItemStack.class);
                type("AxShulkers").getMethod("getDB");
                type("cache.Shulkerboxes").getMethod("getShulkerMap");
                blacklist=type("utils.BlacklistUtils").getMethod("isBlacklisted",ItemStack.class);
                for(var l:HandlerList.getRegisteredListeners(ax)){
                    var listener=l.getListener();
                    if(Set.of("CommandListener","ShulkerOpenListener","PlayerInteractListener","InventoryClickListener","BlockPlaceListener","BlockDispenseListener").contains(listener.getClass().getSimpleName()))
                        HandlerList.unregisterAll(listener);
                }
                compatible=true;
            }catch(Exception|LinkageError ex){g.getLogger().warning("AxShulkers 연동 불가. 원본 유지 "+ex);}
        }
        Bukkit.getPluginManager().registerEvents(this,g);
    }
    private Class<?> type(String name)throws Exception{return Class.forName(AX+name,true,ax.getClass().getClassLoader());}
    static boolean box(ItemStack x){return x!=null&&x.getType().name().endsWith("SHULKER_BOX");}
    private UUID legacy(ItemStack x)throws Exception{
        if(ax==null){
            if(x.getItemMeta().getAsString().contains("AxShulkers-UUID"))throw new IOException("AxShulkers 필요");
            return null;
        }
        if(!compatible)throw new IOException("AxShulkers 버전 확인 필요");
        return (UUID)type("utils.ShulkerUtils").getMethod("getShulkerUUID",ItemStack.class).invoke(null,x);
    }
    static ItemStack[] read(ItemStack x){
        return ((ShulkerBox)((BlockStateMeta)x.getItemMeta()).getBlockState()).getInventory().getContents();
    }
    static ItemStack write(ItemStack original,ItemStack[] items){
        var result=original.clone();var meta=(BlockStateMeta)result.getItemMeta();
        var box=(ShulkerBox)meta.getBlockState();box.getInventory().setContents(items);meta.setBlockState(box);result.setItemMeta(meta);
        if(!Arrays.equals(items,read(result)))throw new IllegalStateException("셜커 저장 검증 실패");
        return result;
    }
    private void backup(Path path,ItemStack x)throws IOException{
        Files.createDirectories(root);
        Path tmp=Files.createTempFile(root,"saving-",".tmp");
        try{
            Files.write(tmp,x.serializeAsBytes());
            if(!ItemStack.deserializeBytes(Files.readAllBytes(tmp)).equals(x))throw new IOException("백업 대조 실패");
            Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        }finally{Files.deleteIfExists(tmp);}
    }
    private ItemStack[] original(UUID id)throws Exception{
        var cache=(Map<?,?>)type("cache.Shulkerboxes").getMethod("getShulkerMap").invoke(null);
        var live=cache.get(id);
        Object db=type("AxShulkers").getMethod("getDB").invoke(null);
        var items=(ItemStack[])db.getClass().getMethod("getShulker",UUID.class).invoke(db,id);
        if(items==null||items.length!=27)throw new IOException("DB 원본을 확인할 수 없음");
        if(live!=null){
            var inv=(Inventory)live.getClass().getMethod("getShulkerInventory").invoke(live);
            if(!inv.getViewers().isEmpty()||!Arrays.equals(items,inv.getContents()))throw new IOException("DB와 캐시 불일치");
        }
        return items;
    }
    private ItemStack migrate(ItemStack x,UUID id)throws Exception{
        if(id==null)return x;
        Path done=root.resolve(id+".done");
        if(Files.exists(done))throw new IOException("이미 이전된 UUID");
        var raw=original(id);
        backup(root.resolve(id+".item"),x);
        var fromDb=write(x,raw);
        backup(root.resolve(id+".original"),fromDb);
        if(Arrays.stream(read(x)).anyMatch(i->i!=null&&!i.isEmpty())&&!Arrays.equals(read(x),raw))throw new IOException("원본 내용 불일치");
        type("utils.ShulkerUtils").getMethod("removeShulkerUUID",ItemStack.class).invoke(null,fromDb);
        fromDb.editMeta(m->m.getPersistentDataContainer().set(source,PersistentDataType.STRING,id.toString()));
        if(legacy(fromDb)!=null||!Arrays.equals(read(fromDb),raw))throw new IOException("이전 검증 실패");
        Files.writeString(done,"2.11.0",StandardOpenOption.CREATE_NEW);
        return fromDb;
    }
    static final class View implements InventoryHolder{
        final Inventory inv;
        final int slot;
        final boolean preview;
        final UUID owner;
        ItemStack expected;
        View(Player p,int s,ItemStack x,boolean ro){
            slot=s;owner=p.getUniqueId();expected=x.clone();preview=ro;
            inv=Bukkit.createInventory(this,InventoryType.SHULKER_BOX,Component.text(ro?"Ax 원본 · 읽기 전용":"휴대용 셜커 상자"));
            inv.setContents(read(x));
        }
        public Inventory getInventory(){return inv;}
        boolean valid(Player p){return owner.equals(p.getUniqueId())&&expected.equals(p.getInventory().getItem(slot));}
        void commit(Player p){
            if(preview||!valid(p))return;
            var next=write(expected,inv.getContents());
            if(!next.equals(expected)){p.getInventory().setItem(slot,next);expected=next.clone();}
        }
    }
    void open(Player p,int slot,boolean ro){
        if(slot<0||slot>35&&slot!=40||p.getGameMode()!=GameMode.SURVIVAL||!gate.live.containsKey(p.getUniqueId())
            ||!p.getItemOnCursor().isEmpty()||active.contains(p.getUniqueId()))return;
        var x=p.getInventory().getItem(slot);
        if(!box(x)||x.getAmount()!=1)return;
        if(ax!=null&&!compatible){p.sendMessage("AxShulkers 버전 또는 DB를 확인해 주세요.");return;}
        try{
            UUID id=legacy(x);
            if(ro){
                var tag=x.getPersistentDataContainer().get(source,PersistentDataType.STRING);
                if(id==null&&tag==null){p.sendMessage("Ax 원본이 없는 셜커입니다.");return;}
                if(id==null)id=UUID.fromString(tag);
                Path file=root.resolve(id+".original");
                x=Files.exists(file)?ItemStack.deserializeBytes(Files.readAllBytes(file)):write(x,original(id));
            }else{
                backup(root.resolve(p.getUniqueId()+"-"+slot+".before"),x);
                x=migrate(x,id);
                if(id!=null)p.getInventory().setItem(slot,x);
            }
            var view=new View(p,slot,x,ro);
            p.openInventory(view.inv);
            if(p.getOpenInventory().getTopInventory()==view.inv){active.add(p.getUniqueId());bags.markSlot(p,slot);}
        }catch(Exception|LinkageError ex){
            gate.getLogger().warning("셜커 열기 중단 "+ex);
            p.sendMessage("셜커 보호 잠금 · 원본 데이터와 백업을 확인해 주세요.");
        }
    }
    private void request(Player p,int slot,boolean ro){
        var x=p.getInventory().getItem(slot);
        if(x==null||!pending.add(p.getUniqueId()))return;
        var before=x.clone();var current=p.getOpenInventory().getTopInventory();
        Bukkit.getScheduler().runTask(gate,()->{
            pending.remove(p.getUniqueId());
            if(!p.isOnline()||!gate.live.containsKey(p.getUniqueId())||p.getOpenInventory().getTopInventory()!=current||
                !p.getItemOnCursor().isEmpty()||!before.equals(p.getInventory().getItem(slot)))return;
            switchTo(p,current,slot,before,ro);
        });
    }
    private void switchTo(Player p,org.bukkit.inventory.Inventory current,int slot,ItemStack before,boolean ro){
        if(p.getGameMode()!=GameMode.SURVIVAL||p.getOpenInventory().getTopInventory()!=current||
           !p.getItemOnCursor().isEmpty()||!before.equals(p.getInventory().getItem(slot)))return;
        if(current.getHolder() instanceof View v){
            if(v.slot==slot||!v.preview&&!v.valid(p))return;
            v.commit(p);
            if(!v.preview&&!v.valid(p))return;
            p.closeInventory();
            if(active.contains(p.getUniqueId())||p.getOpenInventory().getTopInventory().getType()!=InventoryType.CRAFTING)return;
        }else if(!bags.closeForSwitch(p,current,before))return;
        if(!p.getItemOnCursor().isEmpty()||!before.equals(p.getInventory().getItem(slot)))return;
        if(box(before))open(p,slot,ro);else bags.openItem(p,slot);
    }
    boolean banned(ItemStack x){
        if(x==null||x.isEmpty())return false;
        if(bags.blocked(x)||gate.getConfig().getStringList("shulker-deny").contains(x.getType().name()))return true;
        try{return blacklist!=null&&(boolean)blacklist.invoke(null,x);}
        catch(ReflectiveOperationException ex){return true;}
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void click(InventoryClickEvent e){
        if(!(e.getWhoClicked() instanceof Player p))return;
        if(e.getClickedInventory()==p.getInventory()&&e.getCursor().isEmpty()&&gate.live.containsKey(p.getUniqueId())
            &&p.getGameMode()==GameMode.SURVIVAL&&(e.getSlot()<36||e.getSlot()==40)){
            var x=e.getCurrentItem();
            if(e.getClick()==ClickType.RIGHT&&(box(x)||bags.isPack(x))||e.getClick()==ClickType.SHIFT_RIGHT&&box(x)){
                e.setCancelled(true);request(p,e.getSlot(),e.isShiftClick());return;
            }
        }
        if(e.getInventory().getHolder() instanceof View v){
            if(v.preview||!v.valid(p)||p.getGameMode()!=GameMode.SURVIVAL||e.getClickedInventory()==p.getInventory()&&e.getSlot()==v.slot
                ||e.getClick()!=ClickType.LEFT&&e.getClick()!=ClickType.RIGHT&&e.getClick()!=ClickType.SHIFT_LEFT
                ||e.getRawSlot()>=0&&e.getRawSlot()<27&&banned(e.getCursor())||e.isShiftClick()&&banned(e.getCurrentItem())){
                e.setCancelled(true);return;
            }
            Bukkit.getScheduler().runTask(gate,()->{if(p.getOpenInventory().getTopInventory()==v.inv)v.commit(p);});
            return;
        }
    }
    @EventHandler(ignoreCancelled=true) public void command(PlayerCommandPreprocessEvent e){
        if(e.getPlayer().getOpenInventory().getTopInventory().getHolder() instanceof View
            &&!e.getMessage().startsWith("/charactergate:backpack ui "))e.setCancelled(true);
    }
    @EventHandler public void drag(InventoryDragEvent e){if(e.getInventory().getHolder() instanceof View)e.setCancelled(true);}
    @EventHandler public void close(InventoryCloseEvent e){
        if(e.getInventory().getHolder() instanceof View v&&e.getPlayer() instanceof Player p){
            active.remove(p.getUniqueId());v.commit(p);
        }
    }
    @EventHandler(priority=EventPriority.HIGH)
    public void use(PlayerInteractEvent e){
        Player p=e.getPlayer();var x=e.getItem();
        if(!box(x)||!e.getAction().isRightClick()||e.useItemInHand()==Event.Result.DENY)return;
        if(e.getClickedBlock()!=null&&p.isSneaking()){
            try{if(legacy(x)==null)return;}catch(Exception ignored){}
            p.sendMessage("먼저 셜커를 열어 이전을 확인하세요.");e.setCancelled(true);return;
        }
        e.setCancelled(true);request(p,e.getHand()==EquipmentSlot.OFF_HAND?40:p.getInventory().getHeldItemSlot(),false);
    }
    @EventHandler(ignoreCancelled=true) public void hopper(InventoryMoveItemEvent e){
        if(e.getDestination().getHolder() instanceof ShulkerBox&&banned(e.getItem()))e.setCancelled(true);
    }
    @EventHandler(ignoreCancelled=true) public void placedClick(InventoryClickEvent e){
        if(!(e.getInventory().getHolder() instanceof ShulkerBox))return;
        if(e.isShiftClick()&&e.getClickedInventory()==e.getWhoClicked().getInventory()&&banned(e.getCurrentItem()))e.setCancelled(true);
        if(e.getRawSlot()<0||e.getRawSlot()>=e.getInventory().getSize())return;
        if(banned(e.getCursor())||e.getHotbarButton()>=0&&banned(e.getWhoClicked().getInventory().getItem(e.getHotbarButton()))
            ||e.getClick()==ClickType.SWAP_OFFHAND&&banned(e.getWhoClicked().getInventory().getItemInOffHand()))e.setCancelled(true);
    }
    @EventHandler(ignoreCancelled=true) public void placedDrag(InventoryDragEvent e){
        if(e.getInventory().getHolder() instanceof ShulkerBox&&banned(e.getOldCursor())&&e.getRawSlots().stream().anyMatch(i->i<27))e.setCancelled(true);
    }
    @EventHandler public void place(BlockPlaceEvent e){
        if(!box(e.getItemInHand())&&!bags.isPack(e.getItemInHand()))return;
        if(!e.getPlayer().isSneaking())e.setCancelled(true);
        if(box(e.getItemInHand()))try{if(legacy(e.getItemInHand())!=null)e.setCancelled(true);}catch(Exception ex){e.setCancelled(true);}
    }
    @EventHandler public void dispense(BlockDispenseEvent e){
        if(box(e.getItem()))try{if(legacy(e.getItem())!=null)e.setCancelled(true);}catch(Exception ex){e.setCancelled(true);}
    }
}
