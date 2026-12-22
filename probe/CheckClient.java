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
        System.out.println("PASS scalar config formats, ambiguous keys, symlink, lock, reapply, restore, policy");
    }
}
