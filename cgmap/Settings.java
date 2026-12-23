package cgmap;

import com.google.gson.JsonArray;
import java.util.*;
import java.nio.file.*;
import java.io.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import static org.lwjgl.glfw.GLFW.*;

public final class Settings extends Screen {
    private static final Path local=FabricLoader.getInstance().getConfigDir().resolve("charactermap211.properties");
    private static final Properties prefs=new Properties();
    private static final Map<String,int[]> rules=new HashMap<>();
    private static final Map<String,Option> options=new LinkedHashMap<>();
    private static boolean op;
    private static final String[] policies={"개인 허용","서버 고정","범위 제한","숨김"};
    private static final String[] views={"끄기","합산","실제 슬롯"};
    private static final String[] yes={"끄기","켜기"};
    record Option(String id,String name,int initial,int max,String[] labels){
        String format(int v){
            if(labels!=null)return labels[v];
            if(id.endsWith("Key"))return keyName(v);
            return ""+v;
        }
    }
    static void option(String id,String title,int initial,int max,String... labels){
        options.put(id,new Option(id,title,initial,max,labels.length==0?null:labels));
    }
    static {
        if(Files.isRegularFile(local))try(var in=Files.newInputStream(local)){prefs.load(in);}catch(Exception e){System.err.println("CharacterMap 설정 로드 실패 "+e);}
        option("tools","정렬·이동 버튼",1,1,yes);
        option("badge","드릴·굴착·벌목 표시",1,1,yes);
        option("ime","한영 이동 보완",1,1,yes);
        option("area","이동석 지도 범위",0,1,"3×3","5×5");
        option("labels","이동석 이름",1,2,"숨김","호버","표시");
        option("bag","배낭 미리보기",1,1,yes);
        option("box","셜커 미리보기",1,1,yes);
        option("split","배낭·셜커 설정",0,1,"공통","개별");
        for(String p:List.of("","box_")){
            String n=p.isEmpty()?"":"셜커 ";
            option(p+"view",n+"기본 보기",1,2,views);
            option(p+"detail",n+"상세 보기",2,2,views);
            option(p+"baseKey",n+"기본 키",0,8191);
            option(p+"moreKey",n+"상세 키",GLFW_KEY_LEFT_SHIFT+4096,8191);
            option(p+"toggle",n+"키 작동",0,1,"누르는 동안","토글");
            option(p+"size",n+"아이콘",1,2,"작게","보통","크게");
            option(p+"empty",n+"빈칸 강조",0,1,yes);
            option(p+"opacity",n+"배경 불투명도 %",85,100);
            option(p+"cap",n+"사용 칸 표시",1,1,yes);
            option(p+"order",n+"합산 정렬",0,2,"수량","이름","보관순");
        }
        option("modules","배낭 장착 모듈",1,1,yes);
    }
    public static int get(String key){
        var o=options.get(key);if(o==null)return 0;
        int[] r=rules.get(key);int v=r==null?o.initial:r[1];
        if(r==null||r[0]==0||r[0]==2){
            try{v=Integer.parseInt(prefs.getProperty(key,""+v));}catch(Exception ignored){}
            if(r!=null&&r[0]==2)v=Math.clamp(v,r[2],r[3]);
        }
        return Math.clamp(v,0,o.max);
    }
    private static Path cache(){
        var info=Minecraft.getInstance().getCurrentServer();
        return info==null?null:local.resolveSibling("gate-policy-"+External.token(info.ip)+".json");
    }
    static void join(){
        Path path=cache();
        if(path==null||!Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS)||!rules.isEmpty())return;
        try{
            if(Files.size(path)>20000)return;
            var cached=com.google.gson.JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            load(cached);
        }catch(Exception ex){rules.clear();System.err.println("서버 설정 캐시 무시");}
    }
    static void receive(JsonArray a){
        var data=a.get(2).getAsJsonObject();
        op=a.get(1).getAsBoolean();
        load(data);
        var path=cache();
        if(path!=null&&!Files.isSymbolicLink(path))try{Files.writeString(path,data.toString(),LinkOption.NOFOLLOW_LINKS,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING,StandardOpenOption.WRITE);}
        catch(IOException ex){System.err.println("서버 설정 캐시 저장 실패");}
    }
    private static void load(com.google.gson.JsonObject data){
        LiveOptions.connect();
        rules.clear();
        data.entrySet().forEach(e->{
            var v=e.getValue().getAsJsonArray();
            if(v.size()==4)rules.put(e.getKey(),new int[]{v.get(0).getAsInt(),v.get(1).getAsInt(),v.get(2).getAsInt(),v.get(3).getAsInt()});
        });
        LiveOptions.apply(false);External.sync();
        if(Minecraft.getInstance().gui.screen() instanceof Settings s){
            if(!op)s.admin=false;
            s.rebuildWidgets();
        }
    }
    static void clear(){LiveOptions.apply(true);External.restore();rules.clear();op=false;Grid.clear();}
    static void removeExternal(){options.keySet().removeIf(k->k.startsWith("ext_"));}
    static boolean trusted(String server){return "1".equals(prefs.getProperty("trust."+server));}
    static void trust(String server){prefs.setProperty("trust."+server,trusted(server)?"0":"1");}
    static boolean configured(String key){return managed(key)||prefs.containsKey(key);}
    static boolean managed(String key){return rules.containsKey(key);}
    static boolean held(int code){
        if(code==0)return true;

        int k=code&511;
        return down(k)&&(k!=0)&&((code&1024)==0||down(340)||down(344))&&((code&2048)==0||down(341)||down(345))&&((code&4096)==0||down(342)||down(346));
    }
    private static boolean down(int k){return k>=32&&k<=348&&com.mojang.blaze3d.platform.InputConstants.isKeyDown(Minecraft.getInstance().getWindow(),k);}
    static String keyName(int code){
        if(code==0)return "항상";
        int k=code&511;
        String label=switch(k){case 340,344->"Shift";case 341,345->"Ctrl";case 342,346->"Alt";default->com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(k).getDisplayName().getString();};
        return ((code&2048)>0?"Ctrl+":"")+((code&4096)>0?"Alt+":"")+((code&1024)>0?"Shift+":"")+label;
    }
    private final Screen parent;
    private int page;
    private boolean admin;
    private String capture;
    private int[] editing;
    public Settings(Screen parent){super(Component.literal("서버 통합 설정"));this.parent=parent;External.scan();}
    private void button(int x,int y,int w,String text,Runnable action){
        addRenderableWidget(Button.builder(Component.literal(text),b->action.run()).bounds(x,y,w,19).build());
    }
    public static boolean folded(){return Boolean.parseBoolean(prefs.getProperty("foldModules"));}
    public static void fold(boolean value){prefs.setProperty("foldModules",""+value);writePrefs();}
    private static void writePrefs(){
        try(var out=Files.newOutputStream(local)){prefs.store(out,"CharacterMap 211");}catch(IOException e){System.err.println("개인 설정 저장 실패 "+e);}
    }
    private void save(){
        writePrefs();LiveOptions.apply(false);External.sync();rebuildWidgets();
    }
    private void send(String key,int[] v){
        if(op&&admin)ClientPlayNetworking.send(new TravelPacket("policy211 "+key+" "+v[0]+" "+v[1]+" "+v[2]+" "+v[3]));
    }
    private void change(Option o,int[] r,int value){
        if(admin){r[1]=Math.clamp(value,r[2],r[3]);send(o.id,r);}
        else{prefs.setProperty(o.id,""+value);save();}
    }
    protected void init(){
        int left=width/2-150;
        long missing=rules.keySet().stream().filter(k->k.startsWith("ext_")&&!options.containsKey(k)).count();
        var list=options.values().stream().filter(o->{
            var r=rules.get(o.id);
            if(admin)return true;
            return (r==null||r[0]!=3)&&(!o.id.startsWith("box_")||get("split")==1)&&(!o.id.startsWith("ext_")||r!=null);
        }).toList();
        int count=Math.max(1,(height-78)/22),last=Math.max(0,(list.size()-1)/count);
        page=Math.min(page,last);
        button(left,10,194,(admin?"OP · 권한"+(missing>0?" · 미연동 "+missing:""):"개인 · 서버 통합 설정")+"  "+(page+1)+"/"+(last+1),()->{});
        if(op)button(left+198,10,102,admin?"개인 설정":"OP 설정",()->{admin=!admin;page=0;capture=null;rebuildWidgets();});
        for(int i=0;i<count&&page*count+i<list.size();i++){
            var o=list.get(page*count+i);String key=o.id;
            int y=35+22*i;
            var r=rules.getOrDefault(key,new int[]{0,o.initial,0,o.max}).clone();
            int value=admin?r[1]:get(key);
            boolean lock=!admin&&(r[0]==1||r[0]==3);
            int w=admin?212:300;boolean range=admin&&r[0]==2;
            String label=key.equals(capture)?"키 입력 · Del 항상":o.format(value)+"  "+o.name;
            if(admin&&key.startsWith("ext_")&&!managed(key))label="신규 "+label;
            int step=o.max>20?5:1;
            int low=r[0]==2?r[2]:0,high=r[0]==2?r[3]:o.max;
            button(left,y,range?w-84:w-42,(lock?"🔒 ":"")+font.plainSubstrByWidth(label,range?w-96:w-54),()->{
                if(lock)return;
                if(key.endsWith("Key")){capture=key;editing=r;rebuildWidgets();}
                else change(o,r,value>=high?low:Math.min(high,value+step));
            });
            if(!range)button(left+w-41,y,19,"−",()->{if(!lock&&!key.endsWith("Key"))change(o,r,Math.max(low,value-step));});
            if(!range)button(left+w-21,y,20,"↺",()->{if(lock)return;if(admin)change(o,r,o.initial);else{prefs.remove(key);save();}});
            if(admin){
                button(left+214,y,86,policies[r[0]],()->{
                    r[0]=(r[0]+1)%4;if(r[0]==2&&key.endsWith("Key"))r[0]=3;
                    r[2]=0;r[3]=o.max;send(key,r);
                });
                if(r[0]==2){
                    button(left+w-83,y,40,"≤"+r[3],()->{r[3]=r[3]==r[1]?o.max:r[1];send(key,r);});
                    button(left+w-41,y,40,"≥"+r[2],()->{r[2]=r[2]==r[1]?0:r[1];send(key,r);});
                }
            }
        }
        button(left,height-32,70,"이전",()->{page=Math.max(0,page-1);rebuildWidgets();});
        button(left+74,height-32,70,"다음",()->{page=Math.min(last,page+1);rebuildWidgets();});
        button(left+148,height-32,70,External.trusted()?"외부 ON":"외부 OFF",()->{External.trust();save();});
        button(left+222,height-32,78,"완료",this::onClose);
    }
    public boolean keyPressed(KeyEvent e){
        if(capture==null)return super.keyPressed(e);
        if(e.key()==256){capture=null;rebuildWidgets();return true;}
        if(e.key()<32||e.key()>348)return true;
        if(e.key()>=340&&e.key()<=347)return true;
        int mods=e.modifiers()&7;
        if(e.key()>=340&&e.key()<=346)mods&=~(1<<((e.key()-340)%4));
        String key=capture;capture=null;
        change(options.get(key),editing,e.key()==261?0:e.key()|(mods<<10));return true;
    }
    public boolean keyReleased(KeyEvent e){
        if(capture!=null&&e.key()>=340&&e.key()<=346){
            int mods=(e.modifiers()&7)&~(1<<((e.key()-340)%4));
            String key=capture;capture=null;change(options.get(key),editing,e.key()|(mods<<10));return true;
        }
        return super.keyReleased(e);
    }
    public void onClose(){minecraft.gui.setScreen(parent);}
}
