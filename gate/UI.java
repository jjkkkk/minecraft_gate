package gate;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry.Builder;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.action.DialogAction.CustomClickAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback.Options;
import org.bukkit.entity.Player;

class UI {
   static DialogInput field(String var0, String var1, int var2) {
      return DialogInput.text(var0, 230, Component.text(var1), true, "", var2, null);
   }

   static void ask(Player var0, String var1, String var2, List<DialogInput> var3, Consumer<DialogResponseView> var4) {
      CustomClickAction var5 = DialogAction.customClick((var2x, var3x) -> {
         if (var3x == var0 && var0.isOnline()) {
            var4.accept(var2x);
         }
      }, (Options)Options.builder().uses(1).lifetime(Duration.ofMinutes(3L)).build());
      var0.showDialog(
         Dialog.create(
            var4x -> ((Builder)var4x.empty())
               .base(DialogBase.builder(Component.text(var1)).body(List.of(DialogBody.plainMessage(Component.text(var2)))).inputs(var3).build())
               .type(
                  DialogType.confirmation(ActionButton.builder(Component.text("확인")).action(var5).build(), ActionButton.builder(Component.text("취소")).build())
               )
         )
      );
   }
}
