package cgmap;

import com.google.gson.JsonParser;

public class AtlasCheck {
    public static void main(String[] args) {
        for (String type : new String[]{"area", "owned"}) {
            String state = type.equals("area") ? "점령 가능" : "내 소유";
            var row = JsonParser.parseString("""
                ["key","%s","area42","유적","minecraft:overworld",[0,0,1,0,1,1],1,70,2,-331,947,"%s"]
                """.formatted(type, state)).getAsJsonArray();
            var site = AtlasView.readSite(row);
            if (site.id()!=42 || site.x()!=-331 || site.z()!=947 || !site.state().equals(state))
                throw new AssertionError(type);
            while (row.size()>9) row.remove(9);
            if (AtlasView.readSite(row)!=null) throw new AssertionError("legacy");
        }
        System.out.println("area, owned, legacy OK");
    }
}
