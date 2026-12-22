package cgmap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import java.util.*;
import java.util.regex.*;
import java.nio.file.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Only locally discovered scalar display options may be changed. Never accept a server path. */
final class External {
    private static final Path dir=FabricLoader.getInstance().getConfigDir();
    private static final Path state=dir.resolve("charactermap211-backup");
    private static final Pattern scalar=Pattern.compile("(?m)^[ \\t]*[\"']?([A-Za-z][A-Za-z0-9_.-]{0,60})[\"']?[ \\t]*[:=][ \\t]*(true|false|0|[1-9][0-9]{0,4})(?=[ \\t]*,?[ \\t]*(?://|#|\\r?$))");
    private static final Pattern display=Pattern.compile("(?i)(?:show|display|render|hide|draw|enable|use)?[_-]?(?:minimap|waypoints?|labels?|names?|players?|mobs?|entities|icons?|particles|tooltips?|overlays?|radar|map|hud|coordinates|zoom|opacity|scale|brightness|renderDistance|animations?|grid|searchBar|sidebar|highlight|shadows?|clouds|fps)(?:[_-]?(?:enabled|visible|size|scale|opacity|distance|labels?|zoom|radius|count|limit))?");
    private static final Map<Path,List<Field>> files=new LinkedHashMap<>();
    private static final Properties original=new Properties();
    private static final Path recovery=state.resolve("restore.properties");
    private static String server="";
    private static int ticks;
    record Field(String key,String id,boolean bool){}
    static String token(String s){return UUID.nameUUIDFromBytes(s.getBytes(StandardCharsets.UTF_8)).toString();}
    static boolean safe(Path p)throws IOException{
        return p.normalize().startsWith(dir)&&Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)&&Files.size(p)<262144
            &&p.toRealPath().equals(dir.toRealPath().resolve(dir.relativize(p)));
    }
    static Map<String,String> values(String text){
        var unique=new LinkedHashMap<String,String>();var seen=new HashSet<String>();
        var m=scalar.matcher(text);
        while(m.find()){
            String k=m.group(1);
            if(!display.matcher(k).matches())continue;
            if(!seen.add(k))unique.remove(k);else unique.put(k,m.group(2));
        }
        return unique;
    }
    static void scan(){
        files.clear();Settings.removeExternal();
        var mods=new HashMap<String,String>();
        for(var mod:FabricLoader.getInstance().getAllMods()){
            var meta=mod.getMetadata();String id=meta.getId();
            mods.put(id,meta.getVersion().getFriendlyString());
        }
        if(mods.containsKey("roughlyenoughitems"))mods.put("rei",mods.get("roughlyenoughitems"));
        try(var paths=Files.walk(dir,3)){
            for(var p:paths.limit(3000).sorted().toList()){
                var name=p.getFileName().toString();
                if(!name.matches("(?i)[a-z0-9_.-]+\\.(json5?|toml|ya?ml|properties)"))continue;
                var base=dir.relativize(p).getName(0).toString().split("\\.")[0].toLowerCase(Locale.ROOT);
                String mod=mods.keySet().stream().filter(k->base.equals(k)||base.startsWith(k+"-")||base.startsWith(k+"_")).max(Comparator.comparingInt(String::length)).orElse(null);
                if(mod==null||base.startsWith("charactermap"))continue;
                try{
                    if(!safe(p))continue;
                    for(var entry:values(Files.readString(p)).entrySet()){
                        String k=entry.getKey(),v=entry.getValue();
                        boolean bool=v.equals("true")||v.equals("false");
                        String id="ext_"+token(mod+"/"+mods.get(mod)+"/"+dir.relativize(p).toString().replace('\\','/')+"/"+k+"/"+bool);
                        files.computeIfAbsent(p,z->new ArrayList<>()).add(new Field(k,id,bool));
                        int d=bool?Boolean.parseBoolean(v)?1:0:Integer.parseInt(v);
                        Settings.option(id,mod+" "+k+" ↻",d,bool?1:Math.max(100,d),bool?new String[]{"OFF","ON"}:new String[0]);
                    }
                }catch(IOException ignored){}
            }
        }catch(IOException e){warn(e);}
    }
    private static void warn(Exception e){System.err.println("CharacterMap 외부 설정 적용 보류 "+e.getClass().getSimpleName());}
    static void init(){
        scan();
        if(Files.isRegularFile(recovery,LinkOption.NOFOLLOW_LINKS))try(var in=Files.newInputStream(recovery)){
            original.load(in);restore();
        }catch(Exception e){warn(e);}
    }
    static boolean trusted(){return !server.isEmpty()&&Settings.trusted(server);}
    static void trust(){if(!server.isEmpty())Settings.trust(server);}
    static void sync(){
        var s=Minecraft.getInstance().getCurrentServer();
        String id=s==null?"":token(s.ip);
        if(!id.equals(server)){restore();server=id;scan();}
        apply(trusted());
    }
    static void tick(){
        if(ticks%40==0&&PackState.active)LiveOptions.apply(false);
        if(++ticks%200==0&&PackState.active&&trusted())apply(true);
    }
    static void restore(){if(!original.isEmpty())apply(false);server="";}
    private static void save(Path p,String text)throws IOException{
        var tmp=Files.createTempFile(p.getParent(),"cg211-",".tmp");
        try{Files.writeString(tmp,text);Files.move(tmp,p,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
        finally{Files.deleteIfExists(tmp);}
    }
    private static void journal()throws IOException{
        Files.createDirectories(state);
        if(Files.isSymbolicLink(state))throw new IOException();
        var out=new StringWriter();original.store(out,"CharacterMap recovery");save(recovery,out.toString());
    }
    private static void apply(boolean on){
        for(var entry:files.entrySet()){
            var path=entry.getKey();
            if(entry.getValue().stream().noneMatch(f->original.containsKey(f.id)||on&&Settings.managed(f.id)))continue;
            try{
                if(!safe(path))continue;
                String source=Files.readString(path);var available=values(source);
                Map<String,String> updates=new HashMap<>();var restored=new ArrayList<String>();
                for(var f:entry.getValue()){
                    String value=available.get(f.key);
                    if(value==null||f.bool!=Character.isLetter(value.charAt(0)))continue;
                    if(on&&Settings.managed(f.id)){
                        int target=Settings.get(f.id);
                        String next=f.bool?Boolean.toString(target!=0):""+target;
                        if(value.equals(next))continue;
                        original.putIfAbsent(f.id,value);updates.put(f.key,next);
                    }else if(original.containsKey(f.id)){
                        String old=original.getProperty(f.id);
                        if(f.bool?old.matches("true|false"):old.matches("[0-9]{1,5}")){
                            updates.put(f.key,old);restored.add(f.id);
                        }
                    }
                }
                if(updates.isEmpty())continue;
                String changed=scalar.matcher(source).replaceAll(m->{
                    String replacement=updates.get(m.group(1));
                    return Matcher.quoteReplacement(replacement==null?m.group():m.group().substring(0,m.start(2)-m.start())+replacement);
                });
                journal();
                if(!source.equals(Files.readString(path)))continue;
                save(path,changed);restored.forEach(original::remove);journal();
            }catch(Exception e){warn(e);}
        }
    }
}
