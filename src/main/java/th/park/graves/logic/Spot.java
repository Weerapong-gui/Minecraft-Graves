package th.park.graves.logic;

/** Where a grave goes; {@code support} = a block must be placed under it (lava surface, void). */
public record Spot(int x, int y, int z, boolean support) {}
