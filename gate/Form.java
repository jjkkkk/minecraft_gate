package gate;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry.Builder;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.lang.ref.WeakReference;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback.Options;
import org.bukkit.entity.Player;

final class Form {
   final Player p;
   final BooleanSupplier valid;
   final String title;
   final String message;
   final Map<String, String> values = new LinkedHashMap<>();
   final Map<String, String> fields = new LinkedHashMap<>();
   final Map<String, String> secrets = new LinkedHashMap<>();
   final Map<String, Runnable> actions = new LinkedHashMap<>();
   static final Map<UUID, WeakReference<gate.Form>> current = new WeakHashMap<>();
   boolean keyboardLogin;
   int revision;

   Form(Player var1, BooleanSupplier var2, String var3, String var4) {
      this.p = var1;
      this.valid = var2;
      this.title = var3;
      this.message = var4;
      current.put(var1.getUniqueId(), new WeakReference<>(this));
   }

   ActionButton button(String var1, int var2, Consumer<DialogResponseView> var3) {
      int var4 = this.revision;
      return ActionButton.builder(Component.text(var1))
         .width(var2)
         .action(
            DialogAction.customClick(
               (var3x, var4x) -> {
                  if (var4x == this.p
                     && this.p.isOnline()
                     && this.valid.getAsBoolean()
                     && current.get(this.p.getUniqueId()) != null
                     && current.get(this.p.getUniqueId()).get() == this
                     && var4 == this.revision) {
                     this.revision++;
                     var3.accept(var3x);
                  }
               },
               (Options)Options.builder().uses(1).lifetime(Duration.ofMinutes(5L)).build()
            )
         )
         .build();
   }

   void render(String var1, String var2, List<DialogInput> var3, List<ActionButton> var4, int var5) {
      this.p
         .showDialog(
            Dialog.create(
               var5x -> ((Builder)var5x.empty())
                  .base(DialogBase.builder(Component.text(var1)).body(List.of(DialogBody.plainMessage(Component.text(var2)))).inputs(var3).build())
                  .type(DialogType.multiAction(var4, null, var5))
            )
         );
   }

   String get(String var1) {
      return this.values.getOrDefault(var1, "");
   }

   void remember(DialogResponseView var1) {
      for (String var2 : this.fields.keySet()) {
         this.values.put(var2, Objects.toString(var1.getText(var2), ""));
      }
   }

   void show() {
      this.revision++;
      ArrayList var1 = new ArrayList();
      ArrayList var2 = new ArrayList();
      this.fields
         .forEach(
            (var2x, var3) -> var1.add(
               DialogInput.text(
                  var2x,
                  220,
                  (Component)(this.keyboardLogin
                     ? Component.translatable("charactergate.login." + var2x, var3)
                     : (
                        this.fields.containsKey("owner")
                           ? Component.translatable(var2x.equals("owner") ? "charactergate.signup.name" : "charactergate.signup.id", var3)
                           : Component.text(var3)
                     )),
                  true,
                  this.get(var2x),
                  this.keyboardLogin && var2x.equals("secret") ? 8 : (var2x.equals("owner") ? 32 : 24),
                  null
               )
            )
         );
      this.secrets.forEach((var2x, var3) -> var2.add(this.button(var3 + "  " + this.mask(var2x), 190, var2xx -> {
         this.remember(var2xx);
         this.keypad(var2x, "");
      })));
      this.actions.forEach((var2x, var3) -> var2.add(this.button(var2x, 190, var2xx -> {
         this.remember(var2xx);
         var3.run();
      })));
      this.render(this.title, this.message, var1, var2, 1);
   }

   String mask(String var1) {
      return "*".repeat(this.get(var1).codePointCount(0, this.get(var1).length()));
   }

   static boolean validPin(String var0) {
      return var0 != null && var0.matches("[0-9]{4,8}");
   }

   void digit(String var1, char var2) {
      String var3 = this.get(var1);
      if (var2 >= '0' && var2 <= '9' && var3.length() < 8) {
         this.values.put(var1, var3 + var2);
      }
   }

   void keypad(String var1, String var2) {
      this.revision++;
      ArrayList var3 = new ArrayList();

      char[] var7;
      for (char var4 : var7 = "123456789".toCharArray()) {
         var3.add(this.digitButton(var1, var4));
      }

      var3.add(this.button("한 자리 지우기", 74, var2x -> {
         String var3x = this.get(var1);
         if (!var3x.isEmpty()) {
            this.values.put(var1, var3x.substring(0, var3x.length() - 1));
         }

         this.keypad(var1, "");
      }));
      var3.add(this.digitButton(var1, '0'));
      var3.add(this.button("확인", 74, var2x -> {
         if (validPin(this.get(var1))) {
            this.show();
         } else {
            this.keypad(var1, "4자리 이상 선택하세요.");
         }
      }));
      this.render(this.secrets.get(var1), "숫자 4~8자리를 차례로 누르세요.\n" + this.mask(var1) + "  (" + this.get(var1).length() + "/8)\n" + var2, List.of(), var3, 3);
   }

   ActionButton digitButton(String var1, char var2) {
      return this.button(String.valueOf(var2), 74, var3 -> {
         this.digit(var1, var2);
         this.keypad(var1, "");
      });
   }
}
