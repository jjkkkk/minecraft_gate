package cgmap;

import com.sun.jna.Native;
import com.sun.jna.Platform;

import com.sun.jna.win32.StdCallLibrary;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.inventory.Slot;
import net.minecraft.core.component.DataComponents;


public final class InputSupport {
    private interface KeyboardState extends StdCallLibrary { short GetKeyState(int virtualKey); }
    private static KeyboardState keyboard;
    private static boolean unavailable;
    public static void tick(Minecraft game) {
        if(!Platform.isWindows()||unavailable||game.player==null||game.gui.screen()!=null||
            !game.isWindowActive()||!PackState.active)return;
        try{
            if(keyboard==null)keyboard=Native.load("user32",KeyboardState.class);
            movement(game.options.keyUp);movement(game.options.keyDown);
            movement(game.options.keyLeft);movement(game.options.keyRight);
        }catch(RuntimeException|LinkageError ex){unavailable=true;}
    }
    // Read only configured movement letters while the game has focus. Leave the IME untouched.
    private static void movement(KeyMapping mapping){
        String name=mapping.saveString();
        if(!name.startsWith("key.keyboard.")||name.length()!=14)return;
        char c=name.charAt(13);
        if(c>='a'&&c<='z')mapping.setDown(keyboard.GetKeyState(Character.toUpperCase(c))<0);
    }

    public static boolean chest(KeyMapping binding, KeyEvent event, Slot slot) {
        Minecraft game = Minecraft.getInstance();
        if (game.player == null || binding == null || !binding.matches(event) || slot == null ||
            slot.container == game.player.getInventory() || !slot.hasItem() || !slot.mayPickup(game.player)) return false;
        var data = slot.getItem().get(DataComponents.CUSTOM_DATA);
        var connection = game.getConnection();
        if (data == null || !data.copyTag().getCompoundOrEmpty("PublicBukkitValues").contains("charactergate:backpack_tier")
            || connection == null || connection.getCommands().getRoot().getChild("charactergate:backpack") == null) return false;
        connection.sendCommand("charactergate:backpack container " + slot.index);
        return true;
    }
}
