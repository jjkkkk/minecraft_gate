package cgmap;

import java.util.*;

/** Distances are in GUI pixels. Recompute at the current scale for drawing and picking. */
public final class MapGroups<T> {
    public record Pin<T>(int x,int y,T value){}
    public static final class Group<T> {
        public final Pin<T> first;
        public int count=1;
        Group(Pin<T> p){first=p;}
        public boolean hit(double x,double y){return Math.hypot(first.x-x,first.y-y)<=8;}
    }
    private final Map<Long,Group<T>> cells=new HashMap<>();
    public final List<Group<T>> groups=new ArrayList<>();
    private static long key(int x,int y){return ((long)x<<32)^(y&0xffffffffL);}
    public void add(int x,int y,T value){
        int a=Math.floorDiv(x,12),b=Math.floorDiv(y,12);
        for(int i=a-2;i<=a+2;i++)for(int j=b-2;j<=b+2;j++){
            var g=cells.get(key(i,j));
            if(g!=null&&Math.hypot(g.first.x-x,g.first.y-y)<18){g.count++;return;}
        }
        var group=new Group<>(new Pin<>(x,y,value));
        groups.add(group);cells.put(key(a,b),group);
    }
}
