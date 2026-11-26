package th.park.graves;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/** Action-bar notices; while one is showing (3 s) the guide leaves the bar alone. */
public final class Notices {
    private static final long HOLD_MS = 3000;
    private final Map<UUID, Long> holdUntil = new HashMap<>();

    public void show(Player p, Component msg) {
        p.sendActionBar(msg);
        holdUntil.put(p.getUniqueId(), System.currentTimeMillis() + HOLD_MS);
    }

    public boolean holding(Player p) {
        Long until = holdUntil.get(p.getUniqueId());
        if (until == null) return false;
        if (until < System.currentTimeMillis()) { holdUntil.remove(p.getUniqueId()); return false; }
        return true;
    }

    public void forget(UUID id) { holdUntil.remove(id); }
}
