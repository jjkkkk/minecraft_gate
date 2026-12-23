/*
 * Decompiled with CFR 0.152.
 *
 * Could not load the following classes:
 *  org.bukkit.Location
 *  org.bukkit.entity.Player
 *  org.bukkit.event.EventHandler
 *  org.bukkit.event.Listener
 *  org.bukkit.event.player.PlayerQuitEvent
 *  org.bukkit.plugin.Plugin
 *  org.bukkit.plugin.messaging.Messenger
 *  org.bukkit.plugin.messaging.PluginMessageListener
 */
package gate;

import gate.Form;
import gate.Gate;
import gate.Waystones;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.Messenger;
import org.bukkit.plugin.messaging.PluginMessageListener;

final class TravelMap
implements Listener,
PluginMessageListener {
    static final String CHANNEL = "charactergate:travel";
    final Map<UUID, Visit> visits = new HashMap<UUID, Visit>();
    final Gate g;

    final Policies policies;
    TravelMap(Gate gate) {
        this.g = gate;
        policies=new Policies(gate);
        Messenger messenger = gate.getServer().getMessenger();
        messenger.registerOutgoingPluginChannel((Plugin)gate, CHANNEL);
        messenger.registerIncomingPluginChannel((Plugin)gate, CHANNEL, (PluginMessageListener)this);
    }

    void send(Player player, Object ... objectArray) {
        player.sendPluginMessage((Plugin)this.g, CHANNEL, this.g.atlas.json.toJson((Object)objectArray).getBytes(StandardCharsets.UTF_8));
    }

    boolean open(Player player, Gate.Session session, int n, List<Integer> list) {
        if (list.isEmpty() || !player.getListeningPluginChannels().contains(CHANNEL)) {
            return false;
        }
        Visit visit = new Visit(UUID.randomUUID(), session, n, Set.copyOf(list), System.currentTimeMillis() + 120000L);
        this.visits.put(player.getUniqueId(), visit);
        Location center=this.g.frontier.altar(n);
        this.send(player, "begin", visit.token(), this.g.waystones.key(session),center.getBlockX(),center.getBlockZ());
        for (int n2 : list) {
            Location location = this.g.frontier.altar(n2);
            this.send(player, "point", n2, this.g.frontier.name(n2) + this.g.land.marker(session, n2, "map"), location.getBlockX(), location.getBlockZ(), this.g.waystones.personal(session, n2) ? "\uac1c\uc778" : "\uae38\ub4dc \uacf5\uc720",this.g.atlas.status(session,n2));
        }
        this.send(player, "end");
        return true;
    }

    @EventHandler
    public void quit(PlayerQuitEvent playerQuitEvent) {
        this.visits.remove(playerQuitEvent.getPlayer().getUniqueId());
    }

    public void onPluginMessageReceived(String string, Player player, byte[] byArray) {
        int n;
        if(byArray.length<=128){String line=new String(byArray,StandardCharsets.UTF_8);if(line.startsWith("policy211 ")){policies.accept(player,line);return;}}
        if (byArray.length > 64) {
            return;
        }
        String[] stringArray = new String(byArray, StandardCharsets.UTF_8).split(" ");
        Visit visit = this.visits.get(player.getUniqueId());
        if (stringArray.length != 2 || visit == null || !visit.token().toString().equals(stringArray[0])) {
            return;
        }
        try {
            n = Integer.parseInt(stringArray[1]);
        }
        catch (NumberFormatException numberFormatException) {
            return;
        }
        this.visits.remove(player.getUniqueId());
        Waystones waystones = this.g.waystones;
        Gate.Session session = visit.session();
        int n2 = visit.origin();
        if (visit.expires() < System.currentTimeMillis() || !waystones.valid(player, session, n2)) {
            player.sendMessage("\ucd9c\ubc1c\uc11d\uc744 \ub2e4\uc2dc \uc6b0\ud074\ub9ad\ud558\uc138\uc694.");
            return;
        }
        if (n == 0) {
            waystones.menu(player, session, n2, 0);
            return;
        }
        if (!visit.destinations().contains(n) || !waystones.access(session, n)) {
            return;
        }
        int n3 = (int)Math.round(this.g.frontier.altar(n2).distance(this.g.frontier.altar(n)));
        Form form = new Form(player, () -> waystones.valid(player, session, n2) && waystones.access(session, n), "\uc6e8\uc774\ud3ec\uc778\ud2b8 \uc774\ub3d9", this.g.frontier.name(n) + this.g.land.marker(session, n, "list") + " \u00b7 " + n3 + "\ube14\ub85d \u00b7 " + (waystones.personal(session, n) ? "\uac1c\uc778" : "\uae38\ub4dc \uacf5\uc720"));
        form.actions.put("\uc774\ub3d9", () -> waystones.travel(player, session, n2, n));
        form.actions.put("\ubaa9\ub85d\uc73c\ub85c", () -> waystones.menu(player, session, n2, 0));
        form.actions.put("\ucde8\uc18c", () -> player.closeDialog());
        form.show();
    }

    record Visit(UUID token, Gate.Session session, int origin, Set<Integer> destinations, long expires) {
    }
}
