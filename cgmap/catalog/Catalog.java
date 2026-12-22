package cgmap.catalog;
import java.util.ArrayList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
final class Catalog {
    record Entry(ItemStack stack,Component info){}
    static final String[] ranks={"가죽","구리","철","금","다이아몬드","네더라이트"};
    static final String[] materials={"가죽","구리 주괴","철 주괴","금 주괴","다이아몬드","네더라이트 주괴"};
    static final int[] filters={9,12,15,18,21,27}, slots={18,27,36,45,54,63};
    static void add(ArrayList<Entry> list,Item item,String model,String label,String detail){
        var stack=new ItemStack(item); stack.set(DataComponents.CUSTOM_NAME,Component.literal(label));
        Synced.stamp(stack,"charactergate:"+model);
        stack.set(DataComponents.ITEM_MODEL,Identifier.fromNamespaceAndPath("charactergate",model));
        list.add(new Entry(stack,Component.literal(detail)));
    }
    static ArrayList<Entry> entries(){
        var result=new ArrayList<Entry>();
        add(result,Items.WARPED_FUNGUS_ON_A_STICK,"starlight","별빛 지팡이","초기 10/256 · 수선 불가 · 여러 칸 합산 · 횃불 +1, 석탄 또는 목탄과 판자 +4, 석탄 블록과 원목 +36 · 염료 혼색");
        String[] mods={"pickup","magnet","feed","night","water","speed","recovery","compress","refill","smelt","bulk"};
        String[] names={"자동 줍기","자석","자동 급식","야간 투시","수중 호흡","신속","사망 회수","자동 압축","아이템 보충","자동 제련","대용량"};
        Item[] items={Items.HOPPER,Items.COMPASS,Items.HAY_BLOCK,Items.GOLDEN_CARROT,Items.NAUTILUS_SHELL,Items.SUGAR,Items.RECOVERY_COMPASS,Items.PISTON,Items.DROPPER,Items.FURNACE,Items.CHEST};
        for(int n=0;n<6;n++){
            String upgrade=n==0?"":ranks[n-1]+" 단계 + "+ranks[n]+" 강화 키트 → "+ranks[n]+" 단계. ";
            add(result,Items.BARREL,"bag_"+n,ranks[n]+" 배낭",(n==0?"가죽 7개, 실 1개, 상자 1개. ":upgrade)+"보관 "+slots[n]+"칸 · 모듈 "+(1+n)+"칸");
            if(n>0)add(result,Items.PAPER,"module_kit_"+n,ranks[n]+" 모듈 강화 키트","중앙 레드스톤 가루 · "+materials[n]+" ×"+(n==5?1:4));
            if(n>0)add(result,Items.PAPER,"kit_"+n,ranks[n]+" 강화 키트","기본 재료: 책 + "+materials[n]+" ×"+(n==5?1:4)+" · 서버 설정은 /제작목록");
            for(int i=0;i<mods.length;i++){
                String effect=switch(i){case 10->"보관량 ×"+new int[]{1,2,3,4,6,8}[n];case 0,1->"필터 "+filters[n]+"칸";case 2->"허기 "+(14+n)+" 이하";case 3,4,5->"효과 "+(11+n*2)+"초";case 6->"사망 시 반경 "+(3+n)+"칸 지면 설치 · 완전 공허 시 소실";default->"처리량 "+(1+n)+"개/회";};
                String base=i==6?"중앙 레드스톤, 아래 중앙 철, 나머지 다이아몬드 7개":"위쪽 책·고유 재료·책, 중앙 레드스톤, 아래 중앙 철";
                add(result,items[i],"module_"+mods[i]+"_"+n,names[i]+" 모듈 ("+(n==0?"기본":ranks[n])+")",(n==0?base:upgrade)+" · "+effect+" · 서버 제작법: /제작목록");
            }
        }
        return result;
    }
}
