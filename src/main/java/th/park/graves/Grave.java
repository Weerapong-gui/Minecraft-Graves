package th.park.graves;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.inventory.ItemStack;

/** One grave: where it is, whose it is, what it holds and how long it has left (server uptime). */
public final class Grave {
    public final UUID id;
    public final UUID owner;
    public final String ownerName;
    public final String world;
    public final int x, y, z;
    /** True when this plugin placed a support block under the grave (lava surface, void). */
    public final boolean support;
    /** Slot (PlayerInventory.getContents index; 41+ = no fixed slot) -> item. */
    public final Map<Integer, ItemStack> items;
    public final int xp;
    public final long diedAt;
    public long remainingMs;
    public boolean paperGiven;

    public Grave(UUID id, UUID owner, String ownerName, String world, int x, int y, int z, boolean support,
                 Map<Integer, ItemStack> items, int xp, long diedAt, long remainingMs, boolean paperGiven) {
        this.id = id;
        this.owner = owner;
        this.ownerName = ownerName;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.support = support;
        this.items = new LinkedHashMap<>(items);
        this.xp = xp;
        this.diedAt = diedAt;
        this.remainingMs = remainingMs;
        this.paperGiven = paperGiven;
    }

    public String key() { return key(world, x, y, z); }

    public String supportKey() { return key(world, x, y - 1, z); }

    public static String key(String world, int x, int y, int z) { return world + ":" + x + ":" + y + ":" + z; }
}
