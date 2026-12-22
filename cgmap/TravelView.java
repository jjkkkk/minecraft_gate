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
                points.add(new Point(jsonArray.get(1).getAsInt(), jsonArray.get(2).getAsString(), jsonArray.get(3).getAsInt(), jsonArray.get(4).getAsInt(), jsonArray.get(5).getAsString()));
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

    public static void draw(Fullscreen fullscreen, MapRenderer mapRenderer, GuiGraphicsExtractor guiGraphicsExtractor, int n, int n2) {
        if (fullscreen != screen) {
            return;
        }
        double d = JmUI.calculateScaleFactor();
        Minecraft minecraft = Minecraft.getInstance();
        var center=mapRenderer.getBlockPixelInGridExact(originX+0.5,originZ+0.5);
        int cx=(int)(center.x/d),cy=(int)(center.y/d);
        guiGraphicsExtractor.fill(cx-5,cy-1,cx+6,cy+2,0xffffcf72);
        guiGraphicsExtractor.fill(cx-1,cy-5,cx+2,cy+6,0xffffcf72);
        for (Point point : points) {
            Point2D.Double double_ = mapRenderer.getBlockPixelInGridExact((double)point.x + 0.5, (double)point.z + 0.5);
            int n3 = (int)(double_.x / d);
            int n4 = (int)(double_.y / d);
            if (n3 < 0 || n4 < 0 || n3 >= fullscreen.width || n4 >= fullscreen.height) continue;
            boolean hover=Math.hypot(n-n3,n2-n4)<=9;int r=hover?5:3;
            guiGraphicsExtractor.fill(n3-r,n4-r,n3+r+1,n4+r+1, -15132391);
            guiGraphicsExtractor.fill(n3-r+1,n4-r+1,n3+r,n4+r, point.access.equals("\uac1c\uc778") ? -12447 : -10098982);
            if(Settings.get("labels")==2||hover&&Settings.get("labels")==1) guiGraphicsExtractor.text(minecraft.font, point.name, Math.max(2,Math.min(fullscreen.width-minecraft.font.width(point.name)-2,n3+7)), Math.max(2,n4-4), -1, true);
        }
        guiGraphicsExtractor.fill(5, fullscreen.height - 22, 183, fullscreen.height - 5, -433969621);
        guiGraphicsExtractor.text(minecraft.font, "\ubaa9\ub85d\uc73c\ub85c  |  \ubaa9\uc801\uc9c0 \ud45c\uc2dd\uc744 \ud074\ub9ad\ud558\uc138\uc694", 10, fullscreen.height - 18, -1, true);
    }

    public static boolean pick(Fullscreen fullscreen, MapRenderer mapRenderer, double d, double d2) {
        if (fullscreen != screen) {
            return false;
        }
        if (d >= 5.0 && d <= 183.0 && d2 >= (double)(fullscreen.height - 22) && d2 <= (double)(fullscreen.height - 5)) {
            TravelView.select(0);
            return true;
        }
        double d3 = JmUI.calculateScaleFactor();
        double d4 = 64.0;
        Point point = null;
        for (Point point2 : points) {
            Point2D.Double double_ = mapRenderer.getBlockPixelInGridExact((double)point2.x + 0.5, (double)point2.z + 0.5);
            double d5 = d - double_.x / d3;
            double d6 = d2 - double_.y / d3;
            double d7 = d5 * d5 + d6 * d6;
            if (!(d7 <= d4)) continue;
            d4 = d7;
            point = point2;
        }
        if (point == null) {
            return false;
        }
        TravelView.select(point.id);
        return true;
    }

    record Point(int id, String name, int x, int z, String access) {
    }
}
