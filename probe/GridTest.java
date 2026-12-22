package cgmap;
import java.util.*;
import net.minecraft.world.item.*;
public class GridTest {
 public static void main(String[] args)throws Exception{
  net.minecraft.SharedConstants.tryDetectVersion();
  net.minecraft.server.Bootstrap.bootStrap();
  CheckClient.main(args);
  Items.STONE.builtInRegistryHolder().bindComponents(net.minecraft.core.component.DataComponentMap.EMPTY);
  var cells=new ArrayList<Grid.Cell>(Collections.nCopies(63,null));
  cells.set(0,new Grid.Cell(new ItemStack(Items.STONE),64,1));cells.set(45,new Grid.Cell(new ItemStack(Items.STONE),512,1));
  cells.set(62,new Grid.Cell(new ItemStack(Items.STONE),17,2));
  var data=new Grid.Contents(63,cells);
  var all=new Grid(data,"",1);var slots=new Grid(data,"",2);
  if(all.list.size()!=2||all.list.getFirst().count()!=576||slots.rows!=7||slots.list.get(45).count()!=512)throw new AssertionError();
  System.out.println("PASS grid 63, 576 total, metadata separation");
 }
}
