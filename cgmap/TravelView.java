/*
 * Decompiled with CFR 0.152.
 *
 * Could not load the following classes:
 *  com.google.gson.JsonArray
 *  com.google.gson.JsonParser
 *  com.mojang.blaze3d.platform.Window
 *  journeymap.client.render.map.MapRenderer
 *  journeymap.client.ui.UIManager
 *  journeymap.client.ui.component.screens.JmUI
 *  journeymap.client.ui.fullscreen.Fullscreen
 *  net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
 *  net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
 *  net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.network.protocol.common.custom.CustomPacketPayload
 */
package cgmap;

import cgmap.Bridge;
import cgmap.TravelPacket;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.Window;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.IntSummaryStatistics;
import java.util.List;
import journeymap.client.render.map.MapRenderer;
import journeymap.client.ui.UIManager;
import journeymap.client.ui.component.screens.JmUI;
import journeymap.client.ui.fullscreen.Fullscreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class TravelView {
    static final List<Point> points = new ArrayList<Point>();
    static int originX,originZ;
    static String token;
    static String key;
    static Fullscreen screen;
    static long expires;

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(TravelPacket.TYPE, TravelPacket.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(TravelPacket.TYPE, TravelPacket.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(TravelPacket.TYPE, (travelPacket, context) -> TravelView.receive(travelPacket.row()));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register((handler,sender,mc)->Settings.join());
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->PackState.clear());
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            if (screen != null && (minecraft.gui.screen() != screen || System.currentTimeMillis() > expires)) {
                TravelView.reset();
            }
        });
    }

    static void reset() {
        token = null;
        key = null;
        screen = null;
        points.clear();
    }

    static void receive(String string) {
        JsonArray jsonArray = JsonParser.parseString((String)string).getAsJsonArray();
        switch (jsonArray.get(0).getAsString()) {
            case "slot212": PackState.mark(jsonArray.get(1).getAsInt());return;
            case "grid211": Grid.receive(jsonArray);return;
            case "rules211": Settings.receive(jsonArray);return;
            case "catalog210": cgmap.catalog.Synced.receive(jsonArray);return;
            case "lights210": Glow.receive(jsonArray);return;
            case "state278","preview278","recipes278","reset278": PackState.receive(jsonArray);return;
            case "begin": {
                TravelView.reset();
                originX=jsonArray.size()>=5?jsonArray.get(3).getAsInt():Minecraft.getInstance().player.getBlockX();
                originZ=jsonArray.size()>=5?jsonArray.get(4).getAsInt():Minecraft.getInstance().player.getBlockZ();
                token = jsonArray.get(1).getAsString();
                key = jsonArray.get(2).getAsString();
                expires = System.currentTimeMillis() + 120000L;
                break;
            }
            case "point": {
                if (token == null) break;
                points.add(new Point(jsonArray.get(1).getAsInt(), jsonArray.get(2).getAsString(), jsonArray.get(3).getAsInt(), jsonArray.get(4).getAsInt(), jsonArray.get(5).getAsString(),jsonArray.size()>6?jsonArray.get(6).getAsString():"중립"));
                break;
            }
            case "end": {
                if (token == null) {
                    return;
                }
                if (Bridge.held == null || Bridge.last == null || !Bridge.last.key().toString().equals(key) || points.isEmpty()) {
                    TravelView.select(0);
                    return;
                }
                screen = UIManager.INSTANCE.getOrOpenFullscreenMap();
                if (screen == null) {
                    TravelView.select(0);
                    return;
                }
                // Frontier.naturalRegion uses a 2000-block grid. Sparse unlocked points must not zoom out the map.
                Window w=Minecraft.getInstance().getWindow();
                int span=(Settings.get("area")==0?3:5)*2000;
                double desired=Math.min(w.getHeight(),w.getWidth())*512.0/span;
                double zoom=Math.max(1,Fullscreen.uiState().zoom);
                for(int i=0;i<14&&zoom>desired&&zoom>1;i++){screen.zoomOut();zoom/=2;}
                for(int i=0;i<14&&zoom*2<=desired&&zoom<16384;i++){screen.zoomIn();zoom*=2;}
                screen.centerOn(originX+0.5,originZ+0.5);
            }
        }
    }

    static void select(int n) {
        String string = token;
        Fullscreen fullscreen = screen;
        TravelView.reset();
        if (fullscreen != null) {
            fullscreen.onClose();
        }
        if (string != null) {
            ClientPlayNetworking.send((CustomPacketPayload)new TravelPacket(string + " " + n));
        }
    }

    static MapGroups<Point> pins(Fullscreen view,MapRenderer renderer){
        var result=new MapGroups<Point>();
        double scale=JmUI.calculateScaleFactor();
        if(view==screen){
            for(Point p:points)add(result,view,renderer,scale,p);
        }else if(renderer.getUIState()!=null&&renderer.getUIState().dimension!=null){
            String dimension=renderer.getUIState().dimension.identifier().toString();
            for(var s:AtlasView.sites)if(s.dimension().equals(dimension))
                add(result,view,renderer,scale,new Point(s.id(),s.name(),s.x(),s.z(),"",s.state()));
        }
        return result;
    }
    static void add(MapGroups<Point> pins,Fullscreen view,MapRenderer renderer,double scale,Point p){
        var pos=renderer.getBlockPixelInGridExact(p.x+.5,p.z+.5);
        int x=(int)(pos.x/scale),y=(int)(pos.y/scale);
        if(x>=0&&y>=0&&x<view.width&&y<view.height)pins.add(x,y,p);
    }
    public static void draw(Fullscreen view, MapRenderer renderer, GuiGraphicsExtractor g, int mx, int my) {
        AtlasView.hovered=null;
        if(view!=screen&&AtlasView.sites.isEmpty())return;
        var font=Minecraft.getInstance().font;
        if(view==screen){
            var pos=renderer.getBlockPixelInGridExact(originX+.5,originZ+.5);
            int x=(int)(pos.x/JmUI.calculateScaleFactor()),y=(int)(pos.y/JmUI.calculateScaleFactor());
            g.fill(x-4,y-1,x+5,y+2,0xff7abaff);g.fill(x-1,y-4,x+2,y+5,0xff7abaff);
            g.fill(5,view.height-22,43,view.height-5,0xcc231e21);
            g.text(font,"목록",12,view.height-18,-1,true);
        }
        int labels=Settings.get("labels");
        for(var group:pins(view,renderer).groups){
            Point p=group.first.value();
            int x=group.first.x(),y=group.first.y();
            boolean over=group.hit(mx,my);
            if(group.count>1){
                String count=""+group.count;
                int w=font.width(count)/2;
                g.fill(x-w-3,y-6,x+w+4,y+6,over?0xff356aae:0xff403a49);
                g.text(font,count,x-w,y-4,0xffffefd0,true);
                if(over)g.setTooltipForNextFrame(net.minecraft.network.chat.Component.literal("이동석 "+count+"개 · 클릭하여 확대"),mx,my);
                continue;
            }
            int color=over?0xff71baff:switch(p.state){
                case "내 소유"->0xff85d99d;
                case "타인 소유"->0xffff8878;
                case "점령 가능"->0xffffce78;
                default->0xffb7b7ba;
            };
            for(int i=-4;i<=4;i++){
                int r=4-Math.abs(i);
                g.fill(x-r,y+i,x+r+1,y+i+1,0xff382e37);
                if(r>0)g.fill(x-r+1,y+i,x+r,y+i+1,color);
            }
            String name=p.name;
            if(over){
                for(var site:AtlasView.sites)if(site.id()==p.id){AtlasView.hovered=site.outline();break;}
                if(labels!=0)g.setTooltipForNextFrame(net.minecraft.network.chat.Component.literal(p.name+" · "+p.state+(p.access.isEmpty()?"":" · "+p.access)),mx,my);
            }else if(labels==2){int suffix=name.indexOf(" [");if(suffix>=0)name=name.substring(0,suffix);g.text(font,name,Math.max(2,Math.min(view.width-font.width(name)-2,x+7)),Math.max(2,y-4),-1,true);}
        }
    }
    public static boolean pick(Fullscreen view, MapRenderer renderer, double x, double y) {
        if(view==screen&&x>=5&&x<=43&&y>=view.height-22&&y<=view.height-5){select(0);return true;}
        if(view!=screen&&AtlasView.sites.isEmpty())return false;
        for(var group:pins(view,renderer).groups)if(group.hit(x,y)){
            Point p=group.first.value();
            if(group.count>1){
                view.zoomIn();view.centerOn(p.x+.5,p.z+.5);return true;
            }
            if(view==screen){select(p.id);return true;}
        }
        return false;
    }
    record Point(int id,String name,int x,int z,String access,String state){}
}
