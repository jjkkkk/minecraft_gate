package cgmap;

import java.util.*;
import java.util.function.*;
import net.fabricmc.loader.api.FabricLoader;

/** Keep the user's previous client values until disconnect. Only touch explicitly configured options. */
final class LiveOptions {
    private record Link(String key,BooleanSupplier read,Consumer<Boolean> write,boolean prior){}
    private static final List<Link> links=new ArrayList<>();
    private static void register(String key,String name,BooleanSupplier read,Consumer<Boolean> write){
        boolean prior=read.getAsBoolean();
        links.add(new Link(key,read,write,prior));
        Settings.option(key,name,prior?1:0,1,"끄기","켜기");
    }
    static void connect(){
        if(!links.isEmpty())return;
        try{
            var map=journeymap.client.JourneymapClient.getInstance().getFullMapProperties();
            register("jmKeys","지도 · 단축키 안내",map.showKeys::get,map.showKeys::set);
            register("jmMouse","지도 · 마우스 좌표",map.showMouseLoc::get,map.showMouseLoc::set);
            register("jmPlayer","지도 · 내 위치",map.showPlayerLoc::get,map.showPlayerLoc::set);
            register("jmMinimal","지도 · 간소화",map.minimalMode::get,map.minimalMode::set);
        }catch(RuntimeException|LinkageError e){System.err.println("JourneyMap 설정 연동 불가 "+e.getClass().getSimpleName());}
        if(FabricLoader.getInstance().isModLoaded("roughlyenoughitems"))try{Rei.connect();}
        catch(RuntimeException|LinkageError e){System.err.println("REI 설정 연동 불가 "+e.getClass().getSimpleName());}
    }
    private static final class Rei {
        static void connect(){
            var rei=me.shedaniel.rei.api.client.REIRuntime.getInstance();
            register("reiPanel","REI · 아이템 목록",rei::isOverlayVisible,v->{if(rei.isOverlayVisible()!=v)rei.toggleOverlayVisible();});
        }
    }
    static void apply(boolean restore){
        for(var link:links)try{
            if(!Settings.configured(link.key))continue;
            boolean value=restore?link.prior:Settings.get(link.key)!=0;
            if(link.read.getAsBoolean()!=value)link.write.accept(value);
        }catch(RuntimeException|LinkageError ex){System.err.println("연동 설정 변경 실패 "+link.key);}
        if(restore)links.clear();
    }
}
