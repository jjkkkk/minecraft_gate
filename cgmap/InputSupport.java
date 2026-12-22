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
    private static final boolean[] delivered=new boolean[26], previous=new boolean[26];
    private static boolean ready;
    private static boolean allowed(Minecraft game){
        if(!Platform.isWindows()||unavailable||game.player==null||!game.isWindowActive()||!PackState.active)return false;
        var screen=game.gui.screen();
        if(screen==null)return true;
        if(!(screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>))return false;
        net.minecraft.client.gui.components.events.GuiEventListener focus=screen;
        while(focus instanceof net.minecraft.client.gui.components.events.ContainerEventHandler group){
            var child=group.getFocused();
            if(child==null||child==focus)break;
            focus=child;
        }
        return !(focus instanceof net.minecraft.client.gui.components.EditBox);
    }
    public static void observed(int action,KeyEvent event){
        int k=event.key()-65;
        if(k>=0&&k<26)delivered[k]=action!=0;
    }
    private static boolean held(int virtual){return keyboard.GetKeyState(virtual)<0;}
    public static void tick(Minecraft game) {
        if(!allowed(game)){ready=false;return;}
        try{
            if(keyboard==null)keyboard=Native.load("user32",KeyboardState.class);
            int mods=(held(16)?1:0)|(held(17)?2:0)|(held(18)?4:0);
            for(int i=0;i<26;i++){
                boolean down=held(65+i);
                boolean edge=ready&&previous[i]!=down;
                previous[i]=down;
                if(!ready&&!down)delivered[i]=false;
                if(edge&&delivered[i]!=down){
                    // IME가 삼킨 이벤트만 원래 키 처리 경로에 전달한다.
                    int code=65+i;
                    ((cgmap.mixin.KeyboardAccess)game.keyboardHandler).cgPress(game.getWindow().handle(),down?1:0,
                        new KeyEvent(code,org.lwjgl.glfw.GLFW.glfwGetKeyScancode(code),mods));
                    if(!allowed(game)){ready=false;return;}
                }
            }
            ready=true;
            if(game.gui.screen()==null){
                movement(game.options.keyUp);movement(game.options.keyDown);
                movement(game.options.keyLeft);movement(game.options.keyRight);
            }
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
