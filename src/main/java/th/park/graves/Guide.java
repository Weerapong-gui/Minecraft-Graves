package th.park.graves;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import th.park.graves.logic.Clock;
import th.park.graves.logic.Nav;

/** Right-click a grave paper: distance, arrow, height and time left above the hotbar for a while (like /home in Homes). */
public final class Guide {
    private static final long PERIOD_TICKS = 10;

    private record Active(UUID grave, long until) {}

    private final Plugin plugin;
    private final GraveStore store;
    private final Notices notices;
    private final long durationMs;
    private final Map<UUID, Active> active = new HashMap<>();

    public Guide(Plugin plugin, GraveStore store, Notices notices, int seconds) {
        this.plugin = plugin;
        this.store = store;
        this.notices = notices;
        this.durationMs = seconds * 1000L;
    }

    public void start() { plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, PERIOD_TICKS, PERIOD_TICKS); }

    /** Starts guiding to the grave, or stops if it was already guiding there. */
    public void toggle(Player p, Grave g) {
        Active a = active.get(p.getUniqueId());
        if (a != null && a.grave().equals(g.id)) {
            stop(p);
            return;
        }
        active.put(p.getUniqueId(), new Active(g.id, System.currentTimeMillis() + durationMs));
        p.sendActionBar(line(p, g));
    }

    public void stop(Player p) {
        if (active.remove(p.getUniqueId()) != null) p.sendActionBar(Component.empty());
    }

    public void graveClosed(UUID graveId) { active.values().removeIf(a -> a.grave().equals(graveId)); }

    public void forget(UUID player) { active.remove(player); }

    private void tick() {
        var it = active.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            Player p = plugin.getServer().getPlayer(e.getKey());
            Grave g = store.byId(e.getValue().grave());
            if (p == null || g == null || System.currentTimeMillis() > e.getValue().until()) { it.remove(); continue; }
            if (!notices.holding(p)) p.sendActionBar(line(p, g));
        }
    }

    static Component line(Player p, Grave g) {
        Component head = Component.text("☠ หลุมศพ: ", NamedTextColor.RED);
        if (!p.getWorld().getName().equals(g.world))
            return head.append(Component.text("อยู่ใน " + Names.world(g.world), NamedTextColor.GRAY)).decorate(TextDecoration.BOLD);
        Location l = p.getLocation();
        double dx = g.x + 0.5 - l.getX(), dz = g.z + 0.5 - l.getZ();
        String where = Nav.distance(Math.sqrt(dx * dx + dz * dz)) + " " + Nav.arrow(dx, dz, l.getYaw()) + Nav.vertical(g.y - l.getBlockY());
        return head.append(Component.text(where, NamedTextColor.WHITE))
            .append(Component.text(" · เหลือ " + Clock.mmss(g.remainingMs), NamedTextColor.GRAY))
            .decorate(TextDecoration.BOLD);
    }
}
