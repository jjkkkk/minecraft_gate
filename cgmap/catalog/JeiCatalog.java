package cgmap.catalog;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.registration.IExtraIngredientRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class JeiCatalog implements IModPlugin {
   public Identifier getPluginUid() {
      return Identifier.fromNamespaceAndPath("charactergate", "backpacks");
   }

   public void registerExtraIngredients(IExtraIngredientRegistration var1) {
      var1.addExtraItemStacks(Catalog.entries().stream().map(Catalog.Entry::stack).toList());
   }

   public void registerRecipes(IRecipeRegistration var1) {
      for (Catalog.Entry var3 : Catalog.entries()) {
         var1.addItemStackInfo(var3.stack(), new Component[]{var3.info()});
      }
   }
}
