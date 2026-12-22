package cgmap;
import com.google.gson.JsonArray;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import java.util.*;

final class Glow {
    private static String world="";
    private static List<int[]> lights=List.of();
    static void clear(){lights=List.of();}
    static void receive(JsonArray data){
        world=data.get(1).getAsString();
        var next=new ArrayList<int[]>();
        for(var r:data.get(2).getAsJsonArray()){
            var a=r.getAsJsonArray();
            next.add(new int[]{a.get(0).getAsInt(),a.get(1).getAsInt(),a.get(2).getAsInt(),a.get(3).getAsInt()});
        }
        lights=next;
    }
    static final int[][] faces={{0,1,5,4},{2,6,7,3},{0,2,3,1},{4,5,7,6},{0,4,6,2},{1,3,7,5}};
    static void init(){
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx->{
            var mc=Minecraft.getInstance();
            if(mc.level==null||mc.player==null||lights.isEmpty()||!mc.level.dimension().identifier().toString().equals(world))return;
            var cam=mc.gameRenderer.mainCamera().position();
            boolean reveal=PackState.model(mc.player.getMainHandItem()).equals("starlight");
            var snapshot=lights;int pulse=(int)(75+32*Math.sin(System.nanoTime()*2e-9));
            ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),RenderTypes.debugQuads(),(pose,v)->{
                for(var r:snapshot){
                    int mode=r[3]>>>24;
                    if(mode==2&&!reveal)continue;
                    int color=(r[3]&0xffffff)|((mode==1?pulse:mode==2?142:78)<<24);
                    for(int[] face:faces)for(int k:face)
                        v.addVertex(pose,(float)(r[0]-cam.x+0.3125+(k&1)*0.375),
                            (float)(r[1]-cam.y+((k&2)==0?0.002:0.25)),(float)(r[2]-cam.z+0.3125+((k&4)>>2)*0.375)).setColor(color);
                }
            });
        });
    }
}
