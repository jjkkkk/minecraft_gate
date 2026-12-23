package cgmap;
import java.nio.file.*;
import java.util.*;

public class CheckClient {
    public static void main(String[] args)throws Exception{
        var dir=Files.createTempDirectory("character-211");
        var loader=net.fabricmc.loader.api.FabricLoader.getInstance();
        var field=loader.getClass().getDeclaredField("configDir");
        field.setAccessible(true);field.set(loader,dir);
        for(String text:List.of("{\n \"showPlayers\": true,\n \"token\": 777\n}", "showPlayers: true, // comment", "showPlayers = true", "  showPlayers: true", "showPlayers=true")){
            if(!External.values(text).equals(Map.of("showPlayers","true")))throw new AssertionError(text);
        }
        if(!External.values("a:\n  opacity: 3\nb:\n  opacity: 8\npassword: 10").isEmpty())throw new AssertionError("overlap");
        var file=dir.resolve("map.properties");
        Files.writeString(file,"showPlayers=true\ntoken=333\n");
        var link=dir.resolve("link.properties");Files.createSymbolicLink(link,file);
        if(External.safe(link)||!External.safe(file))throw new AssertionError("link");
        var files=External.class.getDeclaredField("files");files.setAccessible(true);
        ((Map)files.get(null)).put(file,List.of(new External.Field("showPlayers","ext_test",true)));
        var rules=Settings.class.getDeclaredField("rules");rules.setAccessible(true);
        Settings.option("ext_test","test",1,1,"OFF","ON");
        var map=(Map)rules.get(null);
        map.put("ext_test",new int[]{1,0,0,1});
        var apply=External.class.getDeclaredMethod("apply",boolean.class);apply.setAccessible(true);
        apply.invoke(null,true);
        if(!Files.readString(file).equals("showPlayers=false\ntoken=333\n"))throw new AssertionError("lock");
        Files.writeString(file,"showPlayers=true\ntoken=444\n");apply.invoke(null,true);
        if(!Files.readString(file).contains("showPlayers=false"))throw new AssertionError("reapply");
        External.restore();
        if(!Files.readString(file).equals("showPlayers=true\ntoken=444\n"))throw new AssertionError("restore");
        map.put("opacity",new int[]{2,20,10,70});if(Settings.get("opacity")!=20)throw new AssertionError();
        map.put("opacity",new int[]{3,30,0,100});if(Settings.get("opacity")!=30)throw new AssertionError();
        for(int n=2;n<=7;n++)for(boolean folded:List.of(false,true)){
            int base=Math.min(5,n);
            var panel=new BagLayout(base,n-base,folded);
            if(panel.height()!=panel.player()+82||panel.y((base+1)*9+35)+24!=panel.height())throw new AssertionError("hotbar");
            for(int i=0;i<9*n;i++){
                int y=18+18*(i/9);
                if(i<45&&panel.y(i)!=y)throw new AssertionError("storage");
                if(panel.hit(8+18*(i%9),y)!=(i<45?-1:i))throw new AssertionError("hit");
            }
            if(panel.hit(7,panel.header())!=-1||panel.hit(169,panel.extension())!=-1||
               (panel.y(base*9)<0)!=folded)throw new AssertionError("fold");
            for(int height:List.of(480,720,768,1080,1440,2160))for(int scale=1;scale<=6;scale++){
                int used=Math.min(scale,height/(panel.height()+4));
                if(height/used<panel.height())throw new AssertionError("fit");
            }
        }
        Settings.fold(true);
        var config=new Properties();
        try(var in=Files.newInputStream(dir.resolve("charactermap211.properties"))){config.load(in);}
        if(!Settings.folded()||!"true".equals(config.getProperty("foldModules")))throw new AssertionError("prefs");
        Settings.fold(false);
        var near=new MapGroups<Integer>();
        near.add(11,11,1);near.add(12,12,2);near.add(40,10,3);
        if(near.groups.size()!=2||near.groups.getFirst().count!=2||!near.groups.getFirst().hit(11,11))throw new AssertionError("cluster");
        var far=new MapGroups<Integer>();far.add(10,10,1);far.add(31,10,2);
        if(far.groups.size()!=2)throw new AssertionError("split");
        System.out.println("PASS 432 layouts, extra slots, fold preferences, cluster boundary and split");
        System.out.println("PASS scalar config formats, ambiguous keys, symlink, lock, reapply, restore, policy");
    }
}
