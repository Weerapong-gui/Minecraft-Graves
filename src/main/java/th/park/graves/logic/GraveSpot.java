package th.park.graves.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Picks the cell for a grave: never over a solid block, on top of lava, inside the world's height. */
public final class GraveSpot {
    private GraveSpot() {}

    public enum Kind { FREE, LAVA, WATER, SOLID }

    public interface World { Kind kind(int x, int y, int z); }

    static final int RADIUS = 3;

    /** minY inclusive, maxY exclusive (Bukkit's getMinHeight / getMaxHeight). Null when no cell is usable. */
    public static Spot find(World w, int x, int y, int z, int minY, int maxY) {
        boolean support = false;
        if (y <= minY) { y = minY + 1; support = true; } // fell into the void: one cell above the floor, on a block
        if (y > maxY - 1) y = maxY - 1;
        if (w.kind(x, y, z) == Kind.LAVA) {
            while (y < maxY - 1 && w.kind(x, y, z) == Kind.LAVA) y++;
            Kind top = w.kind(x, y, z);
            if (top == Kind.FREE || top == Kind.WATER) return new Spot(x, y, z, true);
            support = true;
        }
        if (usable(w.kind(x, y, z))) return new Spot(x, y, z, support || openBelow(w, x, y, z, minY));
        List<int[]> cells = new ArrayList<>();
        for (int dx = -RADIUS; dx <= RADIUS; dx++)
            for (int dy = -RADIUS; dy <= RADIUS; dy++)
                for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                    int ny = y + dy;
                    if (ny <= minY || ny >= maxY) continue;
                    if (usable(w.kind(x + dx, ny, z + dz))) cells.add(new int[] {dx, dy, dz});
                }
        cells.sort(Comparator.<int[]>comparingInt(c -> c[0] * c[0] + c[1] * c[1] + c[2] * c[2]).thenComparingInt(c -> -c[1]));
        if (cells.isEmpty()) return null;
        int[] c = cells.get(0);
        int ny = y + c[1];
        boolean overLava = w.kind(x + c[0], ny - 1, z + c[2]) == Kind.LAVA;
        return new Spot(x + c[0], ny, z + c[2], overLava || (support && c[1] == 0) || openBelow(w, x + c[0], ny, z + c[2], minY));
    }

    /**
     * True when nothing solid is under (x,y,z) before lava or the bottom of the world: items dropped there
     * would be lost, so the grave needs a support block. Water and air above solid ground are fine.
     */
    public static boolean openBelow(World w, int x, int y, int z, int minY) {
        for (int yy = y - 1; yy >= minY; yy--) {
            Kind k = w.kind(x, yy, z);
            if (k == Kind.SOLID) return false;
            if (k == Kind.LAVA) return true;
        }
        return true;
    }

    private static boolean usable(Kind k) { return k == Kind.FREE || k == Kind.WATER; }
}
