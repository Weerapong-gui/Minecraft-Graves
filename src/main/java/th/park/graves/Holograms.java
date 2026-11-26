package th.park.graves;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import th.park.graves.logic.Clock;

/** Floating "หลุมศพของ <name> / เหลือ mm:ss" above each grave; non-persistent, re-created while the chunk is loaded. */
public final class Holograms {
    private final Map<UUID, TextDisplay> shown = new HashMap<>();

    public void update(Grave g) {
        World w = Bukkit.getWorld(g.world);
        if (w == null || !w.isChunkLoaded(g.x >> 4, g.z >> 4)) return;
        Component text = Component.text("หลุมศพของ " + g.ownerName, NamedTextColor.GRAY)
            .append(Component.newline())
            .append(Component.text("เหลือ " + Clock.mmss(g.remainingMs), NamedTextColor.RED));
        TextDisplay d = shown.get(g.id);
        if (d == null || !d.isValid()) {
            d = w.spawn(new org.bukkit.Location(w, g.x + 0.5, g.y + 1.0, g.z + 0.5), TextDisplay.class, t -> {
                t.setPersistent(false);
                t.setBillboard(Display.Billboard.CENTER);
                t.setShadowed(true);
            });
            shown.put(g.id, d);
        }
        d.text(text);
    }

    public void remove(Grave g) {
        TextDisplay d = shown.remove(g.id);
        if (d != null) d.remove();
    }

    public void removeAll() {
        for (TextDisplay d : shown.values()) d.remove();
        shown.clear();
    }
}
