import org.bukkit.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.*;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.*;
import java.lang.reflect.*;
public final class Verify extends JavaPlugin {
    Object packs;
    NamespacedKey key(String name){return new NamespacedKey("charactergate",name);}
    ItemStack recipe(String name){return Bukkit.getRecipe(key(name)).getResult().clone();}
    void require(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    static Object call(Object target,String name,Object... args)throws Exception{
        for(var m:target.getClass().getDeclaredMethods())if(m.getName().equals(name)&&m.getParameterCount()==args.length){m.setAccessible(true);return m.invoke(target,args);}
        throw new NoSuchMethodException(name);
    }
    static Object field(Object target,String name)throws Exception{var f=target.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(target);}
    net.minecraft.server.level.ServerPlayer actor;
    ItemStack craft(ItemStack base,ItemStack kit){
        ItemStack[] grid=new ItemStack[9];grid[0]=base;grid[1]=kit;
        var world=((org.bukkit.craftbukkit.CraftWorld)Bukkit.getWorlds().getFirst()).getHandle();
        if(actor==null){
            var profile=new com.mojang.authlib.GameProfile(UUID.randomUUID(),"Probe");
            actor=new net.minecraft.server.level.ServerPlayer(world.getServer(),world,profile,net.minecraft.server.level.ClientInformation.createDefault());
            var connection=new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
            actor.connection=new net.minecraft.server.network.ServerGamePacketListenerImpl(world.getServer(),connection,actor,net.minecraft.server.network.CommonListenerCookie.createInitial(profile,false));
        }
        var menu=new net.minecraft.world.inventory.CraftingMenu(1,actor.getInventory(),net.minecraft.world.inventory.ContainerLevelAccess.create(world,net.minecraft.core.BlockPos.ZERO));
        actor.containerMenu=menu;
        var inv=(CraftingInventory)menu.getBukkitView().getTopInventory();
        inv.setMatrix(grid);
        menu.slotsChanged(((org.bukkit.craftbukkit.inventory.CraftInventoryCrafting)inv).getMatrixInventory());
        return inv.getResult();
    }
    public void onEnable(){Bukkit.getScheduler().runTask(this,()->{
        try {
            var gate=Bukkit.getPluginManager().getPlugin("CharacterGate");
            require(gate!=null && gate.isEnabled(),"gate enabled");
            for(var listener:org.bukkit.event.HandlerList.getRegisteredListeners(gate))
                if(listener.getListener().getClass().getName().equals("gate.Backpacks"))packs=listener.getListener();
            require(packs!=null,"registration");
            var bag=recipe("backpack");
            var restart=java.nio.file.Path.of("restart278.bin");if(java.nio.file.Files.exists(restart)){var old=ItemStack.deserializeBytes(java.nio.file.Files.readAllBytes(restart));var saved=call(packs,"load",call(packs,"pack",old));var st=(ItemStack[])field(saved,"storage");var mm=(ItemStack[])field(saved,"modules");require(st[0].getAmount()==35&&st[53].getAmount()==17&&mm[3].getPersistentDataContainer().has(key("filter")),"restart");getLogger().info("PASS restart");}
            UUID id=UUID.randomUUID();
            bag.editMeta(m->m.getPersistentDataContainer().set(key("backpack_id"),PersistentDataType.STRING,id.toString()));
            for(int level=1;level<=4;level++){
                bag=craft(bag,recipe("kit_"+level));checkBag(bag,level,id);
            }
            var contents=call(packs,"load",call(packs,"pack",bag));
            var storage=(ItemStack[])field(contents,"storage");var mods=(ItemStack[])field(contents,"modules");
            var sample=ItemStack.of(Material.DIAMOND,17);sample.editMeta(m->m.customName(net.kyori.adventure.text.Component.text("두 번째 페이지")));
            storage[0]=ItemStack.of(Material.IRON_INGOT,35);storage[53]=sample;
            var expected=recipe("backpack_module_pickup");expected.editMeta(m->{var d=m.getPersistentDataContainer();d.set(key("disabled"),PersistentDataType.BYTE,(byte)1);d.set(key("filter"),PersistentDataType.STRING,"DIAMOND");d.set(key("allowlist"),PersistentDataType.BYTE,(byte)1);});
            mods[3]=expected;
            var w54=contents.getClass().getDeclaredField("wide");w54.setAccessible(true);w54.setBoolean(contents,true);
            call(contents,"showPage",0);call(contents,"extra",actor.getBukkitEntity(),53,false);
            require(sample.equals(actor.getBukkitEntity().getItemOnCursor()),"54 take");
            call(contents,"extra",actor.getBukkitEntity(),53,false);
            require(actor.getBukkitEntity().getItemOnCursor().isEmpty()&&sample.equals(storage[53]),"54 restore");
            getLogger().info("PASS wide 54 take and restore");
            call(packs,"save",contents);
            bag=craft(bag,recipe("kit_5"));checkBag(bag,5,id);
            contents=call(packs,"load",call(packs,"pack",bag));storage=(ItemStack[])field(contents,"storage");mods=(ItemStack[])field(contents,"modules");
            require(storage.length==63 && storage[0].equals(ItemStack.of(Material.IRON_INGOT,35)) && storage[53].equals(sample) && expected.equals(mods[3]),"two pages, metadata, installed module");
            var wide=contents.getClass().getDeclaredField("wide");wide.setAccessible(true);wide.setBoolean(contents,true);
            call(contents,"showPage",0);call(contents,"capture");
            require(((Inventory)field(contents,"inventory")).getItem(53).getItemMeta().getItemModel().equals(key("wide_63"))&&storage[53].equals(sample),"wide marker");
            wide.setBoolean(contents,false);
            var wand=field(packs,"wand");var star=recipe("starlight");
            require((int)call(wand,"charge",star)==10,"initial 10");
            var six=craft(star,ItemStack.of(Material.TORCH,6));
            require(six!=null&&(int)call(wand,"charge",six)==16,"torch preview");
            var almost=(ItemStack)call(wand,"make",253,123,1);
            var fill=call(wand,"plan",(Object)new ItemStack[]{almost,ItemStack.of(Material.TORCH,64)});
            require(((ItemStack[])field(fill,"rest"))[1].getAmount()==61&&(int)call(wand,"charge",field(fill,"result"))==256,"cap");
            var pair=call(wand,"plan",(Object)new ItemStack[]{star,ItemStack.of(Material.CHARCOAL,6),ItemStack.of(Material.OAK_PLANKS,3)});
            require((int)call(wand,"charge",field(pair,"result"))==22&&((ItemStack[])field(pair,"rest"))[1].getAmount()==3,"pairs");
            require(call(wand,"plan",(Object)new ItemStack[]{star,ItemStack.of(Material.COAL)})==null,"single coal");
            getLogger().info("PASS wide 63, starlight initial, torch preview, cap, pairs");
            for (int i=0;i<2;i++) {
                call(contents,"showPage",i);
                call(contents,"capture");
            }
            var editing=contents.getClass().getDeclaredField("editing");editing.setAccessible(true);editing.setInt(contents,3);
            call(contents,"settings");call(contents,"capture");call(packs,"save",contents);
            contents=call(packs,"load",call(packs,"pack",bag));
            storage=(ItemStack[])field(contents,"storage");mods=(ItemStack[])field(contents,"modules");
            require(storage[53].equals(sample) && mods[3].equals(expected),"settings close preserves page and module");
            var snapshot=bag.clone();snapshot.editMeta(m->m.getPersistentDataContainer().set(key("backpack_id"),PersistentDataType.STRING,UUID.randomUUID().toString()));var snapshotBag=call(packs,"load",call(packs,"pack",snapshot));System.arraycopy(storage,0,field(snapshotBag,"storage"),0,storage.length);System.arraycopy(mods,0,field(snapshotBag,"modules"),0,mods.length);call(packs,"save",snapshotBag);java.nio.file.Files.write(restart,snapshot.serializeAsBytes());require(Bukkit.getPluginCommand("자석반경")!=null,"command");require(craft(ItemStack.of(Material.BARREL),recipe("kit_1"))==null,"plain barrel");
            var kind=call(packs,"module",mods[3]);
            require(!(boolean)call(contents,"accepts",kind,Material.DIAMOND),"disabled");
            mods[3].editMeta(m->m.getPersistentDataContainer().set(key("disabled"),PersistentDataType.BYTE,(byte)0));
            require((boolean)call(contents,"accepts",kind,Material.DIAMOND) && !(boolean)call(contents,"accepts",kind,Material.STONE),"allow list");
            mods[3].editMeta(m->m.getPersistentDataContainer().set(key("allowlist"),PersistentDataType.BYTE,(byte)0));
            require(!(boolean)call(contents,"accepts",kind,Material.DIAMOND) && (boolean)call(contents,"accepts",kind,Material.STONE),"block list");
            for (String type:List.of("pickup","magnet","feed","night","water","speed","recovery","compress","refill","smelt","bulk")){
                var mod=recipe("backpack_module_"+type);
                mod.editMeta(m->{m.getPersistentDataContainer().set(key("filter"),PersistentDataType.STRING,"STONE");m.getPersistentDataContainer().set(key("disabled"),PersistentDataType.BYTE,(byte)1);});
                for(int level=1;level<=5;level++){
                    mod=craft(mod,recipe("module_kit_"+level));
                    var d=mod.getItemMeta().getPersistentDataContainer();
                    require(d.getOrDefault(key("module_level"),PersistentDataType.INTEGER,0)==level && "STONE".equals(d.get(key("filter"),PersistentDataType.STRING)) && d.get(key("disabled"),PersistentDataType.BYTE)==1,type+" "+level);
                }
            }
            var player = actor.getBukkitEntity();
            require(craft(recipe("backpack_module_pickup"),recipe("kit_1"))!=null,"old shared kit");require(craft(recipe("backpack"),recipe("module_kit_1"))==null,"invalid kit");
            for(String type : List.of("drill","excavator")){
                var enchant = org.bukkit.Registry.ENCHANTMENT.get(new NamespacedKey("customenchants",type));
                require(enchant != null,"enchantment "+type);
                var tool = ItemStack.of(type.equals("drill") ? Material.DIAMOND_PICKAXE : Material.DIAMOND_SHOVEL);
                tool.addUnsafeEnchantment(enchant,1);
                player.getInventory().setItemInMainHand(tool);
                var ce = Bukkit.getPluginManager().getPlugin("CustomEnchants");
                var toggleClass=ce.getClass().getClassLoader().loadClass("dev.timca.customenchants.command.MiningToggle");
                Object toggle=toggleClass.getField(type.toUpperCase(Locale.ROOT)).get(null);
                player.setSneaking(true);
                for(boolean expectedState:List.of(false,true)){
                    var swap=new org.bukkit.event.player.PlayerInteractEvent(player,org.bukkit.event.block.Action.RIGHT_CLICK_AIR,tool,null,org.bukkit.block.BlockFace.SELF,EquipmentSlot.HAND);
                    swap.callEvent();
                    require(swap.isCancelled() && (boolean)call(toggle,"enabledFor",player)==expectedState,"gesture "+type+" "+expectedState);
                }
                player.setSneaking(false);
            }
            var axe=ItemStack.of(Material.DIAMOND_AXE);
            var lumber=org.bukkit.Registry.ENCHANTMENT.get(new NamespacedKey("customenchants","lumberjack"));
            require(lumber!=null,"lumberjack registered");axe.addUnsafeEnchantment(lumber,1);
            player.setSneaking(true);player.getInventory().setItemInMainHand(axe);
            for(boolean disabled:new boolean[]{true,false}){
                var gesture=new org.bukkit.event.player.PlayerInteractEvent(player,org.bukkit.event.block.Action.RIGHT_CLICK_AIR,axe,null,org.bukkit.block.BlockFace.SELF,EquipmentSlot.HAND);
                gesture.callEvent();
                require(gesture.isCancelled()&&player.getPersistentDataContainer().has(new NamespacedKey("customenchants","lumberjack_disabled"))==disabled,"lumber gesture");
            }
            player.setSneaking(false);
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(),"게이트진단");
            try(var zip=new java.util.zip.ZipFile("plugins/CharacterGate/diagnostics/report.zip")){
                require(zip.getEntry("events.log")!=null,"diagnostic archive");
            }
            getLogger().info("PASS lumber gesture both modes and diagnostic zip");
            var waystones=field(gate,"waystones");
            require(!(boolean)call(waystones,"access",null,99999),"neutral destination");
            var rec=recipe("backpack_module_recovery");
            ItemStack[] grid=new ItemStack[9];
            Arrays.setAll(grid,i->ItemStack.of(Material.DIAMOND));
            grid[7]=ItemStack.of(Material.IRON_INGOT);grid[4]=ItemStack.of(Material.REDSTONE);
            require(Bukkit.craftItem(grid,player.getWorld()).isSimilar(rec),"recipe seven diamonds");
            var live=(Map)field(gate,"live");
            var ctor=gate.getClass().getClassLoader().loadClass("gate.Gate$Session").getDeclaredConstructors()[0];
            ctor.setAccessible(true);live.put(player.getUniqueId(),ctor.newInstance("probe",new org.bukkit.configuration.file.YamlConfiguration()));
            player.channels().add("charactergate:travel");
            player.getInventory().setItem(7,bag);
            call(packs,"sync",player);
            require(((Map)field(packs,"states")).containsKey(player.getUniqueId()),"recipe sync");
            require(((Map)field(packs,"previews")).get(id).toString().contains("diamond=17"),"preview sync");
            getLogger().info("PASS recipe and preview sync server path");
            var portable=field(packs,"portable");
            var orange=new ItemStack(Material.ORANGE_SHULKER_BOX);
            orange.editMeta(m->m.customName(net.kyori.adventure.text.Component.text("원본")));
            var cells211=new ItemStack[27];cells211[0]=sample.clone();cells211[26]=star.clone();
            var stored=(ItemStack)call(portable,"write",orange,(Object)cells211);
            require(Arrays.equals(cells211,(ItemStack[])call(portable,"read",ItemStack.deserializeBytes(stored.serializeAsBytes()))),"shulker slots");
            require(stored.getType()==Material.ORANGE_SHULKER_BOX&&stored.getItemMeta().customName().equals(orange.getItemMeta().customName()),"shulker name");
            require((boolean)call(portable,"banned",bag)&&(boolean)call(portable,"banned",stored),"nested storage");
            var backup211=gate.getDataFolder().toPath().resolve("shulker-backup/test.before");
            call(portable,"backup",backup211,stored);
            require(ItemStack.deserializeBytes(java.nio.file.Files.readAllBytes(backup211)).equals(stored),"backup");
            getLogger().info("PASS shulker metadata, slots 1 and 27, nesting, backup");
            var ax=Bukkit.getPluginManager().getPlugin("AxShulkers");
            if(ax!=null){
                require(ax.isEnabled()&&(boolean)field(portable,"compatible"),"Ax boot");
                require(org.bukkit.event.HandlerList.getRegisteredListeners(ax).stream().noneMatch(l->l.getListener().getClass().getSimpleName().equals("CommandListener")),"Ax command listener");
                var axUtil=ax.getClass().getClassLoader().loadClass("com.artillexstudios.axshulkers.utils.ShulkerUtils");
                var legacy211=orange.clone();
                var axId=(UUID)axUtil.getMethod("addShulkerUUID",ItemStack.class).invoke(null,legacy211);
                var db211=ax.getClass().getMethod("getDB").invoke(null);
                call(db211,"saveShulker",cells211,axId);
                require(axId.equals(call(portable,"legacy",legacy211)),"Ax UUID");
                var migrated=(ItemStack)call(portable,"migrate",legacy211,axId);
                require(call(portable,"legacy",migrated)==null&&Arrays.equals(cells211,(ItemStack[])call(portable,"read",migrated)),"Ax migration");
                require(Arrays.equals(cells211,(ItemStack[])call(db211,"getShulker",axId)),"Ax original");
                try{call(portable,"migrate",legacy211,axId);throw new AssertionError("duplicate migration");}
                catch(InvocationTargetException expected211){require(expected211.getCause() instanceof java.io.IOException,"duplicate guard");}
                var mismatch=stored.clone();
                var mismatchId=(UUID)axUtil.getMethod("addShulkerUUID",ItemStack.class).invoke(null,mismatch);
                call(db211,"saveShulker",new ItemStack[27],mismatchId);
                try{call(portable,"migrate",mismatch,mismatchId);throw new AssertionError("conflict");}
                catch(InvocationTargetException expected211){require(expected211.getCause() instanceof java.io.IOException,"conflict guard");}
                getLogger().info("PASS Ax "+call(db211,"getType")+" migration, original, duplicate, conflict");
            }
            var shield211=(ItemStack)call(field(gate,"reward"),"book","ember_shield");
            var ember211=Registry.ENCHANTMENT.get(new NamespacedKey("customenchants","ember"));
            require(shield211!=null&&shield211.containsEnchantment(ember211)&&ember211.canEnchantItem(shield211)&&!ember211.canEnchantItem(new ItemStack(Material.DIAMOND_CHESTPLATE)),"ember shield only");
            var ce211=Bukkit.getPluginManager().getPlugin("CustomEnchants");
            var listener211=org.bukkit.event.HandlerList.getRegisteredListeners(ce211).stream().map(l->l.getListener()).filter(l->l.getClass().getName().equals("addon.Enchant")).findFirst().orElseThrow();
            var book211=new ItemStack(Material.ENCHANTED_BOOK);
            var meta211=(org.bukkit.inventory.meta.EnchantmentStorageMeta)book211.getItemMeta();
            meta211.addStoredEnchant(org.bukkit.enchantments.Enchantment.MENDING,1,true);
            call(listener211,"describeBook",book211,meta211);
            require(book211.getItemMeta().hasLore()&&book211.getItemMeta().lore().stream().noneMatch(l->l.children().size()>0),"mending single");
            var meta212=(org.bukkit.inventory.meta.EnchantmentStorageMeta)book211.getItemMeta();
            meta212.addStoredEnchant(ember211,1,true);call(listener211,"describeBook",book211,meta212);
            require(book211.getItemMeta().hasItemFlag(ItemFlag.HIDE_STORED_ENCHANTS),"multi book");
            getLogger().info("PASS shield ember, rest reward, mending and multi book");
            var inv211=player.getInventory();
            inv211.setItem(17,orange.clone());inv211.setItem(19,ItemStack.of(Material.REDSTONE,17));
            call(portable,"open",player,17,false);
            require(player.getOpenInventory().getTopInventory().getType()==org.bukkit.event.inventory.InventoryType.SHULKER_BOX,"portable view");
            call(packs,"organize",player,new String[]{"ui","sweep","19"});
            require(inv211.getItem(19)==null&&((ItemStack[])call(portable,"read",inv211.getItem(17)))[0].getAmount()==17,"portable put");
            call(packs,"organize",player,new String[]{"ui","boxsort","0"});
            call(packs,"organize",player,new String[]{"ui","sweep","-1"});
            player.closeInventory();
            require(Arrays.stream((ItemStack[])call(portable,"read",inv211.getItem(17))).allMatch(Objects::isNull)&&inv211.contains(Material.REDSTONE,17),"portable out");
            inv211.remove(Material.REDSTONE);inv211.setItem(17,null);
            getLogger().info("PASS portable open, shift, sort, live item conservation");
            var old211=ItemStack.of(Material.DIAMOND_CHESTPLATE);
            old211.addUnsafeEnchantment(ember211,1);
            inv211.setChestplate(old211);inv211.setItemInOffHand(shield211);
            var hit211=new org.bukkit.event.entity.EntityDamageEvent(player,org.bukkit.event.entity.EntityDamageEvent.DamageCause.FALL,org.bukkit.damage.DamageSource.builder(org.bukkit.damage.DamageType.FALL).build(),90);
            call(listener211,"hurt",hit211);
            require(hit211.isCancelled()&&(long)call(listener211,"due",inv211.getItemInOffHand())>0&&(long)call(listener211,"due",inv211.getChestplate())==0,"shield priority");
            ((Map)field(listener211,"active")).clear();inv211.setItemInOffHand(null);hit211.setCancelled(false);
            call(listener211,"hurt",hit211);
            require(hit211.isCancelled()&&(long)call(listener211,"due",inv211.getChestplate())>0,"legacy chest");
            ((Map)field(listener211,"active")).clear();inv211.setChestplate(null);player.setHealth(20);
            getLogger().info("PASS shield priority, legacy chest activation");
            Arrays.setAll(grid,i->ItemStack.of(i<3?Material.COAL_BLOCK:i==4?Material.DIAMOND:Material.OAK_LOG));
            require(star.isSimilar(Bukkit.craftItem(grid,player.getWorld())),"wand shaped");
            var forged=bag.clone();forged.editMeta(m->m.getPersistentDataContainer().set(key("item_id"),PersistentDataType.STRING,"charactergate:bag_0"));
            require(call(packs,"pack",forged)==null,"reject conflicting id");
            var blend=call(wand,"plan",(Object)new ItemStack[]{star,ItemStack.of(Material.RED_DYE),ItemStack.of(Material.BLUE_DYE)});
            require((int)call(wand,"charge",field(blend,"result"))==10,"blend");
            var fuel=call(wand,"plan",(Object)new ItemStack[]{star,ItemStack.of(Material.COAL_BLOCK,2),ItemStack.of(Material.OAK_LOG,2)});
            require((int)call(wand,"charge",field(fuel,"result"))==82,"coal block");
            craft(almost,ItemStack.of(Material.TORCH,64));
            var view210=actor.containerMenu.getBukkitView();
            var event210=new org.bukkit.event.inventory.InventoryClickEvent(view210,org.bukkit.event.inventory.InventoryType.SlotType.RESULT,0,org.bukkit.event.inventory.ClickType.LEFT,org.bukkit.event.inventory.InventoryAction.PICKUP_ALL);
            call(wand,"take",event210);
            require(event210.isCancelled()&&(int)call(wand,"charge",player.getItemOnCursor())==256&&((CraftingInventory)view210.getTopInventory()).getMatrix()[1].getAmount()==61,"real charge remainder");
            player.setItemOnCursor(null);call(wand,"take",event210);require(player.getItemOnCursor().isEmpty(),"replay");
            getLogger().info("PASS wand recipe, ID rejection, mix, +36, result click, leftover and replay");
            var floor=player.getWorld().getBlockAt(129,165,131);floor.setType(Material.STONE);
            var light=floor.getRelative(0,1,0);light.setType(Material.AIR);
            player.getInventory().setItemInMainHand(star.clone());
            var use210=new org.bukkit.event.player.PlayerInteractEvent(player,org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK,star,floor,org.bukkit.block.BlockFace.UP,EquipmentSlot.HAND);
            call(wand,"use",use210);
            require((boolean)call(wand,"light",light)&&(int)call(wand,"charge",player.getInventory().getItemInMainHand())==9,"light14");
            ((Map)field(wand,"loaded")).clear();call(wand,"read",floor.getChunk());
            require(!((Map)field(wand,"loaded")).isEmpty(),"chunk restore");
            int limit=gate.getConfig().getInt("starlight-per-chunk");
            gate.getConfig().set("starlight-per-chunk",1);
            var other=floor.getRelative(1,0,0);other.setType(Material.STONE);other.getRelative(0,1,0).setType(Material.AIR);
            call(wand,"use",new org.bukkit.event.player.PlayerInteractEvent(player,org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK,star,other,org.bukkit.block.BlockFace.UP,EquipmentSlot.HAND));
            require(other.getRelative(0,1,0).isEmpty()&&(int)call(wand,"charge",player.getInventory().getItemInMainHand())==9,"chunk limit");
            gate.getConfig().set("starlight-per-chunk",limit);
            floor.setType(Material.AIR);call(wand,"tick");require(light.isEmpty(),"cleanup");
            player.getInventory().setItemInMainHand(null);
            getLogger().info("PASS light14, cost 1, chunk restore, floor cleanup");
            var mineClass=Bukkit.getPluginManager().getPlugin("CustomEnchants").getClass().getClassLoader().loadClass("dev.timca.customenchants.util.MiningUtils");
            for(var method:mineClass.getDeclaredMethods())if(method.getName().equals("breakAreaBlocks")){
              for(var type:List.of(Material.DIAMOND_PICKAXE,Material.DIAMOND_SHOVEL)){
                var tool=ItemStack.of(type);player.getInventory().setItemInMainHand(tool);
                var blocks=new ArrayList<org.bukkit.block.Block>();
                for(int i=0;i<3;i++){var bl=player.getWorld().getBlockAt(130+i,86,130);bl.setType(type==Material.DIAMOND_PICKAXE?Material.STONE:Material.DIRT,false);blocks.add(bl);}
                Object result=method.invoke(null,player,tool,blocks,Set.of(),(java.util.function.Predicate<Material>)m->true,false,false);
                require((int)result==3&&((org.bukkit.inventory.meta.Damageable)tool.getItemMeta()).getDamage()==0&&((org.bukkit.inventory.meta.Damageable)player.getInventory().getItemInMainHand().getItemMeta()).getDamage()==0,"extra blocks durability");
              }
              getLogger().info("PASS three extra blocks zero extra wear both tools");
            }
            var pi=player.getInventory();pi.clear();pi.setItem(0,ItemStack.of(Material.APPLE,3));pi.setItem(35,ItemStack.of(Material.DIAMOND,12));pi.setItem(20,ItemStack.of(Material.AMETHYST_SHARD,22));
            call(packs,"organize",player,new String[]{"ui","lock","35"});
            call(packs,"organize",player,new String[]{"ui","sort","0"});
            require(pi.getItem(35).getAmount()==12&&pi.getItem(9).getAmount()==22&&pi.getItem(0).getType()==Material.APPLE,"sort locked");pi.setItem(0,null);
            actor.containerMenu=actor.inventoryMenu;
            player.openInventory(player.getEnderChest());
            call(packs,"organize",player,new String[]{"ui","in","0"});
            require(pi.getItem(35).getAmount()==12&&pi.getItem(0)==null&&player.getEnderChest().getItem(0).getAmount()==22,"deposit");
            call(packs,"organize",player,new String[]{"ui","out","0"});
            require(pi.getItem(0).getAmount()==22&&player.getEnderChest().isEmpty(),"withdraw");
            pi.clear();pi.setItem(10,ItemStack.of(Material.STONE,4));pi.setItem(11,ItemStack.of(Material.APPLE,3));
            call(packs,"organize",player,new String[]{"ui","sweep","10,10,11"});
            call(packs,"organize",player,new String[]{"ui","boxsort","0"});
            require(player.getEnderChest().getItem(0).getType()==Material.APPLE&&player.getEnderChest().getItem(1).getAmount()==4,"box sort");
            call(packs,"organize",player,new String[]{"ui","sweep","-1,-2,-2"});
            require(pi.getItem(0).getAmount()==3&&pi.getItem(1).getAmount()==4&&player.getEnderChest().isEmpty(),"sweep count");
            pi.setItem(12,ItemStack.of(Material.DIRT,5));player.getEnderChest().setItem(5,ItemStack.of(Material.APPLE,60));
            call(packs,"organize",player,new String[]{"ui","matchin","0"});
            require(pi.getItem(12).getAmount()==5&&pi.getItem(0)==null&&player.getEnderChest().getItem(5).getAmount()==63,"same only");
            player.getEnderChest().clear();
            player.closeInventory();pi.clear();
            call(contents,"showPage",0);
            player.openInventory((Inventory)field(contents,"inventory"));
            pi.setItem(12,ItemStack.of(Material.COAL,31));pi.setItem(13,bag);
            call(packs,"organize",player,new String[]{"ui","in","0"});
            require(pi.getItem(12)==null&&pi.getItem(13)!=null,"bag insert excluding bag");
            call(packs,"organize",player,new String[]{"ui","boxsort","0"});
            require(storage[0].getType()==Material.COAL,"bag sort");
            call(packs,"organize",player,new String[]{"ui","sweep","-1"});
            require(pi.getItem(0).getAmount()==31,"bag sweep");
            call(packs,"organize",player,new String[]{"ui","toggle","3"});
            require(mods[3].getPersistentDataContainer().get(key("disabled"),PersistentDataType.BYTE)==1,"toggle");
            getLogger().info("PASS box sort, sweep, bag sort/transfer, nesting protection, toggle");
            player.closeInventory();pi.clear();
            player.closeInventory();actor.containerMenu=actor.inventoryMenu;
            pi.clear();pi.setHeldItemSlot(0);pi.setItem(0,ItemStack.of(Material.APPLE,3));pi.setItem(35,ItemStack.of(Material.DIAMOND,12));
            call(packs,"organize",player,new String[]{"ui","lock","0"});
            for(boolean all:new boolean[]{false,true}){
                var event212=new org.bukkit.event.inventory.InventoryClickEvent(player.getOpenInventory(),
                    org.bukkit.event.inventory.InventoryType.SlotType.CONTAINER,35,
                    all?org.bukkit.event.inventory.ClickType.CONTROL_DROP:org.bukkit.event.inventory.ClickType.DROP,
                    all?org.bukkit.event.inventory.InventoryAction.DROP_ALL_SLOT:org.bukkit.event.inventory.InventoryAction.DROP_ONE_SLOT);
                event212.callEvent();
                require(event212.isCancelled(),"locked inventory drop");
                require(!actor.drop(all)&&pi.getItem(0).getAmount()==3,"locked hotbar drop "+all);
            }
            call(packs,"organize",player,new String[]{"ui","lock","0"});
            require(actor.drop(false)&&pi.getItem(0).getAmount()==2,"unlocked drop");
            pi.clear();
            getLogger().info("PASS inventory and world Q, Ctrl-Q, unlock");
            getLogger().info("PASS lock, sort, transfer conservation");
            var bulk=recipe("backpack_module_bulk");
            for(int t=1;t<=5;t++)bulk=craft(bulk,recipe("module_kit_"+t));
            var test=recipe("backpack");
            test.editMeta(m->m.getPersistentDataContainer().set(key("backpack_id"),PersistentDataType.STRING,UUID.randomUUID().toString()));
            var data=call(packs,"pack",test);
            var b=call(packs,"load",data);
            ((ItemStack[])field(b,"modules"))[0]=bulk;
            for(int k=0;k<8;k++)require(call(b,"insert",ItemStack.of(Material.DIAMOND,64))==null,"insert "+k);
            call(packs,"save",b);
            var bigFile=java.nio.file.Path.of("bulk290.bin");
            if(java.nio.file.Files.exists(bigFile)){
                var old=ItemStack.deserializeBytes(java.nio.file.Files.readAllBytes(bigFile));
                var prior=call(packs,"load",call(packs,"pack",old));
                require(((ItemStack[])field(prior,"storage"))[0].getAmount()==512,"restart bulk");
                getLogger().info("PASS bulk restart");
            }
            java.nio.file.Files.write(bigFile,test.serializeAsBytes());
            b=call(packs,"load",data);
            call(b,"showPage",0);call(b,"capture");
            var bs=(ItemStack[])field(b,"storage");
            require(bs[0].getAmount()==512&&bs[1]==null,"512 persisted");
            var bi=(Inventory)field(b,"inventory");
            require(bi.getSize()==27&&bi.getItem(0).getAmount()==1,"safe display");
            for(int k=1;k<bs.length;k++)bs[k]=ItemStack.of(Material.STONE,64);
            require(!(boolean)call(b,"unpack",player)&&bs[0].getAmount()==512,"no space");
            Arrays.fill(bs,1,bs.length,null);
            require((boolean)call(b,"unpack",player)&&bs[7].getAmount()==64&&bs[8]==null,"unpack");
            require(Arrays.stream(bs).filter(Objects::nonNull).mapToInt(ItemStack::getAmount).sum()==512,"conservation");
            getLogger().info("PASS bulk 512, safe display, capacity refusal and split");
            var dest=call(packs,"load",data);
            var dl=(ItemStack[])field(dest,"modules");
            dl[0]=recipe("backpack_module_pickup");
            var sel=dest.getClass().getDeclaredField("editing");sel.setAccessible(true);sel.setInt(dest,0);
            dl[0].editMeta(m->m.getPersistentDataContainer().set(key("filter"),PersistentDataType.STRING,"APPLE"));
            call(dest,"copySettings",player,false);
            var target=call(packs,"load",call(packs,"pack",bag));
            var tl=(ItemStack[])field(target,"modules");
            tl[0]=craft(recipe("backpack_module_pickup"),recipe("module_kit_1"));
            sel.setInt(target,0);call(target,"copySettings",player,true);
            require(call(packs,"filters",tl[0]).equals(List.of("APPLE"))&&call(packs,"moduleLevel",tl[0]).equals(1),"copy");
            pi.setItem(9,test);pi.setItem(0,bag);pi.setItem(40,bag);
            require(call(packs,"carried",player).equals(List.of(data,call(packs,"pack",bag))),"order and dedup");
            pi.clear();
            getLogger().info("PASS copy filter, rank preserved, carried order and dedup");
            var first=test.clone();
            first.editMeta(m->m.getPersistentDataContainer().set(key("backpack_id"),PersistentDataType.STRING,UUID.randomUUID().toString()));
            var second=test.clone();
            second.editMeta(m->m.getPersistentDataContainer().set(key("backpack_id"),PersistentDataType.STRING,UUID.randomUUID().toString()));
            Object firstPack=call(packs,"pack",first), secondPack=call(packs,"pack",second);
            var a1=call(packs,"load",firstPack);var a2=call(packs,"load",secondPack);
            var slots1=(ItemStack[])field(a1,"storage");
            Arrays.setAll(slots1,i->ItemStack.of(Material.STONE,i==0?62:64));
            for(var bb:List.of(a1,a2)){
                ((ItemStack[])field(bb,"modules"))[0]=recipe("backpack_module_pickup");call(packs,"save",bb);
            }
            pi.setItem(9,first);pi.setItem(0,second);
            actor.setPos(130.5,170,130.5);player.getLocation().getChunk().load();player.setCanPickupItems(true);
            var drop=player.getWorld().dropItem(player.getLocation(),ItemStack.of(Material.STONE,12));
            drop.setPickupDelay(0);
            require(drop.isValid(),"spawn valid");
            call(packs,"collect",new org.bukkit.event.player.PlayerAttemptPickupItemEvent(player,drop,0));
            require(!drop.isValid(),"pickup consumed");
            require(((ItemStack[])field(call(packs,"load",firstPack),"storage"))[0].getAmount()==64,"first filled");
            require(((ItemStack[])field(call(packs,"load",secondPack),"storage"))[0].getAmount()==10,"second remainder");
            pi.clear();
            getLogger().info("PASS two bag pickup 2 + 10");
            pi.setItem(9,test);pi.setItem(0,second);
            call(packs,"openItem",player,9);
            var bulkView=player.getOpenInventory();
            require(bulkView.getTopInventory().getSize()==27,"leather screen");
            var fav=new org.bukkit.event.inventory.InventoryClickEvent(bulkView,org.bukkit.event.inventory.InventoryType.SlotType.CONTAINER,
              24,org.bukkit.event.inventory.ClickType.LEFT,org.bukkit.event.inventory.InventoryAction.PICKUP_ALL);
            call(packs,"click",fav);player.closeInventory();
            call(packs,"command",player,(Object)new String[0]);
            var viewed=player.getOpenInventory().getTopInventory().getHolder();
            require(field(viewed,"pack").equals(data),"favorite");
            call(packs,"organize",player,new String[]{"ui","out","0"});
            require(Arrays.stream(pi.getStorageContents()).filter(x->x!=null&&x.getType()==Material.DIAMOND).mapToInt(ItemStack::getAmount).sum()==512,"withdraw 512");
            require(Arrays.stream(pi.getStorageContents()).filter(Objects::nonNull).noneMatch(x->x.getAmount()>x.getMaxStackSize()),"native size");
            call(packs,"organize",player,new String[]{"ui","in","0"});
            require(((ItemStack[])field(viewed,"storage"))[0].getAmount()==512,"deposit 512");
            player.closeInventory();
            pi.setItem(12,stored);pi.setItem(13,new ItemStack(Material.BLUE_SHULKER_BOX));
            call(packs,"openItem",player,9);
            for(int dest212:new int[]{0,12,13,9}){
                var prior=player.getOpenInventory().getTopInventory();
                if(dest212==13)prior.setItem(8,new ItemStack(Material.IRON_INGOT,27));
                int raw212=prior.getSize()+(dest212<9?27+dest212:dest212-9);
                var click212=new org.bukkit.event.inventory.InventoryClickEvent(player.getOpenInventory(),
                    org.bukkit.event.inventory.InventoryType.SlotType.CONTAINER,raw212,
                    org.bukkit.event.inventory.ClickType.RIGHT,org.bukkit.event.inventory.InventoryAction.PICKUP_HALF);
                click212.callEvent();
                var queue212=(Set<?>)field(portable,"pending");
                require(click212.isCancelled()&&queue212.remove(player.getUniqueId()),"right click intercepted "+dest212);
                var target212=pi.getItem(dest212).clone();
                if(dest212==13||dest212==9){
                    int from=dest212==13?12:13;
                    call(packs,"command",player,(Object)new String[]{"ui","switch","27,"+dest212});
                    require(player.getOpenInventory().getTopInventory()==prior,"stale shulker command");
                    call(packs,"command",player,(Object)new String[]{"ui","switch",from+","+dest212});
                }else call(portable,"switchTo",player,prior,dest212,target212,false);
                var next=player.getOpenInventory().getTopInventory();
                require(next!=prior&&next.getSize()==27,"switch "+dest212);
                call(portable,"switchTo",player,prior,dest212,target212,false);
                require(next==player.getOpenInventory().getTopInventory(),"stale switch");
            }
            player.closeInventory();
            require(((ItemStack[])call(portable,"read",pi.getItem(12)))[8].getAmount()==27,"shulker switch write");
            require(((ItemStack[])field(call(packs,"load",data),"storage"))[0].getAmount()==512,"bag switch write");
            getLogger().info("PASS four storage switches, stale request, shulker and bulk contents");
            var older=first.clone();older.editMeta(m->m.getPersistentDataContainer().remove(key("item_id")));
            pi.setItem(20,older);call(packs,"migrate",player);
            require(call(packs,"pack",pi.getItem(20)).equals(firstPack)&&pi.getItem(20).getPersistentDataContainer().has(key("item_id")),"old migration");
            pi.clear();
            getLogger().info("PASS favorite B, 512 transfer both ways, legacy id");
            actor.setPos(130.5,170,130.5);
            var site=player.getWorld().getBlockAt(130,90,130);
            site.getChunk().load();site.setType(Material.AIR);site.getRelative(0,1,0).setType(Material.AIR);site.getRelative(0,-1,0).setType(Material.STONE);
            mods[0]=rec;call(packs,"save",contents);
            var damage=org.bukkit.damage.DamageSource.builder(org.bukkit.damage.DamageType.GENERIC).build();
            var drops=new ArrayList<ItemStack>();drops.add(bag);
            var death=new org.bukkit.event.entity.PlayerDeathEvent(player,damage,drops,0,(net.kyori.adventure.text.Component)null,false);
            death.setKeepInventory(true);call(packs,"recoverOnDeath",death);
            require(drops.size()==1 && site.getType().isAir(),"keepInventory");
            death.setKeepInventory(false);call(packs,"recoverOnDeath",death);
            require(drops.isEmpty() && site.getType()==Material.BARREL,"installed on death");
            var tile=(org.bukkit.block.Barrel)site.getState();
            require(id.toString().equals(tile.getPersistentDataContainer().get(key("backpack_id"),PersistentDataType.STRING)),"same backpack");
            require("probe".equals(tile.getPersistentDataContainer().get(key("backpack_placed_by"),PersistentDataType.STRING)),"ownership");
            site.setType(Material.AIR);
            actor.setPos(136,-300,136);
            for(int x=133;x<=139;x++)for(int z=133;z<=139;z++)for(int y=player.getWorld().getMinHeight();y<=player.getWorld().getHighestBlockYAt(x,z);y++)player.getWorld().getBlockAt(x,y,z).setType(Material.AIR,false);
            drops.add(bag);call(packs,"recoverOnDeath",death);
            require(drops.isEmpty() && death.getItemsToKeep().isEmpty(),"void destroys item");
            java.util.Arrays.fill(mods,null); java.util.Arrays.fill(storage,null);
            mods[0]=recipe("backpack_module_compress");storage[1]=ItemStack.of(Material.IRON_INGOT,9);
            call(packs,"processModules",player,contents);
            require(Arrays.stream(storage).anyMatch(x->x!=null && x.getType()==Material.IRON_BLOCK),"compression");
            mods[1]=recipe("backpack_module_refill");player.getInventory().setItemInMainHand(ItemStack.of(Material.TORCH,2));storage[2]=ItemStack.of(Material.TORCH,8);
            call(packs,"processModules",player,contents);
            require(player.getInventory().getItemInMainHand().getAmount()==3 && storage[2].getAmount()==7,"refill");
            mods[2]=recipe("backpack_module_smelt");storage[3]=ItemStack.of(Material.RAW_IRON);storage[4]=ItemStack.of(Material.COAL);
            call(packs,"processModules",player,contents);
            require(Arrays.stream(storage).anyMatch(x->x!=null && x.getType()==Material.IRON_INGOT) && storage[4]==null,"smelt consumes fuel");
            require(Bukkit.getPluginCommand("제작목록")!=null,"guide registered");
            getLogger().info("PASS recovery recipe, death placement, owner, identifier, void loss, keepInventory");
            getLogger().info("PASS compression, refill, smelting, guide, mining gesture both modes and neutral destination");
            getLogger().info("PASS two pages, identifier, metadata, installed module, 5 bag upgrades and 55 module upgrades");
        }catch(Throwable t){getLogger().log(java.util.logging.Level.SEVERE,"RECOVERY TEST FAILED",t);}
        Bukkit.shutdown();
    });}
    void checkBag(ItemStack bag,int level,UUID id){
        require(bag!=null && !bag.isEmpty(),"bag present "+level);
        var d=bag.getItemMeta().getPersistentDataContainer();
        require(id.toString().equals(d.get(key("backpack_id"),PersistentDataType.STRING)) && d.get(key("backpack_tier"),PersistentDataType.INTEGER)==level,"upgrade "+level);
    }
}
