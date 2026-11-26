package th.park.graves.logic;

import java.util.Locale;

/** Direction, distance and height hints for the guide (from the Homes plugin), kept free of Bukkit so they are unit-testable. */
public final class Nav {
    private Nav() {}

    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    /**
     * Arrow pointing from the player's view toward a target offset (dx, dz), using Minecraft yaw
     * (0 = facing +z, increasing when turning right).
     */
    public static String arrow(double dx, double dz, float yaw) {
        if (dx * dx + dz * dz < 1) return "•";
        double target = Math.toDegrees(Math.atan2(-dx, dz));
        double rel = ((target - yaw) % 360 + 540) % 360 - 180; // -180..180, 0 = straight ahead, + = to the right
        int i = (int) Math.floorMod(Math.round(rel / 45), 8);
        return ARROWS[i];
    }

    /** 230m, or 1.2km from a kilometre up. */
    public static String distance(double blocks) {
        long m = Math.round(blocks);
        return m < 1000 ? m + "m" : String.format(Locale.ROOT, "%.1fkm", blocks / 1000);
    }


    /** "" when within 3 blocks of height, else "  ▲n" (grave above) or "  ▼n" (below). */
    public static String vertical(int dy) {
        if (Math.abs(dy) < 4) return "";
        return (dy > 0 ? "  ▲" : "  ▼") + Math.abs(dy);
    }
}
