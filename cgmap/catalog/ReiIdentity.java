package cgmap.catalog;
import me.shedaniel.rei.api.common.plugins.REICommonPlugin;
import me.shedaniel.rei.api.common.entry.comparison.ItemComparatorRegistry;
public final class ReiIdentity implements REICommonPlugin {
    public void registerItemComparators(ItemComparatorRegistry registry){
        registry.registerGlobal((context,x)->Synced.id(x).hashCode());
    }
}
