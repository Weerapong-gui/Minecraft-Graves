package th.park.graves;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.color.Color;
import com.github.retrooper.packetevents.protocol.world.waypoint.TrackedWaypoint;
import com.github.retrooper.packetevents.protocol.world.waypoint.Vec3iWaypointInfo;
import com.github.retrooper.packetevents.protocol.world.waypoint.WaypointIcon;
import com.github.retrooper.packetevents.resources.ResourceLocation;
import com.github.retrooper.packetevents.util.Either;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWaypoint;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWaypoint.Operation;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Red skull markers for a player's own graves on their locator bar (Java only), sent straight to that client as in Homes. */
public final class Waypoints {
    private static final ResourceLocation STYLE = new ResourceLocation("graves", "grave");
    private static final int RED = 0xFF5555;

    private final GraveStore store;
    private final Map<UUID, Set<UUID>> sent = new HashMap<>();

    public Waypoints(GraveStore store) { this.store = store; }

    /** Floodgate gives Bedrock players a uuid whose high 64 bits are zero. */
    static boolean isBedrock(UUID id) { return id.getMostSignificantBits() == 0; }

    public void syncOwner(UUID owner) {
        Player p = Bukkit.getPlayer(owner);
        if (p != null) sync(p, false);
    }

    /** fresh = the client dropped its list (join, world change, respawn). */
    public void sync(Player p, boolean fresh) {
        if (isBedrock(p.getUniqueId())) return;
        UUID me = p.getUniqueId();
        Set<UUID> had = sent.computeIfAbsent(me, k -> new HashSet<>());
        if (fresh) had.clear();
        Set<UUID> now = new HashSet<>();
        for (Grave g : store.of(me)) {
            if (!g.world.equals(p.getWorld().getName())) continue;
            now.add(g.id);
            send(p, Operation.TRACK, g.id, new Vector3i(g.x, g.y, g.z));
        }
        for (UUID id : had) if (!now.contains(id)) send(p, Operation.UNTRACK, id, new Vector3i(0, 0, 0));
        sent.put(me, now);
    }

    private static void send(Player p, Operation op, UUID id, Vector3i at) {
        TrackedWaypoint w = new TrackedWaypoint(Either.createLeft(id), new WaypointIcon(STYLE, new Color(RED)), new Vec3iWaypointInfo(at));
        PacketEvents.getAPI().getPlayerManager().sendPacket(p, new WrapperPlayServerWaypoint(op, w));
    }

    public void forget(UUID player) { sent.remove(player); }
}
