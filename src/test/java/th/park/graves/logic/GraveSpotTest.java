package th.park.graves.logic;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import th.park.graves.logic.GraveSpot.Kind;

class GraveSpotTest {
    static final class W implements GraveSpot.World {
        final Map<String, Kind> m = new HashMap<>();
        Kind def = Kind.FREE;
        W set(int x, int y, int z, Kind k) { m.put(x + "," + y + "," + z, k); return this; }
        public Kind kind(int x, int y, int z) { return m.getOrDefault(x + "," + y + "," + z, def); }
    }

    @Test void freeCellUsedAsIs() {
        W w = new W().set(5, 63, 5, Kind.SOLID); // standing on the ground
        assertEquals(new Spot(5, 64, 5, false), GraveSpot.find(w, 5, 64, 5, -64, 320));
    }

    @Test void solidCellMovesToNearestFree() {
        W w = new W();
        w.def = Kind.SOLID;
        w.set(5, 65, 5, Kind.FREE);
        assertEquals(new Spot(5, 65, 5, false), GraveSpot.find(w, 5, 64, 5, -64, 320));
    }

    @Test void neverReturnsSolid() {
        W w = new W();
        w.set(5, 64, 5, Kind.SOLID);
        Spot s = GraveSpot.find(w, 5, 64, 5, -64, 320);
        assertNotNull(s);
        assertEquals(Kind.FREE, w.kind(s.x(), s.y(), s.z()));
    }

    @Test void lavaRisesToSurfaceWithSupport() {
        W w = new W();
        for (int y = 60; y <= 63; y++) w.set(0, y, 0, Kind.LAVA);
        assertEquals(new Spot(0, 64, 0, true), GraveSpot.find(w, 0, 61, 0, -64, 320));
    }

    @Test void waterCellIsFine() {
        W w = new W().set(1, 50, 1, Kind.WATER).set(1, 49, 1, Kind.SOLID);
        assertEquals(new Spot(1, 50, 1, false), GraveSpot.find(w, 1, 50, 1, -64, 320));
    }

    @Test void voidClampsToMinWithSupport() {
        assertEquals(new Spot(3, -63, 3, true), GraveSpot.find(new W(), 3, -80, 3, -64, 320));
    }

    @Test void aboveBuildLimitClamps() {
        W w = new W().set(3, 318, 3, Kind.SOLID);
        assertEquals(new Spot(3, 319, 3, false), GraveSpot.find(w, 3, 400, 3, -64, 320));
    }

    @Test void nothingFreeGivesNull() {
        W w = new W();
        w.def = Kind.SOLID;
        assertNull(GraveSpot.find(w, 0, 64, 0, -64, 320));
    }

    @Test void openBelowOverVoid() {
        // End: died in mid-air at y=50, nothing below down to the floor of the world
        assertTrue(GraveSpot.openBelow(new W(), 0, 50, 0, 0));
    }

    @Test void openBelowOverLava() {
        W w = new W();
        w.set(0, 40, 0, Kind.LAVA);
        assertTrue(GraveSpot.openBelow(w, 0, 50, 0, -64));
    }

    @Test void groundBelowIsNotOpen() {
        W w = new W();
        w.set(0, 45, 0, Kind.SOLID);
        assertFalse(GraveSpot.openBelow(w, 0, 50, 0, -64));
    }

    @Test void waterAboveGroundIsNotOpen() {
        W w = new W();
        for (int y = 46; y < 50; y++) w.set(0, y, 0, Kind.WATER);
        w.set(0, 45, 0, Kind.SOLID);
        assertFalse(GraveSpot.openBelow(w, 0, 50, 0, -64));
    }

    @Test void midAirOverVoidGetsSupport() {
        assertEquals(new Spot(0, 50, 0, true), GraveSpot.find(new W(), 0, 50, 0, 0, 256));
    }
}
