package gate;

import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.configuration.file.YamlConfiguration;

final class Policies {
    private final Gate gate;
    private final java.nio.file.Path file;
    private final YamlConfiguration data;
    Policies(Gate gate){
        this.gate=gate;
        file=gate.getDataFolder().toPath().resolve("settings211.yml");
        data=YamlConfiguration.loadConfiguration(file.toFile());
    }
    void send(Player p){
        if(!p.getListeningPluginChannels().contains(TravelMap.CHANNEL))return;
        gate.travelMap.send(p,"rules211",p.isOp(),data.getValues(false));
    }
    void accept(Player p,String line){
        if(!p.isOp()||!gate.live.containsKey(p.getUniqueId()))return;
        var a=line.split(" ");
        if(a.length!=6||!a[1].matches("[A-Za-z0-9_-]{1,64}")||!a[2].matches("[0-3]"))return;
        try{
            int mode=Integer.parseInt(a[2]),value=Integer.parseInt(a[3]),lo=Integer.parseInt(a[4]),hi=Integer.parseInt(a[5]);
            if(lo>hi||lo<0||hi>1000000||value<lo||value>hi)return;
            if(!data.contains(a[1])&&data.getKeys(false).size()>=120)return;
            Object old=data.get(a[1]);
            data.set(a[1],List.of(mode,value,lo,hi));
            try{Profiles.write(file,data);}catch(Exception ex){
                data.set(a[1],old);gate.getLogger().warning("설정 저장 실패 "+ex);
                p.sendMessage("설정을 저장하지 못했습니다.");return;
            }
            for(var online:Bukkit.getOnlinePlayers())if(gate.live.containsKey(online.getUniqueId()))send(online);
        }catch(NumberFormatException ignored){}
    }
}
